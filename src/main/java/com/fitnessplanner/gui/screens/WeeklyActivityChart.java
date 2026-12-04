package com.fitnessplanner.gui.screens;

import com.fitnessplanner.gui.Theme;
import com.fitnessplanner.model.TrainingSession;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

/** Sessions saved in each of the four calendar weeks ending with this week. */
final class WeeklyActivityChart extends JComponent {
    private final int[] weeklyCounts = new int[4];

    WeeklyActivityChart() {
        setPreferredSize(new Dimension(320, 180));
    }

    void setSessions(List<TrainingSession> sessions, LocalDate today) {
        LocalDate thisMonday = today.with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
        for (int i = 0; i < weeklyCounts.length; i++) {
            LocalDate start = thisMonday.minusWeeks(3L - i);
            LocalDate end = start.plusDays(6);
            weeklyCounts[i] = (int) sessions.stream()
                    .filter(session -> !session.getDate().isBefore(start)
                            && !session.getDate().isAfter(end)).count();
        }
        repaint();
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int width = getWidth();
            int height = getHeight();
            int top = 42;
            int bottom = height - 35;
            int left = 18;
            int plotWidth = Math.max(1, width - 36);
            int plotHeight = Math.max(1, bottom - top);
            int max = Math.max(1, java.util.Arrays.stream(weeklyCounts).max().orElse(0));
            g.setFont(Theme.font(Font.BOLD, 13));
            g.setColor(Theme.TEXT);
            g.drawString("Sessions by week", left, 22);
            g.setColor(Theme.BORDER);
            g.drawLine(left, bottom, width - 18, bottom);
            int slot = plotWidth / 4;
            for (int i = 0; i < 4; i++) {
                int barWidth = Math.max(16, Math.min(72, slot - 24));
                int x = left + i * slot + (slot - barWidth) / 2;
                int barHeight = weeklyCounts[i] == 0 ? 4
                        : Math.max(10, weeklyCounts[i] * (plotHeight - 20) / max);
                g.setColor(weeklyCounts[i] == 0 ? new Color(0xE3E9ED) : Theme.ACCENT);
                g.fillRoundRect(x, bottom - barHeight, barWidth, barHeight, 6, 6);
                g.setColor(Theme.TEXT);
                String count = Integer.toString(weeklyCounts[i]);
                g.drawString(count, x + (barWidth - g.getFontMetrics().stringWidth(count)) / 2,
                        bottom - barHeight - 7);
                g.setColor(Theme.MUTED);
                String label = i == 3 ? "This week" : (3 - i) + " weeks ago";
                g.drawString(label, left + i * slot + (slot - g.getFontMetrics().stringWidth(label)) / 2,
                        height - 10);
            }
        } finally {
            g.dispose();
        }
    }
}
