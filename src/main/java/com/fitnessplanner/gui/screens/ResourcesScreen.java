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
import javax.swing.JTextArea;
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
    private final JLabel resultCount = new JLabel();
    private final JLabel status = new JLabel("Recommendations open YouTube channels in your default browser.");

    public ResourcesScreen(AppContext context, ScreenNavigator navigator) {
        super(navigator);
        this.context = context;

        addHeader("Creators", "Find training channels for your goal and experience.");

        goalBox.addActionListener(e -> refresh());
        levelBox.addActionListener(e -> refresh());

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        controls.setOpaque(false);
        controls.add(controlLabel("Goal"));
        controls.add(goalBox);
        controls.add(controlLabel("Level"));
        controls.add(levelBox);

        JPanel filterCard = card();
        basis.setFont(Theme.font(Font.BOLD, 14));
        basis.setForeground(Theme.ACCENT);
        filterCard.add(basis, BorderLayout.NORTH);
        filterCard.add(controls, BorderLayout.SOUTH);
        filterCard.setAlignmentX(LEFT_ALIGNMENT);
        filterCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 125));

        resultCount.setFont(Theme.font(Font.BOLD, 14));
        resultCount.setForeground(Theme.TEXT);
        resultCount.setAlignmentX(LEFT_ALIGNMENT);
        recommendationList.setLayout(new BoxLayout(recommendationList, BoxLayout.Y_AXIS));
        recommendationList.setOpaque(false);
        recommendationList.setAlignmentX(LEFT_ALIGNMENT);
        status.setFont(Theme.font(Font.PLAIN, 12));
        status.setForeground(Theme.MUTED);
        status.setAlignmentX(LEFT_ALIGNMENT);
        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        stack.add(filterCard);
        stack.add(Box.createVerticalStrut(18));
        stack.add(resultCount);
        stack.add(Box.createVerticalStrut(10));
        stack.add(recommendationList);
        stack.add(Box.createVerticalStrut(8));
        stack.add(status);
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

        basis.setText(goal.getLabel() + " · " + level.getLabel());
        recommendationList.removeAll();
        var recommendations = context.getResourceAdvisor().recommend(goal, level);
        resultCount.setText(recommendations.size() + " recommended YouTube "
                + (recommendations.size() == 1 ? "channel" : "channels"));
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
            item.add(new CreatorAvatar(recommendation.getResource().getName(),
                    recommendation.getResource().getUrl()), BorderLayout.WEST);
            JPanel text = new JPanel(new BorderLayout(0, 8));
            text.setOpaque(false);
            JLabel name = new JLabel(recommendation.getResource().getName());
            name.setFont(Theme.font(Font.BOLD, 16));
            name.setForeground(Theme.TEXT);
            text.add(name, BorderLayout.NORTH);
            JTextArea reason = new JTextArea(recommendation.getReason(), 2, 1);
            reason.setEditable(false);
            reason.setOpaque(false);
            reason.setLineWrap(true);
            reason.setWrapStyleWord(true);
            reason.setFont(Theme.font(Font.PLAIN, 13));
            reason.setForeground(Theme.TEXT);
            text.add(reason, BorderLayout.CENTER);
            JLabel kind = new JLabel("YouTube channel · Suitable for " + level.getLabel());
            kind.setFont(Theme.font(Font.PLAIN, 12));
            kind.setForeground(Theme.MUTED);
            text.add(kind, BorderLayout.SOUTH);
            item.add(text, BorderLayout.CENTER);
            JButton open = Theme.secondaryButton("Open YouTube channel  ↗");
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
