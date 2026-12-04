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
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Dimension;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * 饮食提示：按训练目标调用 DietTipProvider，演示界面层与服务层的对接。
 */
public final class TipsScreen extends ScreenPanel {

    private static final long serialVersionUID = 1L;
    private static final Font ICON_FONT = loadIconFont();
    private static final Color[] CARD_COLORS = {
            new Color(0xEDF7F1), new Color(0xEAF3FC), new Color(0xFFF4E8)};
    private static final Color[] ICON_COLORS = {
            new Color(0x216A48), new Color(0x285D91), new Color(0x98541B)};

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
        JPanel page = new ViewportWidthPanel();
        page.setLayout(new BorderLayout());
        page.setOpaque(false);
        page.add(stack, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(page);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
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
            Topic topic = topic(goal, i);
            Color accent = ICON_COLORS[i % ICON_COLORS.length];
            JPanel tip = new JPanel(new BorderLayout(14, 0));
            tip.setBackground(CARD_COLORS[i % CARD_COLORS.length]);
            tip.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(accent),
                    BorderFactory.createEmptyBorder(16, 18, 16, 18)));
            tip.setAlignmentX(LEFT_ALIGNMENT);
            tip.setMaximumSize(new Dimension(Integer.MAX_VALUE, 115));
            JLabel icon = new JLabel(ICON_FONT == null ? "•" : String.valueOf(topic.icon()));
            icon.setFont(ICON_FONT == null ? Theme.font(Font.BOLD, 26) : ICON_FONT);
            icon.setForeground(accent);
            icon.setPreferredSize(new Dimension(48, 48));
            icon.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
            icon.setVerticalAlignment(javax.swing.SwingConstants.CENTER);
            tip.add(icon, BorderLayout.WEST);
            JPanel text = new JPanel(new BorderLayout(0, 6));
            text.setOpaque(false);
            JLabel title = new JLabel(topic.title());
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

    private record Topic(String title, char icon) { }

    private static Topic topic(TrainingGoal goal, int index) {
        return switch (goal) {
            case PHYSICAL_FITNESS -> new Topic[]{
                    new Topic("Regular meals", '\ue8b5'),
                    new Topic("Balanced food", '\ue56c'),
                    new Topic("Hydration", '\ue798')}[index];
            case BUILD_MUSCLE -> new Topic[]{
                    new Topic("Protein", '\ueacc'),
                    new Topic("Enough food", '\ue561'),
                    new Topic("After training", '\ueb43')}[index];
            case FLEXIBILITY -> new Topic[]{
                    new Topic("Daily routine", '\ueb4c'),
                    new Topic("Before practice", '\ueb44')}[index];
            case LOSE_FAT -> new Topic[]{
                    new Topic("Balanced meals", '\uea35'),
                    new Topic("Drinks and snacks", '\ue544')}[index];
            case ATHLETIC_PERFORMANCE -> new Topic[]{
                    new Topic("Meal timing", '\ue8b5'),
                    new Topic("Recovery", '\ue566')}[index];
        };
    }

    private static Font loadIconFont() {
        try (InputStream stream = TipsScreen.class.getResourceAsStream(
                "/fonts/MaterialIcons-Regular.ttf")) {
            return stream == null ? null
                    : Font.createFont(Font.TRUETYPE_FONT, stream).deriveFont(30f);
        } catch (IOException | java.awt.FontFormatException e) {
            return null;
        }
    }
}
