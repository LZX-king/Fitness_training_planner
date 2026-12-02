package com.fitnessplanner.gui.screens;

import com.fitnessplanner.gui.AppContext;
import com.fitnessplanner.gui.ScreenNavigator;
import com.fitnessplanner.gui.Theme;
import com.fitnessplanner.model.SelectedPlan;
import com.fitnessplanner.model.PlanDay;
import com.fitnessplanner.model.TrainingPlan;
import com.fitnessplanner.model.TrainingSession;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * 首页：当前计划与训练量概览，并给出三个快捷入口。
 * <p>
 * 数据全部来自服务层与存档，界面不做计算以外的业务判断。
 */
public final class HomeScreen extends ScreenPanel {

    private static final long serialVersionUID = 1L;

    private final AppContext context;
    private final JLabel planName = new JLabel();
    private final JLabel planMeta = new JLabel();
    private final JLabel planSchedule = new JLabel();
    private final JLabel nextDayHint = new JLabel();
    private final JButton recordSuggestedButton = Theme.primaryButton("Record suggested day");
    private int suggestedDayNumber = 1;
    private final JLabel totalSessions = new JLabel();
    private final JLabel totalSessionsCaption = new JLabel("Sessions recorded overall");
    private final JLabel weeklyProgress = new JLabel();
    private final JProgressBar weeklyBar = new JProgressBar(0, 100);
    private final JPanel recentList = new JPanel();

    public HomeScreen(AppContext context, ScreenNavigator navigator) {
        super(navigator);
        this.context = context;

        addHeader("Home", "Your current plan and training activity.");

        JPanel cards = new JPanel(new GridLayout(1, 2, 18, 0));
        cards.setOpaque(false);
        cards.setPreferredSize(new Dimension(0, 290));
        cards.add(buildPlanCard());
        cards.add(buildActivityCard());

        JPanel dashboard = new JPanel(new BorderLayout(0, 18));
        dashboard.setOpaque(false);
        dashboard.add(cards, BorderLayout.NORTH);
        dashboard.add(buildRecentCard(), BorderLayout.CENTER);
        add(dashboard, BorderLayout.CENTER);
        add(buildQuickActions(), BorderLayout.SOUTH);
    }

    @Override
    public Screen getScreen() {
        return Screen.HOME;
    }

