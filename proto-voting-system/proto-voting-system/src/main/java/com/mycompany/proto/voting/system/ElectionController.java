/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.proto.voting.system;

import javax.xml.crypto.Data;

/**
 *
 * @author jakob
 * @debugging evan
 */
public class ElectionController {
    private final BallotController ballotController;
    private final MachineController machineController;
    private final Database database;
    private Ballot pendingBallot;
    private Election activeElection;

    public ElectionController(BallotController ballotController, MachineController machineController, Database database) {
        this.ballotController = ballotController;
        this.machineController = machineController;
        this.database = database;
    }

    private void requireAdminOrCommissioner(String userId) {
        if (!database.hasRole(userId, Role.COMMISSIONER, Role.ADMIN)) {
            throw new SecurityException("Unauthorized: Only Commissioners or Admins can perform this action.");
        }
    }

    public Ballot beginElectionOpen(Ballot ballot) {
        this.pendingBallot = ballot;
        return this.pendingBallot;
    }

    public Election beginVote(String userId) {
        requireAdminOrCommissioner(userId);
        if (pendingBallot == null) {
            throw new IllegalStateException("No ballot staged to open election.");
        }
        this.activeElection = new Election(pendingBallot);
        database.saveElectionCandidates(activeElection.getElectionId(), pendingBallot.getCandidates());
        machineController.enableVote(activeElection);
        return this.activeElection;
    }

    public void cancelElectionOpen() {
        this.pendingBallot = null;
        System.out.println("[ElectionController] Election opening process aborted.");
    }

    public int beginElectionClose(Election election) {
        this.activeElection = election;
        return machineController.getInProgressVotes();
    }

    public void confirmClosure(String userId) {
        requireAdminOrCommissioner(userId);
        machineController.cancelVotes();
        if (activeElection != null) {
            activeElection.setStatus("CLOSED");
        }
        System.out.println("[ElectionController] Election closed. Tallying may now begin.");
    }
}
