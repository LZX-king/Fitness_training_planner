package com.fitnessplanner.gui.screens;

import com.fitnessplanner.gui.AppContext;
import com.fitnessplanner.gui.ScreenNavigator;
import com.fitnessplanner.gui.Theme;
import com.fitnessplanner.model.enums.ExperienceLevel;
import com.fitnessplanner.model.enums.TrainingGoal;
import com.fitnessplanner.service.TrainingResourceAdvisor.Recommendation;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;

/**
 * 训练创作者推荐：按目标与经验等级调用 TrainingResourceAdvisor。
 * <p>
 * 这是界面层复用服务层的第二个示例，后续可换成可点击打开的链接列表。
 */
public final class ResourcesScreen extends ScreenPanel {

    private static final long serialVersionUID = 1L;

    private final AppContext context;
    private final JComboBox<TrainingGoal> goalBox = new JComboBox<>(TrainingGoal.values());
    private final JComboBox<ExperienceLevel> levelBox = new JComboBox<>(ExperienceLevel.values());
    private final DefaultListModel<Recommendation> model = new DefaultListModel<>();
    private final JList<Recommendation> list = new JList<>(model);

    public ResourcesScreen(AppContext context, ScreenNavigator navigator) {
        super(navigator);
        this.context = context;

        addHeader("Creators", "YouTube channels that match your goal and experience.");

        goalBox.addActionListener(e -> refresh());
        levelBox.addActionListener(e -> refresh());

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        controls.setOpaque(false);
        controls.add(controlLabel("Goal"));
        controls.add(goalBox);
        controls.add(controlLabel("Level"));
        controls.add(levelBox);

        list.setCellRenderer(new RecommendationRenderer());
        list.setBackground(Theme.SURFACE);
        list.setSelectionBackground(new java.awt.Color(0xE8F2E9));
        list.setSelectionForeground(Theme.TEXT);

        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.SURFACE);

        JPanel card = card();
        card.add(controls, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);
    }

    @Override
    public Screen getScreen() {
        return Screen.RESOURCES;
    }

    @Override
    public void onShow() {
        refresh();
    }

    private void refresh() {
        TrainingGoal goal = (TrainingGoal) goalBox.getSelectedItem();
        ExperienceLevel level = (ExperienceLevel) levelBox.getSelectedItem();
        if (goal == null || level == null) {
            return;
        }

        model.clear();
        context.getResourceAdvisor().recommend(goal, level).forEach(model::addElement);
        list.setSelectedIndex(0);
    }

    private JLabel controlLabel(String text) {
        JLabel label = body(text);
        label.setFont(Theme.font(Font.BOLD, 13));
        label.setForeground(Theme.TEXT);
        return label;
    }

    private static final class RecommendationRenderer extends DefaultListCellRenderer {

        private static final long serialVersionUID = 1L;

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean selected, boolean focus) {
            JLabel label = (JLabel) super.getListCellRendererComponent(
                    list, value, index, selected, focus);
            if (value instanceof Recommendation recommendation) {
                label.setText("<html><b>" + recommendation.getResource().getName() + "</b><br>"
                        + "<span style='color:#64748B'>" + recommendation.getReason() + "</span><br>"
                        + "<span style='color:#2E7D32'>"
                        + recommendation.getResource().getUrl() + "</span></html>");
                label.setBorder(new EmptyBorder(8, 10, 8, 10));
            }
            return label;
        }
    }
}
