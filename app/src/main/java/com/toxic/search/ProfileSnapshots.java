package com.toxic.search;

import org.json.*;
import java.util.*;

final class ProfileSnapshots {
    private static final java.util.concurrent.atomic.AtomicLong versions = new java.util.concurrent.atomic.AtomicLong();
    static ProfileResult copy(ProfileResult src) {
        return copy(src, true);
    }

    static ProfileResult forDisplay(ProfileResult src) {
        return copy(src, false);
    }

    static ProfileResult friendPage(ProfileResult src, boolean removed) {
        ProfileResult page = new ProfileResult();
        page.searchToken = src.searchToken;
        ProfileStateMerger.updateFriendsPage(page, src, removed);
        if (removed) page.oldFriends = list(src.oldFriends);
        else page.friends = list(src.friends);
        return page;
    }

    private static ProfileResult copy(ProfileResult src, boolean includeBadgeLookup) {
        ProfileResult c = new ProfileResult();
        if (src == null) return c;
        c.friendsPageVersion = src.friendsPageVersion;
        c.removedFriendsPageVersion = src.removedFriendsPageVersion;
        c.officialOnly = src.officialOnly;
        c.friendsLoadFailed = src.friendsLoadFailed;
        c.removedFriendsLoadFailed = src.removedFriendsLoadFailed;
        c.badgesLoadFailed = src.badgesLoadFailed;
        c.searchToken = src.searchToken;
        c.searchedNick = src.searchedNick;
        c.uniqueId = src.uniqueId;
        c.name = src.name;
        c.motto = src.motto;
        c.figure = src.figure;
        c.memberSince = src.memberSince;
        c.lastAccess = src.lastAccess;
        c.level = src.level;
        c.starGems = src.starGems;
        c.hotelKey = src.hotelKey;
        c.online = src.online;
        c.privateProfile = src.privateProfile;
        c.banned = src.banned;
        c.habboPublic = json(src.habboPublic);
        c.dex = json(src.dex);
        c.suggest = json(src.suggest);
        c.dexProfile = json(src.dexProfile);
        c.officialProfile = json(src.officialProfile);
        if (includeBadgeLookup) {
            for (Map.Entry<String, JSONObject> e : src.officialBadgeLookup.entrySet()) {
                c.officialBadgeLookup.put(e.getKey(), json(e.getValue()));
            }
        }
        c.previousNames = signedList(src.previousNames, c);
        c.previousMottos = signedList(src.previousMottos, c);
        c.previousStyles = signedList(src.previousStyles, c);
        c.photos = signedList(src.photos, c);
        c.friends = signedList(src.friends, c);
        c.oldFriends = signedList(src.oldFriends, c);
        c.rooms = signedList(src.rooms, c);
        c.roomsTotal = src.roomsTotal;
        c.oldRooms = signedList(src.oldRooms, c);
        c.groups = signedList(src.groups, c);
        c.badges = signedList(src.badges, c);
        c.badgesWithAchievements = signedList(src.badgesWithAchievements, c);
        c.totalBadges = src.totalBadges;
        c.selectedBadges = signedList(src.selectedBadges, c);
        c.allPhotosSource = signedList(src.allPhotosSource, c);
        c.allStylesSource = signedList(src.allStylesSource, c);
        c.photosNextPage = src.photosNextPage;
        c.stylesNextPage = src.stylesNextPage;
        c.photosTotal = src.photosTotal;
        c.stylesTotal = src.stylesTotal;
        c.stylesRemoteNextPage = src.stylesRemoteNextPage;
        c.photosAutoLoadRetryAfterMs = src.photosAutoLoadRetryAfterMs;
        c.stylesAutoLoadRetryAfterMs = src.stylesAutoLoadRetryAfterMs;
        c.removedFriendsNextPage = src.removedFriendsNextPage;
        c.removedFriendsTotal = src.removedFriendsTotal;
        c.friendsNextPage = src.friendsNextPage;
        c.friendsTotal = src.friendsTotal;
        c.friendsTabPage = src.friendsTabPage;
        c.previousMottosSlideIndex = src.previousMottosSlideIndex;
        c.badgesNextPage = src.badgesNextPage;
        c.badgesTotal = src.badgesTotal;
        c.badgesTabPage = src.badgesTabPage;
        c.photosHasMore = src.photosHasMore;
        c.stylesHasMore = src.stylesHasMore;
        c.photosLoading = src.photosLoading;
        c.stylesLoading = src.stylesLoading;
        c.removedFriendsHasMore = src.removedFriendsHasMore;
        c.removedFriendsLoading = src.removedFriendsLoading;
        c.removedFriendsDataAvailable = src.removedFriendsDataAvailable;
        c.friendsHasMore = src.friendsHasMore;
        c.friendsLoading = src.friendsLoading;
        c.friendsPagedMode = src.friendsPagedMode;
        c.friendsTabShowingRemoved = src.friendsTabShowingRemoved;
        c.friendsTabSelectionTouched = src.friendsTabSelectionTouched;
        c.badgesHasMore = src.badgesHasMore;
        c.badgesLoading = src.badgesLoading;
        c.badgesPagedMode = src.badgesPagedMode;
        c.hideAchievementBadges = src.hideAchievementBadges;
        c.officialProfileAttempted = src.officialProfileAttempted;
        c.officialPhotosAttempted = src.officialPhotosAttempted;
        c.officialPhotosSucceeded = src.officialPhotosSucceeded;
        c.photosFromOfficial = src.photosFromOfficial;
        c.stylesFromComplement = src.stylesFromComplement;
        c.stylesRemotePaged = src.stylesRemotePaged;
        c.friendsDatesReady = src.friendsDatesReady;
        c.photosRemoteNextPage = src.photosRemoteNextPage;
        c.photosRemotePaged = src.photosRemotePaged;
        c.mottosNextPage = src.mottosNextPage;
        c.mottosHasMore = src.mottosHasMore;
        c.mottosLoading = src.mottosLoading;
        c.mottosRetryAfterMs = src.mottosRetryAfterMs;
        c.snapshotVersion = versions.incrementAndGet();
        return c;
    }

    private static ArrayList<JSONObject> signedList(ArrayList<JSONObject> values, ProfileResult target) {
        ArrayList<JSONObject> result = new ArrayList<>();
        long hash = 1125899906842597L;
        if (values != null) for (JSONObject value : values) {
            String encoded = value == null ? null : value.toString();
            hash = 31L * hash + (encoded == null ? 0 : encoded.hashCode());
            try { result.add(encoded == null ? null : new JSONObject(encoded)); }
            catch (JSONException error) { throw new IllegalStateException("Invalid profile snapshot", error); }
        }
        target.recordSignatures.put(result, result.size() + ":" + Long.toHexString(hash));
        return result;
    }

    static JSONObject json(JSONObject value) {
        if (value == null) return null;
        try { return new JSONObject(value.toString()); }
        catch (JSONException error) { throw new IllegalStateException("Invalid profile snapshot", error); }
    }
    static ArrayList<JSONObject> list(ArrayList<JSONObject> values) {
        ArrayList<JSONObject> result = new ArrayList<>();
        if (values != null) for (JSONObject value : values) result.add(json(value));
        return result;
    }
}
