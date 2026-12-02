package com.fitnessplanner.gui.screens;

import org.junit.Test;

import java.net.URISyntaxException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

public class ResourcesScreenLinkTest {
    @Test
    public void acceptsKnownChannelUrlAndRejectsNonYoutubeOrInsecureUrls() throws Exception {
        assertEquals("www.youtube.com", ResourcesScreen.channelUri(
                "https://www.youtube.com/@JeffNippard").getHost());
        assertThrows(IllegalArgumentException.class,
                () -> ResourcesScreen.channelUri("https://example.com/watch"));
        assertThrows(IllegalArgumentException.class,
                () -> ResourcesScreen.channelUri("http://www.youtube.com/@JeffNippard"));
        assertThrows(URISyntaxException.class,
                () -> ResourcesScreen.channelUri("not a url"));
    }
}
