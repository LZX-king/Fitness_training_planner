package com.fitnessplanner.gui.screens;

import com.fitnessplanner.gui.AppContext;
import com.fitnessplanner.gui.ScreenNavigator;
import com.fitnessplanner.gui.Theme;
import com.fitnessplanner.model.enums.TrainingGoal;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Dimension;
import java.util.List;

/**
 * 饮食提示：按训练目标调用 DietTipProvider，演示界面层与服务层的对接。
 */
public final class TipsScreen extends ScreenPanel {

    private static final long serialVersionUID = 1L;

    private final AppContext context;
    private final JComboBox<TrainingGoal> goalBox = new JComboBox<>(TrainingGoal.values());
    private final JPanel tipsList = new JPanel();
    private final JLabel basis = new JLabel();

    public TipsScreen(AppContext context, ScreenNavigator navigator) {
        super(navigator);
        this.context = context;

        addHeader("Diet Tips", "Simple eating ideas for your training goal.");

        goalBox.setSelectedItem(TrainingGoal.PHYSICAL_FITNESS);
        goalBox.addActionListener(e -> refresh());

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        controls.setOpaque(false);
        JLabel goalLabel = body("Training goal");
        goalLabel.setFont(Theme.font(Font.BOLD, 13));
        goalLabel.setForeground(Theme.TEXT);
        controls.add(goalLabel);
        controls.add(goalBox);
        JPanel heading = card();
        basis.setFont(Theme.font(Font.BOLD, 14));
        basis.setForeground(Theme.ACCENT);
        heading.add(basis, BorderLayout.NORTH);
        heading.add(controls, BorderLayout.SOUTH);
        tipsList.setLayout(new BoxLayout(tipsList, BoxLayout.Y_AXIS));
        tipsList.setOpaque(false);
        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        heading.setAlignmentX(LEFT_ALIGNMENT);
        heading.setMaximumSize(new Dimension(Integer.MAX_VALUE, 125));
        tipsList.setAlignmentX(LEFT_ALIGNMENT);
        stack.add(heading);
        stack.add(Box.createVerticalStrut(16));
        stack.add(tipsList);
        JPanel page = new JPanel(new BorderLayout());
        page.setOpaque(false);
        page.add(stack, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(page);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.BACKGROUND);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        add(scroll, BorderLayout.CENTER);
    }

    @Override
    public Screen getScreen() {
        return Screen.TIPS;
    }

    @Override
    public void onShow() {
        context.getSelectionStore().load()
                .flatMap(selection -> context.getPlanRepository().findById(selection.getPlanId()))
                .ifPresent(plan -> goalBox.setSelectedItem(plan.getGoal()));
        refresh();
    }

    private void refresh() {
        TrainingGoal goal = (TrainingGoal) goalBox.getSelectedItem();
        if (goal == null) {
            tipsList.removeAll();
            return;
        }

        List<String> tips = context.getDietTipProvider().advise(goal);
        boolean fromCurrent = context.getSelectionStore().load()
                .flatMap(selection -> context.getPlanRepository().findById(selection.getPlanId()))
                .map(plan -> plan.getGoal() == goal).orElse(false);
        basis.setText((fromCurrent ? "Your plan: " : "Exploring: ") + goal.getLabel());
        tipsList.removeAll();
        JLabel disclaimer = body("General information for this goal, not a personal meal plan.");
        disclaimer.setAlignmentX(LEFT_ALIGNMENT);
        tipsList.add(disclaimer);
        tipsList.add(Box.createVerticalStrut(14));
        for (int i = 0; i < tips.size(); i++) {
            JPanel tip = new JPanel(new BorderLayout(14, 0));
            tip.setBackground(Theme.SURFACE);
            tip.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.BORDER),
                    BorderFactory.createEmptyBorder(16, 18, 16, 18)));
            tip.setAlignmentX(LEFT_ALIGNMENT);
            tip.setMaximumSize(new Dimension(Integer.MAX_VALUE, 115));
            JLabel number = new JLabel(String.format("%02d", i + 1));
            number.setFont(Theme.font(Font.BOLD, 18));
            number.setForeground(Theme.ACCENT);
            tip.add(number, BorderLayout.WEST);
            JPanel text = new JPanel(new BorderLayout(0, 6));
            text.setOpaque(false);
            JLabel title = new JLabel(topic(goal, i));
            title.setFont(Theme.font(Font.BOLD, 14));
            title.setForeground(Theme.TEXT);
            text.add(title, BorderLayout.NORTH);
            JTextArea content = new JTextArea(tips.get(i), 2, 1);
            content.setEditable(false);
            content.setOpaque(false);
            content.setLineWrap(true);
            content.setWrapStyleWord(true);
            content.setFont(Theme.font(Font.PLAIN, 14));
            content.setForeground(Theme.TEXT);
            text.add(content, BorderLayout.CENTER);
            tip.add(text, BorderLayout.CENTER);
            tipsList.add(tip);
            tipsList.add(Box.createVerticalStrut(10));
        }
        tipsList.revalidate();
        tipsList.repaint();
    }

    private static String topic(TrainingGoal goal, int index) {
        return switch (goal) {
            case PHYSICAL_FITNESS -> new String[]{"Regular meals", "Balanced food", "Hydration"}[index];
            case BUILD_MUSCLE -> new String[]{"Protein", "Enough food", "After training"}[index];
            case FLEXIBILITY -> new String[]{"Daily routine", "Before practice"}[index];
            case LOSE_FAT -> new String[]{"Balanced meals", "Drinks and snacks"}[index];
            case ATHLETIC_PERFORMANCE -> new String[]{"Meal timing", "Recovery"}[index];
        };
    }
}
