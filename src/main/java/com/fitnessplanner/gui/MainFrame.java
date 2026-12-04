package com.fitnessplanner.gui;

import com.fitnessplanner.gui.screens.HistoryScreen;
import com.fitnessplanner.gui.screens.CalendarScreen;
import com.fitnessplanner.gui.screens.HomeScreen;
import com.fitnessplanner.gui.screens.LogScreen;
import com.fitnessplanner.gui.screens.PlanScreen;
import com.fitnessplanner.gui.screens.ResourcesScreen;
import com.fitnessplanner.gui.screens.Screen;
import com.fitnessplanner.gui.screens.ScreenPanel;
import com.fitnessplanner.gui.screens.TipsScreen;
import com.fitnessplanner.model.SelectedPlan;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.Map;

/**
 * 主窗口：左侧固定导航，右侧按 {@link Screen} 切换内容卡片。
 * <p>
 * 各屏在构造时注入，切换时只做 show + onShow，
 * 不重建界面，所以滚动位置与表单内容会保留。
 */
public final class MainFrame extends JFrame implements ScreenNavigator {

    private static final long serialVersionUID = 1L;

    private final AppContext context;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel content = new JPanel(cardLayout);
    private final Map<Screen, ScreenPanel> screens = new EnumMap<>(Screen.class);
    private final Map<Screen, JToggleButton> navButtons = new EnumMap<>(Screen.class);
    private final JLabel statusLabel = new JLabel(" ");
    private final JLabel hintLabel = new JLabel();
    private final CelebrationOverlay celebration = new CelebrationOverlay();
    private Screen currentScreen = Screen.HOME;

