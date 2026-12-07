/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.proto.voting.system;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
/**
 *
 * @author jakob
 */
public class Ballot {
    private String ballotId;
    private String electionId;
    private String candidateId;
    private String status;
    private List<String> candidates;

    public Ballot(String ballotId, String electionId, List<String> candidates) {
        this.ballotId = ballotId;
        this.electionId = electionId;
        // Mitigates ballot order effect per Phase 1 Risk Analysis
        this.candidates = new ArrayList<>(candidates);
        Collections.shuffle(this.candidates);
        this.status = "PENDING";
    }

    public String getBallotId() { return ballotId; }
    public String getElectionId() { return electionId; }
    public String getCandidateId() { return candidateId; }
    public void setCandidateId(String candidateId) { this.candidateId = candidateId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public List<String> getCandidates() { return Collections.unmodifiableList(candidates); }
}
