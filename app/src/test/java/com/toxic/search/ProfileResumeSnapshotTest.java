package com.toxic.search;

import org.json.JSONObject;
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
        assertEquals(1, restored.profile.oldFriends.size());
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
        assertEquals(1, restored.profile.friends.size());
        restored.profile.friends.clear();
        assertEquals(1, restored.profile.officialFallback.friends.size());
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
