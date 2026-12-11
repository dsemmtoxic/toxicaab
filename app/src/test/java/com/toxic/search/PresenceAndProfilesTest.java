package com.toxic.search;

import org.json.JSONObject;
import org.junit.Test;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import static org.junit.Assert.*;

public final class PresenceAndProfilesTest {
    @Test public void currentPresenceOverridesBothDirectionsWithoutChangingDates() throws Exception {
        for (boolean historical : new boolean[]{true, false}) {
            JSONObject old = new JSONObject().put("uniqueId", "hhbr-test").put("online", historical)
                    .put("removedAt", "2026-09-01");
            JSONObject fresh = new JSONObject().put("uniqueId", "hhbr-test").put("online", !historical);
            ArrayList<JSONObject> records = new ArrayList<>(), current = new ArrayList<>();
            records.add(old); current.add(fresh);
            FriendRecords.applyCurrentPresence(records, current);
            assertEquals(!historical, old.getBoolean("online"));
            assertEquals("2026-09-01", old.getString("removedAt"));
        }
    }

    @Test public void missingPresenceIsUnknown() throws Exception {
        assertEquals(PresenceRepository.State.UNKNOWN, PresenceRepository.readState(new JSONObject()));
        assertEquals(PresenceRepository.State.UNKNOWN, PresenceRepository.readState(new JSONObject().put("error", "temporarily unavailable")));
        assertEquals(PresenceRepository.State.ONLINE, PresenceRepository.readState(new JSONObject().put("isOnline", true)));
        assertEquals(PresenceRepository.State.OFFLINE, PresenceRepository.readState(new JSONObject().put("online", false)));
    }

    @Test public void unrelatedRecordsAreNotOverwritten() throws Exception {
        JSONObject friend = new JSONObject().put("uniqueId", "hhbr-a").put("online", false);
        ArrayList<JSONObject> records = new ArrayList<>(), current = new ArrayList<>();
        records.add(friend);
        current.add(new JSONObject().put("uniqueId", "hhbr-b").put("online", true));
        FriendRecords.applyCurrentPresence(records, current);
        assertFalse(friend.getBoolean("online"));
    }

    @Test public void snapshotDoesNotShareMutableRecords() throws Exception {
        ProfileResult source = new ProfileResult();
        JSONObject record = new JSONObject().put("name", "Before").put("online", true)
                .put("membership", new JSONObject().put("admin", false));
        source.friends.add(record);
        source.dexProfile = new JSONObject().put("identity", record);
        ProfileResult snapshot = ProfileSnapshots.copy(source);
        record.put("name", "After");
        record.getJSONObject("membership").put("admin", true);
        assertEquals("Before", snapshot.friends.get(0).getString("name"));
        assertFalse(snapshot.friends.get(0).getJSONObject("membership").getBoolean("admin"));
        assertEquals("Before", snapshot.dexProfile.getJSONObject("identity").getString("name"));
    }

    @Test public void backgroundUpdatesKeepTheSelectedPage() {
        ProfileResult displayed = new ProfileResult(), incoming = new ProfileResult();
        displayed.friendsTabPage = 7; displayed.friendsTabShowingRemoved = true;
        displayed.friendsTabSelectionTouched = true;
        displayed.badgesTabPage = 3; displayed.hideAchievementBadges = false;
        incoming.name = "Updated"; incoming.friendsTotal = 140;
        ProfileStateMerger.update(displayed, incoming);
        assertEquals("Updated", displayed.name);
        assertEquals(140, displayed.friendsTotal);
        assertEquals(7, displayed.friendsTabPage);
        assertTrue(displayed.friendsTabShowingRemoved);
        assertEquals(3, displayed.badgesTabPage);
        assertFalse(displayed.hideAchievementBadges);
    }

    @Test public void groupIconsUseCodesAndConfirmedOwnership() throws Exception {
        assertEquals(GroupMetadata.OPEN, GroupMetadata.access(new JSONObject().put("type", "NORMAL")));
        assertEquals(GroupMetadata.REQUEST, GroupMetadata.access(new JSONObject().put("type", "EXCLUSIVE")));
        assertEquals(GroupMetadata.CLOSED, GroupMetadata.access(new JSONObject().put("type", "CLOSED")));
        assertEquals(GroupMetadata.UNKNOWN, GroupMetadata.access(new JSONObject()));
        assertEquals(GroupMetadata.MEMBER, GroupMetadata.role(new JSONObject().put("owner", true)));
        assertEquals(GroupMetadata.ADMIN, GroupMetadata.role(new JSONObject().put("membership", new JSONObject().put("isAdmin", true))));
        assertEquals(GroupMetadata.OWNER, GroupMetadata.role(new JSONObject().put(GroupMetadata.OWNER_MARKER, true).put("isAdmin", true)));
    }

