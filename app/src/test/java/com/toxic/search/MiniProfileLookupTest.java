package com.toxic.search;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.SocketTimeoutException;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;

public class MiniProfileLookupTest {
    @Test public void openAndClosedProfilesUseOnlyTheOfficialBasicIdRoute() throws Exception {
        for (boolean visible : new boolean[]{true, false}) {
            AtomicInteger requests = new AtomicInteger();
            JSONObject expected = new JSONObject().put("uniqueId", "hhbr-test")
                    .put("name", "CurrentNick").put("profileVisible", visible);
            PresenceRepository official = new PresenceRepository(url -> {
                assertEquals("https://www.habbo.com.br/api/public/users/hhbr-test", url);
                requests.incrementAndGet();
                return expected.toString();
            });
            JSONObject result = MiniProfileLookup.find(official, "br", "hhbr-test", "OldNick", nick -> {
                fail("A valid private or public account must not use the archive");
                return null;
            });
            assertEquals(visible, result.getBoolean("profileVisible"));
            assertEquals("CurrentNick", result.getString("name"));
            assertEquals(1, requests.get());
        }
    }

    @Test public void anAbsentCardIdUsesTheOfficialNameRoute() throws Exception {
        PresenceRepository official = new PresenceRepository(url -> {
            assertEquals("https://www.habbo.es/api/public/users?name=Nick%2B%21", url);
            return "{\"uniqueId\":\"hhes-test\",\"name\":\"Nick+!\"}";
        });
        JSONObject profile = MiniProfileLookup.find(official, "es", "", "Nick+!", nick -> {
            fail("The official name lookup found the ID");
            return null;
        });
        assertEquals("hhes-test", profile.getString("uniqueId"));
    }

    @Test public void aMissingIdCanResolveFromTheShortArchiveRoute() throws Exception {
        AtomicInteger fallbackCalls = new AtomicInteger();
        PresenceRepository official = new PresenceRepository(url -> {
            assertTrue(url.endsWith("/api/public/users/hhbr-test"));
            throw new JsonHttpClient.HttpFailure(404);
        });
        JSONObject archived = new JSONObject()
                .put("id", "hhbr-test").put("name", "anulky")
                .put("banned", true).put("isBanned", true).put("online", false);
        JSONObject profile = MiniProfileLookup.find(official, "br", "hhbr-test", "anulky", nick -> {
            assertEquals("https://habbodex.com/api/v1/habboinfo/br/habbo?name=anulky",
                    HabbodexProfilePage.userByNameUrl(nick, "br"));
            fallbackCalls.incrementAndGet();
            return archived;
        });
        assertTrue(profile.getBoolean("isBanned"));
        assertEquals(1, fallbackCalls.get());
    }

    @Test public void temporaryFailuresAndForbiddenResponsesDoNotCallTheArchive() {
        IOException[] failures = {new JsonHttpClient.HttpFailure(403), new JsonHttpClient.HttpFailure(429),
                new JsonHttpClient.HttpFailure(503), new SocketTimeoutException()};
        for (IOException failure : failures) {
            PresenceRepository official = new PresenceRepository(url -> { throw failure; });
            assertNull(MiniProfileLookup.find(official, "br", "hhbr-test", "Example", nick -> {
                fail("Only a missing identity should cause an archive lookup");
                return null;
            }));
        }
    }

    @Test public void aReusedNickCannotSupplyABanForAnotherAccount() throws Exception {
        PresenceRepository missing = new PresenceRepository(url -> "{\"error\":\"not-found\"}");
        JSONObject differentAccount = new JSONObject().put("id", "hhbr-other")
                .put("name", "Example").put("isBanned", true);
        assertNull(MiniProfileLookup.find(missing, "br", "hhbr-test", "Example", nick -> differentAccount));
    }

