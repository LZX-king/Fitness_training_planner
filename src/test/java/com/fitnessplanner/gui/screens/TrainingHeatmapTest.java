package com.fitnessplanner.gui.screens;

import org.junit.Test;

import javax.swing.SwingUtilities;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class TrainingHeatmapTest {
    @Test public void aClickedDayShowsItsSessionCountAndSelectsTheDate() throws Exception {
        List<LocalDate> selected = new ArrayList<>();
        SwingUtilities.invokeAndWait(() -> {
            TrainingHeatmap heatmap = new TrainingHeatmap(selected::add);
            heatmap.setSize(900, 218);
            heatmap.setData(2026, Map.of(LocalDate.of(2026, 1, 1), 2L), null);
            BufferedImage image = new BufferedImage(900, 218, BufferedImage.TYPE_INT_ARGB);
            var graphics = image.createGraphics();
            try {
                heatmap.paint(graphics);
            } finally {
                graphics.dispose();
            }
            // January 1, 2026 is Thursday in the first displayed week.
            MouseEvent click = new MouseEvent(heatmap, MouseEvent.MOUSE_CLICKED,
                    System.currentTimeMillis(), 0, 40, 84, 1, false);
            assertTrue(heatmap.getToolTipText(click).contains("2 sessions"));
            heatmap.dispatchEvent(click);
        });
        assertEquals(List.of(LocalDate.of(2026, 1, 1)), selected);
    }
}
