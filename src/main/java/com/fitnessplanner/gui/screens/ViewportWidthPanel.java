package com.fitnessplanner.gui.screens;

import javax.swing.JPanel;
import javax.swing.Scrollable;
import java.awt.Dimension;
import java.awt.Rectangle;

/** Keeps a vertically scrolling page fitted to the viewport width. */
final class ViewportWidthPanel extends JPanel implements Scrollable {
    private boolean fillViewportHeight;

    void setFillViewportHeight(boolean fillViewportHeight) {
        this.fillViewportHeight = fillViewportHeight;
    }
    @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
    @Override public int getScrollableUnitIncrement(Rectangle rect, int orientation, int direction) { return 18; }
    @Override public int getScrollableBlockIncrement(Rectangle rect, int orientation, int direction) { return rect.height - 18; }
    @Override public boolean getScrollableTracksViewportWidth() { return true; }
    @Override public boolean getScrollableTracksViewportHeight() {
        return fillViewportHeight && getParent() != null
                && getPreferredSize().height <= getParent().getHeight();
    }
}
