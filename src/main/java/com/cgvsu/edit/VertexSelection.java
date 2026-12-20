package com.cgvsu.edit;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class VertexSelection {
    private static final Pattern ITEM = Pattern.compile("(\\d+)(?:-(\\d+))?");

    private VertexSelection() {}

    /** Parses a list like "1, 3 5-7". Ranges include both ends. */
    public static Set<Integer> parse(String text, int vertexCount) {
        if (vertexCount < 0) throw new IllegalArgumentException("Отрицательное количество вершин");
        if (text.isBlank()) return Set.of();

        Set<Integer> numbers = new LinkedHashSet<>();
        for (String token : text.strip().split("\\s*,\\s*|\\s+", -1)) {
            Matcher m = ITEM.matcher(token);
            if (!m.matches()) {
                throw new IllegalArgumentException("Введите номера через запятую или пробел, например 1, 3-5");
            }
            int first = number(m.group(1), vertexCount);
            int last = m.group(2) == null ? first : number(m.group(2), vertexCount);
            if (first > last) throw new IllegalArgumentException("Обратный диапазон «" + token + "»");
            for (long i = first; i <= last; i++) numbers.add((int) i);
        }
        return Set.copyOf(numbers);
    }

    private static int number(String value, int limit) {
        try {
            int n = Integer.parseInt(value);
            if (n >= 1 && n <= limit) return n;
        } catch (NumberFormatException ignored) {
            // Even a positive number can exceed Integer.MAX_VALUE.
        }
        throw new IllegalArgumentException("Нет вершины с номером " + value);
    }
}
