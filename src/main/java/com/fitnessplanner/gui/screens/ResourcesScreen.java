package com.fitnessplanner.gui.screens;

import com.fitnessplanner.gui.AppContext;
import com.fitnessplanner.gui.ScreenNavigator;
import com.fitnessplanner.gui.Theme;
import com.fitnessplanner.exception.PlanDataException;
import com.fitnessplanner.model.enums.ExperienceLevel;
import com.fitnessplanner.model.enums.TrainingGoal;
import com.fitnessplanner.service.TrainingResourceAdvisor.Recommendation;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;

/**
 * 训练创作者推荐：按目标与经验等级调用 TrainingResourceAdvisor。
 * <p>
 * 选择频道后可通过系统默认浏览器打开其 YouTube 页面。
 */
public final class ResourcesScreen extends ScreenPanel {

    private static final long serialVersionUID = 1L;

    private final AppContext context;
    private final JComboBox<TrainingGoal> goalBox = new JComboBox<>(TrainingGoal.values());
    private final JComboBox<ExperienceLevel> levelBox = new JComboBox<>(ExperienceLevel.values());
    private final JPanel recommendationList = new JPanel();
    private final JLabel basis = new JLabel();
    private final JLabel status = new JLabel("Recommendations open YouTube channels in your default browser.");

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

        recommendationList.setLayout(new BoxLayout(recommendationList, BoxLayout.Y_AXIS));
        recommendationList.setBackground(Theme.SURFACE);
        JScrollPane scroll = new JScrollPane(recommendationList);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.SURFACE);
        scroll.getVerticalScrollBar().setUnitIncrement(18);

        JPanel card = card();
        JPanel heading = new JPanel(new BorderLayout(0, 8));
        heading.setOpaque(false);
        basis.setFont(Theme.font(Font.BOLD, 14));
        basis.setForeground(Theme.ACCENT);
        heading.add(basis, BorderLayout.NORTH);
        heading.add(controls, BorderLayout.SOUTH);
        card.add(heading, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        status.setFont(Theme.font(Font.PLAIN, 12));
        status.setForeground(Theme.MUTED);
        card.add(status, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);
    }

    @Override
    public Screen getScreen() {
        return Screen.RESOURCES;
    }

    @Override
    public void onShow() {
        try {
            context.getProfileStore().load().ifPresent(profile -> {
                goalBox.setSelectedItem(profile.getGoal());
                levelBox.setSelectedItem(profile.getExperienceLevel());
            });
        } catch (PlanDataException e) {
            status.setForeground(Theme.DANGER);
            status.setText("Could not read saved profile; choose a goal and level above.");
        }
        context.getSelectionStore().load()
                .flatMap(selection -> context.getPlanRepository().findById(selection.getPlanId()))
                .ifPresent(plan -> {
                    goalBox.setSelectedItem(plan.getGoal());
                    levelBox.setSelectedItem(plan.getLevel());
                });
        refresh();
    }

    private void refresh() {
        TrainingGoal goal = (TrainingGoal) goalBox.getSelectedItem();
        ExperienceLevel level = (ExperienceLevel) levelBox.getSelectedItem();
        if (goal == null || level == null) {
            return;
        }

        basis.setText("For " + goal.getLabel() + " · " + level.getLabel()
                + "  |  YouTube channel recommendations");
        recommendationList.removeAll();
        var recommendations = context.getResourceAdvisor().recommend(goal, level);
        status.setForeground(Theme.MUTED);
        status.setText("Recommendations open YouTube channels in your default browser.");
        if (recommendations.isEmpty()) {
            recommendationList.add(body("No channels for this combination. Try another goal or level."));
        }
        for (Recommendation recommendation : recommendations) {
            JPanel item = new JPanel(new BorderLayout(16, 0));
            item.setBackground(Theme.SURFACE);
            item.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.BORDER),
                    BorderFactory.createEmptyBorder(16, 18, 16, 18)));
            item.setAlignmentX(LEFT_ALIGNMENT);
            item.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));
            JPanel text = new JPanel(new BorderLayout(0, 8));
            text.setOpaque(false);
            JLabel name = new JLabel(recommendation.getResource().getName());
            name.setFont(Theme.font(Font.BOLD, 16));
            name.setForeground(Theme.TEXT);
            text.add(name, BorderLayout.NORTH);
            JLabel reason = new JLabel("<html><div style='width:320px'>"
                    + recommendation.getReason() + "</div></html>");
            reason.setFont(Theme.font(Font.PLAIN, 13));
            text.add(reason, BorderLayout.CENTER);
            item.add(text, BorderLayout.CENTER);
            JButton open = Theme.secondaryButton("Open channel");
            open.addActionListener(e -> openChannel(recommendation));
            item.add(open, BorderLayout.EAST);
            recommendationList.add(item);
            recommendationList.add(Box.createVerticalStrut(10));
        }
        recommendationList.revalidate();
        recommendationList.repaint();
    }

    private void openChannel(Recommendation selected) {
        try {
            URI uri = channelUri(selected.getResource().getUrl());
            if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                throw new IOException("No desktop browser is available.");
            }
            Desktop.getDesktop().browse(uri);
            status.setForeground(Theme.MUTED);
            status.setText("Opening " + selected.getResource().getName() + " in your browser.");
        } catch (IOException | URISyntaxException | IllegalArgumentException | UnsupportedOperationException e) {
            status.setForeground(Theme.DANGER);
            status.setText("Could not open browser. You can copy the channel URL from the dialog.");
            JOptionPane.showInputDialog(this, "Could not open your browser. Copy this URL:",
                    selected.getResource().getUrl());
        }
    }

    static URI channelUri(String url) throws URISyntaxException {
        URI uri = new URI(url);
        if (!"https".equalsIgnoreCase(uri.getScheme())
                || !"www.youtube.com".equalsIgnoreCase(uri.getHost())) {
            throw new IllegalArgumentException("Only HTTPS YouTube channel links are supported.");
        }
        return uri;
    }

    private JLabel controlLabel(String text) {
        JLabel label = body(text);
        label.setFont(Theme.font(Font.BOLD, 13));
        label.setForeground(Theme.TEXT);
        return label;
    }

}
