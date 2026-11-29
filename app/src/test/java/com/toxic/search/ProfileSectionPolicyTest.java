package com.toxic.search;

import org.json.JSONObject;
import org.junit.Test;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import static org.junit.Assert.*;

public class ProfileSectionPolicyTest {
    @Test public void photosAreVisibleWhenEitherCollectionHasContent() throws Exception {
        ProfileResult empty = new ProfileResult();
        assertFalse(ProfileSectionPolicy.showPhotos(empty, true, false, false));
        assertFalse(ProfileSectionPolicy.showPhotos(empty, false, false, false));
        assertTrue(ProfileSectionPolicy.showPhotos(empty, true, true, false));
        assertFalse(ProfileSectionPolicy.showPhotos(empty, false, true, false));
        assertTrue(ProfileSectionPolicy.showPhotos(empty, true, false, true));

        ProfileResult current = new ProfileResult();
        current.photos.add(new JSONObject().put("url", "https://example.test/photo.png"));
        assertTrue(ProfileSectionPolicy.showPhotos(current, true, false, false));
        assertTrue(ProfileSectionPolicy.showPhotos(current, false, false, false));
    }

    @Test public void officialOnlyPrivateProfilesHideAllUnavailableAreasEvenWithLoadingFlags() {
        ProfileResult p=new ProfileResult(); p.privateProfile=true;
        p.friendsDatesReady=true; p.friendsLoading=true; p.photosHasMore=true; p.badgesLoading=true;
        for(String section:new String[]{"friends","photos","rooms","groups","badges","styles"})assertFalse(ProfileSectionPolicy.visible(p,section));
    }
    @Test public void privateHistoricalDataRemainsVisibleWhenPresent() throws Exception {
        ProfileResult p=new ProfileResult(); p.privateProfile=true;
        p.oldFriends.add(new JSONObject().put("name","friend"));
        p.photos.add(new JSONObject().put("url","https://example.test/photo.png"));
        assertTrue(ProfileSectionPolicy.visible(p,"friends"));
        assertTrue(ProfileSectionPolicy.visible(p,"photos"));
        assertFalse(ProfileSectionPolicy.visible(p,"groups"));
    }
    @Test public void publicLoadingAndHeaderInformationAreUnaffected() {
        ProfileResult p=new ProfileResult();
        assertTrue(ProfileSectionPolicy.visible(p,"friends"));
        p.privateProfile=true;
        assertTrue(ProfileSectionPolicy.visible(p,"header"));
        assertTrue(ProfileSectionPolicy.visible(p,"stats"));
    }

    @Test public void officialModeHidesHistoryAndKeepsAvailableCollections() throws Exception {
        ProfileResult profile = new ProfileResult();
        profile.officialOnly = true;
        profile.previousNames.add(new JSONObject().put("name", "Old nick"));
        profile.previousMottos.add(new JSONObject().put("text", "An old motto"));
        profile.oldFriends.add(new JSONObject().put("name", "Former friend"));
        profile.photos.add(new JSONObject().put("url", "https://example.test/photo.png"));
        profile.groups.add(new JSONObject().put("name", "Habbo group"));
        for (String item : new String[]{"names", "mottos", "styles", "friends", "rooms", "badges"}) {
            assertFalse(ProfileSectionPolicy.visible(profile, item));
        }
        for (String item : new String[]{"header", "stats", "photos", "groups"}) {
            assertTrue(ProfileSectionPolicy.visible(profile, item));
        }
        assertTrue(ProfileSnapshots.forDisplay(profile).officialOnly);
    }

    @Test public void officialSearchFiltersByNicknamePresenceAndBadgeName() throws Exception {
        ProfileResult profile = new ProfileResult();
        profile.friends.add(new JSONObject().put("name", "HabboUno").put("online", true));
        profile.friends.add(new JSONObject().put("name", "HabboDuo").put("online", false));
        profile.friends.add(new JSONObject().put("name", "Somebody"));
        profile.badges.add(new JSONObject().put("code", "BR123").put("name", "Gold Badge"));
        assertEquals(2, OfficialProfileFilters.friends(profile.friends, "HABBO", false).size());
        assertEquals("HabboUno", OfficialProfileFilters.friends(profile.friends, "Habbo", true)
                .get(0).getString("name"));
        assertTrue(OfficialProfileFilters.friends(profile.friends, "Nobody", false).isEmpty());
        assertEquals(1, OfficialProfileFilters.badges(profile.badges, "gold").size());
        assertEquals(1, OfficialProfileFilters.badges(profile.badges, "br123").size());
    }

