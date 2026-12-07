/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.proto.voting.system;

/**
 *
 * @author jakob
 */
public class VotingUI {
    private final BallotController ballotController;

    public VotingUI(BallotController ballotController) {
        this.ballotController = ballotController;
    }

    public void vote(String id, String electionId, String selectedCandidate) {
        Ballot b = ballotController.requestBallot(id, electionId);
        System.out.println("[VotingUI] Randomized candidates displayed: " + b.getCandidates());
        b.setCandidateId(selectedCandidate);
        submitBallot(id, b);
    }

    public void submitBallot(String voterId, Ballot b) {
        if (ballotController.submitBallot(voterId, b)) {
            confirmVote();
        }
    }

    public void confirmVote() {
        // UC-2 Step 8: Confirm submission without revealing candidate choice
        System.out.println("[VotingUI] Confirmation: Your ballot was submitted and counted successfully.");
    }
}
