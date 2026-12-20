package com.cgvsu.edit;

import com.cgvsu.model.Model;
import com.cgvsu.model.Model.*;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

public final class VertexRemover {
    private VertexRemover() {}

    /**
     * Removes the given original, one-based vertex numbers and every incident face.
     * Order, isolated vertices, texture and normal indices are preserved.
     * @return an immutable mesh; the input is never modified
     * @throws IllegalArgumentException for an invalid vertex number
     * @throws NullPointerException for a null model, collection or element
     */
    public static Model remove(Model model, Collection<Integer> numbers) {
        Objects.requireNonNull(model, "model");
        Objects.requireNonNull(numbers, "numbers");
        if (numbers.isEmpty()) return model;

        int count = model.vertices().size();
        int[] newNumber = new int[count + 1];
        for (int number : numbers) {
            if (number < 1 || number > count) {
                throw new IllegalArgumentException("Нет вершины с номером " + number);
            }
            newNumber[number] = -1;
        }

        int next = 1;
        for (int i = 1; i <= count; i++) {
            if (newNumber[i] != -1) newNumber[i] = next++;
        }

        List<Entry> result = new ArrayList<>();
        int oldNumber = 0;
        for (Entry entry : model.entries()) {
            if (entry instanceof Vertex) {
                if (newNumber[++oldNumber] != -1) result.add(entry);
            } else if (entry instanceof Polygon polygon) {
                if (polygon.corners().stream().anyMatch(c -> newNumber[c.vertex()] == -1)) continue;
                List<Corner> corners = new ArrayList<>(polygon.corners().size());
                for (Corner c : polygon.corners()) {
                    corners.add(new Corner(newNumber[c.vertex()], c.texture(), c.normal()));
                }
                result.add(new Polygon(corners));
            } else {
                result.add(entry);
            }
        }
        return new Model(result);
    }
}
