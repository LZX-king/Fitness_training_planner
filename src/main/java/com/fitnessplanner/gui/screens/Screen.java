package com.fitnessplanner.gui.screens;

/**
 * GUI 的六个主界面，声明顺序即侧边栏顺序。
 * <p>
 * 与 CUI 的主菜单一一对应：选计划、记训练、看历史、饮食提示、创作者资源。
 */
public enum Screen {

    HOME("Home"),
    PLAN("Choose Plan"),
    LOG("Record Session"),
    HISTORY("History"),
    CALENDAR("Calendar"),
    TIPS("Diet Tips"),
    RESOURCES("Creators");

    private final String title;

    Screen(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }
}
