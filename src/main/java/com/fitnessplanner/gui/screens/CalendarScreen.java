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
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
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
        add(calendar, BorderLayout.CENTER);

        JPanel lower = new JPanel(new GridLayout(1, 2, 16, 0));
        lower.setOpaque(false);
        lower.setPreferredSize(new Dimension(0, 220));
        lower.add(textCard("Selected date", dayDetails));
        lower.add(textCard("Recent activity", recentSummary));
        add(lower, BorderLayout.SOUTH);
    }

    @Override public Screen getScreen() { return Screen.CALENDAR; }

    @Override public void onShow() {
        sessions = context.getLogService().history();
        renderCalendar();
        renderDay();
        recentSummary.setText(RecentTrainingSummary.from(sessions, LocalDate.now()).description());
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

    private void changeMonth(int offset) {
        month = month.plusMonths(offset);
        selectedDate = month.atDay(1);
        renderCalendar();
        renderDay();
    }

    private void renderCalendar() {
        monthLabel.setText(month.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                + " " + month.getYear() + "     ● = trained");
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
            long count = sessions.stream().filter(s -> s.getDate().equals(date)).count();
            JButton day = new JButton("<html><center>" + dayNumber
                    + (count > 0 ? "<br><font color='#2E7D32'>● " + count + "</font>" : "")
                    + "</center></html>");
            day.setFont(Theme.font(Font.PLAIN, 13));
            day.setBackground(date.equals(selectedDate) ? new java.awt.Color(0xDAEFD8) : Theme.SURFACE);
            day.setOpaque(true);
            day.setBorder(BorderFactory.createLineBorder(date.equals(selectedDate)
                    ? Theme.ACCENT : Theme.BORDER));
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
        StringBuilder detail = new StringBuilder(selectedDate.toString());
        int count = 0;
        for (TrainingSession session : sessions) {
            if (!session.getDate().equals(selectedDate)) continue;
            count++;
            String plan = context.getPlanRepository().findById(session.getPlanId())
                    .map(TrainingPlan::getName).orElse(session.getPlanId());
            detail.append("\n\n").append(plan).append(" (Day ")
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
    }
}
