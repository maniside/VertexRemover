package com.cgvsu.edit;

import com.cgvsu.model.Model;
import com.cgvsu.model.Model.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static com.cgvsu.edit.VertexRemover.remove;
import static org.junit.jupiter.api.Assertions.*;

class VertexRemoverTest {
    private final Vertex a = new Vertex(0, 0, 0);
    private final Vertex b = new Vertex(1, 0, 0);
    private final Vertex c = new Vertex(1, 1, 0);
    private final Vertex d = new Vertex(0, 1, 0);
    private final Vertex e = new Vertex(0, 0, 1);
    private final Vertex isolated = new Vertex(4, 4, 4);
    private final Model mesh = new Model(List.of(a, b, c, d, e, isolated,
            face(1, 2, 3, 4), face(1, 2, 5), face(3, 4, 5)));

    private static Polygon face(int... numbers) {
        return new Polygon(Arrays.stream(numbers).mapToObj(Corner::new).toList());
    }

    @Test
    void removesEveryIncidentPolygonAndKeepsIsolatedVertices() {
        Model result = remove(mesh, List.of(2));
        assertEquals(List.of(a, c, d, e, isolated), result.vertices());
        assertEquals(List.of(face(2, 3, 4)), result.polygons());
        assertEquals(6, mesh.vertices().size());
        assertEquals(List.of(face(1, 2, 3, 4), face(1, 2, 5), face(3, 4, 5)), mesh.polygons());
    }

    @Test
    void usesOriginalNumbersRegardlessOfOrderOrRepetition() {
        Model result = remove(mesh, List.of(6, 1, 2, 2, 1));
        assertEquals(List.of(c, d, e, face(1, 2, 3)), result.entries());
    }

    @Test
    void removesAnIsolatedVertexWithoutLosingFaces() {
        assertEquals(mesh.polygons(), remove(mesh, List.of(6)).polygons());
    }

    @Test
    void equalCoordinatesDoNotMeanEqualNumbers() {
        Model input = new Model(List.of(a, a, b, c, face(2, 3, 4)));
        assertEquals(List.of(a, b, c, face(1, 2, 3)), remove(input, List.of(1)).entries());
    }

    @Test
    void keepsWindingAndIndependentAttributeIndices() {
        Directive uv = new Directive("vt", "0 1");
        Directive n = new Directive("vn", "1 0 0");
        Polygon f = new Polygon(List.of(new Corner(5, 1, 1), new Corner(2, 1, 1), new Corner(4, 1, 1)));
        Model input = new Model(List.of(a, b, c, d, e, uv, n, f));
        Polygon expected = new Polygon(List.of(new Corner(3, 1, 1), new Corner(1, 1, 1), new Corner(2, 1, 1)));
        assertEquals(List.of(b, d, e, uv, n, expected), remove(input, List.of(3, 1)).entries());
    }

    @Test
    void handlesEmptySelectionEmptyMeshAndCompleteRemoval() {
        assertEquals(mesh.entries(), remove(mesh, List.of()).entries());
        Model empty = remove(mesh, List.of(1, 2, 3, 4, 5, 6));
        assertTrue(empty.entries().isEmpty());
        assertTrue(remove(empty, List.of()).entries().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> remove(empty, List.of(1)));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 7, Integer.MAX_VALUE})
    void rejectsWholeRequestIfAnyNumberIsInvalid(int invalid) {
        assertThrows(IllegalArgumentException.class, () -> remove(mesh, List.of(2, invalid)));
        assertEquals(6, mesh.vertices().size());
        assertEquals(3, mesh.polygons().size());
    }

    @Test
    void rejectsNullInputsAndProtectsModelFromExternalChanges() {
        assertThrows(NullPointerException.class, () -> remove(null, List.of()));
        assertThrows(NullPointerException.class, () -> remove(mesh, null));
        assertThrows(NullPointerException.class, () -> remove(mesh, Arrays.asList(1, null)));
        var source = new ArrayList<>(mesh.entries());
        var copy = new Model(source);
        source.clear();
        assertEquals(mesh.entries(), copy.entries());
        assertThrows(UnsupportedOperationException.class, copy.vertices()::clear);
        assertThrows(UnsupportedOperationException.class, copy.polygons().get(0).corners()::clear);
    }

    @Test
    void modelRejectsInvalidGeometry() {
        assertThrows(IllegalArgumentException.class, () -> new Model(List.of(a, b, c, face(1, 2, 4))));
        assertThrows(IllegalArgumentException.class, () -> face(1, 2));
        assertThrows(IllegalArgumentException.class, () -> new Corner(0));
        assertThrows(IllegalArgumentException.class, () -> new Vertex(1, Double.NaN, 0));
    }
}
