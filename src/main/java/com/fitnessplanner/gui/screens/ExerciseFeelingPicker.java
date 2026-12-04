package com.fitnessplanner.gui.screens;

import com.fitnessplanner.gui.Theme;
import com.fitnessplanner.model.ExerciseFeeling;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Image;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;

/** One optional feeling for a completed exercise, shown as an image and short label. */
final class ExerciseFeelingPicker extends JPanel {
    private static final Map<ExerciseFeeling, ImageIcon> ICONS = loadIcons();
    private final Map<ExerciseFeeling, JToggleButton> buttons = new EnumMap<>(ExerciseFeeling.class);
    private final ButtonGroup group = new ButtonGroup();

    ExerciseFeelingPicker() {
        super(new BorderLayout(0, 7));
        setOpaque(false);
        JLabel title = new JLabel("How did this exercise feel?");
        title.setFont(Theme.font(Font.BOLD, 12));
        title.setForeground(Theme.MUTED);
        add(title, BorderLayout.NORTH);

        JPanel choices = new JPanel(new GridLayout(2, 2, 6, 6));
        choices.setOpaque(false);
        for (ExerciseFeeling feeling : ExerciseFeeling.values()) {
            String shortLabel = switch (feeling) {
                case EASY -> "Easy";
                case CHALLENGING -> "Good challenge";
                case VERY_HARD -> "Very hard";
                case DISCOMFORT -> "Pain / discomfort";
            };
            JToggleButton button = new JToggleButton(shortLabel, ICONS.get(feeling));
            button.setToolTipText(feeling.label());
            button.setFont(Theme.font(Font.PLAIN, 11));
            button.setBackground(Theme.SURFACE);
            button.setForeground(Theme.TEXT);
            button.setFocusPainted(false);
            button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.BORDER),
                    BorderFactory.createEmptyBorder(4, 7, 4, 7)));
            button.setHorizontalAlignment(JToggleButton.LEFT);
            button.setIconTextGap(6);
            button.addItemListener(e -> {
                button.setBackground(button.isSelected() ? new Color(0xE6F4E6) : Theme.SURFACE);
                button.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(button.isSelected() ? Theme.ACCENT : Theme.BORDER),
                        BorderFactory.createEmptyBorder(4, 7, 4, 7)));
            });
            group.add(button);
            buttons.put(feeling, button);
            choices.add(button);
        }
        choices.setPreferredSize(new Dimension(440, 94));
        add(choices, BorderLayout.CENTER);
        JButton clear = new JButton("Clear feeling");
        clear.setBorder(BorderFactory.createEmptyBorder(2, 0, 0, 0));
        clear.setContentAreaFilled(false);
        clear.setForeground(Theme.MUTED);
        clear.setFont(Theme.font(Font.PLAIN, 11));
        clear.addActionListener(e -> group.clearSelection());
        add(clear, BorderLayout.SOUTH);
    }

    ExerciseFeeling selected() {
        for (var entry : buttons.entrySet()) {
            if (entry.getValue().isSelected()) return entry.getKey();
        }
        return null;
    }

    static ImageIcon icon(ExerciseFeeling feeling) { return ICONS.get(feeling); }

    void select(ExerciseFeeling feeling) {
        if (feeling == null) {
            group.clearSelection();
            return;
        }
        for (var entry : buttons.entrySet()) {
            entry.getValue().setSelected(entry.getKey() == feeling);
        }
    }

    private static Map<ExerciseFeeling, ImageIcon> loadIcons() {
        Map<ExerciseFeeling, ImageIcon> icons = new EnumMap<>(ExerciseFeeling.class);
        for (ExerciseFeeling feeling : ExerciseFeeling.values()) {
            String path = "/emoji/twemoji/" + feeling.imageFile();
            try (var stream = ExerciseFeelingPicker.class.getResourceAsStream(path)) {
                if (stream == null) throw new IllegalStateException("Missing emoji asset: " + path);
                Image image = ImageIO.read(stream).getScaledInstance(25, 25, Image.SCALE_SMOOTH);
                icons.put(feeling, new ImageIcon(image));
            } catch (IOException e) {
                throw new IllegalStateException("Could not read emoji asset: " + path, e);
            }
        }
        return icons;
    }
}
