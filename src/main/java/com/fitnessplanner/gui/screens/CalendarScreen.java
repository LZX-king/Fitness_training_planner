package com.fitnessplanner.gui.screens;

import com.fitnessplanner.gui.AppContext;
import com.fitnessplanner.gui.ScreenNavigator;
import com.fitnessplanner.gui.Theme;
import com.fitnessplanner.model.TrainingPlan;
import com.fitnessplanner.model.TrainingSession;
import com.fitnessplanner.service.RecentTrainingSummary;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.Map;
import java.util.stream.Collectors;
import java.time.LocalDate;
import java.util.List;

/** Year heatmap of all saved training sessions, regardless of current plan. */
public final class CalendarScreen extends ScreenPanel {
    private static final long serialVersionUID = 1L;
    private final AppContext context;
    private final JLabel yearLabel = sectionTitle("");
    private final TrainingHeatmap heatmap = new TrainingHeatmap(this::selectDate, this::previewDate);
    private final JPanel dayDetails = new JPanel();
    private final JTextArea recentSummary = new JTextArea();
    private final WeeklyActivityChart weeklyChart = new WeeklyActivityChart();
    private final JLabel trainingDaysMetric = metricLabel();
    private final JLabel sessionsMetric = metricLabel();
    private final JLabel plansMetric = metricLabel();
    private JScrollPane pageScroll;
    private int year = LocalDate.now().getYear();
    private LocalDate selectedDate = LocalDate.now();
    private LocalDate hoveredDate;
    private List<TrainingSession> sessions = List.of();

