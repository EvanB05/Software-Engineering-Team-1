/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.proto.voting.system;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
/**
 *
 * @author jakob
 * @debugging evan
 */
public class BallotController {
    private final Database database;
    private final MachineController mCon;

    public BallotController(Database database) {
        this(database, null);
    }
    public BallotController(Database database, MachineController mCon) {
        this.database = database;
        this.mCon = mCon;
    }

    public Ballot requestBallot(String id, String electionId) {
        if (mCon != null && !mCon.isMachinesEnabled()) {
            throw new IllegalStateException("Voting is not open.");
        }
        if (!database.checkEligibility(id, electionId)) {
            throw new SecurityException("Voter is ineligible or has already cast a ballot.");
        }
        List<String> candidates = database.getElectionCandidates(electionId);
        if (candidates.isEmpty()) {
            throw new IllegalStateException("No candidates registered for election: " + electionId);
        }
        return new Ballot(
            "BALLOT-" + UUID.randomUUID().toString().substring(0, 8),
            electionId,
            candidates
        );
    }
    //debug: passed voter id in submitBallot instead of having it as a class-level variable,
    //otherwise the shared instance of BallotController causes errors when two users request ballots at the same time
    public boolean submitBallot(String voterId, Ballot b) {
        if (mCon != null && !mCon.isMachinesEnabled()){
            throw new IllegalStateException("Voting is not open.");
        }
        // Extension 4a: Reject blank ballots
        if (b == null || b.getCandidateId() == null || b.getCandidateId().isBlank()) {
            System.out.println("[BallotController] Blank ballot rejected. Please select a candidate.");
            return false;
        }
        // Atomic commit: record anonymized ballot and lock voter's eligibility
        if (voterId == null || !database.checkEligibility(voterId, b.getElectionId())) {
            throw new SecurityException("Voter is ineligible or has already cast a ballot.");
        }
        database.saveBallot(b);
        database.markVoterAsVoted(voterId, b.getElectionId());
        return true;
    }
    //removed a redundant method BallotController.getBallot(Ballot ballot)
}
