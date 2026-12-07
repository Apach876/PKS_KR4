package ru.mirea.datacenter.android;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import ru.mirea.datacenter.android.util.Formatters;

public class TagParserTest {

    @Test
    public void splitsTrimsAndLowercasesTags() {
        assertEquals(Arrays.asList("production", "web"), Formatters.parseTags(" Production , WEB "));
    }

    @Test
    public void removesDuplicatesAndEmptyValues() {
        assertEquals(Arrays.asList("a", "b"), Formatters.parseTags("a,, b;a, "));
        assertEquals(Collections.emptyList(), Formatters.parseTags(""));
        assertEquals(Collections.emptyList(), Formatters.parseTags(null));
    }

    @Test
    public void validatesTagsAndExternalIds() {
        assertTrue(Formatters.isValidTag("db-main"));
        assertFalse(Formatters.isValidTag("bad/tag"));
        assertFalse(Formatters.isValidTag(""));
        assertTrue(Formatters.isValidExternalId("VPS-0001"));
        assertFalse(Formatters.isValidExternalId("VPS 0001"));
    }

    @Test
    public void joinsTagsForDisplay() {
        assertEquals("a, b", Formatters.joinTags(Arrays.asList("a", "b")));
        assertEquals("", Formatters.joinTags(null));
    }
}
