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
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Arrays;
import java.util.List;

/** Sessions saved in each of the four calendar weeks ending with this week. */
final class WeeklyActivityChart extends JComponent {
    private final int[] weeklyCounts = new int[4];
    private final LocalDate[] weekStarts = new LocalDate[4];

    WeeklyActivityChart() {
        setPreferredSize(new Dimension(320, 180));
        setToolTipText("");
    }

    void setSessions(List<TrainingSession> sessions, LocalDate today) {
        LocalDate thisMonday = today.with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
        for (int i = 0; i < weeklyCounts.length; i++) {
            LocalDate start = thisMonday.minusWeeks(3L - i);
            LocalDate end = start.plusDays(6);
            weekStarts[i] = start;
            weeklyCounts[i] = (int) sessions.stream()
                    .filter(session -> !session.getDate().isBefore(start)
                            && !session.getDate().isAfter(end)).count();
        }
        repaint();
    }

    @Override public String getToolTipText(MouseEvent event) {
        if (weekStarts[0] == null) return null;
        int left = 26;
        int slot = Math.max(1, (getWidth() - 52) / 4);
        int index = (event.getX() - left) / slot;
        if (index < 0 || index >= 4) return null;
        int count = weeklyCounts[index];
        return weekStarts[index] + " to " + weekStarts[index].plusDays(6)
                + " · " + count + (count == 1 ? " session" : " sessions");
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int width = getWidth();
            int height = getHeight();
            int top = 42;
            int bottom = height - 35;
            int left = 26;
            int plotWidth = Math.max(1, width - 52);
            int plotHeight = Math.max(1, bottom - top);
            int max = Math.max(1, Arrays.stream(weeklyCounts).max().orElse(0));
            g.setFont(Theme.font(Font.BOLD, 13));
            g.setColor(Theme.TEXT);
            g.drawString("Sessions by week", left, 22);

            // Y-axis gridlines at the halfway point and the ceiling.
            g.setFont(Theme.font(Font.PLAIN, 11));
            for (int step = 1; step <= 2; step++) {
                int value = max * step / 2;
                if (value == 0) continue;
                int y = bottom - value * (plotHeight - 20) / max;
                g.setColor(Theme.BORDER);
                g.drawLine(left, y, width - 26, y);
                g.setColor(Theme.MUTED);
                g.drawString(Integer.toString(value), 4, y + 4);
            }
            g.setColor(Theme.BORDER);
            g.drawLine(left, bottom, width - 26, bottom);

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
