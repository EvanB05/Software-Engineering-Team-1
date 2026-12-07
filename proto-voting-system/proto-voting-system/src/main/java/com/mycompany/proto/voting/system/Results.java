/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.proto.voting.system;

import java.util.HashMap;
import java.util.Map;
/**
 *
 * @author jakob
 */
public class Results {
    private String resultId;
    private String electionId;
    private Map<String, Integer> voteTotals;
    private boolean certified;

    public Results(String resultId, String electionId) {
        this.resultId = resultId;
        this.electionId = electionId;
        this.voteTotals = new HashMap<>();
        this.certified = false;
    }

    public void calculateTally(Map<String, Integer> totals) {
        this.voteTotals.putAll(totals);
    }

    public void certify() {
        this.certified = true;
    }

    public String getResultId() { return resultId; }
    public String getElectionId() { return electionId; }
    public Map<String, Integer> getVoteTotals() { return voteTotals; }
    public boolean isCertified() { return certified; }
}
