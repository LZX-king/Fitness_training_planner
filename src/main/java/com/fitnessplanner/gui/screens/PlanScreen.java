package com.fitnessplanner.gui.screens;

import com.fitnessplanner.exception.PlanDataException;
import com.fitnessplanner.gui.AppContext;
import com.fitnessplanner.gui.ScreenNavigator;
import com.fitnessplanner.gui.Theme;
import com.fitnessplanner.model.SelectedPlan;
import com.fitnessplanner.model.TrainingPlan;
import com.fitnessplanner.model.UserProfile;
import com.fitnessplanner.model.enums.ExperienceLevel;
import com.fitnessplanner.model.enums.Gender;
import com.fitnessplanner.model.enums.SessionDuration;
import com.fitnessplanner.model.enums.TrainingGoal;
import com.fitnessplanner.service.PlanMatcher.PlanMatch;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;

/**
 * 选计划：填写资料 → 计划匹配 → 保存选定。
 * <p>
 * 业务规则不在这里复制：资料校验交给 UserProfile，匹配交给 PlanMatcher，
 * 保存交给 PlanSelectionStore，界面只负责收集输入与展示结果。
 */
public final class PlanScreen extends ScreenPanel {

    private static final long serialVersionUID = 1L;

    private final AppContext context;

    private final JTextField nameField = new JTextField();
    private final JComboBox<Gender> genderBox = new JComboBox<>(Gender.values());
    private final JSpinner ageSpinner = new JSpinner(
            new SpinnerNumberModel(25, UserProfile.MIN_AGE, UserProfile.MAX_AGE, 1));
    private final JSpinner heightSpinner = new JSpinner(
            new SpinnerNumberModel(170, UserProfile.MIN_HEIGHT_CM, UserProfile.MAX_HEIGHT_CM, 1));
    private final JSpinner weightSpinner = new JSpinner(
            new SpinnerNumberModel(70.0, UserProfile.MIN_WEIGHT_KG, UserProfile.MAX_WEIGHT_KG, 0.5));
    private final JComboBox<ExperienceLevel> levelBox = new JComboBox<>(ExperienceLevel.values());
    private final JComboBox<TrainingGoal> goalBox = new JComboBox<>(TrainingGoal.values());
    private final JSpinner daysSpinner = new JSpinner(
            new SpinnerNumberModel(3, UserProfile.MIN_DAYS_PER_WEEK, UserProfile.MAX_DAYS_PER_WEEK, 1));
    private final JComboBox<SessionDuration> durationBox = new JComboBox<>(SessionDuration.values());

    private final DefaultTableModel matchModel = new DefaultTableModel(
            new Object[]{"Plan", "Name", "Days", "Minutes", "Exercises"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable matchTable = new JTable(matchModel);
    private final JTextArea adviceArea = new JTextArea();
    private final JTextArea message = new JTextArea(2, 1);
    private final JButton saveButton = Theme.primaryButton("Save selection");

    private List<PlanMatch> matches = List.of();
    private UserProfile lastProfile;

    public PlanScreen(AppContext context, ScreenNavigator navigator) {
        super(navigator);
        this.context = context;

        addHeader("Choose Plan", "Answer a few questions and get a plan that fits you.");

        JPanel columns = new JPanel(new BorderLayout(20, 0));
        columns.setOpaque(false);
        columns.add(buildFormCard(), BorderLayout.WEST);
        columns.add(buildResultsCard(), BorderLayout.CENTER);
        add(columns, BorderLayout.CENTER);
    }

    @Override
    public Screen getScreen() {
        return Screen.PLAN;
    }

    private JPanel buildFormCard() {
        JPanel card = card();
        card.setPreferredSize(new Dimension(360, 0));
        card.add(sectionTitle("Your training profile"), BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 0, 3, 8);
        c.anchor = GridBagConstraints.LINE_END;

        int row = 0;
        addRow(form, c, row++, "Name", nameField);
        addRow(form, c, row++, "Gender", genderBox);
        addRow(form, c, row++, "Age", ageSpinner);
        addRow(form, c, row++, "Height (cm)", heightSpinner);
        addRow(form, c, row++, "Weight (kg)", weightSpinner);
        addRow(form, c, row++, "Experience", levelBox);
        addRow(form, c, row++, "Goal", goalBox);
        addRow(form, c, row++, "Days per week", daysSpinner);
        addRow(form, c, row++, "Session length", durationBox);

        JButton find = Theme.primaryButton("Find matching plans");
        find.addActionListener(e -> findMatches());

        JPanel findRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 8));
        findRow.setOpaque(false);
        findRow.add(find);

        c.gridx = 0;
        c.gridy = row;
        c.gridwidth = 2;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.LINE_START;
        form.add(findRow, c);

        card.add(form, BorderLayout.CENTER);

        message.setEditable(false);
        message.setOpaque(false);
        message.setLineWrap(true);
        message.setWrapStyleWord(true);
        message.setFont(Theme.font(Font.PLAIN, 12));
        message.setForeground(Theme.MUTED);
        message.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(message, BorderLayout.NORTH);
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    private void addRow(JPanel form, GridBagConstraints c, int row, String labelText,
                        JComponent field) {
        JLabel label = body(labelText);
        label.setForeground(Theme.TEXT);
        label.setFont(Theme.font(Font.PLAIN, 13));

        c.gridx = 0;
        c.gridy = row;
        c.gridwidth = 1;
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        form.add(label, c);

        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        field.setPreferredSize(new Dimension(190, 28));
        form.add(field, c);
    }

    private JPanel buildResultsCard() {
        JPanel card = card();
        card.add(sectionTitle("Matching plans"), BorderLayout.NORTH);

        matchTable.setRowHeight(28);
        matchTable.setFillsViewportHeight(true);
        matchTable.setShowGrid(false);
        matchTable.setIntercellSpacing(new Dimension(0, 1));
        matchTable.getTableHeader().setReorderingAllowed(false);
        matchTable.getColumnModel().getColumn(0).setPreferredWidth(70);
        matchTable.getColumnModel().getColumn(1).setPreferredWidth(240);
        matchTable.getColumnModel().getColumn(2).setPreferredWidth(60);
        matchTable.getColumnModel().getColumn(3).setPreferredWidth(75);
        matchTable.getColumnModel().getColumn(4).setPreferredWidth(80);

        JScrollPane tableScroll = new JScrollPane(matchTable);
        tableScroll.setBorder(BorderFactory.createEmptyBorder());
        tableScroll.getViewport().setBackground(Theme.SURFACE);

        JPanel results = new JPanel(new BorderLayout(0, 14));
        results.setOpaque(false);
        results.add(tableScroll, BorderLayout.CENTER);

        JPanel adviceCard = new JPanel(new BorderLayout(0, 8));
        adviceCard.setOpaque(false);
        adviceCard.add(sectionTitle("What this means for you"), BorderLayout.NORTH);

        adviceArea.setEditable(false);
        adviceArea.setLineWrap(true);
        adviceArea.setWrapStyleWord(true);
        adviceArea.setFont(Theme.font(Font.PLAIN, 13));
        adviceArea.setForeground(Theme.TEXT);
        adviceArea.setBackground(Theme.SURFACE);
        adviceArea.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));

