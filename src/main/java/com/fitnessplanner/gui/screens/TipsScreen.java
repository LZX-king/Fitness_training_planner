package com.fitnessplanner.gui.screens;

import com.fitnessplanner.gui.AppContext;
import com.fitnessplanner.gui.ScreenNavigator;
import com.fitnessplanner.gui.Theme;
import com.fitnessplanner.model.enums.TrainingGoal;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;

/**
 * 饮食提示：按训练目标调用 DietTipProvider，演示界面层与服务层的对接。
 */
public final class TipsScreen extends ScreenPanel {

    private static final long serialVersionUID = 1L;

    private final AppContext context;
    private final JComboBox<TrainingGoal> goalBox = new JComboBox<>(TrainingGoal.values());
    private final JTextArea output = new JTextArea();

    public TipsScreen(AppContext context, ScreenNavigator navigator) {
        super(navigator);
        this.context = context;

        addHeader("Diet Tips", "Practical eating notes that match your training goal.");

        goalBox.setSelectedItem(TrainingGoal.PHYSICAL_FITNESS);
        goalBox.addActionListener(e -> refresh());

        JButton refresh = Theme.secondaryButton("Refresh");
        refresh.addActionListener(e -> refresh());

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        controls.setOpaque(false);
        JLabel goalLabel = body("Training goal");
        goalLabel.setFont(Theme.font(Font.BOLD, 13));
        goalLabel.setForeground(Theme.TEXT);
        controls.add(goalLabel);
        controls.add(goalBox);
        controls.add(refresh);

        output.setEditable(false);
        output.setLineWrap(true);
        output.setWrapStyleWord(true);
        output.setFont(Theme.font(Font.PLAIN, 13));
        output.setForeground(Theme.TEXT);
        output.setBackground(Theme.SURFACE);
        output.setBorder(BorderFactory.createEmptyBorder(8, 2, 8, 2));

        JScrollPane scroll = new JScrollPane(output);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.SURFACE);

        JPanel card = card();
        card.add(controls, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);
    }

    @Override
    public Screen getScreen() {
        return Screen.TIPS;
    }

    @Override
    public void onShow() {
        refresh();
    }

    private void refresh() {
        TrainingGoal goal = (TrainingGoal) goalBox.getSelectedItem();
        if (goal == null) {
            output.setText("");
            return;
        }

        List<String> tips = context.getDietTipProvider().advise(goal);
        StringBuilder text = new StringBuilder();
        for (String tip : tips) {
            text.append("- ").append(tip).append("\n\n");
        }
        output.setText(text.toString().stripTrailing());
        output.setCaretPosition(0);
    }
}
