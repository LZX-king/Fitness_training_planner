package com.fitnessplanner.gui.screens;

import com.fitnessplanner.gui.AppContext;
import com.fitnessplanner.gui.ScreenNavigator;
import com.fitnessplanner.gui.Theme;
import com.fitnessplanner.model.ExerciseResult;
import com.fitnessplanner.model.SetResult;
import com.fitnessplanner.model.TrainingPlan;
import com.fitnessplanner.model.TrainingSession;
import com.fitnessplanner.service.RecentTrainingSummary;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

/** Month calendar of all saved training sessions, regardless of current plan. */
public final class CalendarScreen extends ScreenPanel {
    private static final long serialVersionUID = 1L;
    private final AppContext context;
    private final JLabel monthLabel = sectionTitle("");
    private final JPanel grid = new JPanel(new GridLayout(7, 7, 5, 5));
    private final JTextArea dayDetails = new JTextArea();
    private final JTextArea recentSummary = new JTextArea();
    private final JLabel trainingDaysMetric = metricLabel();
    private final JLabel sessionsMetric = metricLabel();
    private final JLabel plansMetric = metricLabel();
    private final JComboBox<SessionChoice> daySessions = new JComboBox<>();
    private final JButton viewSession = Theme.secondaryButton("Open in History");
    private JScrollPane pageScroll;
    private YearMonth month = YearMonth.now();
    private LocalDate selectedDate = LocalDate.now();
    private List<TrainingSession> sessions = List.of();

    public CalendarScreen(AppContext context, ScreenNavigator navigator) {
        super(navigator);
        this.context = context;
        addHeader("Training Calendar", "Training days across every plan; choose a date for session details.");

        JPanel calendar = card();
        JPanel controls = new JPanel(new BorderLayout());
        controls.setOpaque(false);
        JPanel navigation = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        navigation.setOpaque(false);
        JButton previous = Theme.secondaryButton("‹");
        JButton next = Theme.secondaryButton("›");
        previous.addActionListener(e -> changeMonth(-1));
        next.addActionListener(e -> changeMonth(1));
        navigation.add(previous);
        navigation.add(next);
        controls.add(monthLabel, BorderLayout.WEST);
        controls.add(navigation, BorderLayout.EAST);
        calendar.add(controls, BorderLayout.NORTH);
        grid.setOpaque(false);
        calendar.add(grid, BorderLayout.CENTER);
        calendar.setPreferredSize(new Dimension(0, 470));

        JPanel lower = new JPanel(new GridLayout(1, 2, 16, 0));
        lower.setOpaque(false);
        lower.setPreferredSize(new Dimension(0, 245));
        JPanel selectedCard = textCard("Selected date", dayDetails);
        JPanel selectedActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        selectedActions.setOpaque(false);
        daySessions.setPreferredSize(new Dimension(165, 30));
        selectedActions.add(daySessions);
        viewSession.setEnabled(false);
        viewSession.addActionListener(e -> {
            SessionChoice choice = (SessionChoice) daySessions.getSelectedItem();
            if (choice != null) navigator.showHistorySession(choice.id());
        });
        selectedActions.add(viewSession);
        daySessions.addActionListener(e -> viewSession.setEnabled(daySessions.getSelectedItem() != null));
        selectedCard.add(selectedActions, BorderLayout.SOUTH);
        lower.add(selectedCard);
        lower.add(summaryCard());
        JPanel page = new JPanel(new BorderLayout(0, 16));
        page.setOpaque(false);
        page.setPreferredSize(new Dimension(800, 731));
        page.add(calendar, BorderLayout.NORTH);
        page.add(lower, BorderLayout.CENTER);
        pageScroll = new JScrollPane(page);
        pageScroll.setBorder(BorderFactory.createEmptyBorder());
        pageScroll.getVerticalScrollBar().setUnitIncrement(18);
        add(pageScroll, BorderLayout.CENTER);
    }

    @Override public Screen getScreen() { return Screen.CALENDAR; }

