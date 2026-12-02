package com.fitnessplanner.gui.screens;

import com.fitnessplanner.exception.InvalidInputException;
import com.fitnessplanner.exception.PlanDataException;
import com.fitnessplanner.gui.Theme;
import com.fitnessplanner.model.Exercise;
import com.fitnessplanner.model.ExerciseResult;
import com.fitnessplanner.model.PlanDay;
import com.fitnessplanner.model.SetResult;
import com.fitnessplanner.model.TrainingPlan;
import com.fitnessplanner.model.TrainingSession;
import com.fitnessplanner.service.TrainingLogService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Edit one existing session using its original plan and stable session ID. */
final class SessionCorrectionDialog extends JDialog {
    private final TrainingLogService service;
    private final TrainingSession original;
    private final Runnable afterSave;
    private final JTextField dateField;
    private final JComboBox<PlanDay> dayBox = new JComboBox<>();
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Exercise", "Planned", "Actual sets"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return column == 2; }
    };
    private final JTable table = new JTable(model);
    private final JLabel message = new JLabel("Enter each set as 12,10,8 or use 3x12.");

    SessionCorrectionDialog(Component parent, TrainingLogService service, TrainingSession original,
                            TrainingPlan plan, Runnable afterSave) {
        super(SwingUtilities.getWindowAncestor(parent), "Correct training session",
                ModalityType.APPLICATION_MODAL);
        this.service = service;
        this.original = original;
        this.afterSave = afterSave;
        this.dateField = new JTextField(original.getDate().toString(), 12);

        setLayout(new BorderLayout(12, 12));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 10));
        top.add(new JLabel("Plan: " + plan.getName()));
        top.add(new JLabel("Date (YYYY-MM-DD):"));
        top.add(dateField);
        top.add(new JLabel("Day:"));
        for (PlanDay day : plan.getDays()) dayBox.addItem(day);
        dayBox.setPreferredSize(new Dimension(240, 28));
        top.add(dayBox);
        add(top, BorderLayout.NORTH);

        table.setRowHeight(28);
        table.setFillsViewportHeight(true);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JButton save = Theme.primaryButton("Save correction");
        save.addActionListener(e -> save());
        JButton cancel = Theme.secondaryButton("Cancel");
        cancel.addActionListener(e -> dispose());
        JPanel footer = new JPanel(new BorderLayout(0, 8));
        footer.setBorder(BorderFactory.createEmptyBorder(4, 12, 12, 12));
        footer.add(message, BorderLayout.NORTH);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(cancel);
        buttons.add(save);
        footer.add(buttons, BorderLayout.SOUTH);
        add(footer, BorderLayout.SOUTH);

        dayBox.addActionListener(e -> loadDay());
        for (int i = 0; i < dayBox.getItemCount(); i++) {
            if (dayBox.getItemAt(i).getDayNumber() == original.getDayNumber()) {
                dayBox.setSelectedIndex(i);
                break;
            }
        }
        loadDay();
        setSize(850, 520);
        setMinimumSize(new Dimension(680, 420));
        setLocationRelativeTo(parent);
    }

    private void loadDay() {
        model.setRowCount(0);
        PlanDay day = (PlanDay) dayBox.getSelectedItem();
        if (day == null) return;
        for (Exercise exercise : day.getExercises()) {
            String actual = "";
            if (day.getDayNumber() == original.getDayNumber()) {
                for (ExerciseResult result : original.getResults()) {
                    if (exercise.getExerciseId().equals(result.getExerciseId())) {
                        List<String> amounts = new ArrayList<>();
                        for (SetResult set : result.getSets()) {
                            amounts.add(Integer.toString(set.getActualAmount()));
                        }
                        actual = String.join(",", amounts);
                        break;
                    }
                }
            }
            model.addRow(new Object[]{exercise.getName(), exercise.getDosage(), actual});
        }
    }

    private void save() {
        if (table.isEditing() && !table.getCellEditor().stopCellEditing()) return;
        try {
            LocalDate date = LocalDate.parse(dateField.getText().trim());
            PlanDay day = (PlanDay) dayBox.getSelectedItem();
            if (day == null) throw new InvalidInputException("Choose a training day.");
            Map<Integer, List<Integer>> sets = new LinkedHashMap<>();
            for (int row = 0; row < model.getRowCount(); row++) {
                String value = String.valueOf(model.getValueAt(row, 2)).trim();
                if (!value.isEmpty()) {
                    try {
                        sets.put(row + 1, ActualSetsParser.parse(value));
                    } catch (IllegalArgumentException e) {
                        throw new InvalidInputException(model.getValueAt(row, 0) + ": " + e.getMessage());
                    }
                }
            }
            service.correctSession(original.getSessionId(), date, day.getDayNumber(), sets);
            dispose();
            afterSave.run();
        } catch (DateTimeParseException e) {
            showError("Date must use YYYY-MM-DD.");
        } catch (InvalidInputException | PlanDataException e) {
            showError(e.getMessage());
        }
    }

    private void showError(String text) {
        message.setForeground(Theme.DANGER);
        message.setText(text);
    }
}
