package com.fitnessplanner.gui.screens;

import com.fitnessplanner.exception.PlanDataException;
import com.fitnessplanner.gui.AppContext;
import com.fitnessplanner.gui.ScreenNavigator;
import com.fitnessplanner.gui.Theme;
import com.fitnessplanner.model.SelectedPlan;
import com.fitnessplanner.model.Exercise;
import com.fitnessplanner.model.PlanDay;
import com.fitnessplanner.model.TrainingPlan;
import com.fitnessplanner.model.UserProfile;
import com.fitnessplanner.model.UsedPlan;
import com.fitnessplanner.model.enums.ExperienceLevel;
import com.fitnessplanner.model.enums.Gender;
import com.fitnessplanner.model.enums.SessionDuration;
import com.fitnessplanner.model.enums.TrainingGoal;
import com.fitnessplanner.service.PlanMatcher.PlanMatch;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import java.util.Optional;

/**
 * 选计划：显示已保存的资料 → 计划匹配 → 保存选定。
 * <p>
 * 资料保存后由 ProfileStore 存档，再次进入界面时直接显示摘要并复用匹配结果；
 * 需要改动时点「Edit profile」切回表单，保存成功后回到摘要。
 * 业务规则仍交给 UserProfile、PlanMatcher 与 PlanSelectionStore。
 */
public final class PlanScreen extends ScreenPanel {

    private static final long serialVersionUID = 1L;

    private final AppContext context;

    private final CardLayout profileCards = new CardLayout();
    private final JPanel profileViews = new JPanel(profileCards);
    private final JPanel summaryGrid = new JPanel(new GridBagLayout());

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
    private final JPanel usedCards = new JPanel();
    private final JLabel usedMessage = new JLabel();
    private final JLabel usedCurrentLabel = new JLabel();
    private final JLabel currentPlanLabel = new JLabel();
    private final JTextField planSearchField = new JTextField();
    private final JLabel searchHint = new JLabel("Search matched plans by name or ID.");
    private final JLabel previewLabel = new JLabel("Previewing: no plan selected");
    private final JPanel detailList = new JPanel();
    private final JTextArea adviceArea = new JTextArea();
    private final JTextArea message = new JTextArea(2, 1);
    private final JButton saveButton = Theme.primaryButton("Use previewed plan");
    private final JButton cancelProfileButton = Theme.secondaryButton("Cancel");
    private JScrollPane pageScroll;

    private List<PlanMatch> matches = List.of();
    private List<PlanMatch> visibleMatches = List.of();
    private List<UsedPlan> usedPlans = List.of();
    private UserProfile lastProfile;

    public PlanScreen(AppContext context, ScreenNavigator navigator) {
        super(navigator);
        this.context = context;

        addHeader("Choose Plan", "");

        JPanel columns = new JPanel(new BorderLayout(20, 0));
        columns.setOpaque(false);
        columns.add(buildProfileCard(), BorderLayout.WEST);
        columns.add(buildResultsCard(), BorderLayout.CENTER);
        columns.setPreferredSize(new Dimension(0, 660));
        JPanel sections = new JPanel(new BorderLayout(0, 14));
        sections.setOpaque(false);
        sections.add(columns, BorderLayout.NORTH);
        sections.add(buildUsedPlansCard(), BorderLayout.CENTER);
        sections.setPreferredSize(new Dimension(800, 1024));
        pageScroll = new JScrollPane(sections);
        pageScroll.setBorder(BorderFactory.createEmptyBorder());
        pageScroll.getVerticalScrollBar().setUnitIncrement(18);
        add(pageScroll, BorderLayout.CENTER);
    }

    @Override
    public Screen getScreen() {
        return Screen.PLAN;
    }

