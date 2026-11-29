package com.toxic.search;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Locale;
import java.util.function.BiConsumer;

import static org.junit.Assert.*;

public class HabbodexBrowseTest {
    @Test public void buildsSuggestionsWithPreviousNamesAndCorrectHotel() throws Exception {
        MainActivity app = new MainActivity();
        Method url = MainActivity.class.getDeclaredMethod("habbodexSuggestUrl", String.class, String.class);
        url.setAccessible(true);
        assertEquals("https://habbodex.com/api/v1/habboinfo/habbos?name=toletee&includePreviousNames=true&hotel=br",
                url.invoke(app, "toletee", "br"));
        assertEquals("https://habbodex.com/api/v1/habboinfo/habbos?name=Nick%26&includePreviousNames=true&hotel=us",
                url.invoke(app, "Nick&", "com"));
    }

    @Test public void readsTopLevelSuggestionsInProviderOrder() throws Exception {
        MainActivity app = new MainActivity();
        Method decode = MainActivity.class.getDeclaredMethod("usableLiveSuggestions", Object.class, String.class);
        decode.setAccessible(true);
        JSONArray response = new JSONArray("["
                + "{\"id\":\"hhbr-1\",\"hotel\":\"br\",\"name\":\"Toletee\",\"online\":false,\"figureString\":\"hr-828-42\"},"
                + "{\"id\":\"hhbr-2\",\"hotel\":\"br\",\"name\":\"ToleteEmPe\"},"
                + "{\"id\":\"hhbr-2\",\"hotel\":\"br\",\"name\":\"ToleteEmPe\"},"
                + "{\"id\":\"hhus-3\",\"hotel\":\"us\",\"name\":\"AnotherHotel\"}]"
        );
        ArrayList<?> accounts = (ArrayList<?>) decode.invoke(app, response, "br");
        assertEquals(2, accounts.size());
        assertEquals("hhbr-1", ((JSONObject) accounts.get(0)).getString("id"));
        assertEquals("ToleteEmPe", ((JSONObject) accounts.get(1)).getString("name"));
        assertTrue(((ArrayList<?>) decode.invoke(app, new JSONArray(), "br")).isEmpty());
        assertNull(decode.invoke(app, new JSONObject("{\"error\":\"unavailable\"}"), "br"));
    }

    @Test public void showsOfficialSuggestionBeforeAddingHistoricalMatches() throws Exception {
        MainActivity app = new MainActivity();
        Method cache = MainActivity.class.getDeclaredMethod("cacheSuggestions", String.class, ArrayList.class);
        Method fetch = MainActivity.class.getDeclaredMethod("fetchLiveNickSuggestions",
                String.class, String.class, BiConsumer.class);
        Field officialSource = MainActivity.class.getDeclaredField("publicUsersRepository");
        cache.setAccessible(true);
        fetch.setAccessible(true);
        officialSource.setAccessible(true);

        String lastAccess = "2026-11-28T13:53:15.000+0000";
        JSONObject official = new JSONObject().put("uniqueId", "hhbr-one").put("name", "Dsem")
                .put("online", false).put("lastAccessTime", lastAccess);
        ArrayList<String> officialRequests = new ArrayList<>();
        officialSource.set(app, new PresenceRepository(address -> {
            officialRequests.add(address);
            return official.toString();
        }));
        ArrayList<JSONObject> history = new ArrayList<>();
        history.add(new JSONObject().put("id", "HHBR-ONE").put("name", "ArchivedNick")
                .put("online", true).put("previousNames", new JSONArray().put("AnOldNick")));
        history.add(new JSONObject().put("id", "hhbr-two").put("name", "DsemFan"));
        history.add(new JSONObject().put("id", "hhbr-three").put("name", "dsem"));
        ArrayList<ArrayList<JSONObject>> updates = new ArrayList<>();
        ArrayList<Boolean> loadingStates = new ArrayList<>();
        BiConsumer<ArrayList<JSONObject>, Boolean> publish = (items, loading) -> {
            updates.add(items);
            loadingStates.add(loading);
            if (loading) {
                try {
                    cache.invoke(app, "dex:br:dsem", history);
                } catch (ReflectiveOperationException error) {
                    throw new AssertionError(error);
                }
            }
        };

        fetch.invoke(app, "Dsem", "br", publish);

        assertEquals(Collections.singletonList("https://www.habbo.com.br/api/public/users?name=Dsem"), officialRequests);
        assertEquals(Arrays.asList(true, false), loadingStates);
        assertEquals(2, updates.size());
        assertEquals(1, updates.get(0).size());
        assertEquals(lastAccess, updates.get(0).get(0).getString("lastAccessTime"));
        assertFalse(updates.get(0).get(0).has("previousNames"));
        ArrayList<JSONObject> merged = updates.get(1);
        assertEquals(2, merged.size());
        JSONObject exact = merged.get(0);
        assertEquals("Dsem", exact.getString("name"));
        assertEquals(lastAccess, exact.getString("lastAccessTime"));
        assertFalse(exact.getBoolean("online"));
        assertEquals("AnOldNick", exact.getJSONArray("previousNames").getString(0));
        assertEquals("DsemFan", merged.get(1).getString("name"));

        updates.clear();
        loadingStates.clear();
        fetch.invoke(app, "Dsem", "br", publish);
        assertEquals(1, updates.size());
        assertEquals(Collections.singletonList(false), loadingStates);
        assertEquals(2, updates.get(0).size());
        assertEquals(1, officialRequests.size());
    }