        JScrollPane adviceScroll = new JScrollPane(adviceArea);
        adviceScroll.setBorder(BorderFactory.createEmptyBorder());
        adviceScroll.setPreferredSize(new Dimension(0, 110));
        adviceScroll.getViewport().setBackground(Theme.SURFACE);
        adviceCard.add(adviceScroll, BorderLayout.CENTER);

        results.add(adviceCard, BorderLayout.SOUTH);
        card.add(results, BorderLayout.CENTER);

        saveButton.setEnabled(false);
        saveButton.addActionListener(e -> saveSelection());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actions.setOpaque(false);
        actions.add(saveButton);
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private void findMatches() {
        UserProfile profile;
        try {
            profile = new UserProfile(
                    nameField.getText(),
                    (Gender) genderBox.getSelectedItem(),
                    (Integer) ageSpinner.getValue(),
                    (Integer) heightSpinner.getValue(),
                    ((Number) weightSpinner.getValue()).doubleValue(),
                    (ExperienceLevel) levelBox.getSelectedItem(),
                    (TrainingGoal) goalBox.getSelectedItem(),
                    (Integer) daysSpinner.getValue(),
                    (SessionDuration) durationBox.getSelectedItem());
        } catch (RuntimeException e) {
            showMessage(e.getMessage(), false);
            return;
        }

        matches = context.getPlanMatcher().match(profile);
        lastProfile = profile;
        matchModel.setRowCount(0);
        adviceArea.setText("");

        if (matches.isEmpty()) {
            saveButton.setEnabled(false);
            showMessage("No preset plan for \"" + profile.getGoal().getLabel()
                    + "\" at " + profile.getExperienceLevel().getLabel() + " level.", false);
            return;
        }

        for (PlanMatch match : matches) {
            TrainingPlan plan = match.getPlan();
            matchModel.addRow(new Object[]{
                    plan.getId(), plan.getName(), plan.getDaysPerWeek(),
                    plan.getMinutes(), plan.getExerciseCount()
            });
        }
        matchTable.setRowSelectionInterval(0, 0);

        List<TrainingPlan> candidates = new ArrayList<>();
        for (PlanMatch match : matches) {
            candidates.add(match.getPlan());
        }
        StringBuilder notes = new StringBuilder();
        for (String note : context.getBodyMetricsAdvisor()
                .advise(profile, matches.get(0).getPlan(), candidates)) {
            notes.append("- ").append(note).append("\n\n");
        }
        adviceArea.setText(notes.toString().stripTrailing());
        adviceArea.setCaretPosition(0);

        saveButton.setEnabled(true);
        showMessage(matches.size() + " plans matched, best fit first.", true);
    }

    private void saveSelection() {
        int row = matchTable.getSelectedRow();
        if (row < 0 || row >= matches.size() || lastProfile == null) {
            showMessage("Select a plan in the list first.", false);
            return;
        }

        TrainingPlan plan = matches.get(row).getPlan();
        try {
            context.getSelectionStore().save(SelectedPlan.now(plan, lastProfile.getName()));
        } catch (PlanDataException e) {
            showMessage("Could not save the selection: " + e.getMessage(), false);
            return;
        }

        showMessage("Selected " + plan.getLabel() + ". Home and Creators now use it.", true);
        navigator.refreshStatus();
    }

    private void showMessage(String text, boolean success) {
        message.setText(text);
        message.setForeground(success ? Theme.ACCENT : Theme.DANGER);
    }
}
