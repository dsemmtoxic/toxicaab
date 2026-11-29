package com.toxic.search;

import org.json.JSONException;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import static com.toxic.search.HabbodexProfilePage.Rarity;
import static com.toxic.search.HabbodexProfilePage.Section;
import static com.toxic.search.HabbodexProfilePage.Sort;
import static org.junit.Assert.*;

public class HabbodexProfilePageTest {
    private static final String USER = "hhbr-0123456789abcdef0123456789abcdef";
    private static final String BASE = HabbodexProfilePage.BASE_URL + "/" + USER;

    @Test public void appliesOnlineOnlyToCurrentFriendsAndEncodesSearch() {
        assertEquals(BASE + "/friends?page=1&limit=30&onlineOnly=true",
                url(Section.FRIENDS, "", true, Rarity.ANY, Sort.LATEST));
        assertEquals(BASE + "/friends?page=1&limit=30&search=Paz+%26+A%C3%A7%C3%A3o&onlineOnly=false",
                url(Section.FRIENDS, " Paz & Ação ", false, Rarity.ANY, Sort.LATEST));
        assertEquals(BASE + "/previous-friends?page=1&limit=30&search=soft",
                url(Section.REMOVED_FRIENDS, "soft", true, Rarity.ANY, Sort.LATEST));
    }

    @Test public void badgeFiltersComposeWithPaginationAndAchievements() {
        assertEquals(BASE + "/badges?page=1&limit=100&hideAchievements=true&sort=latest",
                url(Section.BADGES, "", false, Rarity.ANY, Sort.LATEST));
        assertEquals(BASE + "/badges?page=2&limit=100&hideAchievements=false&rarity=common&search=UL&sort=rarityDesc",
                HabbodexProfilePage.url(USER, Section.BADGES, 2, "UL", false, false, Rarity.COMMON, Sort.RAREST));
        assertEquals(BASE + "/badges?page=1&limit=100&hideAchievements=true&sort=rarityAsc",
                url(Section.BADGES, "", false, Rarity.ANY, Sort.MOST_COMMON));
        assertArrayEquals(new String[]{"", "gold", "ruby", "purple", "blue", "green", "orange", "common"},
                java.util.Arrays.stream(Rarity.values()).map(rarity -> rarity.value).toArray(String[]::new));
    }

    @Test public void historicalEndpointsSendOnlyTheirPaginationParameters() {
        assertEquals(BASE + "/deleted-photos?page=1&limit=8",
                url(Section.DELETED_PHOTOS, "ignored", true, Rarity.RARE, Sort.RAREST));
        assertEquals(BASE + "/previous-rooms?page=1&limit=9",
                url(Section.PREVIOUS_ROOMS, "ignored", true, Rarity.RARE, Sort.RAREST));
    }

    @Test public void deletedPhotosRetainMetadataAndFollowServerPage() throws Exception {
        HabbodexProfilePage page = decode("{\"result\":[{\"id\":\"test-photo\",\"creationTime\":1787162312139,"
                + "\"roomId\":152466009,\"likerNames\":[\"SomeHabbo\"],"
                + "\"previewUrl\":\"//habbo-stories-content.s3.amazonaws.com/test.png\"}],"
                + "\"next\":{\"limit\":8,\"page\":2},\"total\":51}", 1, 8);
        assertEquals(51, page.total);
        assertEquals(2, page.nextPage);
        assertEquals(1787162312139L, page.items.get(0).getLong("creationTime"));
        assertEquals(1, page.items.get(0).getJSONArray("likerNames").length());
    }

    @Test public void readsRoomDeletionSeparatelyFromItsHistoryMembership() throws Exception {
        HabbodexProfilePage page = decode("{\"result\":[{\"name\":\"Old room\",\"deleted\":false},"
                + "{\"name\":\"Deleted room\",\"deleted\":true}],\"next\":null,\"total\":2}", 1, 9);
        assertFalse(page.items.get(0).getBoolean("deleted"));
        assertTrue(page.items.get(1).getBoolean("deleted"));
        assertEquals(0, page.nextPage);
    }

    @Test public void missingNextUsesTotalAndExplicitEndStopsPagination() throws Exception {
        String records = "{\"result\":[{\"code\":\"DAD03\",\"ownerCount\":1042}],\"total\":205";
        assertEquals(2, decode(records + "}", 1, 100).nextPage);
        assertEquals(0, decode(records + ",\"next\":null}", 1, 100).nextPage);
        assertEquals(0, decode(records + ",\"next\":{\"page\":2}}", 2, 100).nextPage);
        HabbodexProfilePage empty = decode("{\"result\":[],\"total\":0}", 1, 30);
        assertTrue(empty.items.isEmpty());
        assertEquals(0, empty.nextPage);
    }

    @Test(expected = JSONException.class)
    public void providerErrorsAreNotTreatedAsEmptyResults() throws Exception {
        decode("{\"ok\":false,\"error\":\"Unavailable\",\"total\":0}", 1, 30);
    }

