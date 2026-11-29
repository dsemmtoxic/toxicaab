package com.toxic.search;

/** Private profiles expose a section only after its data is actually available. */
final class ProfileSectionPolicy {
    static boolean hasCurrentPhotos(ProfileResult profile) {
        if (profile == null) return false;
        if (!profile.photos.isEmpty()) return true;
        return !profile.officialOnly && !profile.privateProfile && !profile.banned
                && profile.photosHasMore && profile.photosTotal > 0;
    }

    static boolean showPhotos(ProfileResult profile, boolean canQueryRemoved, boolean hasRemoved, boolean removedFailed) {
        return hasCurrentPhotos(profile) || (canQueryRemoved && (hasRemoved || removedFailed));
    }

    static boolean visible(ProfileResult profile,String section) {
        if(profile==null)return false;
        if ("photos".equals(section)) return hasCurrentPhotos(profile);
        if (profile.officialOnly) {
            switch (section) {
                case "names": case "mottos": case "styles": return false;
                case "friends": return profile.friendsDatesReady || !profile.friends.isEmpty();
                case "rooms": return !profile.rooms.isEmpty();
                case "groups": return !profile.groups.isEmpty();
                case "badges": return !profile.badgesWithAchievements.isEmpty() || !profile.badges.isEmpty();
                default: return true;
            }
        }
        if(!profile.privateProfile && !profile.banned)return true;
        switch(section) {
            case "styles": return !profile.previousStyles.isEmpty();
            case "friends": return !profile.friends.isEmpty() || !profile.oldFriends.isEmpty();
            case "rooms": return !profile.rooms.isEmpty();
            case "groups": return !profile.groups.isEmpty();
            case "badges": return !profile.badges.isEmpty() || !profile.badgesWithAchievements.isEmpty();
            default: return true;
        }
    }
}