    @Override public void onShow() {
        sessions = context.getLogService().history();
        renderCalendar();
        renderDay();
        RecentTrainingSummary summary = RecentTrainingSummary.from(sessions, LocalDate.now());
        trainingDaysMetric.setText("<html><b>" + summary.trainingDays() + "</b><br>training days</html>");
        sessionsMetric.setText("<html><b>" + summary.sessions() + "</b><br>sessions</html>");
        plansMetric.setText("<html><b>" + summary.planCount() + "</b><br>plans</html>");
        recentSummary.setText("Compared with the previous 30 days: " + summary.comparisonText());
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

    private static JLabel metricLabel() {
        JLabel label = new JLabel();
        label.setFont(Theme.font(Font.PLAIN, 13));
        label.setForeground(Theme.ACCENT);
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
        recentSummary.setFont(Theme.font(Font.PLAIN, 13));
        recentSummary.setBackground(Theme.SURFACE);
        content.add(recentSummary, BorderLayout.CENTER);
        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    private void changeMonth(int offset) {
        month = month.plusMonths(offset);
        selectedDate = sessions.stream().map(TrainingSession::getDate)
                .filter(date -> YearMonth.from(date).equals(month))
                .max(LocalDate::compareTo).orElse(null);
        renderCalendar();
        renderDay();
        scrollToTop();
    }

    private void scrollToTop() {
        SwingUtilities.invokeLater(() -> pageScroll.getVerticalScrollBar().setValue(0));
    }

    private void renderCalendar() {
        monthLabel.setText(month.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                + " " + month.getYear() + "     ● = training sessions  |  Green border = selected");
        grid.removeAll();
        for (String weekday : new String[]{"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"}) {
            JLabel label = new JLabel(weekday, SwingConstants.CENTER);
            label.setFont(Theme.font(Font.BOLD, 12));
            grid.add(label);
        }
        int firstIndex = month.atDay(1).getDayOfWeek().getValue() - 1;
        for (int slot = 0; slot < 42; slot++) {
            int dayNumber = slot - firstIndex + 1;
            if (dayNumber < 1 || dayNumber > month.lengthOfMonth()) {
                grid.add(new JLabel());
                continue;
            }
            LocalDate date = month.atDay(dayNumber);
            List<TrainingSession> onDate = sessions.stream()
                    .filter(s -> s.getDate().equals(date)).toList();
            int count = onDate.size();
            List<String> planIds = onDate.stream().map(TrainingSession::getPlanId).distinct().toList();
            String marker = planIds.size() == 1 ? planIds.get(0) : planIds.size() + " plans";
            JButton day = new JButton("<html><center>" + dayNumber
                    + (date.equals(LocalDate.now()) ? " today" : "")
                    + (count > 0 ? "<br><font color='#2E7D32'>● " + count
                            + " · " + marker + "</font>" : "")
                    + "</center></html>");
            if (count > 0) day.setToolTipText(count + " sessions from "
                    + String.join(", ", planIds));
            day.setFont(Theme.font(Font.PLAIN, 13));
            day.setBackground(date.equals(selectedDate) ? new java.awt.Color(0xDAEFD8) : Theme.SURFACE);
            day.setOpaque(true);
            day.setBorder(BorderFactory.createLineBorder(date.equals(selectedDate)
                    ? Theme.ACCENT : date.equals(LocalDate.now()) ? Theme.TEXT : Theme.BORDER,
                    date.equals(selectedDate) ? 2 : 1));
            day.addActionListener(e -> {
                selectedDate = date;
                renderCalendar();
                renderDay();
            });
            grid.add(day);
        }
        grid.revalidate();
        grid.repaint();
    }

    private void renderDay() {
        daySessions.removeAllItems();
        if (selectedDate == null) {
            dayDetails.setText("Select a date to see any saved training sessions.");
            viewSession.setEnabled(false);
            return;
        }
        StringBuilder detail = new StringBuilder(selectedDate.toString());
        int count = 0;
        for (TrainingSession session : sessions) {
            if (!session.getDate().equals(selectedDate)) continue;
            count++;
            String plan = context.getPlanRepository().findById(session.getPlanId())
                    .map(TrainingPlan::getName).orElse(session.getPlanId());
            daySessions.addItem(new SessionChoice(session.getSessionId(),
                    count + ". " + plan + " · D" + session.getDayNumber()));
            detail.append("\n\nSession ").append(count).append(": ").append(plan).append(" (Day ")
                    .append(session.getDayNumber()).append(")");
            for (ExerciseResult result : session.getResults()) {
                detail.append("\n• ").append(result.getExerciseName()).append(": ");
                for (int i = 0; i < result.getSets().size(); i++) {
                    if (i > 0) detail.append(", ");
                    SetResult set = result.getSets().get(i);
                    detail.append(set.getActualAmount());
                }
                detail.append(" ").append(result.getUnit());
            }
        }
        if (count == 0) detail.append("\nNo training recorded.");
        dayDetails.setText(detail.toString());
        dayDetails.setCaretPosition(0);
        viewSession.setEnabled(count > 0);
    }

    private record SessionChoice(String id, String label) {
        @Override public String toString() { return label; }
    }
}