    @Test public void banMarksAreExplicitAndIndependentOfPrivacyOrOfflineStatus() throws Exception {
        MainActivity activity = new MainActivity();
        Method banned = MainActivity.class.getDeclaredMethod("resolveBannedFromHistoricalData", JSONObject.class);
        banned.setAccessible(true);
        assertEquals(true, banned.invoke(activity, new JSONObject("{\"isBanned\":true,\"profileVisible\":false}")));
        assertEquals(true, banned.invoke(activity, new JSONObject("{\"banned\":true}")));
        assertEquals(false, banned.invoke(activity, new JSONObject("{\"online\":false,\"profileVisible\":false}")));
        assertEquals(false, banned.invoke(activity, new JSONObject("{\"status\":\"unbanned\"}")));
    }

    @Test public void miniProfileHistoryOnlyShowsNamedEntries() throws Exception {
        MainActivity activity = new MainActivity();
        Method decode = MainActivity.class.getDeclaredMethod("decodeMiniProfilePreviousNames", Object.class);
        decode.setAccessible(true);
        JSONArray records = new JSONArray().put("first-nick")
                .put(new JSONObject().put("oldName", "second-nick").put("changedAt", "2023-01-21T20:09:00Z"))
                .put(new JSONObject()).put(" ");
        List<?> names = (List<?>) decode.invoke(activity, new JSONObject().put("result", records));
        assertEquals(2, names.size());
        assertEquals("first-nick", ((JSONObject) names.get(0)).getString("name"));
        assertEquals("second-nick", ((JSONObject) names.get(1)).getString("name"));
        assertEquals(2, ((List<?>) decode.invoke(activity, records)).size());
        assertTrue(((List<?>) decode.invoke(activity, new JSONObject().put("error", "unavailable"))).isEmpty());
        assertTrue(((List<?>) decode.invoke(activity, new JSONArray())).isEmpty());
    }

    @Test public void miniProfileReadsNamesInsideTheResultEnvelope() throws Exception {
        MainActivity activity = new MainActivity();
        Method decode = MainActivity.class.getDeclaredMethod("decodeMiniProfilePreviousNames", Object.class);
        decode.setAccessible(true);
        JSONArray records = new JSONArray()
                .put(new JSONObject().put("previous_name", "OldNick").put("changed_at", "2023-01-21"))
                .put(true).put(123).put(new JSONObject().put("name", 123));
        JSONObject response = new JSONObject().put("result", new JSONObject().put("items", records));
        List<?> names = (List<?>) decode.invoke(activity, response);
        assertEquals(1, names.size());
        JSONObject name = (JSONObject) names.get(0);
        assertEquals("OldNick", name.getString("name"));
        assertEquals("2023-01-21", name.getString("changedAt"));
        assertTrue(((List<?>) decode.invoke(activity, response.put("error", "unavailable"))).isEmpty());
    }

    @Test public void miniProfileReadsArchiveNamesForTheMatchingPrivateAccount() throws Exception {
        MainActivity activity = new MainActivity();
        Class<?> type = Class.forName("com.toxic.search.MainActivity$MiniProfilePreview");
        Constructor<?> constructor = type.getDeclaredConstructor();
        constructor.setAccessible(true);
        Object preview = constructor.newInstance();
        Field id = type.getDeclaredField("uniqueId");
        id.setAccessible(true);
        id.set(preview, "hhbr-test");
        Method read = MainActivity.class.getDeclaredMethod("readMiniProfileArchiveNames", Object.class, type);
        read.setAccessible(true);
        JSONObject account = new JSONObject().put("id", "hhbr-test").put("name", "RenamedNick")
                .put("hotel", "br").put("profileVisible", false)
                .put("previousNames", new JSONArray().put("hime").put("Hime"));
        assertEquals(2, ((List<?>) read.invoke(activity, account, preview)).size());
        JSONObject wrapped = new JSONObject().put("result", new JSONObject().put("profile", account));
        assertEquals(2, ((List<?>) read.invoke(activity, wrapped, preview)).size());
        assertTrue(((List<?>) read.invoke(activity, account.put("hotel", "es"), preview)).isEmpty());
        assertTrue(((List<?>) read.invoke(activity, account.put("hotel", "br").put("id", "hhbr-other"), preview)).isEmpty());
        assertTrue(((List<?>) read.invoke(activity, account.put("id", "hhbr-test").put("previousNames", new JSONArray()),
                preview)).isEmpty());
    }
}
