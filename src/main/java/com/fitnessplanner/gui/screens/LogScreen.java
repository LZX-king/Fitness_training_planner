package com.fitnessplanner.gui.screens;

import com.fitnessplanner.exception.InvalidInputException;
import com.fitnessplanner.exception.PlanDataException;
import com.fitnessplanner.gui.AppContext;
import com.fitnessplanner.gui.ScreenNavigator;
import com.fitnessplanner.gui.Theme;
import com.fitnessplanner.model.Exercise;
import com.fitnessplanner.model.PlanDay;
import com.fitnessplanner.model.TrainingPlan;
import com.fitnessplanner.model.TrainingSession;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
    private final JTextField dateField = new JTextField(LocalDate.now().toString(), 11);
    private final JComboBox<PlanDay> dayBox = new JComboBox<>();
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Exercise", "Planned", "Actual sets"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return column == 2;
        }
    };
    private final JTable table = new JTable(model);
    private final JTextArea message = new JTextArea(5, 1);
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
        TrainingPlan selected;
        try {
            selected = context.getLogService().getSelectedPlan();
        } catch (InvalidInputException | PlanDataException e) {
            showEmpty(e.getMessage());
            return;
        }

        plan = selected;
        planLabel.setText(plan.getId() + "  " + plan.getName());
        if (!plan.getId().equals(loadedPlanId)) {
            loadedPlanId = plan.getId();
            reloadDays();
        }
        cards.show(body, "form");
    }

    private JPanel buildFormPanel() {
        JPanel card = card();

        planLabel.setFont(Theme.font(Font.BOLD, 14));
        planLabel.setForeground(Theme.TEXT);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        controls.setOpaque(false);
        controls.add(planLabel);

        JLabel dateLabel = body("Date");
        dateLabel.setForeground(Theme.TEXT);
        controls.add(dateLabel);
        dateField.setPreferredSize(new Dimension(110, 28));
        controls.add(dateField);

        JLabel dayLabel = body("Day");
        dayLabel.setForeground(Theme.TEXT);
        controls.add(dayLabel);
        dayBox.setPreferredSize(new Dimension(280, 28));
        dayBox.addActionListener(e -> reloadTable());
        controls.add(dayBox);

        card.add(controls, BorderLayout.NORTH);

        table.setRowHeight(30);
        table.setFillsViewportHeight(true);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.getTableHeader().setReorderingAllowed(false);
        table.getColumnModel().getColumn(0).setPreferredWidth(300);
        table.getColumnModel().getColumn(1).setPreferredWidth(150);
        table.getColumnModel().getColumn(2).setPreferredWidth(220);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.SURFACE);
        card.add(scroll, BorderLayout.CENTER);

        JButton save = Theme.primaryButton("Save session");
        save.addActionListener(e -> saveSession());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 8));
        actions.setOpaque(false);
        actions.add(save);

        JPanel footer = new JPanel(new BorderLayout(0, 4));
        footer.setOpaque(false);
        footer.add(body("Type 4x6 for 4 sets of 6 reps, or 12,10,8 for each set. "
                        + "Leave a row blank to skip it."),
                BorderLayout.NORTH);
        footer.add(actions, BorderLayout.CENTER);
        footer.add(message, BorderLayout.SOUTH);

        message.setEditable(false);
        message.setOpaque(false);
        message.setLineWrap(true);
        message.setWrapStyleWord(true);
        message.setFont(Theme.font(Font.PLAIN, 12));
        message.setForeground(Theme.MUTED);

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
        model.setRowCount(0);
        PlanDay day = (PlanDay) dayBox.getSelectedItem();
        if (day == null) {
            return;
        }
        for (Exercise exercise : day.getExercises()) {
            model.addRow(new Object[]{exercise.getName(), exercise.getDosage(), ""});
        }
    }

    private void saveSession() {
        if (plan == null) {
            return;
        }
        if (table.isEditing() && !table.getCellEditor().stopCellEditing()) {
            showMessage("Finish editing the actual sets before saving.", false);
            return;
        }

        LocalDate date;
        String rawDate = dateField.getText().trim();
        try {
            date = rawDate.isEmpty() ? LocalDate.now() : LocalDate.parse(rawDate);
        } catch (DateTimeParseException e) {
            showMessage("Date must use YYYY-MM-DD, for example 2026-10-02.", false);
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
                    .recordSession(date, day.getDayNumber(), actualSets);
            clearActualSets();
            showSavedFeedback(session, day);
        } catch (InvalidInputException | PlanDataException e) {
            showMessage("Could not save the session: " + e.getMessage(), false);
        }
    }

    private void showSavedFeedback(TrainingSession session, PlanDay day) {
        try {
            List<TrainingSession> history = context.getLogService().history();
            var feedback = context.getFeedbackService().summarize(session, history);
            var week = context.getFeedbackService().summarizeWeek(
                    session, history, plan.getDaysPerWeek(), LocalDate.now());
            showMessage("Session saved for " + session.getDate() + ", " + day.getTitle() + ".\n"
                    + "This session: " + feedback.exerciseCount() + " exercises, "
                    + feedback.totalSetCount() + " sets. Total sessions: "
                    + feedback.totalSessionCount() + ".\n"
                    + "Training days this week: " + week.completedDays() + " / "
                    + week.plannedDaysPerWeek() + ".\n"
                    + feedback.encouragement(), true);
        } catch (RuntimeException e) {
            showMessage("Session saved (ID: " + session.getSessionId()
                    + "), but feedback could not be shown: " + e.getMessage(), false);
        }
    }

    /** 表格第 3 列支持 4x6 与 12,10,8 两种写法；空白行表示跳过该动作。 */
    private Map<Integer, List<Integer>> readActualSets() {
        Map<Integer, List<Integer>> actualSets = new LinkedHashMap<>();

        for (int row = 0; row < model.getRowCount(); row++) {
            String raw = String.valueOf(model.getValueAt(row, 2)).trim();
            if (raw.isEmpty()) {
                continue;
            }

            String exerciseName = String.valueOf(model.getValueAt(row, 0));
            try {
                actualSets.put(row + 1, ActualSetsParser.parse(raw));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException(exerciseName + ": " + e.getMessage());
            }
        }
        return actualSets;
    }

    private void clearActualSets() {
        for (int row = 0; row < model.getRowCount(); row++) {
            model.setValueAt("", row, 2);
        }
    }

    private void showMessage(String text, boolean success) {
        message.setText(text);
        message.setForeground(success ? Theme.ACCENT : Theme.DANGER);
    }
}
