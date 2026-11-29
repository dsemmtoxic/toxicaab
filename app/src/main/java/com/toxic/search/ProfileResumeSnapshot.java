package com.toxic.search;

import java.util.ArrayList;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Data already shown in a profile when Android saves its activity. */
final class ProfileResumeSnapshot {
    final ProfileResult profile;
    final JSONObject collections;

    private ProfileResumeSnapshot(ProfileResult profile, JSONObject collections) {
        this.profile = profile;
        this.collections = collections;
    }

    static JSONObject encode(String key, ProfileResult visible, ProfileResult official,
                             boolean historyLoaded, JSONObject collections) throws JSONException {
        JSONObject saved = new JSONObject().put("key", key).put("profile", encodeProfile(visible))
                .put("historyLoaded", historyLoaded).put("collections", collections);
        if (official != null && !visible.officialOnly) {
            synchronized (official) {
                saved.put("official", encodeProfile(official));
            }
        }
        return saved;
    }

    static ProfileResumeSnapshot decode(JSONObject saved, ProfileUiState state) throws JSONException {
        if (state.snapshotKey.isEmpty() || !state.snapshotKey.equals(saved.optString("key"))) return null;
        ProfileResult visible = decodeProfile(saved.getJSONObject("profile"));
        if (!state.matches(visible)) return null;
        ProfileResult source = visible;
        if (visible.officialOnly) {
            source = ProfileSnapshots.copy(visible);
            source.officialOnly = false;
            source.officialFallback = visible;
        } else if (saved.optJSONObject("official") != null) {
            ProfileResult official = decodeProfile(saved.getJSONObject("official"));
            if (state.matches(official) && official.officialOnly) source.officialFallback = official;
        }
        source.historyRequested = !visible.officialOnly && saved.optBoolean("historyLoaded");
        return new ProfileResumeSnapshot(source, saved.optJSONObject("collections"));
    }

    private static JSONObject encodeProfile(ProfileResult profile) throws JSONException {
        return new JSONObject()
                .put("uniqueId", profile.uniqueId).put("name", profile.name)
                .put("searchedNick", profile.searchedNick).put("hotel", profile.hotelKey)
                .put("figure", profile.figure).put("motto", profile.motto)
                .put("memberSince", profile.memberSince).put("lastAccess", profile.lastAccess)
                .put("level", profile.level).put("starGems", profile.starGems).put("totalBadges", profile.totalBadges)
                .put("online", profile.online).put("privateProfile", profile.privateProfile).put("banned", profile.banned)
                .put("officialOnly", profile.officialOnly)
                .put("habboPublic", profile.habboPublic).put("officialProfile", profile.officialProfile)
                .put("dexProfile", profile.dexProfile).put("dex", profile.dex)
                .put("officialProfileAttempted", profile.officialProfileAttempted)
                .put("officialPhotosAttempted", profile.officialPhotosAttempted)
                .put("officialPhotosSucceeded", profile.officialPhotosSucceeded)
                .put("previousNames", new JSONArray(profile.previousNames))
                .put("previousMottos", new JSONArray(profile.previousMottos))
                .put("mottosHasMore", profile.mottosHasMore).put("mottosNextPage", profile.mottosNextPage)
                .put("previousStyles", new JSONArray(profile.previousStyles))
                .put("allStyles", new JSONArray(profile.allStylesSource))
                .put("stylesHasMore", profile.stylesHasMore).put("stylesNextPage", profile.stylesNextPage)
                .put("stylesRemotePaged", profile.stylesRemotePaged).put("stylesRemoteNextPage", profile.stylesRemoteNextPage)
                .put("stylesFromComplement", profile.stylesFromComplement).put("stylesTotal", profile.stylesTotal)
                .put("photos", new JSONArray(profile.photos)).put("allPhotos", new JSONArray(profile.allPhotosSource))
                .put("photosHasMore", profile.photosHasMore).put("photosNextPage", profile.photosNextPage)
                .put("photosRemotePaged", profile.photosRemotePaged).put("photosRemoteNextPage", profile.photosRemoteNextPage)
                .put("photosFromOfficial", profile.photosFromOfficial).put("photosTotal", profile.photosTotal)
                .put("friends", new JSONArray(profile.friends)).put("oldFriends", new JSONArray(profile.oldFriends))
                .put("friendsHasMore", profile.friendsHasMore).put("friendsNextPage", profile.friendsNextPage)
                .put("friendsPagedMode", profile.friendsPagedMode).put("friendsDatesReady", profile.friendsDatesReady)
                .put("friendsTotal", profile.friendsTotal).put("removedFriendsTotal", profile.removedFriendsTotal)
                .put("removedFriendsHasMore", profile.removedFriendsHasMore)
                .put("removedFriendsNextPage", profile.removedFriendsNextPage)
                .put("removedFriendsDataAvailable", profile.removedFriendsDataAvailable)
                .put("rooms", new JSONArray(profile.rooms)).put("roomsTotal", profile.roomsTotal)
                .put("oldRooms", new JSONArray(profile.oldRooms)).put("groups", new JSONArray(profile.groups))
                .put("badges", new JSONArray(profile.badges)).put("badgesWithAchievements", new JSONArray(profile.badgesWithAchievements))
                .put("selectedBadges", new JSONArray(profile.selectedBadges))
                .put("badgesHasMore", profile.badgesHasMore).put("badgesNextPage", profile.badgesNextPage)
                .put("badgesPagedMode", profile.badgesPagedMode).put("badgesTotal", profile.badgesTotal);
    }

