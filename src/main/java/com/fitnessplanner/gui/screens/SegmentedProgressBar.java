package com.fitnessplanner.gui.screens;

import com.fitnessplanner.gui.Theme;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** A responsive progress strip where each segment represents one day or exercise. */
final class SegmentedProgressBar extends JComponent {
    private static final Color EMPTY = new Color(0xE5E9ED);
    private int completed;
    private int total;

    SegmentedProgressBar() {
        setPreferredSize(new Dimension(120, 16));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 16));
    }

    void setProgress(int completed, int total) {
        this.total = Math.max(0, total);
        this.completed = Math.max(0, Math.min(completed, this.total));
        setToolTipText(this.completed + " of " + this.total + " completed");
        repaint();
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            int height = Math.min(14, getHeight());
            int y = (getHeight() - height) / 2;
            if (total == 0) {
                g.setColor(EMPTY);
                g.fillRoundRect(0, y, getWidth(), height, height, height);
                return;
            }
            int gap = 5;
            int available = Math.max(0, getWidth() - gap * (total - 1));
            for (int index = 0; index < total; index++) {
                int x = index * (available / total + gap)
                        + Math.min(index, available % total);
                int width = available / total + (index < available % total ? 1 : 0);
                g.setColor(index < completed ? Theme.ACCENT : EMPTY);
                g.fillRoundRect(x, y, width, height, height, height);
            }
        } finally {
            g.dispose();
        }
    }
}
