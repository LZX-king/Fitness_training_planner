package com.fitnessplanner.gui.screens;

import com.fitnessplanner.gui.AppContext;
import com.fitnessplanner.gui.ScreenNavigator;
import com.fitnessplanner.gui.Theme;
import com.fitnessplanner.model.SelectedPlan;
import com.fitnessplanner.model.TrainingSession;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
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
    private final JLabel totalSessions = new JLabel();
    private final JLabel weekSessions = new JLabel();

    public HomeScreen(AppContext context, ScreenNavigator navigator) {
        super(navigator);
        this.context = context;

        addHeader("Home", "Your training at a glance.");

        JPanel cards = new JPanel(new GridLayout(1, 2, 18, 0));
        cards.setOpaque(false);
        cards.add(buildPlanCard());
        cards.add(buildActivityCard());

        add(cards, BorderLayout.CENTER);
        add(buildQuickActions(), BorderLayout.SOUTH);
    }

    @Override
    public Screen getScreen() {
        return Screen.HOME;
    }

    @Override
    public void onShow() {
        refreshPlanCard();
        refreshActivityCard();
    }

    private JPanel buildPlanCard() {
        JPanel card = card();
        card.add(sectionTitle("Current plan"), BorderLayout.NORTH);

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));

        planName.setFont(Theme.font(Font.BOLD, 19));
        planName.setForeground(Theme.TEXT);
        planName.setAlignmentX(LEFT_ALIGNMENT);

        planMeta.setFont(Theme.font(Font.PLAIN, 12));
        planMeta.setForeground(Theme.MUTED);
        planMeta.setAlignmentX(LEFT_ALIGNMENT);

        info.add(planName);
        info.add(Box.createVerticalStrut(6));
        info.add(planMeta);
        card.add(info, BorderLayout.CENTER);

        JButton choose = Theme.primaryButton("Choose or change plan");
        choose.addActionListener(e -> navigator.showScreen(Screen.PLAN));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actions.setOpaque(false);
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

        weekSessions.setFont(Theme.font(Font.PLAIN, 13));
        weekSessions.setForeground(Theme.MUTED);
        weekSessions.setAlignmentX(LEFT_ALIGNMENT);

        info.add(totalSessions);
        info.add(Box.createVerticalStrut(4));
        info.add(weekSessions);
        card.add(info, BorderLayout.CENTER);

        JButton record = Theme.secondaryButton("Record a session");
        record.addActionListener(e -> navigator.showScreen(Screen.LOG));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actions.setOpaque(false);
        actions.add(record);
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildQuickActions() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        panel.setOpaque(false);

        JButton history = Theme.secondaryButton("View history");
        history.addActionListener(e -> navigator.showScreen(Screen.HISTORY));

        JButton tips = Theme.secondaryButton("Diet tips");
        tips.addActionListener(e -> navigator.showScreen(Screen.TIPS));

        JButton creators = Theme.secondaryButton("Training creators");
        creators.addActionListener(e -> navigator.showScreen(Screen.RESOURCES));

        panel.add(history);
        panel.add(tips);
        panel.add(creators);
        return panel;
    }

    private void refreshPlanCard() {
        Optional<SelectedPlan> selection = context.getSelectionStore().load();
        if (selection.isPresent()) {
            planName.setText(selection.get().getPlanName());
            planMeta.setText("Saved " + selection.get().getFormattedTimestamp());
        } else {
            planName.setText("No plan selected yet");
            planMeta.setText("Pick a plan to start recording sessions.");
        }
    }

    private void refreshActivityCard() {
        List<TrainingSession> sessions = context.getLogService().history();
        totalSessions.setText(String.valueOf(sessions.size()));

        LocalDate weekStart = LocalDate.now().minusDays(6);
        long thisWeek = sessions.stream()
                .filter(session -> !session.getDate().isBefore(weekStart))
                .count();
        weekSessions.setText("Sessions recorded  |  " + thisWeek + " in the last 7 days");
    }
}
