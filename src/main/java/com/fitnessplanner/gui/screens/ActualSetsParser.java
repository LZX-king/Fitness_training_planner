package com.fitnessplanner.gui.screens;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 解析「实际完成」单元格，兼容几种常见的录入写法：
 * <ul>
 *   <li>{@code 4x6}（也接受 {@code 4 x 6}、{@code 4X6}、{@code 4×6}）——4 组、每组 6 次；</li>
 *   <li>{@code 12,10,8}——按组列出，组数由条目数决定；</li>
 *   <li>{@code 12}——只有一组。</li>
 * </ul>
 * 空白输入返回空列表，由调用方决定是否跳过该动作。
 */
public final class ActualSetsParser {

    /** 单个动作允许的最大组数，与 CUI 的录入范围一致。 */
    static final int MAX_SETS = 99;

    /** 单组数量的上限。 */
    static final int MAX_AMOUNT = 1_000_000;

    private static final Pattern SETS_BY_REPS =
            Pattern.compile("^(\\d+)\\s*[xX×*]\\s*(\\d+)$");

    private ActualSetsParser() {
    }

    /**
     * @throws IllegalArgumentException 输入无法解析或超出范围，消息可直接展示给用户
     */
    public static List<Integer> parse(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty()) {
            return List.of();
        }

        Matcher setsByReps = SETS_BY_REPS.matcher(value);
        if (setsByReps.matches()) {
            int sets = parseNumber(setsByReps.group(1));
            int reps = parseNumber(setsByReps.group(2));
            requireSets(sets);
            requireAmount(reps);
            return Collections.nCopies(sets, reps);
        }

        if (value.contains(",")) {
            return parsePerSet(value);
        }

        return List.of(requireAmount(parseNumber(value)));
    }

    private static List<Integer> parsePerSet(String value) {
        String[] parts = value.split(",", -1);
        if (parts.length > MAX_SETS) {
            throw new IllegalArgumentException("Use at most " + MAX_SETS + " sets.");
        }

        List<Integer> amounts = new ArrayList<>();
        for (String part : parts) {
            String token = part.trim();
            if (token.isEmpty()) {
                throw new IllegalArgumentException(
                        "Leave no empty values between commas. Use 12,10,8 or 4x6.");
            }
            if (SETS_BY_REPS.matcher(token).matches()) {
                throw new IllegalArgumentException(
                        "Use either 4x6 or 12,10,8 in one cell, not both.");
            }
            amounts.add(requireAmount(parseNumber(token)));
        }
        return amounts;
    }

    private static int parseNumber(String token) {
        try {
            return Integer.parseInt(token);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("\"" + token
                    + "\" is not a whole number. Use 4x6 or 12,10,8.");
        }
    }

    private static void requireSets(int sets) {
        if (sets < 1 || sets > MAX_SETS) {
            throw new IllegalArgumentException(
                    "Number of sets must be between 1 and " + MAX_SETS + ".");
        }
    }

    private static int requireAmount(int amount) {
        if (amount < 1 || amount > MAX_AMOUNT) {
            throw new IllegalArgumentException(
                    "Reps must be between 1 and " + MAX_AMOUNT + ".");
        }
        return amount;
    }
}
