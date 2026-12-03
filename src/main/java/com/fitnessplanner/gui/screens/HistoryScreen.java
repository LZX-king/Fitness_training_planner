package com.fitnessplanner.gui.screens;

import com.fitnessplanner.gui.AppContext;
import com.fitnessplanner.gui.ScreenNavigator;
import com.fitnessplanner.gui.Theme;
import com.fitnessplanner.exception.InvalidInputException;
import com.fitnessplanner.exception.PlanDataException;
import com.fitnessplanner.model.ExerciseResult;
import com.fitnessplanner.model.PlanDay;
import com.fitnessplanner.model.SetResult;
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
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * 历史记录：上面的表格列出训练场次，选中一行后在下方展开该次训练的动作明细。
 * <p>
 * 表格只展示可读信息（日期、计划、训练日、动作数），完整 session ID 放在明细里，
 * 便于以后接「更正记录」时使用。
 */
public final class HistoryScreen extends ScreenPanel {

    private static final long serialVersionUID = 1L;

    private final AppContext context;

    private final DefaultTableModel sessionModel = new DefaultTableModel(
            new Object[]{"Date", "Plan", "Training day", "Summary"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable sessionTable = new JTable(sessionModel);

    private final DefaultTableModel detailModel = new DefaultTableModel(
            new Object[]{"Exercise", "Set", "Actual"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable detailTable = new JTable(detailModel);
    private final JLabel detailTitle = new JLabel("Select a session to see its exercises.");
    private final JLabel detailId = new JLabel(" ");
    private final JLabel resultCount = new JLabel();
    private final JButton correctButton = Theme.secondaryButton("Correct selected");
    private final JComboBox<PlanFilter> planFilter = new JComboBox<>();
    private final JComboBox<String> periodFilter = new JComboBox<>(
            new String[]{"All dates", "Last 30 days", "Last 7 days"});

    private List<TrainingSession> sessions = List.of();
    private List<TrainingSession> allSessions = List.of();

    public HistoryScreen(AppContext context, ScreenNavigator navigator) {
        super(navigator);
        this.context = context;

        addHeader("History", "Review your sessions and correct an entry when needed.");
        JPanel sections = new JPanel(new GridLayout(2, 1, 0, 16));
        sections.setOpaque(false);
        sections.add(buildSessionCard());
        sections.add(buildDetailCard());
        add(sections, BorderLayout.CENTER);
    }

    @Override
    public Screen getScreen() {
        return Screen.HISTORY;
    }

    @Override
    public void onShow() {
        refresh();
    }

    private JPanel buildSessionCard() {
        JPanel card = card();
        JPanel header = new JPanel(new BorderLayout(0, 12));
        header.setOpaque(false);
        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);
        titleRow.add(sectionTitle("Training sessions"), BorderLayout.WEST);
        resultCount.setFont(Theme.font(Font.PLAIN, 12));
        resultCount.setForeground(Theme.MUTED);
        titleRow.add(resultCount, BorderLayout.EAST);
        header.add(titleRow, BorderLayout.NORTH);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filters.setOpaque(false);
        filters.add(body("Plan"));
        planFilter.addActionListener(e -> applyFilters());
        filters.add(planFilter);
        filters.add(body("Period"));
        periodFilter.addActionListener(e -> applyFilters());
        filters.add(periodFilter);
        header.add(filters, BorderLayout.SOUTH);
        card.add(header, BorderLayout.NORTH);
        sessionTable.setRowHeight(38);
        sessionTable.setFillsViewportHeight(true);
        sessionTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        sessionTable.setShowGrid(false);
        sessionTable.setIntercellSpacing(new Dimension(0, 1));
        sessionTable.getTableHeader().setReorderingAllowed(false);
        styleTable(sessionTable);
        sessionTable.getColumnModel().getColumn(0).setPreferredWidth(110);
        sessionTable.getColumnModel().getColumn(1).setPreferredWidth(280);
        sessionTable.getColumnModel().getColumn(2).setPreferredWidth(240);
        sessionTable.getColumnModel().getColumn(3).setPreferredWidth(250);
        sessionTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showDetails();
            }
        });

        JScrollPane scroll = new JScrollPane(sessionTable);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.SURFACE);

