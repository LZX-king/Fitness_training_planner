package com.fitnessplanner.gui;

import com.fitnessplanner.gui.screens.Screen;

/**
 * 界面之间的跳转入口。
 * <p>
 * 各屏只依赖这个接口，不直接持有 MainFrame，避免界面互相耦合。
 */
public interface ScreenNavigator {

    void showScreen(Screen screen);

    /** 让主窗口重新读取状态栏内容，例如保存新计划之后。 */
    default void refreshStatus() {
    }
}
