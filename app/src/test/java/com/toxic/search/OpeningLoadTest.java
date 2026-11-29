package com.toxic.search;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class OpeningLoadTest {
    @Test public void eachCompletedSourceAdvancesTheBarOnce() {
        OpeningLoad load = new OpeningLoad();
        load.finish(OpeningLoad.Step.APP);
        load.finish(OpeningLoad.Step.SUPPORTERS);
        load.finish(OpeningLoad.Step.SUPPORTERS);
        assertEquals(50, load.percent());
        assertFalse(load.canOpenHome());
        load.finish(OpeningLoad.Step.PHOTOS);
        assertEquals(75, load.percent());
        assertFalse(load.canOpenHome());
        load.finish(OpeningLoad.Step.AVAILABILITY);
        assertEquals(100, load.percent());
        assertTrue(load.canOpenHome());
    }

    @Test public void theDeadlineNeverOpensAnUnpreparedScreen() {
        OpeningLoad load = new OpeningLoad();
        load.reachDeadline();
        assertFalse(load.canOpenHome());
        load.finish(OpeningLoad.Step.APP);
        assertTrue(load.canOpenHome());
        assertEquals(25, load.percent());
    }

    @Test public void restorationWaitsForLocalStateAndScreenRatherThanNetwork() {
        OpeningLoad restore = new OpeningLoad(true);
        restore.finish(OpeningLoad.Step.AVAILABILITY);
        restore.finish(OpeningLoad.Step.SUPPORTERS);
        restore.finish(OpeningLoad.Step.PHOTOS);
        assertEquals(0, restore.percent());
        restore.finish(OpeningLoad.Step.SAVED_STATE);
        assertEquals(50, restore.percent());
        assertFalse(restore.canOpenHome());
        restore.finish(OpeningLoad.Step.APP);
        assertEquals(100, restore.percent());
        assertTrue(restore.canOpenHome());
    }
}
