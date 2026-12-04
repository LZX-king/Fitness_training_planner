package com.fitnessplanner.gui.screens;

import com.fitnessplanner.gui.AppContext;
import com.fitnessplanner.gui.ScreenNavigator;
import com.fitnessplanner.gui.Theme;
import com.fitnessplanner.model.SelectedPlan;
import com.fitnessplanner.model.PlanDay;
import com.fitnessplanner.model.Exercise;
import com.fitnessplanner.model.TrainingPlan;
import com.fitnessplanner.model.TrainingSession;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.BorderFactory;
import javax.swing.SwingUtilities;
import javax.swing.Scrollable;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.Map;
import java.util.HashMap;
import java.util.HashSet;
import java.util.stream.Collectors;

/**
 * 首页：当前计划、训练量概览和当天动作清单。
 * <p>
 * 已保存的训练记录会自动勾选对应动作；手动勾选仅用于当前运行中的清单。
 */
public final class HomeScreen extends ScreenPanel {

    private static final long serialVersionUID = 1L;

    private final AppContext context;
    private final JLabel planName = new JLabel();
    private final JLabel planSchedule = new JLabel();
    private final JLabel totalSessions = new JLabel();
    private final JLabel streakLabel = new JLabel();
    private final JLabel weeklyProgress = new JLabel();
    private final SegmentedProgressBar weeklyBar = new SegmentedProgressBar();
    private final JPanel dayChoices = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
    private final JPanel exerciseList = new WidthTrackingPanel();
    private final JLabel checklistStatus = new JLabel();
    private final SegmentedProgressBar checklistBar = new SegmentedProgressBar();
    private final JButton recordDayButton = Theme.primaryButton("Record this training day  →");
    private JScrollPane exerciseScroll;
    private int selectedDayNumber = 1;
    private TrainingPlan currentPlan;
    private List<TrainingSession> sessions = List.of();
    private final Map<String, Set<String>> manualChecks = new HashMap<>();

    public HomeScreen(AppContext context, ScreenNavigator navigator) {
        super(navigator);
        this.context = context;

        addHeader("Home", "");

        JPanel left = new JPanel(new BorderLayout(0, 18));
        left.setOpaque(false);
        JPanel planCard = buildPlanCard();
        planCard.setPreferredSize(new Dimension(0, 270));
        left.add(planCard, BorderLayout.NORTH);
        left.add(buildActivityCard(), BorderLayout.CENTER);

        JPanel dashboard = new JPanel();
        dashboard.setLayout(new GridLayout(1, 2, 18, 0));
        dashboard.setOpaque(false);
        dashboard.setPreferredSize(new Dimension(0, 700));
        dashboard.add(left);
        dashboard.add(buildChecklistCard());
        JPanel page = new WidthTrackingPanel();
        page.setLayout(new BorderLayout());
        page.setOpaque(false);
        page.add(dashboard, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(page);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        add(scroll, BorderLayout.CENTER);
    }

    @Override
    public Screen getScreen() {
        return Screen.HOME;
    }

    @Override
    public void onShow() {
        sessions = context.getLogService().history();
        refreshPlanCard();
        refreshDays();
        refreshActivityCard();
    }

    private JPanel buildPlanCard() {
        JPanel card = card();
        card.add(sectionTitle("Your current plan"), BorderLayout.NORTH);

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));

        planName.setFont(Theme.font(Font.BOLD, 19));
        planName.setForeground(Theme.TEXT);
        planName.setAlignmentX(LEFT_ALIGNMENT);


        planSchedule.setFont(Theme.body());
        planSchedule.setForeground(Theme.MUTED);
        planSchedule.setAlignmentX(LEFT_ALIGNMENT);

        info.add(planName);
        info.add(Box.createVerticalStrut(6));
        info.add(planSchedule);
        card.add(info, BorderLayout.CENTER);

