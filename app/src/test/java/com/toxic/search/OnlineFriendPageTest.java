package com.toxic.search;

import java.util.ArrayList;
import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;

public class OnlineFriendPageTest {
    @Test public void twelveOnlineFriendsHaveOnlyTwoOnLastPage() {
        OnlineFriendPage first = new OnlineFriendPage(12,1,10);
        OnlineFriendPage second = new OnlineFriendPage(12,2,10);
        assertEquals(10,first.end);
        assertEquals(10,second.start);
        assertEquals(12,second.end);
        assertEquals(2,second.end-second.start);
    }

    @Test public void fiftyFourFriendsFillFivePagesBeforeTheLastFour() {
        for (int i=1; i<=6; i++) {
            OnlineFriendPage grid = new OnlineFriendPage(54,i,10);
            assertEquals(i==6 ? 4 : 10, grid.end-grid.start);
            assertEquals((i-1)*10, grid.start);
        }
    }

    @Test public void shortLastPageKeepsPagerAtPreviousScreenPosition() {
        OnlineFriendPage last = new OnlineFriendPage(54,6,10);
        int footerBottom = 2 * 136 + 100;
        assertEquals(4,last.end-last.start);
        assertEquals(720,ProfileSectionsView.pagerBottomOffset(720,footerBottom,4,780));
    }

    @Test public void returningToFullPageKeepsNavigationVisible() {
        assertEquals(780,ProfileSectionsView.pagerBottomOffset(720,5*136+100,4,780));
    }

    @Test public void noSkippedOrRepeatedFriends() {
        for (int count=0; count<=1000; count++) {
            int pages=Math.max(1,(count+9)/10), next=0;
            for (int page=1; page<=pages; page++) {
                OnlineFriendPage grid=new OnlineFriendPage(count,page,10);
                assertEquals(pages,grid.pages);
                assertEquals(next,grid.start);
                assertEquals(Math.min(10,count-next),grid.end-grid.start);
                next=grid.end;
            }
            assertEquals(count,next);
        }
    }

    @Test public void fewerOnlineFriendsClampSelection() {
        assertEquals(1,new OnlineFriendPage(10,2,10).page);
        assertEquals(1,new OnlineFriendPage(0,3,10).page);
    }

    @Test public void onlyVisibleChangesRequireCardRebuild() throws Exception {
        ArrayList<JSONObject> users=new ArrayList<>();
        for(int i=0;i<12;i++) users.add(new JSONObject().put("uniqueId","id"+i));
        OnlineFriendPage first=new OnlineFriendPage(12,1,10);
        String previous=first.signature(users,"");
        users.get(10).put("figureString","new");
        assertEquals(previous,first.signature(users,""));
        assertNotEquals(previous,new OnlineFriendPage(12,2,10).signature(users,""));
        users.get(0).put("creationTime","2026-12-01");
        assertNotEquals(previous,first.signature(users,""));
        String dated=first.signature(users,"");
        users.get(0).put("figureString","new");
        assertNotEquals(dated,first.signature(users,""));
    }
}
