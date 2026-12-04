package com.fitnessplanner.gui.screens;

import com.fitnessplanner.exception.InvalidInputException;
import com.fitnessplanner.exception.PlanDataException;
import com.fitnessplanner.gui.AppContext;
import com.fitnessplanner.gui.ScreenNavigator;
import com.fitnessplanner.gui.Theme;
import com.fitnessplanner.model.Exercise;
import com.fitnessplanner.model.ExerciseFeeling;
import com.fitnessplanner.model.PlanDay;
import com.fitnessplanner.model.TrainingPlan;
import com.fitnessplanner.model.TrainingSession;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.SpinnerDateModel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashMap;
import java.util.HashSet;

/**
 * 记录训练：在当前选定的计划里选训练日和日期，逐个动作填写实际完成的组内数量。
 * <p>
 * 保存时把表格整理成 TrainingLogService 需要的 Map，实际校验仍由服务层负责。
 */
public final class LogScreen extends ScreenPanel {

    private final AppContext context;
    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);

    private final JLabel planLabel = new JLabel();
    private final JSpinner dateSpinner = new JSpinner(new SpinnerDateModel());
    private final JComboBox<PlanDay> dayBox = new JComboBox<>();
    private final JPanel entryList = new JPanel();
    private final List<ExerciseInput> entries = new ArrayList<>();
    private final Map<String, List<List<String>>> drafts = new LinkedHashMap<>();
    private final Map<String, Map<String, ExerciseFeeling>> feelingDrafts = new HashMap<>();
    private final Map<String, Set<String>> homeChecks = new HashMap<>();
    private final Map<String, Set<String>> autoFilled = new HashMap<>();
    private String currentDraftKey;
    private final JLabel entrySummary = new JLabel("Fill at least one set to record a session.");
    private final JButton viewSavedButton = Theme.secondaryButton("View saved session");
    private String savedSessionId;
    private final JLabel statusMessage = new JLabel(" ");
    private final JTextArea feedbackArea = new JTextArea(4, 1);
    private final JPanel feedbackCard = new JPanel(new BorderLayout(0, 8));
    private final JLabel emptyMessage = new JLabel();

    private TrainingPlan plan;
    private String loadedPlanId;

    public LogScreen(AppContext context, ScreenNavigator navigator) {
        super(navigator);
        this.context = context;

        addHeader("Record Session", "Log what you actually completed today.");

        body.setOpaque(false);
        body.add(buildFormPanel(), "form");
        body.add(buildEmptyPanel(), "empty");
        add(body, BorderLayout.CENTER);
    }

    @Override
    public Screen getScreen() {
        return Screen.LOG;
    }

    @Override
    public void onShow() {
        clearSavedResult();
        TrainingPlan selected;
        try {
            selected = context.getLogService().getSelectedPlan();
        } catch (InvalidInputException | PlanDataException e) {
            showEmpty(e.getMessage());
            return;
        }

        if (plan != null && !plan.getId().equals(selected.getId())) saveDraft();
        plan = selected;
        planLabel.setText(plan.getId() + "  " + plan.getName());
        if (!plan.getId().equals(loadedPlanId)) {
            loadedPlanId = plan.getId();
            reloadDays();
        } else {
            reloadTable();
        }
        cards.show(body, "form");
    }

    public void selectDayNumber(int dayNumber) {
        for (int i = 0; i < dayBox.getItemCount(); i++) {
            if (dayBox.getItemAt(i).getDayNumber() == dayNumber) {
                dayBox.setSelectedIndex(i);
                reloadTable();
                return;
            }
        }
    }

    /** Apply Home marks as editable defaults, preserving any values the user entered. */
    public void syncHomeChecklist(String planId, int dayNumber, Set<String> exerciseIds) {
        String key = planId + ":" + dayNumber;
        Set<String> previous = homeChecks.getOrDefault(key, Set.of());
        saveDraft();
        homeChecks.put(key, Set.copyOf(exerciseIds));
        if (plan == null || !plan.getId().equals(planId)) return;
        PlanDay day = plan.getDays().stream().filter(item -> item.getDayNumber() == dayNumber)
                .findFirst().orElse(null);
        if (day == null) return;
        List<List<String>> values = draftRows(key, day);
        Set<String> generated = autoFilled.computeIfAbsent(key, ignored -> new HashSet<>());
        for (int i = 0; i < day.getExercises().size(); i++) {
            Exercise exercise = day.getExercises().get(i);
            String id = exercise.getExerciseId();
            if (previous.contains(id) && !exerciseIds.contains(id) && generated.remove(id)
                    && values.get(i).equals(plannedValues(exercise))) {
                values.set(i, List.of(""));
            }
        }
        if (key.equals(currentDraftKey)) {
            currentDraftKey = null;
            reloadTable();
        }
    }

    private JPanel buildFormPanel() {
        JPanel card = card();

        planLabel.setFont(Theme.font(Font.BOLD, 14));
        planLabel.setForeground(Theme.TEXT);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        controls.setOpaque(false);

        JLabel dateLabel = body("Date");
        dateLabel.setForeground(Theme.TEXT);
        controls.add(dateLabel);
        dateSpinner.setEditor(new JSpinner.DateEditor(dateSpinner, "yyyy-MM-dd"));
        dateSpinner.setPreferredSize(new Dimension(120, 28));
        dateSpinner.addChangeListener(e -> clearSavedResult());
        ((JSpinner.DateEditor) dateSpinner.getEditor()).getTextField().getDocument()
                .addDocumentListener(new DocumentListener() {
                    public void insertUpdate(DocumentEvent e) { clearSavedResult(); }
                    public void removeUpdate(DocumentEvent e) { clearSavedResult(); }
                    public void changedUpdate(DocumentEvent e) { clearSavedResult(); }
                });
        controls.add(dateSpinner);
        JButton today = Theme.secondaryButton("Today");
        today.addActionListener(e -> dateSpinner.setValue(new Date()));
        controls.add(today);

        JLabel dayLabel = body("Day");
        dayLabel.setForeground(Theme.TEXT);
        controls.add(dayLabel);
        dayBox.setPreferredSize(new Dimension(280, 28));
        dayBox.addActionListener(e -> {
            clearSavedResult();
            reloadTable();
        });
        controls.add(dayBox);

        JTextArea inputHint = new JTextArea("Actions marked done on Home start with their planned sets and amounts. Edit them to match what you actually did, then save. Blank exercises are skipped; drafts stay when switching training days.", 2, 1);
        inputHint.setEditable(false);
        inputHint.setOpaque(false);
        inputHint.setLineWrap(true);
        inputHint.setWrapStyleWord(true);
        inputHint.setFont(Theme.font(Font.PLAIN, 12));
        inputHint.setForeground(Theme.MUTED);
        JPanel inputHeader = new JPanel(new BorderLayout(0, 12));
        inputHeader.setOpaque(false);
        JPanel contextHeader = new JPanel(new BorderLayout(0, 8));
        contextHeader.setOpaque(false);
        contextHeader.add(planLabel, BorderLayout.NORTH);
        contextHeader.add(controls, BorderLayout.SOUTH);
        inputHeader.add(contextHeader, BorderLayout.NORTH);
        inputHeader.add(inputHint, BorderLayout.SOUTH);
        card.add(inputHeader, BorderLayout.NORTH);

        entryList.setLayout(new BoxLayout(entryList, BoxLayout.Y_AXIS));
        entryList.setBackground(Theme.SURFACE);
        JScrollPane scroll = new JScrollPane(entryList);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.SURFACE);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        card.add(scroll, BorderLayout.CENTER);

        JButton save = Theme.primaryButton("Save session");
        save.addActionListener(e -> saveSession());
        viewSavedButton.setVisible(false);
        viewSavedButton.addActionListener(e -> {
            if (savedSessionId != null) navigator.showHistorySession(savedSessionId);
        });

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 8));
        actions.setOpaque(false);
        actions.add(save);
        actions.add(viewSavedButton);

        JPanel footer = new JPanel(new BorderLayout(0, 8));
        footer.setOpaque(false);
        entrySummary.setFont(Theme.font(Font.PLAIN, 12));
        entrySummary.setForeground(Theme.MUTED);
        JPanel actionGroup = new JPanel(new BorderLayout(0, 4));
        actionGroup.setOpaque(false);
        actionGroup.add(entrySummary, BorderLayout.NORTH);
        actionGroup.add(actions, BorderLayout.CENTER);
        footer.add(actionGroup, BorderLayout.NORTH);
        statusMessage.setFont(Theme.font(Font.PLAIN, 12));
        statusMessage.setForeground(Theme.MUTED);
        footer.add(statusMessage, BorderLayout.CENTER);

        feedbackCard.setBackground(new Color(0xF1F8F1));
        feedbackCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.ACCENT, 1),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        JLabel feedbackTitle = new JLabel("Training feedback");
        feedbackTitle.setFont(Theme.font(Font.BOLD, 14));
        feedbackTitle.setForeground(Theme.ACCENT);
        feedbackCard.add(feedbackTitle, BorderLayout.NORTH);
        feedbackArea.setEditable(false);
        feedbackArea.setOpaque(false);
        feedbackArea.setLineWrap(true);
        feedbackArea.setWrapStyleWord(true);
        feedbackArea.setFont(Theme.font(Font.PLAIN, 13));
        feedbackArea.setForeground(Theme.TEXT);
        feedbackCard.add(feedbackArea, BorderLayout.CENTER);
        feedbackCard.setVisible(false);
        footer.add(feedbackCard, BorderLayout.SOUTH);

        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildEmptyPanel() {
        JPanel card = card();

        JPanel text = new JPanel(new BorderLayout(0, 8));
        text.setOpaque(false);
        text.add(sectionTitle("No plan selected yet"), BorderLayout.NORTH);
        emptyMessage.setFont(Theme.font(Font.PLAIN, 13));
        emptyMessage.setForeground(Theme.MUTED);
        text.add(emptyMessage, BorderLayout.CENTER);
        card.add(text, BorderLayout.CENTER);

        JButton choose = Theme.primaryButton("Choose a plan");
        choose.addActionListener(e -> navigator.showScreen(Screen.PLAN));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actions.setOpaque(false);
        actions.add(choose);
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private void showEmpty(String reason) {
        emptyMessage.setText(reason);
        cards.show(body, "empty");
    }

    private void reloadDays() {
        dayBox.removeAllItems();
        for (PlanDay day : plan.getDays()) {
            dayBox.addItem(day);
        }
        dayBox.setSelectedIndex(0);
        reloadTable();
    }

    private void reloadTable() {
        saveDraft();
        entryList.removeAll();
        entries.clear();
        PlanDay day = (PlanDay) dayBox.getSelectedItem();
        if (day == null) {
            currentDraftKey = null;
            return;
        }
        currentDraftKey = plan.getId() + ":" + day.getDayNumber();
        List<List<String>> values = draftRows(currentDraftKey, day);
        Map<String, ExerciseFeeling> feelings = feelingDrafts.getOrDefault(currentDraftKey, Map.of());
        Set<String> marked = homeChecks.getOrDefault(currentDraftKey, Set.of());
        Set<String> generated = autoFilled.computeIfAbsent(currentDraftKey,
                ignored -> new HashSet<>());
        for (int i = 0; i < day.getExercises().size(); i++) {
            Exercise exercise = day.getExercises().get(i);
            if (marked.contains(exercise.getExerciseId()) && values.get(i).stream()
                    .allMatch(String::isBlank)) {
                values.set(i, plannedValues(exercise));
                generated.add(exercise.getExerciseId());
            }
            ExerciseInput input = new ExerciseInput(exercise, i + 1);
            entries.add(input);
            entryList.add(input.panel);
            entryList.add(Box.createVerticalStrut(8));
            if (values != null && i < values.size()) {
                input.restore(values.get(i));
            }
            input.feelingPicker.select(feelings.get(exercise.getExerciseId()));
        }
        entryList.revalidate();
        entryList.repaint();
        updateSummary();
    }

    private List<List<String>> draftRows(String key, PlanDay day) {
        return drafts.computeIfAbsent(key, ignored -> {
            List<List<String>> blank = new ArrayList<>();
            for (Exercise exercise : day.getExercises()) {
                blank.add(java.util.Collections.nCopies(exercise.getSets(), ""));
            }
            return blank;
        });
    }

    private static List<String> plannedValues(Exercise exercise) {
        List<String> values = new ArrayList<>();
        for (int set = 0; set < exercise.getSets(); set++) {
            values.add(String.valueOf(exercise.getAmount()));
        }
        return values;
    }

    private void saveDraft() {
        if (currentDraftKey == null) return;
        List<List<String>> values = new ArrayList<>();
        for (ExerciseInput input : entries) values.add(input.values());
        drafts.put(currentDraftKey, values);
        Map<String, ExerciseFeeling> feelings = new HashMap<>();
        for (ExerciseInput input : entries) {
            if (input.feelingPicker.selected() != null) {
                feelings.put(input.exercise.getExerciseId(), input.feelingPicker.selected());
            }
        }
        feelingDrafts.put(currentDraftKey, feelings);
    }

    private void saveSession() {
        if (plan == null) {
            return;
        }
        LocalDate date;
        try {
            dateSpinner.commitEdit();
            date = ((Date) dateSpinner.getValue()).toInstant()
                    .atZone(ZoneId.systemDefault()).toLocalDate();
        } catch (java.text.ParseException e) {
            showMessage("Choose a valid training date.", false);
            return;
        }
        if (date.isAfter(LocalDate.now())) {
            showMessage("Training date cannot be in the future.", false);
            return;
        }

        PlanDay day = (PlanDay) dayBox.getSelectedItem();
        if (day == null) {
            showMessage("Choose a training day first.", false);
            return;
        }

        Map<Integer, List<Integer>> actualSets;
        try {
            actualSets = readActualSets();
        } catch (IllegalArgumentException e) {
            showMessage(e.getMessage(), false);
            return;
        }
        if (actualSets.isEmpty()) {
            showMessage("Enter at least one exercise you completed.", false);
            return;
        }

        try {
            TrainingSession session = context.getLogService()
                    .recordSession(date, day.getDayNumber(), actualSets, readFeelings(actualSets));
            clearActualSets();
            showSavedFeedback(session, day);
        } catch (InvalidInputException | PlanDataException e) {
            showMessage("Could not save the session: " + e.getMessage(), false);
        }
    }

    private void showSavedFeedback(TrainingSession session, PlanDay day) {
        savedSessionId = session.getSessionId();
        try {
            List<TrainingSession> history = context.getLogService().history();
            var feedback = context.getFeedbackService().summarize(session, history);
            var week = context.getFeedbackService().summarizeWeek(
                    session, history, plan.getDaysPerWeek(), LocalDate.now());
            showMessage("Session saved for " + session.getDate() + ", " + day.getTitle() + ".", true);
            feedbackArea.setText("This session: " + feedback.exerciseCount() + " exercises, "
                    + feedback.totalSetCount() + " sets. Total sessions: "
                    + feedback.totalSessionCount() + ".\n"
                    + "Training days this week: " + week.completedDays() + " / "
                    + week.plannedDaysPerWeek() + ".\n"
                    + feedback.encouragement());
            feedbackCard.setVisible(true);
            navigator.showCelebration(feedback.encouragement());
        } catch (RuntimeException e) {
            showMessage("Session saved (ID: " + session.getSessionId()
                    + "), but feedback could not be shown: " + e.getMessage(), false);
        }
        viewSavedButton.setVisible(true);
    }

    /** Each entered set is a separate positive integer; blank exercises are skipped. */
    private Map<Integer, List<Integer>> readActualSets() {
        Map<Integer, List<Integer>> actualSets = new LinkedHashMap<>();
        for (int row = 0; row < entries.size(); row++) {
            List<Integer> values = entries.get(row).readValues();
            if (!values.isEmpty()) actualSets.put(row + 1, values);
        }
        return actualSets;
    }

    private Map<Integer, ExerciseFeeling> readFeelings(Map<Integer, List<Integer>> actualSets) {
        Map<Integer, ExerciseFeeling> feelings = new HashMap<>();
        for (Integer number : actualSets.keySet()) {
            ExerciseFeeling feeling = entries.get(number - 1).feelingPicker.selected();
            if (feeling != null) feelings.put(number, feeling);
        }
        return feelings;
    }

    private void clearActualSets() {
        drafts.remove(currentDraftKey);
        feelingDrafts.remove(currentDraftKey);
        homeChecks.remove(currentDraftKey);
        autoFilled.remove(currentDraftKey);
        currentDraftKey = null;
        reloadTable();
    }

    private void updateSummary() {
        int exerciseCount = 0;
        int setCount = 0;
        for (ExerciseInput input : entries) {
            int completed = (int) input.values().stream().filter(value -> !value.isBlank()).count();
            if (completed > 0) exerciseCount++;
            setCount += completed;
        }
        entrySummary.setText(exerciseCount == 0
                ? "Fill at least one set to record a session."
                : "Ready to save: " + exerciseCount + " exercises · " + setCount + " sets");
    }

    private final class ExerciseInput {
        private final Exercise exercise;
        private final JPanel panel = new JPanel(new BorderLayout(0, 8));
        private final JPanel setRows = new JPanel();
        private final List<JTextField> fields = new ArrayList<>();
        private final ExerciseFeelingPicker feelingPicker = new ExerciseFeelingPicker();

        ExerciseInput(Exercise exercise, int number) {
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
            title.setForeground(Theme.TEXT);
            panel.add(title, BorderLayout.NORTH);
            setRows.setOpaque(false);
            setRows.setLayout(new BoxLayout(setRows, BoxLayout.Y_AXIS));
            JPanel inputs = new JPanel(new FlowLayout(FlowLayout.LEFT, 28, 0));
            inputs.setOpaque(false);
            inputs.add(setRows);
            inputs.add(feelingPicker);
            panel.add(inputs, BorderLayout.CENTER);
            JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
            actions.setOpaque(false);
            JButton add = Theme.secondaryButton("+ Add set");
            add.addActionListener(e -> addSet(""));
            JButton remove = Theme.secondaryButton("Remove last set");
            remove.addActionListener(e -> {
                if (fields.size() > 1) {
                    fields.remove(fields.size() - 1);
                    setRows.remove(setRows.getComponentCount() - 1);
                    renumber();
                    setRows.revalidate();
                    setRows.repaint();
                    updateSummary();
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
            JLabel label = new JLabel("Set " + (fields.size() + 1));
            label.setPreferredSize(new Dimension(48, 24));
            JTextField field = new JTextField(value, 7);
            field.getDocument().addDocumentListener(new DocumentListener() {
                public void insertUpdate(DocumentEvent e) { updateSummary(); }
                public void removeUpdate(DocumentEvent e) { updateSummary(); }
                public void changedUpdate(DocumentEvent e) { updateSummary(); }
            });
            row.add(label);
            row.add(field);
            row.add(new JLabel(exercise.getUnit()));
            fields.add(field);
            setRows.add(row);
            setRows.revalidate();
            setRows.repaint();
            updateSummary();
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

        void renumber() {
            for (int i = 0; i < setRows.getComponentCount(); i++) {
                JPanel row = (JPanel) setRows.getComponent(i);
                ((JLabel) row.getComponent(0)).setText("Set " + (i + 1));
            }
        }
    }

    private void showMessage(String text, boolean success) {
        feedbackCard.setVisible(false);
        viewSavedButton.setVisible(false);
        statusMessage.setText(text);
        statusMessage.setForeground(success ? Theme.ACCENT : Theme.DANGER);
    }

    private void clearSavedResult() {
        savedSessionId = null;
        feedbackCard.setVisible(false);
        viewSavedButton.setVisible(false);
        statusMessage.setText(" ");
    }
}
