/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.proto.voting.system;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.time.LocalDateTime;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.sql.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
/**
 *
 * @authors jakob and evan
 * @debugging evan
 */
public class Database {
    // In-memory prototype stores simulating PostgreSQL/MySQL tables
    private static final int SALT_LENGTH = 16;      // 128-bit salt
    private static final int ITERATIONS = 65536;    // Work factor
    private static final int KEY_LENGTH = 256;      // 256-bit derived key
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private final Map<String, Role> userRoles = new HashMap<>();
    private final Map<String, List<String>> electionCandidates = new HashMap<>();
    private static final String DEFAULT_DB_URL = "jdbc:sqlite:voting_system.db";
    private final String dbUrl;
    private Connection keepAliveConn; // Keeps in-memory SQLite DB alive between queries

    public Database() {
        this(DEFAULT_DB_URL);
    }

    // Allows unit tests to use "jdbc:sqlite::memory:"
    public Database(String dbUrl) {
        if ("jdbc:sqlite::memory:".equals(dbUrl)) {
            this.dbUrl = "jdbc:sqlite:file:memdb_" + UUID.randomUUID() + "?mode=memory&cache=shared";
            try {
                this.keepAliveConn = DriverManager.getConnection(this.dbUrl);
            } catch (SQLException e) {
                throw new RuntimeException("Failed to open in-memory database", e);
            }
        } else {
            this.dbUrl = dbUrl;
        }
        initSchema();
        seedDemoAccounts();
    }

    public void saveElectionCandidates(String electionId, List<String> candidates) {
        if (electionId == null || candidates == null || candidates.isEmpty()) {
            throw new IllegalArgumentException("Election ID and candidate list cannot be empty.");
        }
        String deleteSql = "DELETE FROM election_candidates WHERE election_id = ?";
        String insertSql = "INSERT INTO election_candidates (election_id, candidate_name) VALUES (?, ?)";

        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            try (PreparedStatement del = conn.prepareStatement(deleteSql);
                 PreparedStatement ins = conn.prepareStatement(insertSql)) {
                del.setString(1, electionId);
                del.executeUpdate();

                for (String candidate : candidates) {
                    ins.setString(1, electionId);
                    ins.setString(2, candidate);
                    ins.addBatch();
                }
                ins.executeBatch();
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to save candidates for election: " + electionId, e);
        }
    }