    private static ProfileResult decodeProfile(JSONObject json) {
        ProfileResult profile = new ProfileResult();
        profile.uniqueId = json.optString("uniqueId");
        profile.name = json.optString("name");
        profile.searchedNick = json.optString("searchedNick");
        profile.hotelKey = json.optString("hotel");
        profile.figure = json.optString("figure");
        profile.motto = json.optString("motto");
        profile.memberSince = json.optString("memberSince");
        profile.lastAccess = json.optString("lastAccess");
        profile.level = json.optString("level");
        profile.starGems = json.optString("starGems");
        profile.totalBadges = json.optString("totalBadges");
        profile.online = json.optBoolean("online");
        profile.privateProfile = json.optBoolean("privateProfile");
        profile.banned = json.optBoolean("banned");
        profile.officialOnly = json.optBoolean("officialOnly");
        profile.habboPublic = json.optJSONObject("habboPublic");
        profile.officialProfile = json.optJSONObject("officialProfile");
        profile.dexProfile = json.optJSONObject("dexProfile");
        profile.dex = json.optJSONObject("dex");
        profile.officialProfileAttempted = json.optBoolean("officialProfileAttempted");
        profile.officialPhotosAttempted = json.optBoolean("officialPhotosAttempted");
        profile.officialPhotosSucceeded = json.optBoolean("officialPhotosSucceeded");
        profile.previousNames = records(json, "previousNames");
        profile.previousMottos = records(json, "previousMottos");
        profile.mottosHasMore = json.optBoolean("mottosHasMore");
        profile.mottosNextPage = json.optInt("mottosNextPage");
        profile.previousStyles = records(json, "previousStyles");
        profile.allStylesSource = records(json, "allStyles");
        profile.stylesHasMore = json.optBoolean("stylesHasMore");
        profile.stylesNextPage = json.optInt("stylesNextPage");
        profile.stylesRemotePaged = json.optBoolean("stylesRemotePaged");
        profile.stylesRemoteNextPage = json.optInt("stylesRemoteNextPage");
        profile.stylesFromComplement = json.optBoolean("stylesFromComplement");
        profile.stylesTotal = json.optInt("stylesTotal");
        profile.photos = records(json, "photos");
        profile.allPhotosSource = records(json, "allPhotos");
        profile.photosHasMore = json.optBoolean("photosHasMore");
        profile.photosNextPage = json.optInt("photosNextPage");
        profile.photosRemotePaged = json.optBoolean("photosRemotePaged");
        profile.photosRemoteNextPage = json.optInt("photosRemoteNextPage");
        profile.photosFromOfficial = json.optBoolean("photosFromOfficial");
        profile.photosTotal = json.optInt("photosTotal");
        profile.friends = records(json, "friends");
        profile.oldFriends = records(json, "oldFriends");
        profile.friendsHasMore = json.optBoolean("friendsHasMore");
        profile.friendsNextPage = json.optInt("friendsNextPage");
        profile.friendsPagedMode = json.optBoolean("friendsPagedMode");
        profile.friendsDatesReady = json.optBoolean("friendsDatesReady");
        profile.friendsTotal = json.optInt("friendsTotal");
        profile.removedFriendsTotal = json.optInt("removedFriendsTotal");
        profile.removedFriendsHasMore = json.optBoolean("removedFriendsHasMore");
        profile.removedFriendsNextPage = json.optInt("removedFriendsNextPage");
        profile.removedFriendsDataAvailable = json.optBoolean("removedFriendsDataAvailable");
        profile.rooms = records(json, "rooms");
        profile.roomsTotal = json.optInt("roomsTotal");
        profile.oldRooms = records(json, "oldRooms");
        profile.groups = records(json, "groups");
        profile.badges = records(json, "badges");
        profile.badgesWithAchievements = records(json, "badgesWithAchievements");
        profile.selectedBadges = records(json, "selectedBadges");
        profile.badgesHasMore = json.optBoolean("badgesHasMore");
        profile.badgesNextPage = json.optInt("badgesNextPage");
        profile.badgesPagedMode = json.optBoolean("badgesPagedMode");
        profile.badgesTotal = json.optInt("badgesTotal");
        return profile;
    }

    static ArrayList<JSONObject> records(JSONObject json, String name) {
        ArrayList<JSONObject> records = new ArrayList<>();
        JSONArray values = json.optJSONArray(name);
        if (values != null) for (int i = 0; i < values.length(); i++) {
            JSONObject value = values.optJSONObject(i);
            if (value != null) records.add(value);
        }
        return records;
    }
}
