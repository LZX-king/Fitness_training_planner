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
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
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
            new Object[]{"Date", "Plan", "Training day", "Exercises"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable sessionTable = new JTable(sessionModel);

    private final DefaultTableModel detailModel = new DefaultTableModel(
            new Object[]{"Exercise", "Actual sets"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable detailTable = new JTable(detailModel);
    private final JLabel detailTitle = new JLabel("Select a session to see its exercises.");
    private final JLabel detailId = new JLabel(" ");
    private final JButton correctButton = Theme.secondaryButton("Correct selected");

    private List<TrainingSession> sessions = List.of();

    public HistoryScreen(AppContext context, ScreenNavigator navigator) {
        super(navigator);
        this.context = context;

        addHeader("History", "Every training session saved on this computer.");
        add(buildSessionCard(), BorderLayout.CENTER);
        add(buildDetailCard(), BorderLayout.SOUTH);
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
        sessionTable.setRowHeight(28);
        sessionTable.setFillsViewportHeight(true);
        sessionTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        sessionTable.setShowGrid(false);
        sessionTable.setIntercellSpacing(new Dimension(0, 1));
        sessionTable.getTableHeader().setReorderingAllowed(false);
        sessionTable.getColumnModel().getColumn(0).setPreferredWidth(110);
        sessionTable.getColumnModel().getColumn(1).setPreferredWidth(280);
        sessionTable.getColumnModel().getColumn(2).setPreferredWidth(240);
        sessionTable.getColumnModel().getColumn(3).setPreferredWidth(90);
        sessionTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showDetails();
            }
        });

        JScrollPane scroll = new JScrollPane(sessionTable);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.SURFACE);

        JPanel card = card();
        card.add(scroll, BorderLayout.CENTER);

        JButton refresh = Theme.secondaryButton("Refresh");
        refresh.addActionListener(e -> refresh());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actions.setOpaque(false);
        actions.add(refresh);
        correctButton.setEnabled(false);
        correctButton.addActionListener(e -> correctSelected());
        actions.add(Box.createHorizontalStrut(12));
        actions.add(correctButton);
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildDetailCard() {
        JPanel card = card();
        card.setPreferredSize(new Dimension(0, 240));

        JPanel header = new JPanel(new BorderLayout(0, 4));
        header.setOpaque(false);
        header.add(sectionTitle("Session details"), BorderLayout.NORTH);
        header.add(buildDetailInfo(), BorderLayout.CENTER);
        card.add(header, BorderLayout.NORTH);

        detailTable.setRowHeight(26);
        detailTable.setFillsViewportHeight(true);
        detailTable.setShowGrid(false);
        detailTable.setIntercellSpacing(new Dimension(0, 1));
        detailTable.getTableHeader().setReorderingAllowed(false);
        detailTable.getColumnModel().getColumn(0).setPreferredWidth(320);
        detailTable.getColumnModel().getColumn(1).setPreferredWidth(300);

        JScrollPane scroll = new JScrollPane(detailTable);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.SURFACE);
        card.add(scroll, BorderLayout.CENTER);
        return card;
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
        sessions = context.getLogService().history();
        sessionModel.setRowCount(0);

        for (TrainingSession session : sessions) {
            TrainingPlan plan = planOf(session);
            sessionModel.addRow(new Object[]{
                    session.getDate(),
                    plan == null ? session.getPlanId() : plan.getName(),
                    dayTitle(session, plan),
                    session.getResults().size()
            });
        }

        if (sessions.isEmpty()) {
            clearDetails("No training sessions recorded yet.");
            return;
        }
        sessionTable.setRowSelectionInterval(0, 0);
        showDetails();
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
        detailId.setText("Session ID: " + session.getSessionId());

        detailModel.setRowCount(0);
        for (ExerciseResult result : session.getResults()) {
            detailModel.addRow(new Object[]{result.getExerciseName(), formatSets(result)});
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

    /** 形如 "12, 10, 8 reps"。 */
    private static String formatSets(ExerciseResult result) {
        StringBuilder text = new StringBuilder();
        for (SetResult set : result.getSets()) {
            if (text.length() > 0) {
                text.append(", ");
            }
            text.append(set.getActualAmount());
        }
        return text.append(' ').append(result.getUnit()).toString();
    }
}
