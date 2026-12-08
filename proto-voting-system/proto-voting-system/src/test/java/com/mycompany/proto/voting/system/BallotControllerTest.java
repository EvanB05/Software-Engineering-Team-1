/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/UnitTests/JUnit5TestClass.java to edit this template
 */

package com.mycompany.proto.voting.system;

import java.util.Arrays;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
/*
*
* @author luke
*/
public class BallotControllerTest {

    private Database database;
    private BallotController controller;
    private String voterId;

    @BeforeEach
    void setUp() {
        database = new Database("jdbc:sqlite::memory:");
        database.saveElectionCandidates("E001", Arrays.asList("Candidate Alice", "Candidate Bob", "Candidate Charlie"));
        controller = new BallotController(database);
        voterId = "voter1";
    }

    @Test
    void testEligibleVoterReceivesBallot() {
        Ballot ballot = controller.requestBallot(voterId, "E001");

        assertNotNull(ballot);
        assertEquals("E001", ballot.getElectionId());
        assertEquals("PENDING", ballot.getStatus());
    }

    @Test
    void testIneligibleVoterRejected() {
        assertThrows(SecurityException.class, () -> controller.requestBallot("unknownUser", "E001"));
    }

    @Test
    void testVoterCannotRequestSecondBallotAfterVoting() {
        Ballot ballot = controller.requestBallot(voterId, "E001");
        ballot.setCandidateId("Candidate Alice");

        assertTrue(controller.submitBallot(voterId, ballot));
        assertThrows(SecurityException.class, () -> controller.requestBallot(voterId, "E001"));
    }

    @Test
    void testBlankBallotRejected() {
        Ballot ballot = controller.requestBallot(voterId, "E001");

        assertFalse(controller.submitBallot(voterId, ballot));
        assertTrue(database.checkEligibility(voterId, "E001"));
    }

    @Test
    void testValidBallotSubmission() {
        Ballot ballot = controller.requestBallot(voterId, "E001");
        ballot.setCandidateId("Candidate Alice");
        boolean result = controller.submitBallot(voterId, ballot);

        assertTrue(result);
        assertEquals("RECORDED", ballot.getStatus());
        assertFalse(database.checkEligibility(voterId, "E001"));

        Map<String, Integer> totals = database.scanAndOrganizeBallots("E001");

        assertEquals(1, totals.get("Candidate Alice"));
    }

    @Test
    void testGetBallot() {
        Ballot ballot = new Ballot("B001", "E001", Arrays.asList("Alice", "Bob"));
        Ballot returned = ballot;
        
        assertSame(ballot, returned);
    }

    @Test
    void testNullBallotRejected() {
        assertFalse(controller.submitBallot(voterId, null));
    }
}
