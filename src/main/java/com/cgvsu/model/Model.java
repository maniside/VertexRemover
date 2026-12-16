package com.cgvsu.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Immutable polygon mesh. Entries keep the original order of groups and materials. */
public final class Model {
    public sealed interface Entry permits Vertex, Polygon, Directive {}

    public record Vertex(double x, double y, double z, List<Double> extra) implements Entry {
        public Vertex(double x, double y, double z) {
            this(x, y, z, List.of());
        }

        public Vertex {
            extra = List.copyOf(extra);
            if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)
                    || extra.stream().anyMatch(v -> !Double.isFinite(v))) {
                throw new IllegalArgumentException("Координаты должны быть конечными числами");
            }
        }
    }

    /** OBJ indices start at 1. Zero means that a texture or normal is absent. */
    public record Corner(int vertex, int texture, int normal) {
        public Corner(int vertex) {
            this(vertex, 0, 0);
        }

        public Corner {
            if (vertex < 1 || texture < 0 || normal < 0) {
                throw new IllegalArgumentException("Недопустимый индекс в полигоне");
            }
        }
    }

    public record Polygon(List<Corner> corners) implements Entry {
        public Polygon {
            corners = List.copyOf(corners);
            if (corners.size() < 3) {
                throw new IllegalArgumentException("В полигоне должно быть минимум три вершины");
            }
        }
    }

    /** OBJ directives whose arguments do not refer to vertex numbers. */
    public record Directive(String key, String value) implements Entry {
        public Directive {
            Objects.requireNonNull(value);
            switch (key) {
                case "vt", "vn", "o", "g", "s", "mtllib", "usemtl", "#" -> { }
                default -> throw new IllegalArgumentException("Не поддерживается команда OBJ «" + key + "»");
            }
        }
    }

    private final List<Entry> entries;
    private final List<Vertex> vertices;
    private final List<Polygon> polygons;

    public Model(List<? extends Entry> entries) {
        this.entries = List.copyOf(entries);
        List<Vertex> points = new ArrayList<>();
        List<Polygon> faces = new ArrayList<>();
        int textures = 0;
        int normals = 0;
        for (Entry entry : this.entries) {
            if (entry instanceof Vertex v) {
                points.add(v);
            } else if (entry instanceof Directive d) {
                if (d.key().equals("vt")) textures++;
                if (d.key().equals("vn")) normals++;
            } else if (entry instanceof Polygon polygon) {
                for (Corner c : polygon.corners()) {
                    if (c.vertex() > points.size() || c.texture() > textures || c.normal() > normals) {
                        throw new IllegalArgumentException("Полигон ссылается на отсутствующие данные");
                    }
                }
                faces.add(polygon);
            }
        }
        vertices = List.copyOf(points);
        polygons = List.copyOf(faces);
    }

    public List<Entry> entries() { return entries; }
    public List<Vertex> vertices() { return vertices; }
    public List<Polygon> polygons() { return polygons; }
}