        card.add(scroll, BorderLayout.CENTER);

        correctButton.setEnabled(false);
        correctButton.addActionListener(e -> correctSelected());
        return card;
    }

    private JPanel buildDetailCard() {
        JPanel card = card();

        JPanel header = new JPanel(new BorderLayout(0, 4));
        header.setOpaque(false);
        header.add(sectionTitle("Session details"), BorderLayout.NORTH);
        header.add(buildDetailInfo(), BorderLayout.CENTER);
        card.add(header, BorderLayout.NORTH);

        detailTable.setRowHeight(34);
        detailTable.setFillsViewportHeight(true);
        detailTable.setShowGrid(false);
        detailTable.setIntercellSpacing(new Dimension(0, 1));
        detailTable.getTableHeader().setReorderingAllowed(false);
        styleTable(detailTable);
        detailTable.getColumnModel().getColumn(0).setPreferredWidth(320);
        detailTable.getColumnModel().getColumn(1).setPreferredWidth(70);
        detailTable.getColumnModel().getColumn(2).setPreferredWidth(120);

        JScrollPane scroll = new JScrollPane(detailTable);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.SURFACE);
        card.add(scroll, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actions.setOpaque(false);
        correctButton.setText("Correct this session");
        actions.add(correctButton);
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private static void styleTable(JTable table) {
        table.setSelectionBackground(new Color(0xE7F4E9));
        table.setSelectionForeground(Theme.TEXT);
        table.getTableHeader().setFont(Theme.font(Font.BOLD, 12));
        table.getTableHeader().setBackground(new Color(0xF4F7FA));
        table.getTableHeader().setForeground(Theme.MUTED);
        table.getTableHeader().setPreferredSize(new Dimension(0, 36));
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(JTable source,
                    Object value, boolean selected, boolean focused, int row, int column) {
                super.getTableCellRendererComponent(source, value, selected, focused, row, column);
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                setBackground(selected ? source.getSelectionBackground()
                        : row % 2 == 0 ? Theme.SURFACE : new Color(0xF8FAFB));
                setForeground(Theme.TEXT);
                return this;
            }
        });
    }

    private JPanel buildDetailInfo() {
        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));

        detailTitle.setFont(Theme.font(Font.BOLD, 14));
        detailTitle.setForeground(Theme.TEXT);
        detailTitle.setAlignmentX(LEFT_ALIGNMENT);

        detailId.setFont(Theme.font(Font.PLAIN, 12));
        detailId.setForeground(Theme.MUTED);
        detailId.setAlignmentX(LEFT_ALIGNMENT);

        info.add(detailTitle);
        info.add(Box.createVerticalStrut(4));
        info.add(detailId);
        return info;
    }

    private void refresh() {
        allSessions = context.getLogService().history();
        String selectedId = planFilter.getSelectedItem() instanceof PlanFilter selected
                ? selected.id() : null;
        planFilter.removeAllItems();
        planFilter.addItem(new PlanFilter(null, "All plans"));
        LinkedHashSet<String> ids = new LinkedHashSet<>();
        for (TrainingSession session : allSessions) ids.add(session.getPlanId());
        for (String id : ids) {
            String name = context.getPlanRepository().findById(id)
                    .map(TrainingPlan::getName).orElse(id);
            planFilter.addItem(new PlanFilter(id, name));
        }
        for (int i = 0; i < planFilter.getItemCount(); i++) {
            if (java.util.Objects.equals(planFilter.getItemAt(i).id(), selectedId)) {
                planFilter.setSelectedIndex(i);
                break;
            }
        }
        applyFilters();
    }

    private void applyFilters() {
        PlanFilter filter = (PlanFilter) planFilter.getSelectedItem();
        String period = (String) periodFilter.getSelectedItem();
        LocalDate cutoff = "Last 7 days".equals(period) ? LocalDate.now().minusDays(6)
                : "Last 30 days".equals(period) ? LocalDate.now().minusDays(29) : null;
        sessions = allSessions.stream()
                .filter(session -> filter == null || filter.id() == null
                        || filter.id().equals(session.getPlanId()))
                .filter(session -> cutoff == null || !session.getDate().isBefore(cutoff))
                .toList();
        resultCount.setText(sessions.size() + " shown · " + allSessions.size() + " total");
        sessionModel.setRowCount(0);

        for (TrainingSession session : sessions) {
            TrainingPlan plan = planOf(session);
            sessionModel.addRow(new Object[]{
                    session.getDate(),
                    plan == null ? session.getPlanId() : plan.getName(),
                    dayTitle(session, plan),
                    session.getResults().stream().limit(2)
                            .map(ExerciseResult::getExerciseName)
                            .collect(java.util.stream.Collectors.joining(", "))
                            + (session.getResults().size() > 2 ? "…" : "")
            });
        }

        if (sessions.isEmpty()) {
            clearDetails(allSessions.isEmpty() ? "No training sessions recorded yet."
                    : "No sessions match these filters.");
            return;
        }
        sessionTable.setRowSelectionInterval(0, 0);
        showDetails();
    }

    public void showSession(String sessionId) {
        planFilter.setSelectedIndex(0);
        periodFilter.setSelectedIndex(0);
        applyFilters();
        for (int i = 0; i < sessions.size(); i++) {
            if (sessions.get(i).getSessionId().equals(sessionId)) {
                sessionTable.setRowSelectionInterval(i, i);
                sessionTable.scrollRectToVisible(sessionTable.getCellRect(i, 0, true));
                return;
            }
        }
    }

    private record PlanFilter(String id, String label) {
        @Override public String toString() { return label; }
    }

    private void showDetails() {
        int row = sessionTable.getSelectedRow();
        correctButton.setEnabled(row >= 0 && row < sessions.size());
        if (row < 0 || row >= sessions.size()) {
            clearDetails("Select a session to see its exercises.");
            return;
        }

        TrainingSession session = sessions.get(row);
        TrainingPlan plan = planOf(session);
        String planText = plan == null
                ? session.getPlanId()
                : plan.getId() + "  " + plan.getName();

        detailTitle.setText(session.getDate() + "   |   " + planText
                + "   |   " + dayTitle(session, plan));
        int setCount = session.getResults().stream()
                .mapToInt(result -> result.getSets().size()).sum();
        detailId.setText(session.getResults().size() + " exercises  ·  " + setCount
                + " sets  ·  Session ID: " + session.getSessionId());

        detailModel.setRowCount(0);
        for (ExerciseResult result : session.getResults()) {
            for (SetResult set : result.getSets()) {
                detailModel.addRow(new Object[]{result.getExerciseName(),
                        "Set " + set.getSetNumber(), set.getActualAmount() + " " + result.getUnit()});
            }
        }
    }

    private void clearDetails(String message) {
        correctButton.setEnabled(false);
        detailTitle.setText(message);
        detailId.setText(" ");
        detailModel.setRowCount(0);
    }

    private TrainingPlan planOf(TrainingSession session) {
        return context.getPlanRepository().findById(session.getPlanId()).orElse(null);
    }

    private void correctSelected() {
        int row = sessionTable.getSelectedRow();
        if (row < 0 || row >= sessions.size()) return;
        TrainingSession session = sessions.get(row);
        try {
            TrainingPlan originalPlan = context.getLogService()
                    .getPlanForSession(session.getSessionId());
            new SessionCorrectionDialog(this, context.getLogService(), session, originalPlan,
                    this::refresh).setVisible(true);
        } catch (InvalidInputException | PlanDataException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Cannot correct session",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String dayTitle(TrainingSession session, TrainingPlan plan) {
        if (plan != null) {
            for (PlanDay day : plan.getDays()) {
                if (day.getDayNumber() == session.getDayNumber()) {
                    return day.getTitle();
                }
            }
        }
        return "D" + session.getDayNumber();
    }

}
