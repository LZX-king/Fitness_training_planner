package com.fitnessplanner.gui;

import javax.swing.JButton;
import javax.swing.UIManager;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.border.EmptyBorder;

/**
 * GUI 的配色、字体与按钮样式集中在这里。
 * <p>
 * 界面代码只引用常量，不自己写色值，后面整体换皮时只改这一个文件。
 */
public final class Theme {

    public static final Color BACKGROUND = new Color(0xF4F6F8);
    public static final Color SURFACE = Color.WHITE;
    public static final Color BORDER = new Color(0xE1E5EA);
    public static final Color TEXT = new Color(0x1F2933);
    public static final Color MUTED = new Color(0x64748B);

    public static final Color ACCENT = new Color(0x2E7D32);
    public static final Color ACCENT_HOVER = new Color(0x256B2A);
    public static final Color DANGER = new Color(0xB3261E);
    public static final Color SIDEBAR = new Color(0x1F2A37);
    public static final Color SIDEBAR_HOVER = new Color(0x2A3745);
    public static final Color SIDEBAR_TEXT = new Color(0xC7D0DA);
    public static final Color FOCUS = new Color(0x2F6FEB);

    // Logical "SansSerif" resolves to Segoe UI on Windows but still gets glyph
    // fallback, so marks like ✓ / ↗ and Chinese names in plan data render instead
    // of empty boxes (the physical Segoe UI font has no fallback of its own).
    private static final String FONT_FAMILY = Font.SANS_SERIF;

    private Theme() {
    }

    public static Font font(int style, int size) {
        return new Font(FONT_FAMILY, style, legibleSize(size));
    }

    /** 正文：最常见的字号，实际渲染 14pt。 */
    public static Font body() {
        return font(Font.PLAIN, 13);
    }

    /** 小字/次要文本：实际渲染 13pt。 */
    public static Font small() {
        return font(Font.PLAIN, 12);
    }

    /**
     * 小字统一 +1pt，保证高 DPI 屏上仍清晰；标题（18pt 及以上）按原值渲染。
     */
    private static int legibleSize(int size) {
        return size <= 17 ? size + 1 : size;
    }

    /** 在设置系统外观之后调用，统一 Swing 默认组件的字体与背景。 */
    public static void installDefaults() {
        Font bodyFont = font(Font.PLAIN, 13);
        UIManager.put("Label.font", bodyFont);
        UIManager.put("Button.font", bodyFont);
        UIManager.put("ToggleButton.font", bodyFont);
        UIManager.put("ComboBox.font", bodyFont);
        UIManager.put("TextField.font", bodyFont);
        UIManager.put("TextArea.font", bodyFont);
        UIManager.put("List.font", bodyFont);
        UIManager.put("Table.font", bodyFont);
        UIManager.put("TableHeader.font", font(Font.BOLD, 12));
        UIManager.put("OptionPane.messageFont", bodyFont);
        UIManager.put("OptionPane.buttonFont", bodyFont);
        UIManager.put("ToolTip.font", bodyFont);
        UIManager.put("Panel.background", BACKGROUND);
    }

    /** 主操作按钮：绿底白字。 */
    public static JButton primaryButton(String text) {
        return new FlatButton(text, ACCENT, ACCENT_HOVER, Color.WHITE, null);
    }

    /** 次操作按钮：白底描边。 */
    public static JButton secondaryButton(String text) {
        return new FlatButton(text, SURFACE, new Color(0xECEFF3), TEXT, BORDER);
    }

    /**
     * 自绘按钮，避开不同外观实现忽略 setBackground 的问题。
     */
    private static final class FlatButton extends JButton {

        private static final long serialVersionUID = 1L;

        private final Color background;
        private final Color hover;
        private final Color outline;

        FlatButton(String text, Color background, Color hover, Color foreground, Color outline) {
            super(text);
            this.background = background;
            this.hover = hover;
            this.outline = outline;
            setFont(Theme.font(Font.BOLD, 13));
            setForeground(foreground);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setOpaque(false);
            setBorder(new EmptyBorder(9, 18, 9, 18));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getModel().isRollover() ? hover : background);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            if (outline != null) {
                g2.setColor(outline);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            }
            if (isFocusOwner()) {
                g2.setColor(FOCUS);
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, 8, 8);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
