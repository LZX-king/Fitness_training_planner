package com.fitnessplanner.gui.screens;

import com.fitnessplanner.exception.InvalidInputException;
import com.fitnessplanner.exception.PlanDataException;
import com.fitnessplanner.gui.Theme;
import com.fitnessplanner.model.Exercise;
import com.fitnessplanner.model.ExerciseFeeling;
import com.fitnessplanner.model.ExerciseResult;
import com.fitnessplanner.model.PlanDay;
import com.fitnessplanner.model.SetResult;
import com.fitnessplanner.model.TrainingPlan;
import com.fitnessplanner.model.TrainingSession;
import com.fitnessplanner.service.TrainingLogService;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Date;

/** Edit one existing session using its original plan and stable session ID. */
final class SessionCorrectionDialog extends JDialog {
    private final TrainingLogService service;
    private final TrainingSession original;
    private final Runnable afterSave;
    private final JSpinner dateSpinner;
    private final JComboBox<PlanDay> dayBox = new JComboBox<>();
    private final JPanel exerciseList = new JPanel();
    private final List<ExerciseRow> exerciseRows = new ArrayList<>();
    private final Map<Integer, List<List<String>>> drafts = new LinkedHashMap<>();
    private final Map<Integer, Map<String, ExerciseFeeling>> feelingDrafts = new LinkedHashMap<>();
    private int loadedDayNumber;
    private final JLabel message = new JLabel("Edit actual amounts one set at a time.");