    @Test public void searchForOnlineFriendAcceptsOnlyTotalZero() throws Exception {
        assertEquals(BASE + "/friends?page=1&limit=30&search=absent&onlineOnly=true",
                url(Section.FRIENDS, "absent", true, Rarity.ANY, Sort.LATEST));
        HabbodexProfilePage page = decode("{\"total\":0}", 1, 30);
        assertTrue(page.items.isEmpty());
        assertEquals(0, page.total);
        assertEquals(0, page.nextPage);
        assertTrue(decode("{\"result\":null,\"total\":0}", 1, 30).items.isEmpty());
    }

    @Test public void aFriendTermMustBeEmptyOrContainAtLeastThreeCharacters() {
        assertTrue(HabbodexProfilePage.validFriendSearch("  "));
        assertTrue(HabbodexProfilePage.validFriendSearch(" úua "));
        assertFalse(HabbodexProfilePage.validFriendSearch(" uu "));
        assertFalse(HabbodexProfilePage.validFriendSearch(" A "));
        assertTrue(url(Section.FRIENDS, "", true, Rarity.ANY, Sort.LATEST).endsWith("onlineOnly=true"));
        assertTrue(url(Section.BADGES, "UL", false, Rarity.ANY, Sort.LATEST).contains("search=UL"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void aShortFriendTermIsNeverIncludedInARequest() {
        url(Section.FRIENDS, "uu", true, Rarity.ANY, Sort.LATEST);
    }

    @Test public void availabilityAcceptsValidJsonAndRejectsProviderErrors() throws Exception {
        assertTrue(HabbodexProfilePage.isSuggestionResponse(new JSONArray()));
        assertTrue(HabbodexProfilePage.isSuggestionResponse(new JSONObject("{\"total\":0}")));
        assertTrue(HabbodexProfilePage.isSuggestionResponse(
                new JSONObject("{\"ok\":true,\"data\":{\"habbos\":[]}}")));
        assertTrue(HabbodexProfilePage.isSuggestionResponse(
                new JSONObject("{\"results\":[{\"name\":\"Test\"}],\"total\":1}")));
        assertTrue(HabbodexProfilePage.isSuggestionResponse(
                new JSONObject("{\"data\":{\"items\":[]}}")));
        assertFalse(HabbodexProfilePage.isSuggestionResponse(
                new JSONObject("{\"error\":\"Unavailable\",\"total\":0}")));
        assertFalse(HabbodexProfilePage.isSuggestionResponse(
                new JSONObject("{\"status\":\"503 SERVICE_UNAVAILABLE\",\"total\":0}")));
        assertFalse(HabbodexProfilePage.isSuggestionResponse(
                new JSONArray("[{\"name\":null},{\"message\":\"Maintenance\"}]")));
        assertTrue(HabbodexProfilePage.isSuggestionResponse(new JSONArray(
                "[{\"id\":\"hhbr-test\",\"name\":\"Toletee\",\"hotel\":\"br\"}]")));
        assertFalse(HabbodexProfilePage.isSuggestionResponse("<html>maintenance</html>"));
        assertTrue(HabbodexProfilePage.hotelPhotosUrl("br", 1, 1).endsWith("/br/photos?page=1&limit=1"));
    }

    @Test public void wrappedHistoryRetainsPaginationAndNonDeletedRooms() throws Exception {
        HabbodexProfilePage rooms = decode("{\"ok\":true,\"data\":{\"result\":["
                + "{\"id\":154030338,\"name\":\"Vendo tudo\",\"deleted\":false}],"
                + "\"total\":56,\"next\":{\"limit\":9,\"page\":2}}}", 1, 9);
        assertEquals(56, rooms.total);
        assertEquals(2, rooms.nextPage);
        assertFalse(rooms.items.get(0).getBoolean("deleted"));
    }

    @Test public void successfulNoContentIsScopedToProfileCollections() {
        String photos = url(Section.DELETED_PHOTOS, "", false, Rarity.ANY, Sort.LATEST);
        assertTrue(HabbodexProfilePage.emptySuccess(photos, 204, ""));
        assertTrue(HabbodexProfilePage.emptySuccess(photos, 200, "null"));
        assertFalse(HabbodexProfilePage.emptySuccess(photos, 403, ""));
        assertFalse(HabbodexProfilePage.emptySuccess(BASE, 204, ""));
    }

    @Test(expected = JSONException.class)
    public void missingCollectionWithNonZeroTotalIsNotAnEmptyPage() throws Exception {
        decode("{\"total\":51}", 1, 8);
    }

    private static String url(Section section, String term, boolean online, Rarity rarity, Sort sort) {
        return HabbodexProfilePage.url(USER, section, 1, term, online, true, rarity, sort);
    }

    private static HabbodexProfilePage decode(String value, int page, int limit) throws JSONException {
        return HabbodexProfilePage.decode(new JSONObject(value), page, limit);
    }
}