    @Override
    public void onShow() {
        refreshCurrentPlanLabel();
        refreshUsedPlans();
        Optional<UserProfile> saved;
        String loadError = null;
        try {
            saved = context.getProfileStore().load();
        } catch (PlanDataException e) {
            saved = Optional.empty();
            loadError = "Could not read your saved profile: " + e.getMessage();
        }

        if (saved.isPresent()) {
            UserProfile profile = saved.get();
            applyProfileToFields(profile);
            renderSummary(profile);
            showSummary();
            cancelProfileButton.setEnabled(true);

            if (matchFor(profile)) {
                showInfo("Using your saved profile.");
            } else {
                showMessage(matchStatusText(profile), false);
            }
            scrollToTop();
            return;
        }

        cancelProfileButton.setEnabled(false);
        showForm();
        clearMatches();
        if (loadError != null) {
            showMessage(loadError, false);
        } else if (context.getSelectionStore().load().isPresent()) {
            showInfo("Your selected plan is still active. Enter your profile once to see matching plans here.");
        } else {
            showInfo("Fill in your profile to see matching plans.");
        }
        scrollToTop();
    }

    private void scrollToTop() {
        SwingUtilities.invokeLater(() -> pageScroll.getVerticalScrollBar().setValue(0));
    }

    private JPanel buildProfileCard() {
        JPanel card = card();
        card.setPreferredSize(new Dimension(360, 0));
        card.add(sectionTitle("Your profile summary"), BorderLayout.NORTH);

        profileViews.setOpaque(false);
        profileViews.add(buildSummaryPanel(), "summary");
        profileViews.add(buildFormPanel(), "form");
        card.add(profileViews, BorderLayout.CENTER);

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

    private JPanel buildSummaryPanel() {
        JPanel summary = new JPanel(new BorderLayout(0, 12));
        summary.setOpaque(false);
        summaryGrid.setOpaque(false);
        summary.add(summaryGrid, BorderLayout.NORTH);

        JButton edit = Theme.secondaryButton("Edit profile");
        edit.addActionListener(e -> startEditing());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actions.setOpaque(false);
        actions.add(edit);
        summary.add(actions, BorderLayout.SOUTH);
        return summary;
    }

    private JPanel buildFormPanel() {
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

        cancelProfileButton.setEnabled(false);
        cancelProfileButton.addActionListener(e -> cancelEditing());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        buttons.setOpaque(false);
        buttons.add(find);
        buttons.add(cancelProfileButton);

        c.gridx = 0;
        c.gridy = row;
        c.gridwidth = 2;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.LINE_START;
        form.add(buttons, c);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(form, BorderLayout.NORTH);
        return wrapper;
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
        JPanel heading = new JPanel(new BorderLayout(0, 8));
        heading.setOpaque(false);
        heading.add(sectionTitle("Find a new plan"), BorderLayout.NORTH);
        currentPlanLabel.setFont(Theme.font(Font.PLAIN, 12));
        currentPlanLabel.setForeground(Theme.MUTED);
        JPanel search = new JPanel(new BorderLayout(8, 7));
        search.setOpaque(false);
        planSearchField.setToolTipText("Search matched plans by name or plan ID");
        planSearchField.addActionListener(e -> filterVisibleMatches());
        search.add(planSearchField, BorderLayout.CENTER);
        JButton searchButton = Theme.primaryButton("Search");
        searchButton.addActionListener(e -> filterVisibleMatches());
        search.add(searchButton, BorderLayout.EAST);
        JPanel headingDetails = new JPanel(new BorderLayout(0, 8));
        headingDetails.setOpaque(false);
        headingDetails.add(currentPlanLabel, BorderLayout.NORTH);
        headingDetails.add(search, BorderLayout.SOUTH);
        searchHint.setFont(Theme.font(Font.PLAIN, 12));
        searchHint.setForeground(Theme.MUTED);
        JPanel searchGroup = new JPanel(new BorderLayout(0, 5));
        searchGroup.setOpaque(false);
        searchGroup.add(headingDetails, BorderLayout.NORTH);
        searchGroup.add(searchHint, BorderLayout.SOUTH);
        heading.add(searchGroup, BorderLayout.SOUTH);
        card.add(heading, BorderLayout.NORTH);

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
        matchTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) renderSelectedPlanDetails();
        });

        JScrollPane tableScroll = new JScrollPane(matchTable);
        tableScroll.setBorder(BorderFactory.createEmptyBorder());
        tableScroll.setPreferredSize(new Dimension(0, 130));
        tableScroll.getViewport().setBackground(Theme.SURFACE);

        JPanel results = new JPanel(new BorderLayout(0, 14));
        results.setOpaque(false);
        results.add(tableScroll, BorderLayout.NORTH);

        JPanel detailsCard = new JPanel(new BorderLayout(0, 8));
        detailsCard.setOpaque(false);
        previewLabel.setFont(Theme.font(Font.PLAIN, 12));
        previewLabel.setForeground(Theme.MUTED);
        detailsCard.add(previewLabel, BorderLayout.NORTH);
        detailList.setLayout(new BoxLayout(detailList, BoxLayout.Y_AXIS));
        detailList.setBackground(Theme.SURFACE);
        previewLabel.setText("Previewing: no plan selected");
        JScrollPane detailsScroll = new JScrollPane(detailList);
        detailsScroll.setBorder(BorderFactory.createEmptyBorder());
        detailsScroll.getViewport().setBackground(Theme.SURFACE);
        detailsScroll.getVerticalScrollBar().setUnitIncrement(16);
        detailsCard.add(detailsScroll, BorderLayout.CENTER);
        adviceArea.setEditable(false);
        adviceArea.setLineWrap(true);
        adviceArea.setWrapStyleWord(true);
        adviceArea.setFont(Theme.font(Font.PLAIN, 14));
        adviceArea.setForeground(Theme.TEXT);
        adviceArea.setBackground(Theme.SURFACE);
        adviceArea.setBorder(BorderFactory.createEmptyBorder(12, 8, 8, 8));

        JScrollPane adviceScroll = new JScrollPane(adviceArea);
        adviceScroll.setBorder(BorderFactory.createEmptyBorder());
        adviceScroll.getViewport().setBackground(Theme.SURFACE);

        JTabbedPane detailTabs = new JTabbedPane();
        detailTabs.addTab("Training days", detailsCard);
        detailTabs.addTab("Personal advice", adviceScroll);
        results.add(detailTabs, BorderLayout.CENTER);
        card.add(results, BorderLayout.CENTER);

        saveButton.setEnabled(false);
        saveButton.addActionListener(e -> saveSelection());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actions.setOpaque(false);
        actions.add(saveButton);
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildUsedPlansCard() {
        JPanel card = card();
        card.setPreferredSize(new Dimension(0, 350));
        JPanel heading = new JPanel(new BorderLayout(0, 5));
        heading.setOpaque(false);
        heading.add(sectionTitle("My plans — current and previously used"), BorderLayout.NORTH);
        usedCurrentLabel.setFont(Theme.font(Font.BOLD, 14));
        usedCurrentLabel.setForeground(Theme.ACCENT);
        heading.add(usedCurrentLabel, BorderLayout.SOUTH);
        card.add(heading, BorderLayout.NORTH);
        usedCards.setLayout(new BoxLayout(usedCards, BoxLayout.Y_AXIS));
        usedCards.setBackground(Theme.SURFACE);
        JScrollPane scroll = new JScrollPane(usedCards);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.SURFACE);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        card.add(scroll, BorderLayout.CENTER);
        usedMessage.setFont(Theme.font(Font.PLAIN, 12));
        usedMessage.setForeground(Theme.MUTED);
        card.add(usedMessage, BorderLayout.SOUTH);
        return card;
    }

    private void refreshUsedPlans() {
        usedPlans = context.getUsedPlanStore().findAll();
        usedCards.removeAll();
        for (UsedPlan used : usedPlans) {
            usedCards.add(usedPlanRow(used));
            usedCards.add(Box.createVerticalStrut(8));
        }
        usedCards.revalidate();
        usedCards.repaint();
        usedMessage.setText(usedPlans.isEmpty()
                ? "No plans used yet. Complete your profile below to find one."
                : "Switching plans keeps every plan's previous training records.");
        usedCurrentLabel.setText(context.getSelectionStore().load()
                .map(selection -> "Currently using: " + selection.getPlanName()
                        + "  ·  " + usedPlans.stream()
                        .filter(used -> used.planId().equals(selection.getPlanId()))
                        .findFirst().map(used -> used.sessionCount() + " recorded sessions").orElse("0 recorded sessions"))
                .orElse("No plan selected yet"));
    }

    private JPanel usedPlanRow(UsedPlan used) {
        TrainingPlan plan = context.getPlanRepository().findById(used.planId()).orElse(null);
        boolean current = context.getSelectionStore().load()
                .map(selection -> selection.getPlanId().equals(used.planId())).orElse(false);
        String name = plan == null ? used.planId() + " (preset unavailable)" : plan.getName();
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setBackground(current ? new java.awt.Color(0xF1F8F1) : Theme.SURFACE);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(current ? Theme.ACCENT : Theme.BORDER),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));
        JPanel info = new JPanel(new BorderLayout(0, 5));
        info.setOpaque(false);
        String stars = used.rating() == null ? "Unrated" : "★".repeat(used.rating())
                + "☆".repeat(5 - used.rating());
        JLabel title = new JLabel((current ? "CURRENT · " : "") + name + "   " + stars);
        title.setFont(Theme.font(Font.BOLD, 14));
        title.setForeground(Theme.TEXT);
        info.add(title, BorderLayout.NORTH);
        String details = used.sessionCount() + " sessions · Last trained: "
                + (used.lastTrainedOn() == null ? "never" : used.lastTrainedOn());
        if (plan != null) details += " · " + plan.getGoal().getLabel()
                + " · " + plan.getDaysPerWeek() + " days/week";
        JLabel meta = body(details);
        info.add(meta, BorderLayout.SOUTH);
        row.add(info, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        actions.setOpaque(false);
        JButton rate = Theme.secondaryButton("Rate");
        rate.addActionListener(e -> rateSelectedPlan(used));
        actions.add(rate);
        if (!current) {
            JButton resume = Theme.primaryButton("Switch to this plan");
            resume.setEnabled(plan != null);
            resume.addActionListener(e -> resumeSelectedPlan(used));
            actions.add(resume);
        }
        row.add(actions, BorderLayout.EAST);
        return row;
    }

    private void rateSelectedPlan(UsedPlan used) {
        String planId = used.planId();
        String[] options = {"0", "1", "2", "3", "4", "5"};
        String choice = (String) JOptionPane.showInputDialog(this,
                "Rate " + planId + " from 0 to 5 stars:", "Plan rating",
                JOptionPane.QUESTION_MESSAGE, null, options,
                used.rating() == null ? "0" : used.rating().toString());
        if (choice == null) return;
        try {
            context.getUsedPlanStore().rate(planId, Integer.parseInt(choice));
            refreshUsedPlans();
            refreshCurrentPlanLabel();
            usedMessage.setText("Saved " + choice + " stars for " + planId + ".");
        } catch (PlanDataException | IllegalArgumentException e) {
            usedMessage.setText("Could not save rating: " + e.getMessage());
        }
    }

    private void resumeSelectedPlan(UsedPlan used) {
        Optional<TrainingPlan> plan = context.getPlanRepository().findById(used.planId());
        if (plan.isEmpty()) {
            usedMessage.setText("This preset is no longer available.");
            return;
        }
        String userName;
        try {
            userName = context.getProfileStore().load().map(UserProfile::getName)
                    .orElseGet(() -> context.getSelectionStore().load()
                            .map(SelectedPlan::getUserName).orElse("User"));
            context.getSelectionStore().save(SelectedPlan.now(plan.get(), userName));
            refreshCurrentPlanLabel();
            refreshUsedPlans();
            renderSelectedPlanDetails();
            navigator.refreshStatus();
            usedMessage.setText("Switched to " + plan.get().getLabel()
                    + ". Previous training records are preserved.");
        } catch (PlanDataException e) {
            usedMessage.setText("Could not resume plan: " + e.getMessage());
        }
    }

    private void renderSummary(UserProfile profile) {
        summaryGrid.removeAll();

        int row = 0;
        addSummaryRow(row++, "Name", profile.getName());
        addSummaryRow(row++, "Experience", profile.getExperienceLevel().getLabel());
        addSummaryRow(row++, "Goal", profile.getGoal().getLabel());
        addSummaryRow(row++, "Days per week", String.valueOf(profile.getDaysPerWeek()));
        addSummaryRow(row, "Session length", profile.getSessionDuration().getLabel());

        summaryGrid.revalidate();
        summaryGrid.repaint();
    }

    private void addSummaryRow(int row, String labelText, String valueText) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.insets = new Insets(4, 0, 4, 10);

        JLabel label = body(labelText);
        c.gridx = 0;
        c.anchor = GridBagConstraints.LINE_END;
        c.weightx = 0;
        summaryGrid.add(label, c);

        JLabel value = new JLabel(valueText);
        value.setFont(Theme.font(Font.BOLD, 13));
        value.setForeground(Theme.TEXT);
        c.gridx = 1;
        c.anchor = GridBagConstraints.LINE_START;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        summaryGrid.add(value, c);
    }

    private void findMatches() {
        UserProfile profile;
        try {
            profile = profileFromFields();
        } catch (RuntimeException e) {
            showMessage(e.getMessage(), false);
            return;
        }

        try {
            context.getProfileStore().save(profile);
        } catch (PlanDataException e) {
            showMessage("Could not save your profile: " + e.getMessage(), false);
            return;
        }

        applyProfileToFields(profile);
        renderSummary(profile);
        showSummary();
        cancelProfileButton.setEnabled(true);

        if (matchFor(profile)) {
            showMessage(matches.size() + " plans matched, best fit first.", true);
        } else {
            showMessage(matchStatusText(profile), false);
        }
    }

    /** 用给定资料重新计算匹配结果；返回是否有候选。 */
    private boolean matchFor(UserProfile profile) {
        matches = context.getPlanMatcher().match(profile);
        lastProfile = profile;
        matchModel.setRowCount(0);
        adviceArea.setText("");

        if (matches.isEmpty()) {
            saveButton.setEnabled(false);
            visibleMatches = List.of();
            showEmptyDetails();
            return false;
        }

        filterVisibleMatches();
        return !visibleMatches.isEmpty();
    }

    private void filterVisibleMatches() {
        String query = planSearchField.getText().trim().toLowerCase(java.util.Locale.ROOT);
        if (lastProfile == null) {
            searchHint.setText("Enter and save your profile first to find plans.");
            searchHint.setForeground(Theme.DANGER);
        } else {
            searchHint.setText("Search matched plans by name or ID.");
            searchHint.setForeground(Theme.MUTED);
        }
        visibleMatches = matches.stream().filter(match -> query.isEmpty()
                || match.getPlan().getName().toLowerCase(java.util.Locale.ROOT).contains(query)
                || match.getPlan().getId().toLowerCase(java.util.Locale.ROOT).contains(query)).toList();
        matchModel.setRowCount(0);
        for (PlanMatch match : visibleMatches) {
            TrainingPlan plan = match.getPlan();
            matchModel.addRow(new Object[]{
                    plan.getId(), plan.getName(), plan.getDaysPerWeek(),
                    plan.getMinutes(), plan.getExerciseCount()
            });
        }
        saveButton.setEnabled(!visibleMatches.isEmpty());
        if (!visibleMatches.isEmpty()) matchTable.setRowSelectionInterval(0, 0);
        else {
            showEmptyDetails();
            if (lastProfile != null && !matches.isEmpty()) {
                searchHint.setText("No matched plan has that name or ID. Try another search.");
                searchHint.setForeground(Theme.DANGER);
            }
        }
    }

    private void clearMatches() {
        matches = List.of();
        visibleMatches = List.of();
        lastProfile = null;
        matchModel.setRowCount(0);
        adviceArea.setText("");
        showEmptyDetails();
        saveButton.setEnabled(false);
        searchHint.setText("Enter and save your profile first to find plans.");
        searchHint.setForeground(Theme.DANGER);
    }

    private void renderSelectedPlanDetails() {
        int row = matchTable.getSelectedRow();
        if (row < 0 || row >= visibleMatches.size()) {
            showEmptyDetails();
            previewLabel.setText("Previewing: no plan selected");
            adviceArea.setText("");
            return;
        }
        TrainingPlan plan = visibleMatches.get(row).getPlan();
        renderAdviceFor(plan);
        boolean inUse = context.getSelectionStore().load()
                .map(selection -> selection.getPlanId().equals(plan.getId())).orElse(false);
        previewLabel.setText("Previewing: " + plan.getId() + " " + plan.getName()
                + (inUse ? " (currently in use)" : " (not yet in use)"));
        detailList.removeAll();
        addDetailRow(plan.getName(), "Setting: " + plan.getSetting() + "  |  Equipment: "
                + plan.getEquipment() + "\n" + plan.getSummary(), true);
        for (PlanDay day : plan.getDays()) {
            addDetailRow(day.getTitle(), day.getExercises().size() + " exercises", true);
            int number = 0;
            for (Exercise exercise : day.getExercises()) {
                addDetailRow(++number + ". " + exercise.getName(),
                        "Planned: " + exercise.getDosage() + "  |  Equipment: "
                                + exercise.getEquipment()
                                + (exercise.getNote().isBlank() ? "" : "\n" + exercise.getNote()), false);
            }
        }
        detailList.revalidate();
        detailList.repaint();
    }

    private void showEmptyDetails() {
        detailList.removeAll();
        detailList.add(body("Choose a matching plan to see its training days and exercises."));
        detailList.revalidate();
        detailList.repaint();
    }

    private void addDetailRow(String title, String description, boolean heading) {
        JPanel row = new JPanel(new BorderLayout(0, 5));
        row.setBackground(heading ? new java.awt.Color(0xF1F8F1) : Theme.SURFACE);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(9, 11, 9, 11)));
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, heading ? 95 : 82));
        JLabel label = new JLabel(title);
        label.setFont(Theme.font(Font.BOLD, heading ? 14 : 13));
        row.add(label, BorderLayout.NORTH);
        JTextArea descriptionArea = new JTextArea(description);
        descriptionArea.setEditable(false);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        descriptionArea.setFont(Theme.font(Font.PLAIN, 12));
        descriptionArea.setBackground(row.getBackground());
        descriptionArea.setForeground(Theme.MUTED);
        row.add(descriptionArea, BorderLayout.CENTER);
        detailList.add(row);
        detailList.add(Box.createVerticalStrut(7));
    }

    private void renderAdviceFor(TrainingPlan plan) {
        if (lastProfile == null) {
            adviceArea.setText("");
            return;
        }
        List<TrainingPlan> candidates = matches.stream().map(PlanMatch::getPlan).toList();
        StringBuilder notes = new StringBuilder();
        for (String note : context.getBodyMetricsAdvisor().advise(lastProfile, plan, candidates)) {
            if (notes.length() > 0) notes.append("\n\n");
            notes.append("- ").append(note);
        }
        adviceArea.setText(notes.toString());
        adviceArea.setCaretPosition(0);
    }

    private UserProfile profileFromFields() {
        return new UserProfile(
                nameField.getText(),
                (Gender) genderBox.getSelectedItem(),
                (Integer) ageSpinner.getValue(),
                (Integer) heightSpinner.getValue(),
                ((Number) weightSpinner.getValue()).doubleValue(),
                (ExperienceLevel) levelBox.getSelectedItem(),
                (TrainingGoal) goalBox.getSelectedItem(),
                (Integer) daysSpinner.getValue(),
                (SessionDuration) durationBox.getSelectedItem());
    }

    private void applyProfileToFields(UserProfile profile) {
        nameField.setText(profile.getName());
        genderBox.setSelectedItem(profile.getGender());
        ageSpinner.setValue(profile.getAge());
        heightSpinner.setValue(profile.getHeightCm());
        weightSpinner.setValue(profile.getWeightKg());
        levelBox.setSelectedItem(profile.getExperienceLevel());
        goalBox.setSelectedItem(profile.getGoal());
        daysSpinner.setValue(profile.getDaysPerWeek());
        durationBox.setSelectedItem(profile.getSessionDuration());
    }

    private void startEditing() {
        showForm();
        saveButton.setEnabled(false);
        showInfo("Change any field, then find matching plans again.");
    }

    private void cancelEditing() {
        Optional<UserProfile> saved;
        try {
            saved = context.getProfileStore().load();
        } catch (PlanDataException e) {
            showMessage("Could not read your saved profile: " + e.getMessage(), false);
            return;
        }

        if (saved.isEmpty()) {
            showMessage("No saved profile yet. Find matching plans to save one.", false);
            return;
        }

        applyProfileToFields(saved.get());
        renderSummary(saved.get());
        showSummary();
        saveButton.setEnabled(!visibleMatches.isEmpty());
        showInfo("Changes discarded.");
    }

    private void showForm() {
        profileCards.show(profileViews, "form");
    }

    private void showSummary() {
        profileCards.show(profileViews, "summary");
    }

    private void saveSelection() {
        int row = matchTable.getSelectedRow();
        if (row < 0 || row >= visibleMatches.size() || lastProfile == null) {
            showMessage("Select a plan in the list first.", false);
            return;
        }

        TrainingPlan plan = visibleMatches.get(row).getPlan();
        try {
            context.getSelectionStore().save(SelectedPlan.now(plan, lastProfile.getName()));
        } catch (PlanDataException e) {
            showMessage("Could not save the selection: " + e.getMessage(), false);
            return;
        }

        showMessage("Selected " + plan.getLabel() + ". Home and Creators now use it.", true);
        refreshCurrentPlanLabel();
        refreshUsedPlans();
        renderSelectedPlanDetails();
        navigator.refreshStatus();
    }

    private void refreshCurrentPlanLabel() {
        currentPlanLabel.setText(context.getSelectionStore().load()
                .map(selection -> "Currently using: " + selection.getPlanId()
                        + " " + selection.getPlanName()
                        + context.getUsedPlanStore().findAll().stream()
                        .filter(used -> used.planId().equals(selection.getPlanId()) && used.rating() != null)
                        .findFirst().map(used -> "  " + "★".repeat(used.rating())
                                + "☆".repeat(5 - used.rating())).orElse(""))
                .orElse("Currently using: no plan yet"));
    }

    private static String noMatchText(UserProfile profile) {
        return "No preset plan for \"" + profile.getGoal().getLabel()
                + "\" at " + profile.getExperienceLevel().getLabel() + " level.";
    }

    private String matchStatusText(UserProfile profile) {
        return matches.isEmpty() ? noMatchText(profile)
                : "No matched plan has that name or ID. Try another search.";
    }

    private void showInfo(String text) {
        message.setForeground(Theme.MUTED);
        message.setText(text);
    }

    private void showMessage(String text, boolean success) {
        message.setForeground(success ? Theme.ACCENT : Theme.DANGER);
        message.setText(text);
    }
}
