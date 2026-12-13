package com.toxic.search;

import org.json.JSONObject;
import org.json.JSONArray;
import org.junit.Test;
import static org.junit.Assert.*;

public class ProfileResumeSnapshotTest {
    @Test public void restoresLoadedHistoryAndOfficialFallbackWithTheirOwnData() throws Exception {
        ProfileUiState state = savedState();
        ProfileResult profile = profile(state);
        profile.previousMottos.add(new JSONObject().put("motto", "Antiga"));
        profile.oldFriends.add(new JSONObject().put("name", "Amigo anterior"));
        profile.photosTotal = 56;
        profile.photosRemoteNextPage = 3;
        profile.photosRemotePaged = profile.photosHasMore = profile.photosLoading = true;
        ProfileResult official = profile(state);
        official.officialOnly = true;
        official.officialProfileAttempted = official.officialPhotosAttempted = true;
        official.motto = "Atual";
        JSONObject collection = new JSONObject().put("showingPreviousRooms", true);

        JSONObject saved = ProfileResumeSnapshot.encode(state.snapshotKey, profile, official, true, collection);
        ProfileResumeSnapshot restored = ProfileResumeSnapshot.decode(new JSONObject(saved.toString()), state);

        assertTrue(restored.profile.historyRequested);
        assertEquals("Antiga", restored.profile.previousMottos.get(0).getString("motto"));
        assertTrue(restored.profile.oldFriends.isEmpty());
        assertTrue(restored.profile.refreshRestoredFriends);
        assertTrue(restored.profile.photosRemotePaged);
        assertTrue(restored.profile.photosHasMore);
        assertFalse(restored.profile.photosLoading);
        assertEquals(3, restored.profile.photosRemoteNextPage);
        assertEquals(56, restored.profile.photosTotal);
        assertTrue(restored.profile.officialFallback.officialOnly);
        assertTrue(restored.profile.officialFallback.officialPhotosAttempted);
        assertEquals("Atual", restored.profile.officialFallback.motto);
        assertTrue(restored.profile.officialFallback.oldFriends.isEmpty());
        assertTrue(restored.collections.getBoolean("showingPreviousRooms"));
    }

    @Test public void restoredOfficialDataCanBeEnrichedWhenTheServiceRecovers() throws Exception {
        ProfileUiState state = savedState();
        ProfileResult visible = profile(state);
        visible.officialOnly = true;
        visible.friends.add(new JSONObject().put("name", "Amigo atual"));
        JSONObject saved = ProfileResumeSnapshot.encode(state.snapshotKey, visible, null, false, null);
        ProfileResumeSnapshot restored = ProfileResumeSnapshot.decode(new JSONObject(saved.toString()), state);

        assertTrue(restored.profile.officialFallback.officialOnly);
        assertFalse(restored.profile.officialOnly);
        assertFalse(restored.profile.historyRequested);
        assertTrue(restored.profile.friends.isEmpty());
        assertTrue(restored.profile.officialFallback.friends.isEmpty());
        assertFalse(restored.profile.officialFallback.officialProfileAttempted);
    }

    @Test public void legacySnapshotsDoNotRestoreFriendshipOrPresenceFromDisk() throws Exception {
        ProfileUiState state = savedState();
        JSONObject saved = ProfileResumeSnapshot.encode(state.snapshotKey, profile(state), null, true, null);
        JSONArray prior = new JSONArray().put(new JSONObject().put("name", "Nome").put("online", true));
        saved.getJSONObject("profile").put("friends", prior).put("oldFriends", prior)
                .put("removedFriendsHasMore", true).put("removedFriendsDataAvailable", true)
                .put("officialProfile", new JSONObject().put("friends", prior).put("rooms", new JSONArray()))
                .put("dexProfile", new JSONObject().put("data", new JSONObject().put("previous-friends", prior)));
        ProfileResult restored = ProfileResumeSnapshot.decode(saved, state).profile;
        assertTrue(restored.friends.isEmpty());
        assertTrue(restored.oldFriends.isEmpty());
        assertFalse(restored.removedFriendsHasMore);
        assertFalse(restored.removedFriendsDataAvailable);
        assertFalse(restored.officialProfile.has("friends"));
        assertTrue(restored.officialProfile.has("rooms"));
        assertFalse(restored.dexProfile.getJSONObject("data").has("previous-friends"));
    }

    @Test public void ignoresSnapshotFromAnotherOpenProfileOrSavedInstance() throws Exception {
        ProfileUiState state = savedState();
        JSONObject saved = ProfileResumeSnapshot.encode(state.snapshotKey, profile(state), null, true, null);
        state.hotel = "es";
        assertNull(ProfileResumeSnapshot.decode(saved, state));
        state.hotel = "br";
        state.snapshotKey = "old-instance";
        assertNull(ProfileResumeSnapshot.decode(saved, state));
    }

    private static ProfileUiState savedState() {
        ProfileUiState state = new ProfileUiState();
        state.id = "hhbr-test";
        state.name = "Exemplo";
        state.snapshotKey = "current-instance";
        return state;
    }

    private static ProfileResult profile(ProfileUiState state) {
        ProfileResult profile = new ProfileResult();
        profile.uniqueId = state.id;
        profile.name = state.name;
        profile.hotelKey = state.hotel;
        return profile;
    }
}
