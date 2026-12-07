/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.proto.voting.system;

/**
 *
 * @author jakob
 * @debugging evan
 */
public class MachineController {
    private int inProgressVotes = 0;
    private boolean machinesEnabled = false;

    public boolean isMachinesEnabled() {
        return machinesEnabled;
    }

    public void enableVote(Election election) {
        this.machinesEnabled = true;
        System.out.println("[MachineController] Voting terminals enabled for election: " + election.getElectionId());
    }

    public int getInProgressVotes() {
        System.out.println("[MachineController] Probing terminals... Active sessions: " + inProgressVotes);
        return inProgressVotes;
    }

    public void cancelVotes() {
        System.out.println("[MachineController] Cancelling " + inProgressVotes + " uncommitted vote(s) and locking terminals.");
        this.inProgressVotes = 0;
        this.machinesEnabled = false;
    }

    public void setInProgressVotes(int count) {
        this.inProgressVotes = count;
    }
}