    @Test public void changingAvailabilityProjectsOfficialDataWithoutLosingTheFullProfile() throws Exception {
        MainActivity activity = new MainActivity();
        ProfileResult profile = new ProfileResult();
        profile.uniqueId = "hhbr-0123";
        profile.searchedNick = "Example";
        profile.habboPublic = new JSONObject().put("uniqueId", profile.uniqueId)
                .put("name", "Example").put("motto", "Official motto");
        profile.motto = "Archived motto";
        profile.previousMottos.add(new JSONObject().put("text", "An old motto"));
        profile.oldFriends.add(new JSONObject().put("name", "Former friend"));
        Method create = MainActivity.class.getDeclaredMethod("createOfficialFallback", ProfileResult.class);
        create.setAccessible(true);
        profile.officialFallback = (ProfileResult) create.invoke(activity, profile);
        Method copy = MainActivity.class.getDeclaredMethod("copyProfileForDisplay", ProfileResult.class);
        copy.setAccessible(true);
        ProfileResult offline = (ProfileResult) copy.invoke(activity, profile);
        assertTrue(offline.officialOnly);
        assertEquals("Official motto", offline.motto);
        assertTrue(offline.previousMottos.isEmpty());
        assertTrue(offline.oldFriends.isEmpty());
        Field availability = MainActivity.class.getDeclaredField("habbodexAvailable");
        availability.setAccessible(true);
        availability.setBoolean(activity, true);
        ProfileResult online = (ProfileResult) copy.invoke(activity, profile);
        assertFalse(online.officialOnly);
        assertEquals(1, online.previousMottos.size());
        assertEquals(1, online.oldFriends.size());
    }

    @Test public void lateAvailabilityFailureCannotOverrideASuccessfulProfileRequest() throws Exception {
        MainActivity activity = new MainActivity();
        Method revision = MainActivity.class.getDeclaredMethod("getHabbodexAvailabilityRevision");
        Method change = MainActivity.class.getDeclaredMethod("setHabbodexAvailability", boolean.class);
        Method applyCheck = MainActivity.class.getDeclaredMethod("applyHabbodexCheck", long.class, boolean.class);
        Field available = MainActivity.class.getDeclaredField("habbodexAvailable");
        revision.setAccessible(true);
        change.setAccessible(true);
        applyCheck.setAccessible(true);
        available.setAccessible(true);

        long oldCheck = (long) revision.invoke(activity);
        change.invoke(activity, true);
        applyCheck.invoke(activity, oldCheck, false);
        assertTrue(available.getBoolean(activity));

        long newCheck = (long) revision.invoke(activity);
        applyCheck.invoke(activity, newCheck, false);
        assertFalse(available.getBoolean(activity));
    }

    @Test public void oneFailedCheckRetainsUsableDataUntilAnotherFailureAndThenCanRecover() throws Exception {
        MainActivity activity = new MainActivity();
        Method revision = MainActivity.class.getDeclaredMethod("getHabbodexAvailabilityRevision");
        Method finish = MainActivity.class.getDeclaredMethod("finishHabbodexCheck", int.class, int.class, long.class, boolean.class);
        Field available = MainActivity.class.getDeclaredField("habbodexAvailable");
        Field foreground = MainActivity.class.getDeclaredField("appInForeground");
        revision.setAccessible(true);
        finish.setAccessible(true);
        available.setAccessible(true);
        foreground.setAccessible(true);
        foreground.setBoolean(activity, true);

        finish.invoke(activity, 0, 0, revision.invoke(activity), true);
        finish.invoke(activity, 0, 0, revision.invoke(activity), false);
        assertTrue(available.getBoolean(activity));
        finish.invoke(activity, 0, 0, revision.invoke(activity), false);
        assertFalse(available.getBoolean(activity));
        finish.invoke(activity, 0, 0, revision.invoke(activity), true);
        assertTrue(available.getBoolean(activity));
    }

