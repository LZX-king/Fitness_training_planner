package com.fitnessplanner.ui;

import java.io.PrintStream;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Scanner;

/**
 * CUI 的底层输入输出，只负责和 System.in / System.out 打交道。
 * <p>
 * 约定：
 * <ul>
 *   <li>任何非法输入都只给出提示并重新询问，绝不抛异常；</li>
 *   <li>用户在任意提示下输入 Q（或 quit）即退出，返回 empty；</li>
 *   <li>输入流结束（例如重定向输入用完）同样按退出处理；</li>
 *   <li>返回 Optional / OptionalInt，empty 表示用户主动退出，不用异常做控制流。</li>
 * </ul>
 */
public class ConsoleIO {

    /** 用户在任意一步输入这个键即可退出。 */
    public static final String QUIT_KEY = "Q";

    private static final String QUIT_WORD = "quit";
    private static final String QUIT_HINT = " (or " + QUIT_KEY + " to quit)";

    private final Scanner scanner;
    private final PrintStream out;

    public ConsoleIO() {
        this(new Scanner(System.in), System.out);
    }

    /** 允许注入输入输出流，便于后续自动化测试。 */
    public ConsoleIO(Scanner scanner, PrintStream out) {
        this.scanner = scanner;
        this.out = out;
    }

    public void println(String message) {
        out.println(message);
    }

    public void println() {
        out.println();
    }

    /** 打印带分隔的小标题。 */
    public void printHeading(String title) {
        out.println();
        out.println("--- " + title + " ---");
    }

    /**
     * 读取一行输入。
     *
     * @return 去掉首尾空白的输入内容；用户退出或输入流结束时返回 empty
     */
    public Optional<String> readLine(String prompt) {
        out.print(prompt + QUIT_HINT + ": ");
        out.flush();

        String raw;
        try {
            raw = scanner.nextLine();
        } catch (NoSuchElementException e) {
            // 输入流已耗尽（管道输入结束 / 控制台 Ctrl+Z），当作退出，不要让堆栈信息漏出来
            out.println();
            return Optional.empty();
        }

        String trimmed = raw.trim();
        if (isQuit(trimmed)) {
            return Optional.empty();
        }
        return Optional.of(trimmed);
    }

    /**
     * 读取一个落在 [min, max] 内的整数。解析失败或超出范围时给出提示并要求重新输入。
     *
     * @return 用户输入的整数；用户退出或输入流结束时返回 empty
     */
    public OptionalInt readIntInRange(String prompt, int min, int max) {
        while (true) {
            Optional<String> input = readLine(prompt + " [" + min + "-" + max + "]");
            if (input.isEmpty()) {
                return OptionalInt.empty();
            }

            String value = input.get();
            if (value.isEmpty()) {
                println("Invalid input: nothing was entered. Please try again.");
                continue;
            }

            int number;
            try {
                number = Integer.parseInt(value);
            } catch (NumberFormatException e) {
                println("Invalid input: \"" + value + "\" is not a whole number. Please try again.");
                continue;
            }

            if (number < min || number > max) {
                println("Invalid input: " + number + " is out of range. "
                        + "Please enter a whole number between " + min + " and " + max + ".");
                continue;
            }
            return OptionalInt.of(number);
        }
    }

    private boolean isQuit(String value) {
        return value.equalsIgnoreCase(QUIT_KEY) || value.equalsIgnoreCase(QUIT_WORD);
    }
}
