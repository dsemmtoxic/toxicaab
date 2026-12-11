package com.toxic.search;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeoutException;
import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class HabbodexAvailabilityTest {
    private static final String FURNI = "https://habbodex.com/api/v1/furnidex/furni/clothing_nftyummy";
    private static final String NICKNAME = "https://habbodex.com/api/v1/habboinfo/habbos?name=Habbo&includePreviousNames=true&hotel=br";

    @Test public void challengeHeaderIdentifiesAnInterruptionEvenWithoutHtml() {
        assertTrue(HabbodexAvailability.isChallenge(" Challenge ", ""));
    }

    @Test public void htmlMarkersIdentifyAChallengeWhenTheHeaderIsMissing() {
        assertTrue(HabbodexAvailability.isChallenge("", "Um momento..."));
        assertTrue(HabbodexAvailability.isChallenge("", "<h2>Executando verificação de segurança</h2>"));
        assertTrue(HabbodexAvailability.isChallenge("", "<script src='/cdn-cgi/challenge-platform/test'></script>"));
    }

    @Test public void jsonWithChallengeWordsAndMaintenancePagesAreDifferentFromChallenges() {
        assertFalse(HabbodexAvailability.isChallenge("", "{\"motto\":\"verify you are human\"}"));
        assertFalse(HabbodexAvailability.isChallenge("", "<h1>Temporariamente em manutenção</h1>"));
        assertFalse(HabbodexAvailability.isChallenge("unknown", ""));
    }

    @Test public void theCatalogueResponseSkipsTheNicknameProbe() throws Exception {
        List<String> requests = new ArrayList<>();
        assertTrue(HabbodexAvailability.check(NICKNAME, url -> {
            requests.add(url);
            return new JSONObject("{\"code\":\"clothing_nftyummy\",\"localeNames\":{\"br\":\"Língua de Fora\"}}");
        }, () -> true));
        assertEquals(Collections.singletonList(FURNI), requests);
    }

    @Test public void theNicknameFallbackHasASeparateLongerTimeout() throws Exception {
        List<String> requests = new ArrayList<>();
        assertTrue(HabbodexAvailability.check(NICKNAME, url -> {
            requests.add(url);
            if (FURNI.equals(url)) throw new TimeoutException();
            return new JSONObject("{\"result\":[{\"id\":\"hhbr-test\",\"name\":\"Habbo\"}]}");
        }, () -> true));
        assertEquals(Arrays.asList(FURNI, NICKNAME), requests);
        assertEquals(3_500L, HabbodexAvailability.responseTimeoutMs(FURNI));
        assertEquals(10_000L, HabbodexAvailability.responseTimeoutMs(NICKNAME));
    }

    @Test public void invalidResponsesDoNotConfirmAvailability() throws Exception {
        List<String> requests = new ArrayList<>();
        assertFalse(HabbodexAvailability.check(NICKNAME, url -> {
            requests.add(url);
            return FURNI.equals(url)
                    ? new JSONObject("{\"code\":\"clothing_other\",\"localeNames\":{}}")
                    : new JSONObject("{\"error\":\"maintenance\",\"total\":0}");
        }, () -> true));
        assertEquals(Arrays.asList(FURNI, NICKNAME), requests);
    }

    @Test public void aRateLimitDoesNotTriggerTheFallback() throws Exception {
        assertFalse(HabbodexAvailability.check(NICKNAME, url -> {
            assertEquals(FURNI, url);
            throw new JsonHttpClient.HttpFailure(429);
        }, () -> false));
    }

    @Test public void aChallengeSuspendsTheNicknameFallback() throws Exception {
        assertFalse(HabbodexAvailability.check(NICKNAME, url -> {
            assertEquals(FURNI, url);
            throw new HabbodexAvailability.VerificationRequired();
        }, () -> true));
    }

    @Test(expected = InterruptedException.class)
    public void cancellingTheProbeDoesNotStartAnotherRequest() throws Exception {
        HabbodexAvailability.check(NICKNAME, url -> {
            assertEquals(FURNI, url);
            throw new InterruptedException();
        }, () -> {
            fail("A cancelled probe must stop before the fallback");
            return false;
        });
    }
}
