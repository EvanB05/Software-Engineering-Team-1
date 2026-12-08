package com.mycompany.proto.voting.system;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
/*
*
* @author evan
*/
public class CertifControllerTest {
    private Database database;
    private CertifController controller;

    @BeforeEach
    void init(){
        database = new Database("jdbc:sqlite::memory:");
        controller = new CertifController(database);
    }
    @Test
    void testInitialResultsNull(){
        assertNull(controller.getLatestResults());
    }
    @Test
    void testDenyTallyRequestBeforeEndDate(){
        LocalDateTime tommorow = LocalDateTime.now().plusDays(1);
        boolean result = controller.processTallyRequest("E001", tommorow);
        assertFalse(result);
    }
    @Test
    void testAuthorizationGrantedWithoutPendingRequestTrowsException(){
        assertThrows(IllegalStateException.class, () -> controller.authorizationGranted("commissioner1"));
    }
    @Test
    void testAuthorizationGranted(){
        Ballot b1 = new Ballot("B001", "E001", Arrays.asList("Candidate Alice", "Candidate Bob"));
        b1.setCandidateId("Candidate Alice");
        database.saveBallot(b1);

        Ballot b2 = new Ballot("B002", "E001", Arrays.asList("Candidate Alice", "Candidate Bob"));
        b2.setCandidateId("Candidate Bob");
        database.saveBallot(b2);
        //ballot for second unrelated election to show that only ballots for one election are counted
        Ballot otherElectionBallot = new Ballot("B003", "E002", Arrays.asList("Candidate Alice", "Candidate Bob"));
        otherElectionBallot.setCandidateId("Candidate Alice");
        database.saveBallot(otherElectionBallot);

        LocalDateTime endDate = LocalDateTime.now().minusHours(1);
        assertTrue(controller.processTallyRequest("E001", endDate));
        Results results = controller.authorizationGranted("commissioner1");

        assertNotNull(results);
        assertEquals("E001", results.getElectionId());
        assertTrue(results.isCertified());
        assertSame(results, controller.getLatestResults());

        Map <String, Integer> totals = results.getVoteTotals();
        assertEquals(1, totals.get("Candidate Bob"));
        assertEquals(1, totals.get("Candidate Alice"));

    }
}