    @Test public void interruptedProbeCannotDowngradeTheOpenProfileAfterResume() throws Exception {
        MainActivity activity = new MainActivity();
        Method revision = MainActivity.class.getDeclaredMethod("getHabbodexAvailabilityRevision");
        Method finish = MainActivity.class.getDeclaredMethod("finishHabbodexCheck", int.class, int.class, long.class, boolean.class);
        Method cancel = MainActivity.class.getDeclaredMethod("cancelHabbodexProbe");
        Field foreground = MainActivity.class.getDeclaredField("appInForeground");
        Field available = MainActivity.class.getDeclaredField("habbodexAvailable");
        Field failures = MainActivity.class.getDeclaredField("habbodexProbeFailures");
        revision.setAccessible(true);
        finish.setAccessible(true);
        cancel.setAccessible(true);
        foreground.setAccessible(true);
        available.setAccessible(true);
        failures.setAccessible(true);
        foreground.setBoolean(activity, true);
        available.setBoolean(activity, true);
        failures.setInt(activity, 1);
        long started = (long) revision.invoke(activity);

        foreground.setBoolean(activity, false);
        finish.invoke(activity, 0, 0, started, false);
        assertTrue(available.getBoolean(activity));
        cancel.invoke(activity);
        foreground.setBoolean(activity, true);
        finish.invoke(activity, 0, 0, started, false);
        assertTrue(available.getBoolean(activity));
        finish.invoke(activity, 1, 0, started, true);
        assertEquals(0, failures.getInt(activity));
    }

    @Test public void snapshotsPrepareSignaturesWithoutSharingMutableRecords() throws Exception {
        ProfileResult source=new ProfileResult();
        source.photos.add(new JSONObject().put("id","photo").put("likes",4));
        ProfileResult snapshot=ProfileSnapshots.copy(source);
        long hash=1125899906842597L;
        for(JSONObject item:snapshot.photos)hash=31L*hash+item.toString().hashCode();
        assertEquals("1:"+Long.toHexString(hash),snapshot.recordSignatures.get(snapshot.photos));
        source.photos.get(0).put("likes",10);
        assertEquals(4,snapshot.photos.get(0).getInt("likes"));
        ProfileResult visible=new ProfileResult();
        ProfileStateMerger.update(visible,snapshot);
        assertEquals(snapshot.recordSignatures.get(snapshot.photos),visible.recordSignatures.get(visible.photos));
    }

    @Test public void pagerKeepsItsHeightAcrossFullAndShortPages() {
        assertEquals(750, ProfileSectionsView.pagerBottomOffset(750, 730, 4, 780));
        assertEquals(750, ProfileSectionsView.pagerBottomOffset(750, 330, 4, 780));
    }

    @Test public void revealsFirstContentAndProgressiveArrivalsWithoutReplayingOnRedraw() {
        assertTrue(ProfileSectionsView.shouldReveal(0, 1, false));
        assertTrue(ProfileSectionsView.shouldReveal(2, 4, true));
        assertFalse(ProfileSectionsView.shouldReveal(2, 4, false));
        assertFalse(ProfileSectionsView.shouldReveal(2, 2, true));
        assertFalse(ProfileSectionsView.shouldReveal(2, 0, true));
        assertFalse(ProfileSectionsView.shouldReveal(0, 0, true));
    }

    @Test public void pagerAccountsForTallerRowsAndSmallScreens() {
        assertEquals(774, ProfileSectionsView.pagerBottomOffset(720, 770, 4, 780));
        assertEquals(680, ProfileSectionsView.pagerBottomOffset(720, 770, 4, 680));
    }

    @Test public void mottoDotsKeepAdjacentMissionsTappableAcrossWindows() {
        int selectable = 101;
        int visible = 7;
        for (int index = 0; index < selectable; index++) {
            int first = MainActivity.firstVisibleMottoDot(index, selectable, visible);
            assertTrue(first >= 0);
            assertTrue(first + visible <= selectable);
            assertTrue(first <= Math.max(0, index - 1));
            assertTrue(first + visible > Math.min(index + 1, selectable - 1));
        }
        assertEquals(0, MainActivity.firstVisibleMottoDot(1, 3, 3));
        assertEquals(0, MainActivity.firstVisibleMottoDot(0, 1, 1));
    }

    @Test public void declaredRoomCountSurvivesProgressiveProfileRendering() throws Exception {
        ProfileResult source = new ProfileResult();
        source.rooms.add(new JSONObject().put("name", "First room"));
        source.roomsTotal = 12;
        ProfileResult snapshot = ProfileSnapshots.forDisplay(source);
        ProfileResult rendered = new ProfileResult();
        assertTrue(ProfileStateMerger.update(rendered, snapshot));
        assertEquals(1, rendered.rooms.size());
        assertEquals(12, rendered.roomsTotal);
    }
}
