/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */

package com.mycompany.proto.voting.system;

import java.time.LocalDateTime;
import java.util.Arrays;
/**
 *
 * @author jakob
 */
public class ProtoVotingSystem {
public static void main(String[] args) {
        // 1. Initialize Shared Services
        Database database = new Database();
        MFAService mfaService = new MFAService();

        // 2. Initialize Controllers
        AuthController authController = new AuthController(database, mfaService);
        MachineController machineController = new MachineController();
        BallotController ballotController = new BallotController(database);
        ElectionController electionController = new ElectionController(ballotController, machineController, database);
        CertifController certificationController = new CertifController(database);

        // 3. Initialize UI Boundaries
        LoginUI loginUI = new LoginUI(authController);
        VotingUI votingUI = new VotingUI(ballotController);
        ElectionUI electionUI = new ElectionUI(electionController, certificationController);

        String electionId = "PRES-2026";
        String commissionerId = "commissioner1";

        // --- UC-3: Open Election ---
        System.out.println("--- [UC-3] Opening Election ---");
        Ballot templateBallot = new Ballot("TEMPLATE-01", electionId, Arrays.asList("Candidate Alice", "Candidate Bob", "Candidate Charlie"));
        electionUI.beginElectionOpen(templateBallot);
        Election activeElection = electionUI.confirmBallot(commissionerId);

        // --- UC-1 & UC-2: Voter Login & Vote ---
        System.out.println("\n--- [UC-1 & UC-2] Voter Authentication & Voting ---");
        if (loginUI.login("voter123", "SecurePass#1") && loginUI.submitMfaCode("482910")) {
            votingUI.vote("voter123", electionId, "Candidate Alice");
        }

        // --- UC-4: Close Election ---
        System.out.println("\n--- [UC-4] Closing Election ---");
        machineController.setInProgressVotes(1); // Simulate 1 uncommitted voter session
        electionUI.beginElectionClose(activeElection);
        electionUI.confirmClosure(commissionerId);

        // --- UC-5: Certify Results ---
        System.out.println("\n--- [UC-5] Certifying Results ---");
        String stringDate = "2026-11-03T09:00:00";
        electionUI.requestVoteTally(electionId, LocalDateTime.parse(stringDate));
        electionUI.giveGoAhead(commissionerId);
    }
}