    SessionCorrectionDialog(Component parent, TrainingLogService service, TrainingSession original,
                            TrainingPlan plan, Runnable afterSave) {
        super(SwingUtilities.getWindowAncestor(parent), "Correct training session",
                ModalityType.APPLICATION_MODAL);
        this.service = service;
        this.original = original;
        this.afterSave = afterSave;
        this.dateSpinner = new JSpinner(new SpinnerDateModel());
        dateSpinner.setValue(Date.from(original.getDate().atStartOfDay(ZoneId.systemDefault()).toInstant()));
        dateSpinner.setEditor(new JSpinner.DateEditor(dateSpinner, "yyyy-MM-dd"));

        setLayout(new BorderLayout(12, 12));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 10));
        top.add(new JLabel("Plan: " + plan.getName()));
        top.add(new JLabel("Date:"));
        dateSpinner.setPreferredSize(new Dimension(120, 28));
        top.add(dateSpinner);
        top.add(new JLabel("Day:"));
        for (PlanDay day : plan.getDays()) dayBox.addItem(day);
        dayBox.setPreferredSize(new Dimension(240, 28));
        top.add(dayBox);
        add(top, BorderLayout.NORTH);

        exerciseList.setLayout(new BoxLayout(exerciseList, BoxLayout.Y_AXIS));
        exerciseList.setBackground(Theme.SURFACE);
        JScrollPane exerciseScroll = new JScrollPane(exerciseList);
        exerciseScroll.getVerticalScrollBar().setUnitIncrement(18);
        add(exerciseScroll, BorderLayout.CENTER);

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
        if (loadedDayNumber != 0) {
            drafts.put(loadedDayNumber, snapshot());
            feelingDrafts.put(loadedDayNumber, snapshotFeelings());
        }
        exerciseList.removeAll();
        exerciseRows.clear();
        PlanDay day = (PlanDay) dayBox.getSelectedItem();
        if (day == null) return;
        loadedDayNumber = day.getDayNumber();
        List<List<String>> saved = drafts.get(loadedDayNumber);
        Map<String, ExerciseFeeling> savedFeelings = feelingDrafts.get(loadedDayNumber);
        for (int i = 0; i < day.getExercises().size(); i++) {
            Exercise exercise = day.getExercises().get(i);
            ExerciseRow row = new ExerciseRow(exercise, i + 1);
            exerciseRows.add(row);
            exerciseList.add(row.panel);
            exerciseList.add(Box.createVerticalStrut(8));
            if (saved != null && i < saved.size()) {
                row.restore(saved.get(i));
                row.feelingPicker.select(savedFeelings == null ? null
                        : savedFeelings.get(exercise.getExerciseId()));
            }
            else if (loadedDayNumber == original.getDayNumber()) {
                for (ExerciseResult result : original.getResults()) {
                    if (exercise.getExerciseId().equals(result.getExerciseId())) {
                        List<String> amounts = new ArrayList<>();
                        for (SetResult set : result.getSets())
                            amounts.add(Integer.toString(set.getActualAmount()));
                        row.restore(amounts);
                        row.feelingPicker.select(result.getFeeling());
                        break;
                    }
                }
            }
        }
        exerciseList.revalidate();
        exerciseList.repaint();
    }

    private List<List<String>> snapshot() {
        List<List<String>> values = new ArrayList<>();
        for (ExerciseRow row : exerciseRows) values.add(row.values());
        return values;
    }

    private Map<String, ExerciseFeeling> snapshotFeelings() {
        Map<String, ExerciseFeeling> values = new LinkedHashMap<>();
        for (ExerciseRow row : exerciseRows) {
            if (row.feelingPicker.selected() != null) {
                values.put(row.exercise.getExerciseId(), row.feelingPicker.selected());
            }
        }
        return values;
    }

    private void save() {
        try {
            dateSpinner.commitEdit();
            LocalDate date = ((Date) dateSpinner.getValue()).toInstant()
                    .atZone(ZoneId.systemDefault()).toLocalDate();
            PlanDay day = (PlanDay) dayBox.getSelectedItem();
            if (day == null) throw new InvalidInputException("Choose a training day.");
            Map<Integer, List<Integer>> sets = new LinkedHashMap<>();
            Map<Integer, ExerciseFeeling> feelings = new LinkedHashMap<>();
            for (int i = 0; i < exerciseRows.size(); i++) {
                List<Integer> amounts = exerciseRows.get(i).readValues();
                if (!amounts.isEmpty()) {
                    sets.put(i + 1, amounts);
                    ExerciseFeeling feeling = exerciseRows.get(i).feelingPicker.selected();
                    if (feeling != null) feelings.put(i + 1, feeling);
                }
            }
            service.correctSession(original.getSessionId(), date, day.getDayNumber(), sets, feelings);
            dispose();
            afterSave.run();
        } catch (java.text.ParseException e) {
            showError("Choose a valid training date.");
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        } catch (InvalidInputException | PlanDataException e) {
            showError(e.getMessage());
        }
    }

    private final class ExerciseRow {
        private final Exercise exercise;
        private final JPanel panel = new JPanel(new BorderLayout(0, 8));
        private final JPanel setRows = new JPanel();
        private final List<JTextField> fields = new ArrayList<>();
        private final ExerciseFeelingPicker feelingPicker = new ExerciseFeelingPicker();

        ExerciseRow(Exercise exercise, int number) {
            this.exercise = exercise;
            panel.setBackground(Theme.SURFACE);
            panel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.BORDER),
                    BorderFactory.createEmptyBorder(10, 12, 10, 12)));
            panel.setAlignmentX(LEFT_ALIGNMENT);
            panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 600));
            JLabel title = new JLabel(number + ". " + exercise.getName()
                    + "   ·   Planned: " + exercise.getDosage());
            title.setFont(Theme.font(Font.BOLD, 13));
            panel.add(title, BorderLayout.NORTH);
            setRows.setOpaque(false);
            setRows.setLayout(new BoxLayout(setRows, BoxLayout.Y_AXIS));
            panel.add(setRows, BorderLayout.CENTER);
            panel.add(feelingPicker, BorderLayout.EAST);
            JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
            actions.setOpaque(false);
            JButton add = Theme.secondaryButton("+ Add set");
            add.addActionListener(e -> addSet(""));
            JButton remove = Theme.secondaryButton("Remove last set");
            remove.addActionListener(e -> {
                if (fields.size() > 1) {
                    fields.remove(fields.size() - 1);
                    setRows.remove(setRows.getComponentCount() - 1);
                    setRows.revalidate();
                    setRows.repaint();
                }
            });
            actions.add(add);
            actions.add(remove);
            panel.add(actions, BorderLayout.SOUTH);
            for (int set = 0; set < exercise.getSets(); set++) addSet("");
        }

        void addSet(String value) {
            JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
            row.setOpaque(false);
            JTextField field = new JTextField(value, 7);
            row.add(new JLabel("Set " + (fields.size() + 1)));
            row.add(field);
            row.add(new JLabel(exercise.getUnit()));
            fields.add(field);
            setRows.add(row);
            setRows.revalidate();
            setRows.repaint();
        }

        void restore(List<String> values) {
            fields.clear();
            setRows.removeAll();
            for (String value : values.isEmpty() ? List.of("") : values) addSet(value);
        }

        List<String> values() {
            return fields.stream().map(field -> field.getText().trim()).toList();
        }

        List<Integer> readValues() {
            List<Integer> result = new ArrayList<>();
            for (int i = 0; i < fields.size(); i++) {
                JTextField field = fields.get(i);
                field.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
                String raw = field.getText().trim();
                if (raw.isEmpty()) continue;
                try {
                    int amount = Integer.parseInt(raw);
                    if (amount < 1) throw new NumberFormatException();
                    result.add(amount);
                } catch (NumberFormatException e) {
                    field.setBorder(BorderFactory.createLineBorder(Theme.DANGER, 2));
                    field.requestFocusInWindow();
                    throw new IllegalArgumentException(exercise.getName() + ", set " + (i + 1)
                            + ": enter a positive whole number of " + exercise.getUnit() + ".");
                }
            }
            return result;
        }
    }

    private void showError(String text) {
        message.setForeground(Theme.DANGER);
        message.setText(text);
    }
}