        JButton choose = Theme.secondaryButton("View my plans");
        choose.addActionListener(e -> navigator.showScreen(Screen.PLAN));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actions.setOpaque(false);
        actions.add(choose);
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildChecklistCard() {
        JPanel card = card();
        JPanel heading = new JPanel(new BorderLayout(0, 12));
        heading.setOpaque(false);
        heading.add(sectionTitle("Today's training plan"), BorderLayout.NORTH);
        dayChoices.setOpaque(false);
        heading.add(dayChoices, BorderLayout.SOUTH);
        card.add(heading, BorderLayout.NORTH);
        exerciseList.setOpaque(false);
        exerciseList.setLayout(new BoxLayout(exerciseList, BoxLayout.Y_AXIS));
        exerciseScroll = new JScrollPane(exerciseList);
        exerciseScroll.setBorder(BorderFactory.createEmptyBorder());
        exerciseScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        exerciseScroll.getViewport().setBackground(Theme.SURFACE);
        exerciseScroll.getVerticalScrollBar().setUnitIncrement(16);
        card.add(exerciseScroll, BorderLayout.CENTER);
        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        checklistStatus.setFont(Theme.font(Font.BOLD, 13));
        checklistStatus.setForeground(Theme.TEXT);
        checklistStatus.setAlignmentX(LEFT_ALIGNMENT);
        checklistBar.setAlignmentX(LEFT_ALIGNMENT);
        footer.add(checklistStatus);
        footer.add(Box.createVerticalStrut(10));
        footer.add(checklistBar);
        footer.add(Box.createVerticalStrut(14));
        recordDayButton.addActionListener(e -> navigator.showLogDay(selectedDayNumber));
        JPanel actionRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actionRow.setOpaque(false);
        actionRow.add(recordDayButton);
        actionRow.setAlignmentX(LEFT_ALIGNMENT);
        footer.add(actionRow);
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildActivityCard() {
        JPanel card = card();
        card.add(sectionTitle("Training so far"), BorderLayout.NORTH);
        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        totalSessions.setFont(Theme.font(Font.BOLD, 34));
        totalSessions.setForeground(Theme.ACCENT);
        totalSessions.setAlignmentX(LEFT_ALIGNMENT);
        JLabel caption = body("Sessions recorded overall");
        caption.setAlignmentX(LEFT_ALIGNMENT);
        streakLabel.setFont(Theme.body());
        streakLabel.setForeground(Theme.ACCENT);
        streakLabel.setAlignmentX(LEFT_ALIGNMENT);
        weeklyProgress.setFont(Theme.body());
        weeklyProgress.setForeground(Theme.MUTED);
        weeklyProgress.setAlignmentX(LEFT_ALIGNMENT);
        weeklyBar.setAlignmentX(LEFT_ALIGNMENT);
        info.add(totalSessions);
        info.add(Box.createVerticalStrut(4));
        info.add(caption);
        info.add(Box.createVerticalStrut(4));
        info.add(streakLabel);
        info.add(Box.createVerticalStrut(10));
        info.add(weeklyProgress);
        info.add(Box.createVerticalStrut(14));
        info.add(weeklyBar);
        card.add(info, BorderLayout.CENTER);
        JButton record = Theme.secondaryButton("Choose another training day");
        record.addActionListener(e -> navigator.showScreen(Screen.LOG));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actions.setOpaque(false);
        actions.add(record);
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private void refreshPlanCard() {
        Optional<SelectedPlan> selection = context.getSelectionStore().load();
        if (selection.isPresent()) {
            planName.setText(selection.get().getPlanName());
            currentPlan = context.getPlanRepository().findById(selection.get().getPlanId()).orElse(null);
            planSchedule.setText(Optional.ofNullable(currentPlan)
                    .map(plan -> plan.getDaysPerWeek() + " days/week  |  "
                            + plan.getMinutes() + " minutes/session  |  " + plan.getSetting())
                    .orElse("Plan details unavailable; choose another plan."));
        } else {
            currentPlan = null;
            planName.setText("No plan selected yet");
            planSchedule.setText("Choose a plan to see its training days.");
        }
    }

    private void refreshDays() {
        if (currentPlan == null || currentPlan.getDays().stream()
                .noneMatch(day -> day.getDayNumber() == selectedDayNumber)) selectedDayNumber = 1;
        refreshDayChoices();
        refreshChecklist();
    }

    private void refreshDayChoices() {
        dayChoices.removeAll();
        if (currentPlan != null) {
            for (PlanDay day : currentPlan.getDays()) {
                int number = day.getDayNumber();
                JButton choice = number == selectedDayNumber
                        ? Theme.primaryButton("Day " + number) : Theme.secondaryButton("Day " + number);
                choice.setToolTipText(day.getTitle());
                choice.addActionListener(e -> {
                    selectedDayNumber = number;
                    refreshDayChoices();
                    refreshChecklist();
                    SwingUtilities.invokeLater(() -> exerciseScroll.getVerticalScrollBar().setValue(0));
                });
                dayChoices.add(choice);
            }
        }
        dayChoices.revalidate();
        dayChoices.repaint();
    }

    private void refreshChecklist() {
        int scrollPosition = exerciseScroll.getVerticalScrollBar().getValue();
        exerciseList.removeAll();
        PlanDay day = currentPlan == null ? null : currentPlan.getDays().stream()
                .filter(candidate -> candidate.getDayNumber() == selectedDayNumber)
                .findFirst().orElse(null);
        if (currentPlan == null || day == null) {
            checklistStatus.setText("Choose a plan to see its exercises.");
            checklistBar.setProgress(0, 0);
            recordDayButton.setEnabled(false);
            exerciseList.revalidate();
            exerciseList.repaint();
            return;
        }
        recordDayButton.setEnabled(true);
        Set<String> recorded = sessions.stream()
                .filter(s -> s.getPlanId().equals(currentPlan.getId())
                        && s.getDayNumber() == day.getDayNumber()
                        && s.getDate().equals(LocalDate.now()))
                .flatMap(s -> s.getResults().stream())
                .map(result -> result.getExerciseId()).collect(Collectors.toCollection(HashSet::new));
        String checkKey = currentPlan.getId() + ":" + day.getDayNumber() + ":" + LocalDate.now();
        Set<String> completed = new HashSet<>(recorded);
        completed.addAll(manualChecks.getOrDefault(checkKey, Set.of()));
        int index = 0;
        for (Exercise exercise : day.getExercises()) {
            boolean done = completed.contains(exercise.getExerciseId());
            boolean saved = recorded.contains(exercise.getExerciseId());
            JPanel row = new JPanel(new BorderLayout(12, 0));
            row.setBackground(done ? new Color(0xEFF8EF) : Theme.SURFACE);
            row.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(done ? Theme.ACCENT : Theme.BORDER),
                    BorderFactory.createEmptyBorder(10, 12, 10, 12)));
            row.setAlignmentX(LEFT_ALIGNMENT);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
            JLabel number = new JLabel(String.format("%02d", ++index));
            number.setFont(Theme.font(Font.BOLD, 17));
            number.setForeground(done ? Theme.ACCENT : Theme.MUTED);
            number.setPreferredSize(new Dimension(34, 30));
            row.add(number, BorderLayout.WEST);
            JButton marker = done ? Theme.secondaryButton(saved ? "Recorded ✓" : "Done ✓")
                    : Theme.secondaryButton("Mark done");
            marker.setEnabled(!saved);
            marker.setToolTipText(saved ? "Saved in a training session"
                    : "Temporary checklist only; use Record to save actual sets and reps");
            marker.addActionListener(e -> {
                Set<String> checked = manualChecks.computeIfAbsent(checkKey, key -> new HashSet<>());
                if (!done) checked.add(exercise.getExerciseId());
                else checked.remove(exercise.getExerciseId());
                navigator.syncHomeChecklist(currentPlan.getId(), day.getDayNumber(), Set.copyOf(checked));
                refreshChecklist();
            });
            JPanel detail = new JPanel(new BorderLayout(0, 2));
            detail.setOpaque(false);
            JTextArea name = new JTextArea(exercise.getName());
            name.setEditable(false);
            name.setOpaque(false);
            name.setLineWrap(true);
            name.setWrapStyleWord(true);
            name.setFont(Theme.font(Font.BOLD, 13));
            detail.add(name, BorderLayout.NORTH);
            JTextArea dosage = new JTextArea(exercise.getDosage());
            dosage.setEditable(false);
            dosage.setOpaque(false);
            dosage.setLineWrap(true);
            dosage.setWrapStyleWord(true);
            dosage.setFont(Theme.small());
            detail.add(dosage, BorderLayout.CENTER);
            detail.setMinimumSize(new Dimension(0, 0));
            detail.setPreferredSize(new Dimension(100, 42));
            row.add(detail, BorderLayout.CENTER);
            row.add(marker, BorderLayout.EAST);
            exerciseList.add(row);
            exerciseList.add(Box.createVerticalStrut(8));
        }
        checklistStatus.setText(day.getTitle() + "   ·   " + completed.size() + " of "
                + day.getExercises().size() + " exercises done");
        checklistBar.setProgress(completed.size(), day.getExercises().size());
        exerciseList.revalidate();
        exerciseList.repaint();
        SwingUtilities.invokeLater(() -> exerciseScroll.getVerticalScrollBar().setValue(scrollPosition));
    }