    @Test public void delayedSnapshotsDoNotReplaceNewerData() {
        ProfileResult source = new ProfileResult();
        source.name = "First";
        ProfileResult earlier = ProfileSnapshots.copy(source);
        source.name = "Latest";
        ProfileResult later = ProfileSnapshots.copy(source);
        ProfileResult displayed = new ProfileResult();
        assertTrue(ProfileStateMerger.update(displayed, later));
        assertFalse(ProfileStateMerger.update(displayed, earlier));
        assertEquals("Latest", displayed.name);
    }

    @Test public void returningToTheSameProfileNeverMergesACancelledRequestsData() throws Exception {
        ProfileResult displayed = new ProfileResult();
        displayed.uniqueId = "hhbr-a";
        displayed.searchToken = 3;
        displayed.motto = "Current";

        ProfileResult oldRequest = new ProfileResult();
        oldRequest.uniqueId = displayed.uniqueId;
        oldRequest.searchToken = 1;
        oldRequest.motto = "Late data";
        oldRequest.friendsPageVersion = 99;
        oldRequest.friends.add(new JSONObject().put("name", "Old friend"));

        assertFalse(ProfileStateMerger.update(displayed, ProfileSnapshots.forDisplay(oldRequest)));
        assertFalse(ProfileStateMerger.updateFriendsPage(displayed, ProfileSnapshots.friendPage(oldRequest, false), false));
        assertEquals("Current", displayed.motto);
        assertTrue(displayed.friends.isEmpty());
    }

    @Test public void cancellingAProfileDisconnectsItsActiveHttpRequest() throws Exception {
        ProfileTaskScope workers = new ProfileTaskScope(1);
        CountDownLatch reading = new CountDownLatch(1);
        CountDownLatch disconnected = new CountDownLatch(1);
        Semaphore readFinished = new Semaphore(0);
        HttpURLConnection connection = new HttpURLConnection(new URL("https://example.test/profile")) {
            @Override public void connect() {}
            @Override public boolean usingProxy() { return false; }
            @Override public void disconnect() {
                disconnected.countDown();
                readFinished.release();
            }
        };
        try {
            Future<?> old = workers.submit(() -> {
                ProfileTaskScope.trackConnection(connection);
                try {
                    reading.countDown();
                    readFinished.acquireUninterruptibly();
                } finally {
                    ProfileTaskScope.releaseConnection(connection);
                }
                return null;
            });
            assertTrue(reading.await(2, TimeUnit.SECONDS));
            workers.cancelPending();
            assertTrue(old.isCancelled());
            assertTrue(disconnected.await(2, TimeUnit.SECONDS));
            assertEquals("Next profile", workers.submit(() -> "Next profile").get(2, TimeUnit.SECONDS));
        } finally {
            readFinished.release();
            workers.shutdownNow();
        }
    }

    @Test public void friendPageUpdatesLeaveOtherSectionsAndNewerPagesInPlace() throws Exception {
        ProfileResult source = new ProfileResult();
        source.name = "Updated nick";
        source.friends.add(new JSONObject().put("name", "First"));
        source.oldFriends.add(new JSONObject().put("name", "Removed"));
        ProfileResult earlier = ProfileSnapshots.forDisplay(source);
        ProfileResult displayed = new ProfileResult();
        displayed.friendsTabPage = 5;
        displayed.photos.add(new JSONObject().put("id", "photo"));

        source.friendsPageVersion++;
        source.friends.add(new JSONObject().put("name", "Next"));
        source.friendsNextPage = 3;
        ProfileResult page = ProfileSnapshots.friendPage(source, false);
        source.friends.get(1).put("name", "Changed after copy");
        assertTrue(ProfileStateMerger.updateFriendsPage(displayed, page, false));
        assertEquals(1, displayed.photos.size());
        assertEquals(5, displayed.friendsTabPage);

        assertTrue(ProfileStateMerger.update(displayed, earlier));
        assertEquals("Updated nick", displayed.name);
        assertEquals(3, displayed.friendsNextPage);
        assertEquals("Next", displayed.friends.get(1).getString("name"));
        assertEquals("Removed", displayed.oldFriends.get(0).getString("name"));
        assertFalse(ProfileStateMerger.updateFriendsPage(displayed, earlier, false));
    }

    @Test public void serverRetryDelaysAreBounded() {
        assertEquals(90_000L, JsonHttpClient.retryAfterMillis("90", 0));
        assertEquals(300_000L, JsonHttpClient.retryAfterMillis("999999", 0));
        assertEquals(300_000L, JsonHttpClient.retryAfterMillis(String.valueOf(Long.MAX_VALUE), 0));
        assertEquals(1_000L, JsonHttpClient.retryAfterMillis("-20", 0));
        assertEquals(30_000L, JsonHttpClient.retryAfterMillis(null, 0));
    }
}