    public CalendarScreen(AppContext context, ScreenNavigator navigator) {
        super(navigator);
        this.context = context;
        addHeader("Training Calendar", "Your training activity across all plans.");

        JPanel calendar = card();
        JPanel controls = new JPanel(new BorderLayout());
        controls.setOpaque(false);
        JPanel navigation = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        navigation.setOpaque(false);
        JButton previous = Theme.secondaryButton("Previous year");
        JButton next = Theme.secondaryButton("Next year");
        previous.addActionListener(e -> changeYear(-1));
        next.addActionListener(e -> changeYear(1));
        navigation.add(previous);
        navigation.add(next);
        controls.add(yearLabel, BorderLayout.WEST);
        controls.add(navigation, BorderLayout.EAST);
        calendar.add(controls, BorderLayout.NORTH);
        calendar.add(heatmap, BorderLayout.CENTER);
        JPanel legend = new JPanel();
        legend.setLayout(new BoxLayout(legend, BoxLayout.X_AXIS));
        legend.setOpaque(false);
        legend.add(body("Fewer sessions"));
        legend.add(Box.createHorizontalStrut(6));
        for (int level = 0; level < 5; level++) {
            legend.add(new LegendSwatch(TrainingHeatmap.levelColor(level)));
            if (level < 4) legend.add(Box.createHorizontalStrut(3));
        }
        legend.add(Box.createHorizontalStrut(6));
        legend.add(body("More sessions · hover to preview, click to keep a date"));
        calendar.add(legend, BorderLayout.SOUTH);
        calendar.setPreferredSize(new Dimension(0, 340));

        JPanel lower = new JPanel(new GridLayout(1, 2, 16, 0));
        lower.setOpaque(false);
        lower.setPreferredSize(new Dimension(0, 360));
        JPanel selectedCard = card();
        selectedCard.add(sectionTitle("Selected date"), BorderLayout.NORTH);
        dayDetails.setOpaque(false);
        dayDetails.setLayout(new BoxLayout(dayDetails, BoxLayout.Y_AXIS));
        JScrollPane dayScroll = new JScrollPane(dayDetails);
        dayScroll.setBorder(BorderFactory.createEmptyBorder());
        dayScroll.getVerticalScrollBar().setUnitIncrement(16);
        selectedCard.add(dayScroll, BorderLayout.CENTER);
        lower.add(selectedCard);
        lower.add(summaryCard());
        ViewportWidthPanel page = new ViewportWidthPanel();
        page.setFillViewportHeight(true);
        page.setLayout(new BorderLayout(0, 16));
        page.setOpaque(false);
        page.add(calendar, BorderLayout.NORTH);
        page.add(lower, BorderLayout.CENTER);
        pageScroll = new JScrollPane(page);
        pageScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        pageScroll.setBorder(BorderFactory.createEmptyBorder());
        pageScroll.getVerticalScrollBar().setUnitIncrement(18);
        pageScroll.getViewport().addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent event) {
                int available = pageScroll.getViewport().getHeight();
                int desired = Math.max(340, Math.min(470, available * 42 / 100));
                if (calendar.getPreferredSize().height != desired) {
                    calendar.setPreferredSize(new Dimension(0, desired));
                    page.revalidate();
                }
            }
        });
        add(pageScroll, BorderLayout.CENTER);
    }

    @Override public Screen getScreen() { return Screen.CALENDAR; }

    @Override public void onShow() {
        sessions = context.getLogService().history();
        renderCalendar();
        renderDay();
        RecentTrainingSummary summary = RecentTrainingSummary.from(sessions, LocalDate.now());
        trainingDaysMetric.setText("<html><b>" + summary.trainingDays() + "</b><br>"
                + plural(summary.trainingDays(), "training day", "training days") + "</html>");
        sessionsMetric.setText("<html><b>" + summary.sessions() + "</b><br>"
                + plural(summary.sessions(), "session", "sessions") + "</html>");
        plansMetric.setText("<html><b>" + summary.planCount() + "</b><br>"
                + plural(summary.planCount(), "plan", "plans") + "</html>");
        recentSummary.setText(summary.comparisonText());
        weeklyChart.setSessions(sessions, LocalDate.now());
        scrollToTop();
    }

    private JPanel textCard(String title, JTextArea area) {
        JPanel panel = card();
        panel.add(sectionTitle(title), BorderLayout.NORTH);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(Theme.font(Font.PLAIN, 13));
        area.setForeground(Theme.TEXT);
        area.setBackground(Theme.SURFACE);
        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private static String plural(int count, String singular, String pluralForm) {
        return count == 1 ? singular : pluralForm;
    }

    private static JLabel metricLabel() {
        JLabel label = new JLabel();
        label.setFont(Theme.font(Font.PLAIN, 14));
        label.setForeground(Theme.ACCENT);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        label.setOpaque(true);
        label.setBackground(new java.awt.Color(0xF1F8F1));
        label.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        return label;
    }

    private JPanel summaryCard() {
        JPanel panel = card();
        panel.add(sectionTitle("Recent activity · last 30 days ending today"), BorderLayout.NORTH);
        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setOpaque(false);
        JPanel metrics = new JPanel(new GridLayout(1, 3, 8, 0));
        metrics.setOpaque(false);
        metrics.add(trainingDaysMetric);
        metrics.add(sessionsMetric);
        metrics.add(plansMetric);
        content.add(metrics, BorderLayout.NORTH);
        recentSummary.setEditable(false);
        recentSummary.setLineWrap(true);
        recentSummary.setWrapStyleWord(true);
        recentSummary.setRows(2);
        recentSummary.setFont(Theme.font(Font.PLAIN, 13));
        recentSummary.setBackground(Theme.SURFACE);
        JPanel lower = new JPanel(new BorderLayout(0, 10));
        lower.setOpaque(false);
        lower.add(recentSummary, BorderLayout.NORTH);
        lower.add(weeklyChart, BorderLayout.CENTER);
        content.add(lower, BorderLayout.CENTER);
        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    private void changeYear(int offset) {
        year += offset;
        hoveredDate = null;
        selectedDate = sessions.stream().map(TrainingSession::getDate)
                .filter(date -> date.getYear() == year)
                .max(LocalDate::compareTo).orElse(LocalDate.of(year, 1, 1));
        renderCalendar();
        renderDay();
        scrollToTop();
    }

    private void scrollToTop() {
        SwingUtilities.invokeLater(() -> pageScroll.getVerticalScrollBar().setValue(0));
    }

    private void renderCalendar() {
        yearLabel.setText(year + " · " + sessions.stream()
                .filter(session -> session.getDate().getYear() == year).count() + " saved sessions");
        Map<LocalDate, Long> counts = sessions.stream()
                .filter(session -> session.getDate().getYear() == year)
                .collect(Collectors.groupingBy(TrainingSession::getDate, Collectors.counting()));
        heatmap.setData(year, counts, selectedDate);
    }

    private void selectDate(LocalDate date) {
        selectedDate = date;
        hoveredDate = null;
        renderCalendar();
        renderDay();
    }

    private void previewDate(LocalDate date) {
        hoveredDate = date;
        renderDay();
    }

    private void renderDay() {
        dayDetails.removeAll();
        LocalDate date = hoveredDate != null ? hoveredDate : selectedDate;
        List<TrainingSession> onDate = sessions.stream()
                .filter(session -> session.getDate().equals(date)).toList();
        JLabel heading = sectionTitle(date + (hoveredDate != null ? " · Preview" : "")
                + " · " + onDate.size()
                + (onDate.size() == 1 ? " session" : " sessions"));
        heading.setAlignmentX(LEFT_ALIGNMENT);
        dayDetails.add(heading);
        dayDetails.add(Box.createVerticalStrut(10));
        if (onDate.isEmpty()) {
            JLabel empty = body("No training recorded on this date.");
            empty.setAlignmentX(LEFT_ALIGNMENT);
            dayDetails.add(empty);
        }
        for (TrainingSession session : onDate) {
            String plan = context.getPlanRepository().findById(session.getPlanId())
                    .map(TrainingPlan::getName).orElse(session.getPlanId());
            int sets = session.getResults().stream().mapToInt(result -> result.getSets().size()).sum();
            JPanel row = new JPanel(new BorderLayout(8, 0));
            row.setBackground(Theme.SURFACE);
            row.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.BORDER),
                    BorderFactory.createEmptyBorder(8, 10, 8, 10)));
            row.setAlignmentX(LEFT_ALIGNMENT);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 66));
            JLabel details = new JLabel("<html><b>" + plan + " · Day " + session.getDayNumber()
                    + "</b><br>" + session.getResults().size() + " exercises · " + sets + " sets</html>");
            row.add(details, BorderLayout.CENTER);
            JButton open = Theme.secondaryButton("View");
            open.addActionListener(e -> navigator.showHistorySession(session.getSessionId()));
            row.add(open, BorderLayout.EAST);
            dayDetails.add(row);
            dayDetails.add(Box.createVerticalStrut(8));
        }
        dayDetails.revalidate();
        dayDetails.repaint();
    }

    /** Fixed-size square that matches the rounded heatmap cells. */
    private static final class LegendSwatch extends JComponent {
        private static final long serialVersionUID = 1L;
        private final Color color;

        LegendSwatch(Color color) {
            this.color = color;
            setPreferredSize(new Dimension(11, 11));
            setMinimumSize(new Dimension(11, 11));
            setMaximumSize(new Dimension(11, 11));
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int size = Math.min(11, Math.min(getWidth(), getHeight()));
                g.setColor(color);
                g.fillRoundRect((getWidth() - size) / 2, (getHeight() - size) / 2,
                        size - 1, size - 1, 3, 3);
            } finally {
                g.dispose();
            }
        }
    }
}