    @Override
    public void onShow() {
        List<TrainingSession> sessions = context.getLogService().history();
        refreshPlanCard(sessions);
        refreshActivityCard(sessions);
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

        planMeta.setFont(Theme.font(Font.PLAIN, 12));
        planMeta.setForeground(Theme.MUTED);
        planMeta.setAlignmentX(LEFT_ALIGNMENT);

        planSchedule.setFont(Theme.font(Font.PLAIN, 13));
        planSchedule.setForeground(Theme.MUTED);
        planSchedule.setAlignmentX(LEFT_ALIGNMENT);
        nextDayHint.setFont(Theme.font(Font.PLAIN, 13));
        nextDayHint.setForeground(Theme.TEXT);
        nextDayHint.setAlignmentX(LEFT_ALIGNMENT);

        info.add(planName);
        info.add(Box.createVerticalStrut(6));
        info.add(planMeta);
        info.add(Box.createVerticalStrut(14));
        info.add(planSchedule);
        info.add(Box.createVerticalStrut(12));
        info.add(nextDayHint);
        card.add(info, BorderLayout.CENTER);

        JButton choose = Theme.secondaryButton("View my plans");
        choose.addActionListener(e -> navigator.showScreen(Screen.PLAN));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actions.setOpaque(false);
        recordSuggestedButton.addActionListener(e -> navigator.showLogDay(suggestedDayNumber));
        actions.add(recordSuggestedButton);
        actions.add(Box.createHorizontalStrut(8));
        actions.add(choose);
        card.add(actions, BorderLayout.SOUTH);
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

        totalSessionsCaption.setFont(Theme.font(Font.PLAIN, 12));
        totalSessionsCaption.setForeground(Theme.MUTED);
        totalSessionsCaption.setAlignmentX(LEFT_ALIGNMENT);

        weeklyProgress.setFont(Theme.font(Font.PLAIN, 13));
        weeklyProgress.setForeground(Theme.MUTED);
        weeklyProgress.setAlignmentX(LEFT_ALIGNMENT);

        weeklyBar.setStringPainted(false);
        weeklyBar.setForeground(Theme.ACCENT);
        weeklyBar.setBackground(Theme.BACKGROUND);
        weeklyBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 14));
        weeklyBar.setAlignmentX(LEFT_ALIGNMENT);

        info.add(totalSessions);
        info.add(Box.createVerticalStrut(4));
        info.add(totalSessionsCaption);
        info.add(Box.createVerticalStrut(10));
        info.add(weeklyProgress);
        info.add(Box.createVerticalStrut(10));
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

    private JPanel buildRecentCard() {
        JPanel card = card();
        card.add(sectionTitle("Recent sessions"), BorderLayout.NORTH);
        recentList.setOpaque(false);
        recentList.setLayout(new BoxLayout(recentList, BoxLayout.Y_AXIS));
        card.add(recentList, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildQuickActions() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        panel.setOpaque(false);

        JButton history = Theme.secondaryButton("View history");
        history.addActionListener(e -> navigator.showScreen(Screen.HISTORY));

        JButton calendar = Theme.secondaryButton("Training calendar");
        calendar.addActionListener(e -> navigator.showScreen(Screen.CALENDAR));

        JButton tips = Theme.secondaryButton("Diet tips");
        tips.addActionListener(e -> navigator.showScreen(Screen.TIPS));

        JButton creators = Theme.secondaryButton("Training creators");
        creators.addActionListener(e -> navigator.showScreen(Screen.RESOURCES));

        panel.add(history);
        panel.add(calendar);
        panel.add(tips);
        panel.add(creators);
        return panel;
    }

    private void refreshPlanCard(List<TrainingSession> sessions) {
        recordSuggestedButton.setEnabled(false);
        Optional<SelectedPlan> selection = context.getSelectionStore().load();
        if (selection.isPresent()) {
            planName.setText(selection.get().getPlanName());
            planMeta.setText("Active plan · Previous records stay available when you switch.");
            nextDayHint.setText("Suggested training day unavailable.");
            planSchedule.setText(context.getPlanRepository().findById(selection.get().getPlanId())
                    .map(plan -> plan.getDaysPerWeek() + " days/week  |  "
                            + plan.getMinutes() + " minutes/session  |  " + plan.getSetting())
                    .orElse("Plan details unavailable; choose another plan."));
            context.getPlanRepository().findById(selection.get().getPlanId()).ifPresent(plan -> {
                List<PlanDay> days = plan.getDays();
                if (days.isEmpty()) return;
                int nextIndex = 0;
                Optional<TrainingSession> recent = sessions.stream()
                        .filter(session -> session.getPlanId().equals(plan.getId()))
                        .findFirst();
                if (recent.isPresent()) {
                    for (int i = 0; i < days.size(); i++) {
                        if (days.get(i).getDayNumber() == recent.get().getDayNumber()) {
                            nextIndex = (i + 1) % days.size();
                            break;
                        }
                    }
                }
                PlanDay next = days.get(nextIndex);
                suggestedDayNumber = next.getDayNumber();
                recordSuggestedButton.setEnabled(true);
                String exercises = next.getExercises().stream().limit(2)
                        .map(exercise -> exercise.getName())
                        .collect(java.util.stream.Collectors.joining(", "));
                nextDayHint.setText("<html><div style='width:320px'><b>Suggested next:</b> "
                        + next.getTitle() + "<br>" + exercises + "</div></html>");
            });
        } else {
            planName.setText("No plan selected yet");
            planMeta.setText("Pick a plan to start recording sessions.");
            planSchedule.setText(" ");
            nextDayHint.setText("Choose a plan to see your next training day.");
        }
    }

    private void refreshActivityCard(List<TrainingSession> sessions) {
        totalSessions.setText(String.valueOf(sessions.size()));
        Optional<SelectedPlan> selection = context.getSelectionStore().load();
        if (selection.isEmpty()) {
            weeklyProgress.setText("Choose a plan to track this week's training days.");
            weeklyBar.setValue(0);
            return;
        }
        Optional<TrainingPlan> plan = context.getPlanRepository().findById(selection.get().getPlanId());
        if (plan.isEmpty()) {
            weeklyProgress.setText("Current plan is unavailable; choose another plan.");
            weeklyBar.setValue(0);
            return;
        }
        Optional<TrainingSession> currentPlanSession = sessions.stream()
                .filter(session -> session.getPlanId().equals(plan.get().getId()))
                .findFirst();
        int completedDays = currentPlanSession.map(session -> context.getFeedbackService()
                .summarizeWeek(session, sessions, plan.get().getDaysPerWeek(), LocalDate.now())
                .completedDays()).orElse(0);
        weeklyProgress.setText("This week (Mon-Sun): " + completedDays + " / "
                + plan.get().getDaysPerWeek() + " training days for current plan");
        weeklyBar.setValue(Math.min(100, completedDays * 100 / plan.get().getDaysPerWeek()));
    }

    private void refreshRecentActivity(List<TrainingSession> sessions) {
        recentList.removeAll();
        if (sessions.isEmpty()) {
            recentList.add(body("No sessions yet. Choose a plan and record your first training day."));
            return;
        }
        for (int i = 0; i < Math.min(3, sessions.size()); i++) {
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
