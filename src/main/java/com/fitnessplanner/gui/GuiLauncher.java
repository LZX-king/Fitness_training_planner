package com.fitnessplanner.gui;

import com.fitnessplanner.exception.PlanDataException;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;

/**
 * GUI 启动入口：设置外观、装配依赖、打开主窗口。
 * <p>
 * 主窗口在事件分发线程（EDT）上创建，Swing 的所有操作都留在 EDT 里。
 */
public final class GuiLauncher {

    private GuiLauncher() {
    }

    public static void launch() {
        SwingUtilities.invokeLater(GuiLauncher::createAndShow);
    }

    private static void createAndShow() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (ReflectiveOperationException | UnsupportedLookAndFeelException e) {
            // 系统外观不可用时退回 Swing 默认外观，不影响使用
        }
        Theme.installDefaults();

        AppContext context;
        try {
            context = AppContext.createDefault();
        } catch (PlanDataException e) {
            JOptionPane.showMessageDialog(null,
                    "Could not load the preset training plans.\n"
                            + "Reason: " + e.getMessage() + "\n"
                            + "Check that src/main/resources/data/plans.csv "
                            + "and plan_exercises.csv are present.",
                    "Fitness Training Planner",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        new MainFrame(context).setVisible(true);
    }
}