    @Test public void endsLoadingAndKeepsTheOfficialResultIfTheSupplementIsSkipped() throws Exception {
        MainActivity app = new MainActivity();
        Method cache = MainActivity.class.getDeclaredMethod("cacheSuggestions", String.class, ArrayList.class);
        Method fetch = MainActivity.class.getDeclaredMethod("fetchLiveNickSuggestions",
                String.class, String.class, BiConsumer.class);
        Field cooldown = MainActivity.class.getDeclaredField("habbodexRateLimitedUntilMs");
        cache.setAccessible(true);
        fetch.setAccessible(true);
        cooldown.setAccessible(true);
        ArrayList<JSONObject> official = new ArrayList<>();
        official.add(new JSONObject().put("name", "Dsem").put("uniqueId", "hhbr-one"));
        cache.invoke(app, "br:dsem", official);
        ArrayList<Boolean> loadingStates = new ArrayList<>();
        BiConsumer<ArrayList<JSONObject>, Boolean> publish = (items, loading) -> {
            assertEquals(official, items);
            loadingStates.add(loading);
            if (loading) {
                try {
                    cooldown.setLong(app, Long.MAX_VALUE);
                } catch (IllegalAccessException error) {
                    throw new AssertionError(error);
                }
            }
        };

        fetch.invoke(app, "Dsem", "br", publish);

        assertEquals(Arrays.asList(true, false), loadingStates);
    }

    @Test public void showsAnArchivedNickMatchWhenOfficialSearchHasNoMatch() throws Exception {
        MainActivity app = new MainActivity();
        Method cache = MainActivity.class.getDeclaredMethod("cacheSuggestions", String.class, ArrayList.class);
        Method fetch = MainActivity.class.getDeclaredMethod("fetchLiveNickSuggestions",
                String.class, String.class, BiConsumer.class);
        Method previous = MainActivity.class.getDeclaredMethod("getExactPreviousNameMatch", JSONObject.class, String.class);
        cache.setAccessible(true);
        fetch.setAccessible(true);
        previous.setAccessible(true);
        ArrayList<JSONObject> history = new ArrayList<>();
        history.add(new JSONObject().put("id", "hhbr-one").put("name", "Dsem")
                .put("previousNames", new JSONArray().put("AnOldNick")));
        cache.invoke(app, "br:anoldnick", new ArrayList<JSONObject>());
        cache.invoke(app, "dex:br:anoldnick", history);
        ArrayList<ArrayList<JSONObject>> updates = new ArrayList<>();

        fetch.invoke(app, "AnOldNick", "br", (BiConsumer<ArrayList<JSONObject>, Boolean>) (items, loading) -> {
            assertFalse(loading);
            updates.add(items);
        });

        assertEquals(1, updates.size());
        JSONObject match = updates.get(0).get(0);
        assertEquals("Dsem", match.getString("name"));
        assertEquals("AnOldNick", ((JSONObject) previous.invoke(app, match, "AnOldNick")).getString("name"));
    }

