package com.fitnessplanner.gui.screens;

import com.fitnessplanner.gui.Theme;

import javax.swing.JComponent;
import javax.swing.ToolTipManager;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Year;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/** One square per day, arranged in week columns like a contribution graph. */
final class TrainingHeatmap extends JComponent {
    private static final int LEFT = 38;
    private static final int TOP = 34;
    private static final int GAP = 3;
    private static final Color[] LEVELS = {
            new Color(0xEBEEF1), new Color(0xB7DDB2),
            new Color(0x70B96C), new Color(0x2E7D32), new Color(0x1D5B23)};

    private final Consumer<LocalDate> onSelect;
    private final Consumer<LocalDate> onPreview;
    private Map<LocalDate, Long> counts = Map.of();
    private int year = Year.now().getValue();
    private LocalDate selectedDate = LocalDate.now();
    private LocalDate hoveredDate;

    TrainingHeatmap(Consumer<LocalDate> onSelect, Consumer<LocalDate> onPreview) {
        this.onSelect = onSelect;
        this.onPreview = onPreview;
        setPreferredSize(new Dimension(760, 260));
        setToolTipText(" ");
        ToolTipManager.sharedInstance().registerComponent(this);
        addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent event) {
                LocalDate date = dateAt(event.getX(), event.getY());
                if (date != null) onSelect.accept(date);
            }
            @Override public void mouseExited(MouseEvent event) { preview(null); }
        });
        addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent event) {
                preview(dateAt(event.getX(), event.getY()));
            }
        });
    }

    void setData(int year, Map<LocalDate, Long> counts, LocalDate selectedDate) {
        this.year = year;
        this.counts = new HashMap<>(counts);
        this.selectedDate = selectedDate;
        repaint();
    }

    static Color levelColor(int level) {
        return LEVELS[Math.max(0, Math.min(level, LEVELS.length - 1))];
    }

    private void preview(LocalDate date) {
        if (java.util.Objects.equals(hoveredDate, date)) return;
        hoveredDate = date;
        onPreview.accept(date);
        repaint();
    }

    @Override public String getToolTipText(MouseEvent event) {
        LocalDate date = dateAt(event.getX(), event.getY());
        if (date == null) return null;
        long count = counts.getOrDefault(date, 0L);
        return date + " · " + count + (count == 1 ? " session" : " sessions");
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setFont(Theme.font(Font.PLAIN, 11));
            FontMetrics metrics = g.getFontMetrics();
            g.setColor(Theme.MUTED);
            String[] weekdays = {"Mon", "", "Wed", "", "Fri", "", "Sun"};
            for (int row = 0; row < 7; row++) {
                g.drawString(weekdays[row], 0, cellY(row) + cellSize() - 2);
            }
            LocalDate first = firstVisibleDate();
            LocalDate last = lastVisibleDate();
            String previousMonth = "";
            for (LocalDate date = first; !date.isAfter(last); date = date.plusDays(1)) {
                int column = weekIndex(date);
                int x = cellX(column);
                if (date.getYear() == year && date.getDayOfMonth() <= 7
                        && !date.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
                        .equals(previousMonth)) {
                    previousMonth = date.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
                    if (x + metrics.stringWidth(previousMonth) <= getWidth()) {
                        g.setColor(Theme.MUTED);
                        g.drawString(previousMonth, x, 19);
                    }
                }
                if (date.getYear() != year) continue;
                Rectangle cell = cellBounds(date);
                long count = counts.getOrDefault(date, 0L);
                g.setColor(levelColor((int) Math.min(count, LEVELS.length - 1)));
                g.fillRoundRect(cell.x, cell.y, cell.width, cell.height, 3, 3);
                if (date.equals(hoveredDate) || date.equals(selectedDate)
                        || date.equals(LocalDate.now())) {
                    g.setColor(date.equals(hoveredDate) ? Theme.TEXT
                            : date.equals(selectedDate) ? Theme.ACCENT : Theme.MUTED);
                    g.drawRoundRect(cell.x, cell.y, cell.width - 1, cell.height - 1, 3, 3);
                }
            }
        } finally {
            g.dispose();
        }
    }

    private LocalDate dateAt(int x, int y) {
        if (x < LEFT || y < TOP) return null;
        int step = cellSize() + GAP;
        int column = (x - LEFT) / step;
        int row = (y - TOP) / step;
        if (row < 0 || row > 6 || column < 0 || column >= weekCount()) return null;
        LocalDate date = firstVisibleDate().plusDays(column * 7L + row);
        return date.getYear() == year && cellBounds(date).contains(x, y) ? date : null;
    }

    private Rectangle cellBounds(LocalDate date) {
        return new Rectangle(cellX(weekIndex(date)), cellY(date.getDayOfWeek().getValue() - 1),
                cellSize(), cellSize());
    }

    private int cellX(int column) { return LEFT + column * (cellSize() + GAP); }
    private int cellY(int row) { return TOP + row * (cellSize() + GAP); }
    private int cellSize() {
        return Math.max(8, Math.min(30, Math.min(
                (getWidth() - LEFT - 12) / weekCount() - GAP,
                (getHeight() - TOP - 8) / 7 - GAP)));
    }
    private int weekIndex(LocalDate date) {
        return (int) java.time.temporal.ChronoUnit.WEEKS.between(firstVisibleDate(),
                date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)));
    }
    private int weekCount() {
        return (int) java.time.temporal.ChronoUnit.WEEKS.between(firstVisibleDate(),
                lastVisibleDate().plusDays(1));
    }
    private LocalDate firstVisibleDate() {
        return LocalDate.of(year, 1, 1).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }
    private LocalDate lastVisibleDate() {
        return LocalDate.of(year, 12, 31).with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
    }
}
