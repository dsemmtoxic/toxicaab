package com.toxic.search;

import org.junit.Test;
import static org.junit.Assert.*;
import static com.toxic.search.VerificationPrompt.Action.*;

public class VerificationPromptTest {
    private final VerificationPrompt gate = new VerificationPrompt();

    @Test public void evenManualReconnectStartsSilently() {
        assertEquals(START_SILENT, gate.decide(true,false,false,false));
        assertEquals(START_SILENT, gate.decide(false,false,false,false));
    }
    @Test public void repeatedTapsDoNotInterruptAutomaticCheck() {
        gate.challengeReceived();
        assertEquals(WAIT, gate.decide(true,true,true,true));
        assertFalse(gate.manualAvailable());
    }
    @Test public void onlyExistingTimedOutChallengeCanBeOpened() {
        gate.challengeReceived();
        gate.timeout();
        assertEquals(WAIT, gate.decide(false,true,false,true));
        assertEquals(SHOW_EXISTING_PAGE, gate.decide(true,true,false,true));
        assertEquals(START_SILENT, gate.decide(true,true,false,false));
    }
    @Test public void slowNetworkIsNotAChallenge() {
        gate.timeout();
        assertEquals(START_SILENT, gate.decide(true,true,false,true));
    }
    @Test public void redirectOrCompletionRevokesPermissionToShowPage() {
        gate.challengeReceived();
        gate.timeout();
        gate.pageStarted();
        assertFalse(gate.manualAvailable());
        gate.challengeReceived();
        gate.reset();
        assertFalse(gate.manualAvailable());
        assertEquals(START_SILENT,gate.decide(true,true,false,true));
    }
}
