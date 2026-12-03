package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ReadLimitsTest {

    @Test
    public void messagesAreBounded() {
        assertEquals(ReadLimits.MESSAGES_MAX, ReadLimits.messages(1000));
        assertEquals(20, ReadLimits.messages(20));
        assertEquals(0, ReadLimits.messages(0));
        assertEquals(ReadLimits.MESSAGES_DEFAULT, ReadLimits.messages(-1));
    }

    @Test
    public void searchResultsAreBounded() {
        assertEquals(ReadLimits.SEARCH_MAX, ReadLimits.search(1000));
        assertEquals(10, ReadLimits.search(10));
        assertEquals(0, ReadLimits.search(0));
        assertEquals(ReadLimits.SEARCH_DEFAULT, ReadLimits.search(-5));
    }

    @Test
    public void dialogsAreBounded() {
        assertEquals(ReadLimits.DIALOGS_MAX, ReadLimits.dialogs(1000));
        assertEquals(15, ReadLimits.dialogs(15));
        assertEquals(0, ReadLimits.dialogs(0));
        assertEquals(ReadLimits.DIALOGS_DEFAULT, ReadLimits.dialogs(-10));
    }

    @Test
    public void offsetIsNeverNegative() {
        assertEquals(0, ReadLimits.offset(-1));
        assertEquals(0, ReadLimits.offset(0));
        assertEquals(25, ReadLimits.offset(25));
    }
}
