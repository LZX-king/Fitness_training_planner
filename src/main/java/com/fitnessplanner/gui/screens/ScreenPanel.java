package com.fitnessplanner.gui.screens;

import com.fitnessplanner.gui.ScreenNavigator;
import com.fitnessplanner.gui.Theme;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;

/**
 * 所有界面共用的外壳：统一内边距、留白与标题区。
 * <p>
 * 子类在构造器里摆控件，在 {@link #onShow()} 里刷新数据；
 * 只有当前显示的界面才会收到 onShow，避免隐藏界面重复查数据。
 */
public abstract class ScreenPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    protected final ScreenNavigator navigator;

    protected ScreenPanel(ScreenNavigator navigator) {
        super(new BorderLayout(0, 20));
        this.navigator = navigator;
        setBackground(Theme.BACKGROUND);
        setBorder(new EmptyBorder(28, 32, 28, 32));
    }

    public abstract Screen getScreen();

    /** 切换到本界面时调用。 */
    public void onShow() {
    }

    protected void addHeader(String title, String subtitle) {
        JPanel header = new JPanel(new BorderLayout(0, 6));
        header.setOpaque(false);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(Theme.font(Font.BOLD, 24));
        titleLabel.setForeground(Theme.TEXT);

        JLabel subtitleLabel = new JLabel(subtitle);
        subtitleLabel.setFont(Theme.font(Font.PLAIN, 13));
        subtitleLabel.setForeground(Theme.MUTED);

        header.add(titleLabel, BorderLayout.NORTH);
        header.add(subtitleLabel, BorderLayout.CENTER);
        add(header, BorderLayout.NORTH);
    }

    /** 白底描边内容卡片。 */
    protected static JPanel card() {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(Theme.SURFACE);
        panel.setBorder(new CompoundBorder(
                new LineBorder(Theme.BORDER, 1, true),
                new EmptyBorder(20, 22, 20, 22)));
        return panel;
    }

    protected static JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(Font.BOLD, 15));
        label.setForeground(Theme.TEXT);
        return label;
    }

    protected static JLabel body(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(Font.PLAIN, 13));
        label.setForeground(Theme.MUTED);
        return label;
    }

    /** 骨架界面里的一步流程：序号、标题与说明。 */
    protected static JPanel stepRow(int number, String title, String detail) {
        JPanel row = new JPanel(new BorderLayout(14, 0));
        row.setOpaque(false);

        JLabel badge = new JLabel(String.valueOf(number));
        badge.setFont(Theme.font(Font.BOLD, 13));
        badge.setForeground(Color.WHITE);
        badge.setOpaque(true);
        badge.setBackground(Theme.ACCENT);
        badge.setHorizontalAlignment(SwingConstants.CENTER);
        badge.setPreferredSize(new Dimension(26, 26));

        // 包一层，避免边框布局把序号块纵向拉满
        JPanel badgeWrapper = new JPanel(new BorderLayout());
        badgeWrapper.setOpaque(false);
        badgeWrapper.setBorder(new EmptyBorder(2, 0, 0, 0));
        badgeWrapper.add(badge, BorderLayout.NORTH);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(Theme.font(Font.BOLD, 14));
        titleLabel.setForeground(Theme.TEXT);
        titleLabel.setAlignmentX(LEFT_ALIGNMENT);

        JLabel detailLabel = body(detail);
        detailLabel.setAlignmentX(LEFT_ALIGNMENT);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(titleLabel);
        text.add(Box.createVerticalStrut(4));
        text.add(detailLabel);

        row.add(badgeWrapper, BorderLayout.WEST);
        row.add(text, BorderLayout.CENTER);
        return row;
    }
}
