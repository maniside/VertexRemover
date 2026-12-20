package com.cgvsu.obj;

import com.cgvsu.model.Model;
import com.cgvsu.model.Model.*;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Reads polygonal OBJ files, resolving relative references at the face line. */
public final class ObjReader {
    private final List<Entry> entries = new ArrayList<>();
    private int vertices;
    private int textures;
    private int normals;

    private ObjReader() {}

    public static Model read(Path path) throws IOException {
        try (BufferedReader input = Files.newBufferedReader(path)) {
            return read(input);
        }
    }

    /** The caller owns the reader. */
    public static Model read(BufferedReader input) throws IOException {
        ObjReader parser = new ObjReader();
        int lineNumber = 0;
        String line;
        while ((line = input.readLine()) != null) {
            lineNumber++;
            if (lineNumber == 1 && line.startsWith("\uFEFF")) line = line.substring(1);
            try {
                parser.readLine(line.strip());
            } catch (IllegalArgumentException ex) {
                throw new IOException("Строка " + lineNumber + ". " + ex.getMessage(), ex);
            }
        }
        return new Model(parser.entries);
    }

    private void readLine(String line) {
        if (line.isEmpty()) return;
        if (line.startsWith("#")) {
            entries.add(new Directive("#", line.substring(1).strip()));
            return;
        }
        int comment = line.indexOf('#');
        if (comment >= 0) line = line.substring(0, comment).stripTrailing();
        String[] parts = line.split("\\s+", 2);
        String key = parts[0];
        String value = parts.length == 1 ? "" : parts[1];
        switch (key) {
            case "v" -> {
                List<Double> xyz = coordinates(value, 3, 7);
                entries.add(new Vertex(xyz.get(0), xyz.get(1), xyz.get(2), xyz.subList(3, xyz.size())));
                vertices++;
            }
            case "vt" -> {
                coordinates(value, 1, 3);
                entries.add(new Directive(key, value));
                textures++;
            }
            case "vn" -> {
                coordinates(value, 3, 3);
                entries.add(new Directive(key, value));
                normals++;
            }
            case "f" -> {
                List<Corner> corners = new ArrayList<>();
                for (String token : value.split("\\s+")) corners.add(corner(token));
                entries.add(new Polygon(corners));
            }
            default -> entries.add(new Directive(key, value));
        }
    }

    private static List<Double> coordinates(String value, int min, int max) {
        String[] tokens = value.split("\\s+");
        if (tokens.length < min || tokens.length > max || tokens.length == 5) {
            throw new IllegalArgumentException("Неверное количество координат");
        }
        List<Double> result = new ArrayList<>(tokens.length);
        for (String token : tokens) {
            try {
                double number = Double.parseDouble(token);
                if (!Double.isFinite(number)) throw new NumberFormatException();
                result.add(number);
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Недопустимая координата «" + token + "»");
            }
        }
        return result;
    }

    private Corner corner(String token) {
        String[] ids = token.split("/", -1);
        if (ids.length > 3 || ids[ids.length - 1].isEmpty()) {
            throw new IllegalArgumentException("Некорректная запись вершины «" + token + "»");
        }
        int v = index(ids[0], vertices, "v");
        int vt = ids.length >= 2 && !ids[1].isEmpty() ? index(ids[1], textures, "vt") : 0;
        int vn = ids.length == 3 ? index(ids[2], normals, "vn") : 0;
        return new Corner(v, vt, vn);
    }

    private static int index(String token, int count, String type) {
        try {
            int raw = Integer.parseInt(token);
            int resolved = raw < 0 ? count + raw + 1 : raw;
            if (resolved > 0 && resolved <= count) return resolved;
        } catch (NumberFormatException ignored) {
            // Report the kind of reference as well as the offending token.
        }
        throw new IllegalArgumentException("Недопустимый индекс " + type + " «" + token + "»");
    }
}