    public List<String> getElectionCandidates(String electionId) {
        List<String> candidates = new ArrayList<>();
        String sql = "SELECT candidate_name FROM election_candidates WHERE election_id = ?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, electionId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    candidates.add(rs.getString("candidate_name"));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load candidates for election: " + electionId, e);
        }
        return candidates;
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(dbUrl);
    }

    private void initSchema() {
        String[] statements = {
            """
            CREATE TABLE IF NOT EXISTS users (
                user_id TEXT PRIMARY KEY,
                password_hash TEXT NOT NULL,
                role TEXT NOT NULL,
                totp_secret TEXT
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS election_candidates (
                election_id TEXT NOT NULL,
                candidate_name TEXT NOT NULL,
                PRIMARY KEY (election_id, candidate_name)
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS voted_voters (
                voter_election_hash TEXT PRIMARY KEY
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS ballots (
                ballot_id TEXT PRIMARY KEY,
                election_id TEXT NOT NULL,
                candidate_id TEXT NOT NULL,
                status TEXT NOT NULL
            )
            """,
            """
            CREATE TABLE IF NOT EXISTS audit_log (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                entry TEXT NOT NULL
            )
            """
        };

        try (Connection conn = connect(); Statement stmt = conn.createStatement()) {
            for (String sql : statements) {
                stmt.execute(sql);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to initialize database schema", e);
        }
    }

    private void seedDemoAccounts() {
        insertUserIfAbsent("voter1", "SecurePass#1", Role.VOTER);
        insertUserIfAbsent("voter2", "SecurePass#2", Role.VOTER);
        insertUserIfAbsent("voter3", "SecurePass#3", Role.VOTER);
        insertUserIfAbsent("commissioner1", "CommishPass#1", Role.COMMISSIONER);
        insertUserIfAbsent("admin1", "AdminPass#1", Role.ADMIN);
    }

    public void insertUserIfAbsent(String userId, String rawPassword, Role role) {
        String sql = "INSERT OR IGNORE INTO users (user_id, password_hash, role) VALUES (?, ?, ?)";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, userId);
            ps.setString(2, hashPassword(rawPassword));
            ps.setString(3, role.name());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to insert user: " + userId, e);
        }
    }

    public Role getUserRole(String id) {
        String sql = "SELECT role FROM users WHERE user_id = ?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Role.valueOf(rs.getString("role"));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch role for user: " + id, e);
        }
        return null;
    }

    public boolean hasRole(String id, Role... allowedRoles) {
        Role userRole = getUserRole(id);
        if (userRole == null) {
            return false;
        }
        for (Role allowed : allowedRoles) {
            if (userRole == allowed) {
            return true;
            }
        }
        return false;
    }
    public boolean authenticateCredentials(String id, String password) {
        if (id == null || password == null) {
            return false;
        }
        String sql = "SELECT password_hash FROM users WHERE user_id = ?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return verifyPassword(password, rs.getString("password_hash"));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Authentication query failed", e);
        }
        return false;
    }
    private String hashPassword(String password) {
        byte[] salt = new byte[SALT_LENGTH];
        SECURE_RANDOM.nextBytes(salt);
        byte[] hash = pbkdf2(password.toCharArray(), salt);
        return Base64.getEncoder().encodeToString(salt) + ":" + Base64.getEncoder().encodeToString(hash);
    }

    public String getTotpSecret(String userId) {
        String sql = "SELECT totp_secret FROM users WHERE user_id = ?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("totp_secret");
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch TOTP secret", e);
        }
        return null;
    }

    public void saveTotpSecret(String userId, String secret) {
        String sql = "UPDATE users SET totp_secret = ? WHERE user_id = ?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, secret);
            ps.setString(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to save TOTP secret", e);
        }
    }

    private String hashDeterministic(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encoded = digest.digest(("SALT_2026_" + input).getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(encoded);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    private boolean verifyPassword(String password, String storedValue) {
        String[] parts = storedValue.split(":");
        if (parts.length != 2) {
            return false;
        }
        byte[] salt = Base64.getDecoder().decode(parts[0]);
        byte[] expectedHash = Base64.getDecoder().decode(parts[1]);
        byte[] actualHash = pbkdf2(password.toCharArray(), salt);
        // Constant-time comparison prevents timing attacks
        return MessageDigest.isEqual(expectedHash, actualHash);
    }

    public void recordLogin(String id, boolean success) {
        String entry = "[AUDIT] Login attempt for user '" + id + "' | Success: " + success + " | Time: " + java.time.Instant.now();
        String sql = "INSERT INTO audit_log (entry) VALUES (?)";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, entry);
            ps.executeUpdate();
            System.out.println(entry);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to record audit log", e);
        }
    }

    public boolean checkEligibility(String id, String electionId) {
        if (!hasRole(id, Role.VOTER)) {
            return false;
        }
        String voterElectionHash = hashDeterministic(id + ":" + electionId);
        String sql = "SELECT 1 FROM voted_voters WHERE voter_election_hash = ?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, voterElectionHash);
            try (ResultSet rs = ps.executeQuery()) {
                return !rs.next(); // Eligible if no row exists
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to check voter eligibility", e);
        }
    }

    public void markVoterAsVoted(String id, String electionId) {
        String voterElectionHash = hashDeterministic(id + ":" + electionId);
        String sql = "INSERT OR IGNORE INTO voted_voters (voter_election_hash) VALUES (?)";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, voterElectionHash);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to mark voter as voted", e);
        }
    }

    public void saveBallot(Ballot b) {
        // Voter identity is completely stripped before persistence
        b.setStatus("RECORDED");
        String sql = "INSERT INTO ballots (ballot_id, election_id, candidate_id, status) VALUES (?, ?, ?, ?)";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, b.getBallotId());
            ps.setString(2, b.getElectionId());
            ps.setString(3, b.getCandidateId());
            ps.setString(4, b.getStatus());
            ps.executeUpdate();
            System.out.println("[Database] Anonymized ballot saved: " + b.getBallotId());
        } catch (SQLException e) {
            throw new RuntimeException("Failed to save ballot", e);
        }
    }

    public boolean checkElectionDate(String electionId, LocalDateTime closingDate) {
        // Verifies current time is past the ballot acceptance window (UC-5)
        if(LocalDateTime.now().isAfter(closingDate)){
            System.out.println("[Database] Verified election '" + electionId + "' acceptance window has closed.");
            return true;
        }
        System.out.println("[Database] Cannot verify election '" + electionId + "' acceptance window has not yet closed.");
        return false;
    }

    public Map<String, Integer> scanAndOrganizeBallots(String electionId) {
        System.out.println("[Database] Scanning and organizing ballots for election: " + electionId);
        Map<String, Integer> tally = new HashMap<>();
        String sql = "SELECT ballot_id, candidate_id FROM ballots WHERE election_id = ?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, electionId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String ballotId = rs.getString("ballot_id");
                    String candidateId = rs.getString("candidate_id");
                    if (candidateId == null || candidateId.isBlank()) {
                        throw new IllegalStateException("Corrupted/Blank ballot detected: " + ballotId);
                    }
                    tally.merge(candidateId, 1, Integer::sum);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to scan ballots for election: " + electionId, e);
        }
        return tally;
    }

    private byte[] pbkdf2(char[] password, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, KEY_LENGTH);
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return skf.generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new RuntimeException("Error hashing password", e);
        }
    }
}
