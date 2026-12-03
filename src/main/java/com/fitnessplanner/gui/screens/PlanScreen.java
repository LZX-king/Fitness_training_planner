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
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;
import java.util.Optional;

/**
 * 选计划：填写或修改资料 → 搜索匹配计划 → 查看详情并选用。
 * 已使用计划在下方独立列出，可评分或切换回来。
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

    private final JPanel matchCards = new JPanel();
    private final JPanel usedCards = new JPanel();
    private final JLabel usedMessage = new JLabel();
    private final JLabel usedCurrentLabel = new JLabel();
    private final JLabel currentPlanLabel = new JLabel();
    private final JTextField planSearchField = new JTextField();
    private final JLabel searchHint = new JLabel("Search matched plans by name or ID.");
    private final java.util.Map<JComponent, javax.swing.border.Border> inputBorders =
            new java.util.IdentityHashMap<>();
    private final JLabel previewLabel = new JLabel("Previewing: no plan selected");
    private final JPanel detailList = new JPanel();
    private final CardLayout flowLayout = new CardLayout();
    private final JPanel flowPages = new JPanel(flowLayout);
    private final JLabel resultsTitle = new JLabel();
    private final JLabel detailStatus = new JLabel(" ");
    private JScrollPane detailsScroll;
    private JScrollPane matchScroll;
    private JTabbedPane detailTabs;
    private final JTextArea adviceArea = new JTextArea();
    private final JTextArea message = new JTextArea(2, 1);
    private final JButton saveButton = Theme.primaryButton("Use previewed plan");
    private JPanel searchCard;
    private JPanel sections;
    private JPanel matchStage;
    private JPanel detailStage;
    private JScrollPane pageScroll;

    private List<PlanMatch> matches = List.of();
    private List<PlanMatch> visibleMatches = List.of();
    private PlanMatch selectedMatch;
    private List<UsedPlan> usedPlans = List.of();
    private UserProfile lastProfile;

    public PlanScreen(AppContext context, ScreenNavigator navigator) {
        super(navigator);
        this.context = context;

        addHeader("Choose Plan", "");

        searchCard = buildResultsCard();
        searchCard.setPreferredSize(new Dimension(0, 520));
        sections = new JPanel(new BorderLayout(0, 14));
        sections.setOpaque(false);
        sections.add(searchCard, BorderLayout.NORTH);
        sections.add(buildUsedPlansCard(), BorderLayout.CENTER);
        sections.setPreferredSize(new Dimension(800, 884));
        pageScroll = new JScrollPane(sections);
        pageScroll.setBorder(BorderFactory.createEmptyBorder());
        pageScroll.getVerticalScrollBar().setUnitIncrement(18);
        flowPages.setOpaque(false);
        flowPages.add(pageScroll, "profile");
        matchStage = buildMatchesStage();
        detailStage = buildDetailStage();
        flowPages.add(matchStage, "results");
        flowPages.add(detailStage, "detail");
        add(flowPages, BorderLayout.CENTER);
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
            clearMatches();
            showInfo("Saved profile loaded. Check the fields, then Search for matching plans.");
            scrollToTop();
            return;
        }

        clearMatches();
        resetBlankProfileFields();
        if (loadError != null) {
            showMessage(loadError, false);
        } else {
            showInfo("Complete your profile, then Search for matching plans.");
        }
        scrollToTop();
    }

    private void scrollToTop() {
        SwingUtilities.invokeLater(() -> pageScroll.getVerticalScrollBar().setValue(0));
    }

    private JPanel buildFormPanel() {
        JPanel form = new JPanel(new java.awt.GridLayout(3, 3, 16, 10));
        form.setOpaque(false);
        addInput(form, "Name", nameField);
        addInput(form, "Gender", genderBox);
        addInput(form, "Age", ageSpinner);
        addInput(form, "Height (cm)", heightSpinner);
        addInput(form, "Weight (kg)", weightSpinner);
        addInput(form, "Experience", levelBox);
        addInput(form, "Goal", goalBox);
        addInput(form, "Days per week", daysSpinner);
        addInput(form, "Session length", durationBox);
        JPanel wrapper = new JPanel(new BorderLayout(0, 8));
        wrapper.setOpaque(false);
        wrapper.add(sectionTitle("Your training profile"), BorderLayout.NORTH);
        wrapper.add(form, BorderLayout.CENTER);
        return wrapper;
    }

    private void addInput(JPanel form, String labelText, JComponent field) {
        JPanel cell = new JPanel(new BorderLayout(0, 4));
        cell.setOpaque(false);
        cell.add(body(labelText), BorderLayout.NORTH);
        inputBorders.put(field, field.getBorder());
        field.setPreferredSize(new Dimension(120, 28));
        cell.add(field, BorderLayout.CENTER);
        form.add(cell);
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
        planSearchField.setToolTipText("Optional plan name or ID; your profile determines which plans match");
        planSearchField.addActionListener(e -> findMatches());
        search.add(planSearchField, BorderLayout.CENTER);
        JButton searchButton = Theme.primaryButton("Search");
        searchButton.addActionListener(e -> findMatches());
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
        heading.add(searchGroup, BorderLayout.CENTER);
        card.add(heading, BorderLayout.NORTH);

        matchCards.setLayout(new BoxLayout(matchCards, BoxLayout.Y_AXIS));
        matchCards.setBackground(Theme.SURFACE);
        matchScroll = new JScrollPane(matchCards);
        matchScroll.setBorder(BorderFactory.createEmptyBorder());
        matchScroll.setPreferredSize(new Dimension(0, 160));
        matchScroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel detailsCard = new JPanel(new BorderLayout(0, 8));
        detailsCard.setOpaque(false);
        previewLabel.setFont(Theme.font(Font.PLAIN, 12));
        previewLabel.setForeground(Theme.MUTED);
        detailsCard.add(previewLabel, BorderLayout.NORTH);
        detailList.setLayout(new BoxLayout(detailList, BoxLayout.Y_AXIS));
        detailList.setBackground(Theme.SURFACE);
        previewLabel.setText("Previewing: no plan selected");
        detailsScroll = new JScrollPane(detailList);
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

        detailTabs = new JTabbedPane();
        detailTabs.addTab("Training days", detailsCard);
        detailTabs.addTab("Personal advice", adviceScroll);
        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setOpaque(false);
        content.add(buildFormPanel(), BorderLayout.CENTER);
        card.add(content, BorderLayout.CENTER);

        saveButton.setEnabled(false);
        saveButton.setVisible(false);
        saveButton.addActionListener(e -> saveSelection());

        message.setEditable(false);
        message.setOpaque(false);
        message.setLineWrap(true);
        message.setWrapStyleWord(true);
        message.setFont(Theme.font(Font.PLAIN, 12));
        message.setForeground(Theme.MUTED);
        JPanel footer = new JPanel(new BorderLayout(0, 5));
        footer.setOpaque(false);
        footer.add(message, BorderLayout.NORTH);
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildMatchesStage() {
        JPanel card = card();
        JPanel header = new JPanel(new BorderLayout(0, 12));
        header.setOpaque(false);
        JButton back = Theme.secondaryButton("← Edit search");
        back.addActionListener(e -> showStage("profile"));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actions.setOpaque(false);
        actions.add(back);
        header.add(actions, BorderLayout.NORTH);
        resultsTitle.setFont(Theme.font(Font.BOLD, 18));
        resultsTitle.setForeground(Theme.TEXT);
        header.add(resultsTitle, BorderLayout.SOUTH);
        card.add(header, BorderLayout.NORTH);
        card.add(matchScroll, BorderLayout.CENTER);
        card.add(body("Select a plan to open its full training details."), BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildDetailStage() {
        JPanel card = card();
        JPanel header = new JPanel(new BorderLayout(0, 12));
        header.setOpaque(false);
        JButton back = Theme.secondaryButton("← Back to plans");
        back.addActionListener(e -> showStage("results"));
        JPanel backRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        backRow.setOpaque(false);
        backRow.add(back);
        header.add(backRow, BorderLayout.NORTH);
        header.add(sectionTitle("Training plan details"), BorderLayout.SOUTH);
        card.add(header, BorderLayout.NORTH);
        card.add(detailTabs, BorderLayout.CENTER);
        saveButton.setVisible(true);
        JPanel footer = new JPanel(new BorderLayout(0, 6));
        footer.setOpaque(false);
        detailStatus.setFont(Theme.font(Font.PLAIN, 12));
        detailStatus.setForeground(Theme.ACCENT);
        footer.add(detailStatus, BorderLayout.NORTH);
        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        buttonRow.setOpaque(false);
        buttonRow.add(saveButton);
        footer.add(buttonRow, BorderLayout.SOUTH);
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    private void showStage(String stage) {
        flowLayout.show(flowPages, stage);
        flowPages.revalidate();
        flowPages.repaint();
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

    private void findMatches() {
        if (!validateProfileInputs()) {
            clearMatches();
            showMessage("Complete the highlighted profile fields before searching.", false);
            return;
        }
        UserProfile profile;
        try {
            profile = profileFromFields();
        } catch (RuntimeException e) {
            clearMatches();
            showMessage(e.getMessage(), false);
            return;
        }

        try {
            context.getProfileStore().save(profile);
        } catch (PlanDataException e) {
            showMessage("Could not save your profile: " + e.getMessage(), false);
            return;
        }

        boolean found = matchFor(profile);
        resultsTitle.setText(found ? visibleMatches.size() + " suitable training plans"
                : matchStatusText(profile));
        showStage("results");
    }

    private void resetBlankProfileFields() {
        nameField.setText("");
        for (JComboBox<?> box : List.of(genderBox, levelBox, goalBox, durationBox))
            box.setSelectedIndex(-1);
        for (JSpinner spinner : List.of(ageSpinner, heightSpinner, weightSpinner, daysSpinner))
            ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField().setText("");
    }

    private boolean validateProfileInputs() {
        boolean valid = true;
        valid &= markRequired(nameField, !nameField.getText().trim().isEmpty());
        for (JComboBox<?> box : List.of(genderBox, levelBox, goalBox, durationBox))
            valid &= markRequired(box, box.getSelectedItem() != null);
        for (JSpinner spinner : List.of(ageSpinner, heightSpinner, weightSpinner, daysSpinner)) {
            String value = ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField().getText().trim();
            boolean filled = !value.isEmpty();
            if (filled) {
                try { spinner.commitEdit(); }
                catch (java.text.ParseException e) { filled = false; }
            }
            valid &= markRequired(spinner, filled);
        }
        return valid;
    }

    private boolean markRequired(JComponent field, boolean valid) {
        field.setBorder(valid ? inputBorders.get(field)
                : BorderFactory.createLineBorder(Theme.DANGER, 2));
        return valid;
    }

    /** 用给定资料重新计算匹配结果；返回是否有候选。 */
    private boolean matchFor(UserProfile profile) {
        matches = context.getPlanMatcher().match(profile);
        lastProfile = profile;
        selectedMatch = null;
        matchCards.removeAll();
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
        selectedMatch = null;
        matchCards.removeAll();
        for (PlanMatch match : visibleMatches) {
            TrainingPlan plan = match.getPlan();
            JButton card = Theme.secondaryButton(plan.getId() + "  " + plan.getName()
                    + "   ·   " + plan.getDaysPerWeek() + " days/week"
                    + "   ·   " + plan.getMinutes() + " min"
                    + "   ·   " + plan.getExerciseCount() + " exercises  →");
            card.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
            card.setAlignmentX(LEFT_ALIGNMENT);
            card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
            card.addActionListener(e -> {
                selectedMatch = match;
                saveButton.setEnabled(true);
                renderSelectedPlanDetails();
                detailStatus.setText(" ");
                showStage("detail");
            });
            matchCards.add(card);
            matchCards.add(Box.createVerticalStrut(7));
        }
        matchCards.revalidate();
        matchCards.repaint();
        saveButton.setEnabled(false);
        previewLabel.setText("Select a plan above to see its details.");
        showEmptyDetails();
        if (visibleMatches.isEmpty()) {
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
        selectedMatch = null;
        matchCards.removeAll();
        matchCards.revalidate();
        matchCards.repaint();
        adviceArea.setText("");
        showEmptyDetails();
        saveButton.setEnabled(false);
        showStage("profile");
        searchHint.setText("Optional: filter suitable plans by name or ID.");
        searchHint.setForeground(Theme.MUTED);
    }

    private void renderSelectedPlanDetails() {
        if (selectedMatch == null) {
            showEmptyDetails();
            previewLabel.setText("Previewing: no plan selected");
            adviceArea.setText("");
            return;
        }
        TrainingPlan plan = selectedMatch.getPlan();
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
                addExerciseRow(++number, exercise);
            }
        }
        detailList.revalidate();
        detailList.repaint();
        SwingUtilities.invokeLater(() -> detailsScroll.getVerticalScrollBar().setValue(0));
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

    private void addExerciseRow(int number, Exercise exercise) {
        JPanel row = new JPanel(new BorderLayout(14, 0));
        row.setBackground(Theme.SURFACE);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 135));
        row.add(new ExerciseThumbnail(exercise.getSourceId()), BorderLayout.WEST);
        JPanel text = new JPanel(new BorderLayout(0, 5));
        text.setOpaque(false);
        JLabel title = new JLabel(number + ". " + exercise.getName());
        title.setFont(Theme.font(Font.BOLD, 14));
        title.setForeground(Theme.TEXT);
        text.add(title, BorderLayout.NORTH);
        JTextArea description = new JTextArea("Planned: " + exercise.getDosage()
                + "\nEquipment: " + exercise.getEquipment()
                + (exercise.getNote().isBlank() ? "" : "\n" + exercise.getNote()));
        description.setEditable(false);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        description.setFont(Theme.font(Font.PLAIN, 12));
        description.setForeground(Theme.MUTED);
        description.setBackground(Theme.SURFACE);
        text.add(description, BorderLayout.CENTER);
        row.add(text, BorderLayout.CENTER);
        detailList.add(row);
        detailList.add(Box.createVerticalStrut(8));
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
        ((JSpinner.DefaultEditor) ageSpinner.getEditor()).getTextField().setValue(profile.getAge());
        heightSpinner.setValue(profile.getHeightCm());
        ((JSpinner.DefaultEditor) heightSpinner.getEditor()).getTextField().setValue(profile.getHeightCm());
        weightSpinner.setValue(profile.getWeightKg());
        ((JSpinner.DefaultEditor) weightSpinner.getEditor()).getTextField().setValue(profile.getWeightKg());
        levelBox.setSelectedItem(profile.getExperienceLevel());
        goalBox.setSelectedItem(profile.getGoal());
        daysSpinner.setValue(profile.getDaysPerWeek());
        ((JSpinner.DefaultEditor) daysSpinner.getEditor()).getTextField().setValue(profile.getDaysPerWeek());
        durationBox.setSelectedItem(profile.getSessionDuration());
    }

    private void saveSelection() {
        if (selectedMatch == null || lastProfile == null) {
            showMessage("Select a plan in the list first.", false);
            return;
        }
        boolean profileUnchanged = false;
        if (validateProfileInputs()) {
            try {
                profileUnchanged = profileFromFields().toSummary().equals(lastProfile.toSummary());
            } catch (RuntimeException ignored) {
                // Invalid edits are handled by the Search flow below.
            }
        }
        if (!profileUnchanged) {
            clearMatches();
            showMessage("Profile changed. Search again before using a plan.", false);
            return;
        }

        TrainingPlan plan = selectedMatch.getPlan();
        try {
            context.getSelectionStore().save(SelectedPlan.now(plan, lastProfile.getName()));
        } catch (PlanDataException e) {
            showMessage("Could not save the selection: " + e.getMessage(), false);
            return;
        }

        showMessage("Selected " + plan.getLabel() + ". Home and Creators now use it.", true);
        detailStatus.setText("Selected " + plan.getLabel() + ". Home and Record Session now use it.");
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
