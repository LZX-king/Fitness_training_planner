package com.fitnessplanner.repository.file;

import com.fitnessplanner.exception.PlanDataException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 读取随包 CSV 资源的公共部分：定位资源、按 UTF-8 逐行读入、跳过表头、
 * 以及带引号字段的切分。
 * <p>
 * 抽出来是因为两个具体仓库（计划表、动作表）都要做同一件事；
 * 子类只需要关心「拿到一行之后怎么变成对象」。
 */
public abstract class AbstractCsvRepository {

    private static final char DELIMITER = ',';
    private static final char QUOTE = '"';

    /**
     * 读取一个 classpath 下的 CSV 资源。
     *
     * @param resourcePath 相对于 resources 根目录的路径，例如 "data/plans.csv"
     * @return 表头与数据行
     * @throws PlanDataException 资源不存在、读取失败或某行列数与表头不符
     */
    protected CsvTable readTable(String resourcePath) {
        List<String[]> lines = new ArrayList<>();

        try (InputStream stream = openResource(resourcePath);
             BufferedReader reader = new BufferedReader(
                     new InputStreamReader(stream, StandardCharsets.UTF_8))) {

            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                // 兼容 CRLF；空行直接跳过，不参与列数校验
                if (line.endsWith("\r")) {
                    line = line.substring(0, line.length() - 1);
                }
                if (line.isBlank()) {
                    continue;
                }
                lines.add(splitCsvLine(line));
            }

            if (lines.isEmpty()) {
                throw new PlanDataException("Plan data file is empty: " + resourcePath);
            }
        } catch (IOException e) {
            throw new PlanDataException("Could not read plan data file: " + resourcePath, e);
        }

        String[] header = lines.get(0);
        List<String[]> rows = lines.subList(1, lines.size());
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).length != header.length) {
                throw new PlanDataException(String.format(
                        "Malformed row in %s: line %d has %d fields but the header declares %d.",
                        resourcePath, i + 2, rows.get(i).length, header.length));
            }
        }
        return new CsvTable(header, rows);
    }

    private InputStream openResource(String resourcePath) {
        InputStream stream = getClass().getClassLoader().getResourceAsStream(resourcePath);
        if (stream == null) {
            throw new PlanDataException("Plan data file not found on the classpath: " + resourcePath);
        }
        return stream;
    }

    /**
     * 按逗号切分一行 CSV，正确处理带引号的字段。
     * 引号内的逗号不算分隔符，连续两个引号表示一个字面引号。
     */
    static String[] splitCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == QUOTE) {
                    boolean escaped = i + 1 < line.length() && line.charAt(i + 1) == QUOTE;
                    if (escaped) {
                        current.append(QUOTE);
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else if (c == QUOTE) {
                inQuotes = true;
            } else if (c == DELIMITER) {
                fields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        fields.add(current.toString());
        return fields.toArray(new String[0]);
    }

    /** 表头 + 数据行，按列名取值，避免子类到处写魔法下标。 */
    protected static final class CsvTable {

        private final Map<String, Integer> columnIndex = new HashMap<>();
        private final List<String[]> rows;

        CsvTable(String[] header, List<String[]> rows) {
            for (int i = 0; i < header.length; i++) {
                columnIndex.put(header[i].trim(), i);
            }
            this.rows = List.copyOf(rows);
        }

        List<String[]> rows() {
            return rows;
        }

        String field(String[] row, String column) {
            Integer index = columnIndex.get(column);
            if (index == null) {
                throw new PlanDataException("Missing expected column in plan data: " + column);
            }
            return row[index];
        }

        int intField(String[] row, String column) {
            String value = field(row, column);
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                throw new PlanDataException(
                        "Column '" + column + "' should be a whole number but was \"" + value + "\".", e);
            }
        }

        boolean booleanField(String[] row, String column) {
            return Boolean.parseBoolean(field(row, column));
        }
    }
}
