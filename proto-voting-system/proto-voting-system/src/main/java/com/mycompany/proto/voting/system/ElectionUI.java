/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.proto.voting.system;
import java.time.LocalDateTime;

/**
 *
 * @author jakob
 * @debugging evan
 */
public class ElectionUI {
    private final ElectionController electionController;
    private final CertifController certificationController;
    private Election currentElection;

    public ElectionUI(ElectionController electionController, CertifController certificationController) {
        this.electionController = electionController;
        this.certificationController = certificationController;
    }

    public void beginElectionOpen(Ballot ballot) {
        Ballot preview = electionController.beginElectionOpen(ballot);
        System.out.println("[ElectionUI] Previewing ballot for election '" + preview.getElectionId() + "'. Confirm to open.");
    }

    public Election confirmBallot(String useId) {
        this.currentElection = electionController.beginVote(useId);
        System.out.println("[ElectionUI] Voting is now OPEN.");
        return this.currentElection;
    }

    public void rejectBallot() {
        electionController.cancelElectionOpen();
        System.out.println("[ElectionUI] Ballot rejected. Election opening canceled.");
    }

    public void beginElectionClose(Election election) {
        int activeVotes = electionController.beginElectionClose(election);
        System.out.println("[ElectionUI] In-progress votes detected: " + activeVotes + ". Confirm closure?");
    }

    public void confirmClosure(String userId) {
        electionController.confirmClosure(userId);
        System.out.println("[ElectionUI] Confirmation: Election is now CLOSED.");
    }

    public void requestVoteTally(String electionId, LocalDateTime endDate) {
        certificationController.processTallyRequest(electionId, endDate);
    }

    public void giveGoAhead(String userId) {
        Results results = certificationController.authorizationGranted(userId);
        displayResults(results);
    }

    public void displayResults(Results r) {
        System.out.println("\n=== OFFICIAL CERTIFIED ELECTION RESULTS ===");
        System.out.println("Result ID   : " + r.getResultId());
        System.out.println("Election ID : " + r.getElectionId());
        System.out.println("Certified   : " + r.isCertified());
        System.out.println("Vote Totals : " + r.getVoteTotals());
        System.out.println("===========================================\n");
    }
}
