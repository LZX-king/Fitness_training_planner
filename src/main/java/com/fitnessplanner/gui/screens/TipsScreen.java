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

        addHeader("Diet Tips", "General eating ideas based on a training goal.");

        goalBox.setSelectedItem(TrainingGoal.PHYSICAL_FITNESS);
        goalBox.addActionListener(e -> refresh());

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        controls.setOpaque(false);
        JLabel goalLabel = body("Training goal");
        goalLabel.setFont(Theme.font(Font.BOLD, 13));
        goalLabel.setForeground(Theme.TEXT);
        controls.add(goalLabel);
        controls.add(goalBox);
        JPanel heading = new JPanel(new BorderLayout(0, 8));
        heading.setOpaque(false);
        basis.setFont(Theme.font(Font.BOLD, 14));
        basis.setForeground(Theme.ACCENT);
        heading.add(basis, BorderLayout.NORTH);
        heading.add(controls, BorderLayout.SOUTH);
        tipsList.setLayout(new BoxLayout(tipsList, BoxLayout.Y_AXIS));
        tipsList.setBackground(Theme.SURFACE);
        JScrollPane scroll = new JScrollPane(tipsList);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.SURFACE);
        scroll.getVerticalScrollBar().setUnitIncrement(18);

        JPanel card = card();
        card.add(heading, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);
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
        basis.setText((fromCurrent ? "Current plan goal: " : "Viewing goal: ")
                + goal.getLabel() + " · General information, not a personal meal plan");
        tipsList.removeAll();
        for (int i = 0; i < tips.size(); i++) {
            JPanel tip = new JPanel(new BorderLayout(12, 0));
            tip.setBackground(Theme.SURFACE);
            tip.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.BORDER),
                    BorderFactory.createEmptyBorder(14, 16, 14, 16)));
            tip.setAlignmentX(LEFT_ALIGNMENT);
            tip.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));
            JLabel number = new JLabel(String.format("%02d", i + 1));
            number.setFont(Theme.font(Font.BOLD, 18));
            number.setForeground(Theme.ACCENT);
            tip.add(number, BorderLayout.WEST);
            JLabel content = new JLabel("<html><div style='width:530px'>" + tips.get(i) + "</div></html>");
            content.setFont(Theme.font(Font.PLAIN, 14));
            tip.add(content, BorderLayout.CENTER);
            tipsList.add(tip);
            tipsList.add(Box.createVerticalStrut(10));
        }
        tipsList.revalidate();
        tipsList.repaint();
    }
}
