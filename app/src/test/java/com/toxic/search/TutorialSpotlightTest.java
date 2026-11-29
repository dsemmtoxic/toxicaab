package com.toxic.search;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class TutorialSpotlightTest {
    @Test public void searchHintStartsJustBelowTheHeaderButton() {
        TutorialSpotlight.CardPosition card = TutorialSpotlight.placeCard(390, 700, 322, 148,
                345, 14, 64, 12, 10);
        assertEquals(56, card.x);
        assertEquals(74, card.y);
        assertEquals(148, card.height);
    }

    @Test public void navigationHintEndsJustAboveTheHighlightedItem() {
        TutorialSpotlight.CardPosition card = TutorialSpotlight.placeCard(390, 700, 322, 148,
                55, 624, 685, 12, 10);
        assertEquals(12, card.x);
        assertEquals(624 - 10, card.y + card.height);
        assertEquals(148, card.height);
    }

    @Test public void largeTextKeepsTheCardInTheRoomierSideOfAShortWindow() {
        TutorialSpotlight.CardPosition card = TutorialSpotlight.placeCard(390, 330, 322, 250,
                180, 110, 150, 12, 10);
        assertEquals(160, card.y);
        assertEquals(330 - 12, card.y + card.height);
    }
}
