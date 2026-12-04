package com.fitnessplanner.gui;

import com.fitnessplanner.gui.screens.Screen;
import java.util.Set;

/**
 * 界面之间的跳转入口。
 * <p>
 * 各屏只依赖这个接口，不直接持有 MainFrame，避免界面互相耦合。
 */
public interface ScreenNavigator {

    void showScreen(Screen screen);

    /** Open a particular saved training session in History. */
    default void showHistorySession(String sessionId) {
        showScreen(Screen.HISTORY);
    }

    /** Open Record Session with a suggested training day selected. */
    default void showLogDay(int dayNumber) {
        showScreen(Screen.LOG);
    }

    /** Keep temporary Home checklist marks available as editable Record Session defaults. */
    default void syncHomeChecklist(String planId, int dayNumber, Set<String> exerciseIds) {
    }

    /** Celebrate a successfully saved training session in the main window. */
    default void showCelebration(String encouragement) {
    }

    /** 让主窗口重新读取状态栏内容，例如保存新计划之后。 */
    default void refreshStatus() {
    }
}
