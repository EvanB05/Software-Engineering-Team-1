/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.proto.voting.system;

import java.time.LocalDateTime;
/**
 *
 * @author jakob
 */
public class Election {
    private String electionId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String status;

    public Election(Ballot ballot) {
        this.electionId = ballot.getElectionId();
        this.startTime = LocalDateTime.now();
        this.endTime = LocalDateTime.now().plusHours(12);
        this.status = "OPEN";
    }

    public Election(String electionId, LocalDateTime startTime, LocalDateTime endTime, String status) {
        this.electionId = electionId;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
    }

    public String getElectionId() { return electionId; }
    public LocalDateTime getStartTime() { return startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