    @Test public void badgeUsesLocalizedCountsAndDiscoveryDateFromTheSelectedHotel() throws Exception {
        JSONObject badge = new JSONObject("{\"code\":\"PET18\",\"hotelInfo\":{"
                + "\"br\":{\"name\":\"Dragão Amaldiçoado Roxo\",\"foundAt\":\"2026-10-15T16:32:16.47731168Z\","
                + "\"ownerCount\":4743,\"trackedOwnerCount\":4467},"
                + "\"us\":{\"name\":\"Purple Cursed Dragon\",\"ownerCount\":9997,\"trackedOwnerCount\":3392}}}"
        );
        JSONObject info = BadgeDetails.forHotel(badge, "PET18", "br");
        assertEquals("2026-10-15T16:32:16.47731168Z", info.getString("foundAt"));
        assertEquals(4743, BadgeDetails.count(info, "ownerCount"));
        assertEquals(4467, BadgeDetails.count(info, "trackedOwnerCount"));
        NumberFormat formatter = NumberFormat.getPercentInstance(new Locale("pt", "BR"));
        formatter.setMaximumFractionDigits(1);
        assertEquals("94,2%", formatter.format(BadgeDetails.trackedShare(4743, 4467)));
        assertEquals(9997, BadgeDetails.count(BadgeDetails.forHotel(badge, "PET18", "us"), "ownerCount"));
        assertNull(BadgeDetails.forHotel(badge, "PET18", "fi"));
        assertNull(BadgeDetails.forHotel(badge, "PET17", "br"));
        assertTrue(Double.isNaN(BadgeDetails.trackedShare(0, 0)));
    }

    @Test public void usesReportedRarityAndLeavesUnclassifiedBadgesForLookup() throws Exception {
        JSONObject info = new JSONObject().put("ownerCount", 4743);
        assertEquals(HabbodexProfilePage.Rarity.ANY, BadgeDetails.rarity(info));
        assertEquals(HabbodexProfilePage.Rarity.COMMON, BadgeDetails.rarity(info.put("rarity", "common")));
        assertEquals(HabbodexProfilePage.Rarity.MYTHIC, BadgeDetails.rarity(new JSONObject().put("rarityColor", "purple")));
    }

    @Test public void hotelPhotoFeedFollowsServerPaginationWithTenRecordsPerRequest() throws Exception {
        assertEquals("https://habbodex.com/api/v1/photoinfo/br/photos?page=1&limit=10",
                HabbodexProfilePage.hotelPhotosUrl("br", 1));
        JSONObject response = new JSONObject("{\"result\":[{\"id\":\"photo-one\",\"creationTime\":1795726710678,"
                + "\"creator\":{\"id\":\"hhbr-1\",\"name\":\"Author\"},"
                + "\"previewUrl\":\"//habbo-stories-content.s3.amazonaws.com/image.png\",\"likerNames\":[\"Fan\"]}],"
                + "\"next\":{\"limit\":10,\"page\":2},\"total\":12865}"
        );
        HabbodexProfilePage page = HabbodexProfilePage.decode(response, 1, HabbodexProfilePage.HOTEL_PHOTOS_LIMIT);
        assertEquals("https://habbodex.com/api/v1/photoinfo/us/photos?page=2&limit=10",
                HabbodexProfilePage.hotelPhotosUrl("us", page.nextPage));
        assertEquals(12865, page.total);
        assertEquals("hhbr-1", page.items.get(0).getJSONObject("creator").getString("id"));
        assertEquals(1795726710678L, page.items.get(0).getLong("creationTime"));
        assertTrue(HabbodexProfilePage.emptySuccess(HabbodexProfilePage.hotelPhotosUrl("br", 1), 204, ""));
    }
}
