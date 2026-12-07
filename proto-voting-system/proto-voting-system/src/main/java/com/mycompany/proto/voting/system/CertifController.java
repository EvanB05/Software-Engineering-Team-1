/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.proto.voting.system;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
/**
 *
 * @author jakob and evan
 * @debugging evan
 */
public class CertifController {
private final Database database;
    private String pendingElectionId;
    private Results latestResults;

    public CertifController(Database database) {
        this.database = database;
    }

    public boolean processTallyRequest(String electionId, LocalDateTime endDate) {
        if (!database.checkElectionDate(electionId, endDate)) {
            System.out.println("[CertificationController] Error: Election acceptance period is still active.");
            return false;
        }
        this.pendingElectionId = electionId;
        requestAuthorization();
        return true;
    }

    public void requestAuthorization() {
        System.out.println("[CertificationController] Prompting Commissioner/Admin for authorization to scan ballots...");
    }

    public Results authorizationGranted(String userId) {
        if (!database.hasRole(userId, Role.COMMISSIONER, Role.ADMIN)) {
            throw new SecurityException("Unauthorized: Only Commissioners or Admins can certify results.");
        }
        if (pendingElectionId == null) {
            throw new IllegalStateException("No pending tally request.");
        }
        Map<String, Integer> totals = database.scanAndOrganizeBallots(pendingElectionId);
        Results results = new Results("RES-" + UUID.randomUUID().toString().substring(0, 6), pendingElectionId);
        results.calculateTally(totals);
        results.certify();
        this.latestResults = results;
        return results;
    }

    public Results getLatestResults() {
        return latestResults;
    }
}
