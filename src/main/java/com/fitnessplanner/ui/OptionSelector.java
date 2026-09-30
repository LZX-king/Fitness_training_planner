package com.fitnessplanner.ui;

import com.fitnessplanner.model.enums.MenuOption;

import java.util.List;
import java.util.Optional;

/**
 * 通用选项选择器。针对 MenuOption 接口编程，因此任何实现该接口的枚举
 * 都能复用同一套菜单渲染和输入校验，无需各写一遍。
 */
public class OptionSelector {

    private final ConsoleIO io;

    public OptionSelector(ConsoleIO io) {
        this.io = io;
    }

    /**
     * 显示选项列表并读取用户选择。用户按 code 选择（忽略大小写），
     * 输入无法匹配任何选项时给出提示并重新询问。
     *
     * @return 选中的选项；用户退出时返回 empty
     */
    public <T extends MenuOption> Optional<T> select(String title, List<T> options) {
        io.printHeading(title);
        for (T option : options) {
            io.println(String.format("  %-4s %s - %s",
                    option.getCode(), option.getLabel(), option.getDescription()));
        }

        while (true) {
            Optional<String> input = io.readLine("Enter the code of your choice");
            if (input.isEmpty()) {
                return Optional.empty();
            }

            String code = input.get();
            for (T option : options) {
                if (option.getCode().equalsIgnoreCase(code)) {
                    return Optional.of(option);
                }
            }
            io.println("Invalid input: \"" + code + "\" does not match any option above. "
                    + "Please try again.");
        }
    }
}
