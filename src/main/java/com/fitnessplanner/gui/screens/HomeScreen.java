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
import javax.swing.JComboBox;
import javax.swing.BorderFactory;
import javax.swing.JToggleButton;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.Map;
import java.util.HashMap;
import java.util.HashSet;
import java.util.stream.Collectors;

/**
 * 首页：当前计划、当天动作清单和最近训练记录。
 * <p>
 * 已保存的训练记录会自动勾选对应动作；手动勾选仅用于当前运行中的清单。
 */
public final class HomeScreen extends ScreenPanel {

    private static final long serialVersionUID = 1L;

    private final AppContext context;
    private final JLabel planName = new JLabel();
    private final JLabel planSchedule = new JLabel();
    private final JPanel recentList = new JPanel();
    private final JComboBox<PlanDay> dayBox = new JComboBox<>();
    private final JPanel exerciseList = new JPanel();
    private final JLabel checklistStatus = new JLabel();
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
        left.add(buildRecentCard(), BorderLayout.CENTER);

        JPanel dashboard = new JPanel(new GridLayout(1, 2, 18, 0));
        dashboard.setOpaque(false);
        dashboard.setPreferredSize(new Dimension(0, 740));
        dashboard.add(left);
        dashboard.add(buildChecklistCard());
        JScrollPane scroll = new JScrollPane(dashboard);
        scroll.setBorder(BorderFactory.createEmptyBorder());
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
        refreshRecentActivity(sessions);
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


        planSchedule.setFont(Theme.font(Font.PLAIN, 13));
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
        JPanel heading = new JPanel(new BorderLayout(0, 8));
        heading.setOpaque(false);
        heading.add(sectionTitle("Today's training plan"), BorderLayout.NORTH);
        dayBox.addActionListener(e -> refreshChecklist());
        heading.add(dayBox, BorderLayout.SOUTH);
        card.add(heading, BorderLayout.NORTH);
        exerciseList.setOpaque(false);
        exerciseList.setLayout(new BoxLayout(exerciseList, BoxLayout.Y_AXIS));
        JScrollPane listScroll = new JScrollPane(exerciseList);
        listScroll.setBorder(BorderFactory.createEmptyBorder());
        listScroll.getVerticalScrollBar().setUnitIncrement(16);
        card.add(listScroll, BorderLayout.CENTER);
        checklistStatus.setFont(Theme.font(Font.PLAIN, 12));
        checklistStatus.setForeground(Theme.MUTED);
        card.add(checklistStatus, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildRecentCard() {
        JPanel card = card();
        card.add(sectionTitle("Recent sessions"), BorderLayout.NORTH);
        recentList.setOpaque(false);
        recentList.setLayout(new BoxLayout(recentList, BoxLayout.Y_AXIS));
        JScrollPane scroll = new JScrollPane(recentList);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        card.add(scroll, BorderLayout.CENTER);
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
        int previousDay = dayBox.getSelectedItem() instanceof PlanDay selected
                ? selected.getDayNumber() : 1;
        dayBox.removeAllItems();
        if (currentPlan != null) {
            for (PlanDay day : currentPlan.getDays()) dayBox.addItem(day);
            for (int i = 0; i < dayBox.getItemCount(); i++) {
                if (dayBox.getItemAt(i).getDayNumber() == previousDay) dayBox.setSelectedIndex(i);
            }
        }
        refreshChecklist();
    }

    private void refreshChecklist() {
        exerciseList.removeAll();
        PlanDay day = (PlanDay) dayBox.getSelectedItem();
        if (currentPlan == null || day == null) {
            checklistStatus.setText("Choose a plan to see its exercises.");
            exerciseList.revalidate();
            exerciseList.repaint();
            return;
        }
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
            JPanel row = new JPanel(new BorderLayout(10, 0));
            row.setBackground(done ? new Color(0xEFF8EF) : (index++ % 2 == 0
                    ? Color.WHITE : new Color(0xF4F7FA)));
            row.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(done ? Theme.ACCENT : Theme.BORDER),
                    BorderFactory.createEmptyBorder(8, 10, 8, 10)));
            row.setAlignmentX(LEFT_ALIGNMENT);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
            JToggleButton marker = new JToggleButton(done ? "✓" : "○", done);
            marker.setFont(Theme.font(Font.BOLD, 16));
            marker.setForeground(done ? Theme.ACCENT : Theme.MUTED);
            marker.setEnabled(!recorded.contains(exercise.getExerciseId()));
            marker.setToolTipText(marker.isEnabled() ? "Mark this exercise as completed today"
                    : "Completed in a saved training session");
            marker.addActionListener(e -> {
                Set<String> checked = manualChecks.computeIfAbsent(checkKey, key -> new HashSet<>());
                if (marker.isSelected()) checked.add(exercise.getExerciseId());
                else checked.remove(exercise.getExerciseId());
                refreshChecklist();
            });
            row.add(marker, BorderLayout.WEST);
            JLabel detail = new JLabel("<html><b>" + exercise.getName() + "</b><br>"
                    + exercise.getDosage() + "</html>");
            detail.setFont(Theme.font(Font.PLAIN, 12));
            row.add(detail, BorderLayout.CENTER);
            exerciseList.add(row);
            exerciseList.add(Box.createVerticalStrut(5));
        }
        checklistStatus.setText(completed.size() + " / " + day.getExercises().size()
                + " exercises checked today · Saved sessions are checked automatically.");
        exerciseList.revalidate();
        exerciseList.repaint();
    }

    private void refreshRecentActivity(List<TrainingSession> sessions) {
        recentList.removeAll();
        if (sessions.isEmpty()) {
            recentList.add(body("No sessions yet. Choose a plan and record your first training day."));
            return;
        }
        for (int i = 0; i < sessions.size(); i++) {
            TrainingSession session = sessions.get(i);
            String name = context.getPlanRepository().findById(session.getPlanId())
                    .map(TrainingPlan::getName).orElse(session.getPlanId());
            JButton entry = Theme.secondaryButton(session.getDate() + "  ·  " + name
                    + "  ·  Day " + session.getDayNumber() + "  ·  "
                    + session.getResults().size() + " exercises  →");
            entry.setAlignmentX(LEFT_ALIGNMENT);
            entry.addActionListener(e -> navigator.showHistorySession(session.getSessionId()));
            recentList.add(entry);
            recentList.add(Box.createVerticalStrut(8));
        }
        recentList.revalidate();
        recentList.repaint();
    }
}