    private void refreshActivityCard() {
        totalSessions.setText(String.valueOf(sessions.size()));
        streakLabel.setText(streakText());
        if (currentPlan == null) {
            weeklyProgress.setText("Choose a plan to track this week's training days.");
            weeklyBar.setProgress(0, 0);
            return;
        }
        Optional<TrainingSession> currentPlanSession = sessions.stream()
                .filter(session -> session.getPlanId().equals(currentPlan.getId()))
                .findFirst();
        int completedDays = currentPlanSession.map(session -> context.getFeedbackService()
                .summarizeWeek(session, sessions, currentPlan.getDaysPerWeek(), LocalDate.now())
                .completedDays()).orElse(0);
        weeklyProgress.setText("This week: " + completedDays + " / "
                + currentPlan.getDaysPerWeek() + " training days");
        weeklyBar.setProgress(completedDays, currentPlan.getDaysPerWeek());
    }

    private String streakText() {
        int streak = currentStreak();
        if (streak == 0) return "Train today to start a streak";
        return "Current streak: " + streak + (streak == 1 ? " day" : " days");
    }

    private int currentStreak() {
        Set<LocalDate> days = sessions.stream()
                .map(TrainingSession::getDate).collect(Collectors.toSet());
        LocalDate cursor = LocalDate.now();
        if (!days.contains(cursor)) cursor = cursor.minusDays(1);
        int streak = 0;
        while (days.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    private static final class WidthTrackingPanel extends JPanel implements Scrollable {
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 18;
        }
        @Override public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(18, visibleRect.height - 18);
        }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }
}