    public MainFrame(AppContext context) {
        super("Fitness Training Planner - Group 7");
        this.context = context;

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1040, 700));
        setSize(1120, 760);
        setLocationRelativeTo(null);
        setIconImage(createAppIcon());
        setLayout(new BorderLayout());

        content.setBackground(Theme.BACKGROUND);
        for (Screen screen : Screen.values()) {
            ScreenPanel panel = createScreen(screen);
            screens.put(screen, panel);
            content.add(panel, screen.name());
        }

        add(createSidebar(), BorderLayout.WEST);
        add(content, BorderLayout.CENTER);
        add(createStatusBar(), BorderLayout.SOUTH);
        setGlassPane(celebration);

        showScreen(Screen.HOME);
    }

    @Override
    public void showScreen(Screen screen) {
        currentScreen = screen;
        cardLayout.show(content, screen.name());

        JToggleButton button = navButtons.get(screen);
        if (button != null) {
            button.setSelected(true);
        }

        ScreenPanel panel = screens.get(screen);
        if (panel != null) {
            panel.onShow();
        }
        refreshStatus();
    }

    @Override
    public void refreshStatus() {
        statusLabel.setText(currentScreen.getTitle() + "   |   " + currentPlanSummary());
        hintLabel.setText(hintFor(currentScreen));
    }

    @Override
    public void showHistorySession(String sessionId) {
        showScreen(Screen.HISTORY);
        ((HistoryScreen) screens.get(Screen.HISTORY)).showSession(sessionId);
    }

    @Override
    public void showLogDay(int dayNumber) {
        showScreen(Screen.LOG);
        ((LogScreen) screens.get(Screen.LOG)).selectDayNumber(dayNumber);
    }

    @Override
    public void syncHomeChecklist(String planId, int dayNumber, java.util.Set<String> exerciseIds) {
        ((LogScreen) screens.get(Screen.LOG)).syncHomeChecklist(planId, dayNumber, exerciseIds);
    }

    @Override
    public void showCelebration(String encouragement) {
        celebration.showCelebration(encouragement);
    }

    private ScreenPanel createScreen(Screen screen) {
        return switch (screen) {
            case HOME -> new HomeScreen(context, this);
            case PLAN -> new PlanScreen(context, this);
            case LOG -> new LogScreen(context, this);
            case HISTORY -> new HistoryScreen(context, this);
            case CALENDAR -> new CalendarScreen(context, this);
            case TIPS -> new TipsScreen(context, this);
            case RESOURCES -> new ResourcesScreen(context, this);
        };
    }

    private String currentPlanSummary() {
        return context.getSelectionStore().load()
                .map(SelectedPlan::getPlanName)
                .map(name -> "Current plan: " + name)
                .orElse("No plan selected");
    }

    private static String hintFor(Screen screen) {
        return switch (screen) {
            case HOME -> "Pick a training day, then tap Record to log it.";
            case PLAN -> "Fill in your profile, then search for a matching plan.";
            case LOG -> "Enter sets and reps, then Save to record the session.";
            case HISTORY -> "Select a row to review or correct a session.";
            case CALENDAR -> "Hover a day to preview it; click to keep it selected.";
            case TIPS -> "Pick a goal to see diet tips.";
            case RESOURCES -> "Open a creator's channel to learn more.";
        };
    }

    private static Image createAppIcon() {
        int size = 32;
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Theme.ACCENT);
            g.fillRoundRect(0, 0, size, size, 7, 7);
            g.setColor(Color.WHITE);
            g.fillRoundRect(4, 14, 24, 4, 2, 2);
            g.fillRoundRect(6, 6, 6, 20, 2, 2);
            g.fillRoundRect(20, 6, 6, 20, 2, 2);
        } finally {
            g.dispose();
        }
        return image;
    }

    private JPanel createSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(Theme.SIDEBAR);
        sidebar.setPreferredSize(new Dimension(220, 0));

        JPanel brand = new JPanel();
        brand.setOpaque(false);
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
        brand.setBorder(new EmptyBorder(28, 22, 24, 22));

        JLabel appName = new JLabel("Fitness Planner");
        appName.setFont(Theme.font(Font.BOLD, 18));
        appName.setForeground(Color.WHITE);
        appName.setAlignmentX(LEFT_ALIGNMENT);

        JLabel group = new JLabel("COMP603 - Group 7");
        group.setFont(Theme.small());
        group.setForeground(Theme.SIDEBAR_TEXT);
        group.setAlignmentX(LEFT_ALIGNMENT);

        brand.add(appName);
        brand.add(Box.createVerticalStrut(4));
        brand.add(group);

        JPanel nav = new JPanel();
        nav.setOpaque(false);
        nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS));
        nav.setBorder(new EmptyBorder(4, 12, 12, 12));

        ButtonGroup groupButtons = new ButtonGroup();
        for (Screen screen : Screen.values()) {
            if (screen == Screen.HOME) nav.add(navSection("TRAIN"));
            if (screen == Screen.HISTORY) nav.add(navSection("REVIEW"));
            if (screen == Screen.TIPS) nav.add(navSection("EXPLORE"));
            NavButton button = new NavButton(screen.getTitle());
            button.addActionListener(e -> showScreen(screen));
            groupButtons.add(button);
            navButtons.put(screen, button);
            nav.add(button);
            nav.add(Box.createVerticalStrut(2));
        }

        JPanel navWrapper = new JPanel(new BorderLayout());
        navWrapper.setOpaque(false);
        navWrapper.add(nav, BorderLayout.NORTH);

        sidebar.add(brand, BorderLayout.NORTH);
        sidebar.add(navWrapper, BorderLayout.CENTER);
        sidebar.add(createSidebarFooter(), BorderLayout.SOUTH);
        return sidebar;
    }

    private JLabel navSection(String title) {
        JLabel label = new JLabel(title);
        label.setFont(Theme.font(Font.BOLD, 11));
        label.setForeground(new Color(0x8A97A6));
        label.setBorder(new EmptyBorder(15, 14, 7, 0));
        label.setAlignmentX(LEFT_ALIGNMENT);
        return label;
    }

    private JPanel createSidebarFooter() {
        JPanel footer = new JPanel(new BorderLayout(0, 2));
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(12, 22, 20, 22));

        JLabel version = new JLabel("Assignment 2 - Swing GUI");
        version.setFont(Theme.font(Font.PLAIN, 11));
        version.setForeground(new Color(0x8A97A6));

        JButton quit = new JButton("Quit");
        quit.setFont(Theme.small());
        quit.setForeground(Theme.SIDEBAR_TEXT);
        quit.setHorizontalAlignment(SwingConstants.LEFT);
        quit.setBorder(new EmptyBorder(6, 0, 6, 0));
        quit.setContentAreaFilled(false);
        quit.setFocusPainted(false);
        quit.setBorderPainted(false);
        quit.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        quit.addActionListener(e -> dispatchEvent(
                new java.awt.event.WindowEvent(this, java.awt.event.WindowEvent.WINDOW_CLOSING)));

        footer.add(version, BorderLayout.NORTH);
        footer.add(quit, BorderLayout.SOUTH);
        return footer;
    }

    private JPanel createStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.SURFACE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                new EmptyBorder(8, 16, 8, 16)));

        statusLabel.setFont(Theme.small());
        statusLabel.setForeground(Theme.MUTED);
        bar.add(statusLabel, BorderLayout.WEST);

        hintLabel.setFont(Theme.small());
        hintLabel.setForeground(Theme.MUTED);
        bar.add(hintLabel, BorderLayout.EAST);
        return bar;
    }

    /** 侧边栏条目：自绘选中与悬停底色。 */
    private static final class NavButton extends JToggleButton {

        private static final long serialVersionUID = 1L;

        NavButton(String text) {
            super(text);
            setFont(Theme.font(Font.PLAIN, 14));
            setForeground(Theme.SIDEBAR_TEXT);
            setHorizontalAlignment(SwingConstants.LEFT);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setBorder(new EmptyBorder(10, 14, 10, 14));
            setAlignmentX(LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            if (isSelected()) {
                g2.setColor(Theme.ACCENT);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
            } else if (getModel().isRollover()) {
                g2.setColor(Theme.SIDEBAR_HOVER);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
            }
            if (isFocusOwner()) {
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, 6, 6);
            }
            g2.dispose();

            setForeground(isSelected() ? Color.WHITE : Theme.SIDEBAR_TEXT);
            super.paintComponent(g);
        }
    }
}
