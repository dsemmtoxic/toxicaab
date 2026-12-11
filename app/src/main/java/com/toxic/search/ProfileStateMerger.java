package com.toxic.search;

final class ProfileStateMerger {
    static boolean update(ProfileResult target, ProfileResult incoming) {
        if (target == incoming) return true;
        if (incoming.searchToken != target.searchToken || incoming.snapshotVersion < target.snapshotVersion) return false;
        target.snapshotVersion = incoming.snapshotVersion;
        if (target.officialOnly != incoming.officialOnly) {
            target.friendsPageVersion = 0L;
            target.removedFriendsPageVersion = 0L;
        }
        target.officialOnly = incoming.officialOnly;
        target.recordSignatures.clear();
        target.recordSignatures.putAll(incoming.recordSignatures);
        int friendsPage = target.friendsTabPage, badgesPage = target.badgesTabPage;
        int mottoIndex = target.previousMottosSlideIndex;
        boolean removed = target.friendsTabShowingRemoved, touched = target.friendsTabSelectionTouched;
        boolean hideAchievements = target.hideAchievementBadges;
        target.badgesLoadFailed = incoming.badgesLoadFailed;
        target.searchToken = incoming.searchToken;
        target.searchedNick = incoming.searchedNick;
        target.uniqueId = incoming.uniqueId;
        target.name = incoming.name;
        target.motto = incoming.motto;
        target.figure = incoming.figure;
        target.memberSince = incoming.memberSince;
        target.lastAccess = incoming.lastAccess;
        target.level = incoming.level;
        target.starGems = incoming.starGems;
        target.hotelKey = incoming.hotelKey;
        target.online = incoming.online;
        target.privateProfile = incoming.privateProfile;
        target.banned = incoming.banned;
        target.habboPublic = incoming.habboPublic;
        target.dex = incoming.dex;
        target.suggest = incoming.suggest;
        target.dexProfile = incoming.dexProfile;
        target.officialProfile = incoming.officialProfile;
        target.officialBadgeLookup = incoming.officialBadgeLookup;
        target.previousNames = incoming.previousNames;
        target.previousMottos = incoming.previousMottos;
        target.previousStyles = incoming.previousStyles;
        target.photos = incoming.photos;
        updateFriendsPage(target, incoming, false);
        updateFriendsPage(target, incoming, true);
        target.rooms = incoming.rooms;
        target.roomsTotal = incoming.roomsTotal;
        target.oldRooms = incoming.oldRooms;
        target.groups = incoming.groups;
        target.badges = incoming.badges;
        target.badgesWithAchievements = incoming.badgesWithAchievements;
        target.totalBadges = incoming.totalBadges;
        target.selectedBadges = incoming.selectedBadges;
        target.allPhotosSource = incoming.allPhotosSource;
        target.allStylesSource = incoming.allStylesSource;
        target.photosNextPage = incoming.photosNextPage;
        target.stylesNextPage = incoming.stylesNextPage;
        target.photosTotal = incoming.photosTotal;
        target.stylesTotal = incoming.stylesTotal;
        target.stylesRemoteNextPage = incoming.stylesRemoteNextPage;
        target.photosAutoLoadRetryAfterMs = incoming.photosAutoLoadRetryAfterMs;
        target.stylesAutoLoadRetryAfterMs = incoming.stylesAutoLoadRetryAfterMs;
        target.friendsTabPage = incoming.friendsTabPage;
        target.previousMottosSlideIndex = incoming.previousMottosSlideIndex;
        target.badgesNextPage = incoming.badgesNextPage;
        target.badgesTotal = incoming.badgesTotal;
        target.badgesTabPage = incoming.badgesTabPage;
        target.photosHasMore = incoming.photosHasMore;
        target.stylesHasMore = incoming.stylesHasMore;
        target.photosLoading = incoming.photosLoading;
        target.stylesLoading = incoming.stylesLoading;
        target.friendsTabShowingRemoved = incoming.friendsTabShowingRemoved;
        target.friendsTabSelectionTouched = incoming.friendsTabSelectionTouched;
        target.badgesHasMore = incoming.badgesHasMore;
        target.badgesLoading = incoming.badgesLoading;
        target.badgesPagedMode = incoming.badgesPagedMode;
        target.hideAchievementBadges = incoming.hideAchievementBadges;
        target.officialProfileAttempted = incoming.officialProfileAttempted;
        target.officialPhotosAttempted = incoming.officialPhotosAttempted;
        target.officialPhotosSucceeded = incoming.officialPhotosSucceeded;
        target.photosFromOfficial = incoming.photosFromOfficial;
        target.stylesFromComplement = incoming.stylesFromComplement;
        target.stylesRemotePaged = incoming.stylesRemotePaged;
        target.photosRemoteNextPage = incoming.photosRemoteNextPage;
        target.photosRemotePaged = incoming.photosRemotePaged;
        target.mottosNextPage = incoming.mottosNextPage;
        target.mottosHasMore = incoming.mottosHasMore;
        target.mottosLoading = incoming.mottosLoading;
        target.mottosRetryAfterMs = incoming.mottosRetryAfterMs;
        target.friendsTabPage = friendsPage;
        target.badgesTabPage = badgesPage;
        target.previousMottosSlideIndex = mottoIndex;
        if (touched) target.friendsTabShowingRemoved = removed;
        target.friendsTabSelectionTouched = touched;
        target.hideAchievementBadges = hideAchievements;
        return true;
    }

    static boolean updateFriendsPage(ProfileResult target, ProfileResult incoming, boolean removed) {
        if (incoming.searchToken != target.searchToken) return false;
        // A full profile update may have been queued before a page finished loading.
        if (removed) {
            if (incoming.removedFriendsPageVersion < target.removedFriendsPageVersion) return false;
            target.removedFriendsPageVersion = incoming.removedFriendsPageVersion;
            target.oldFriends = incoming.oldFriends;
            target.removedFriendsNextPage = incoming.removedFriendsNextPage;
            target.removedFriendsTotal = incoming.removedFriendsTotal;
            target.removedFriendsHasMore = incoming.removedFriendsHasMore;
            target.removedFriendsLoading = incoming.removedFriendsLoading;
            target.removedFriendsLoadFailed = incoming.removedFriendsLoadFailed;
            target.removedFriendsDataAvailable = incoming.removedFriendsDataAvailable;
        } else {
            if (incoming.friendsPageVersion < target.friendsPageVersion) return false;
            target.friendsPageVersion = incoming.friendsPageVersion;
            target.friends = incoming.friends;
            target.friendsNextPage = incoming.friendsNextPage;
            target.friendsTotal = incoming.friendsTotal;
            target.friendsHasMore = incoming.friendsHasMore;
            target.friendsLoading = incoming.friendsLoading;
            target.friendsLoadFailed = incoming.friendsLoadFailed;
            target.friendsPagedMode = incoming.friendsPagedMode;
            target.friendsDatesReady = incoming.friendsDatesReady;
        }
        return true;
    }
}
