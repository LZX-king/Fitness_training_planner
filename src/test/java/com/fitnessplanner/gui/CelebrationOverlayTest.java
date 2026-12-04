package com.fitnessplanner.gui;

import org.junit.Test;

import javax.swing.SwingUtilities;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CelebrationOverlayTest {
    @Test
    public void showsAcrossWindowAndCanBeDismissed() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CelebrationOverlay overlay = new CelebrationOverlay();
            overlay.setSize(1120, 760);
            assertFalse(overlay.isVisible());
            overlay.showCelebration("First session recorded - the habit starts here.");
            assertTrue(overlay.isVisible());
            BufferedImage frame = new BufferedImage(1120, 760, BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = frame.createGraphics();
            try {
                overlay.paint(graphics);
            } finally {
                graphics.dispose();
            }
            overlay.getActionMap().get("dismiss").actionPerformed(null);
            assertFalse(overlay.isVisible());
        });
    }
}
