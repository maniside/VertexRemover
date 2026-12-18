package com.cgvsu;

import com.cgvsu.edit.VertexRemover;
import com.cgvsu.model.Model;
import com.cgvsu.model.Model.Vertex;
import com.cgvsu.obj.ObjReader;
import com.cgvsu.obj.ObjWriter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CubeTest {
    private Model cube() throws IOException {
        try (var source = new BufferedReader(new InputStreamReader(
                getClass().getResourceAsStream("/cube.obj"), StandardCharsets.UTF_8))) {
            return ObjReader.read(source);
        }
    }

    @Test
    void allSubsetsKeepExactlyTheUnaffectedFacesWithTheirOriginalWinding() throws IOException {
        Model cube = cube();
        assertEquals(8, cube.vertices().size());
        assertEquals(6, cube.polygons().size());
        List<List<Vertex>> originalFaces = geometry(cube);
        for (int mask = 0; mask < 256; mask++) {
            Set<Vertex> removed = new HashSet<>();
            List<Integer> numbers = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                if ((mask & (1 << i)) != 0) {
                    numbers.add(i + 1);
                    removed.add(cube.vertices().get(i));
                }
            }
            Model actual = VertexRemover.remove(cube, numbers);
            List<Vertex> remaining = new ArrayList<>(cube.vertices());
            remaining.removeAll(removed);
            assertEquals(remaining, actual.vertices(), numbers::toString);
            // Compare actual coordinates, independently of the renumbering algorithm.
            var expected = originalFaces.stream().filter(face -> Collections.disjoint(face, removed)).toList();
            assertEquals(expected, geometry(actual), numbers::toString);
        }
    }

    private List<List<Vertex>> geometry(Model mesh) {
        return mesh.polygons().stream().map(face -> face.corners().stream()
                .map(corner -> mesh.vertices().get(corner.vertex() - 1)).toList()).toList();
    }

    @Test
    void exampleFromTheInstructionsCanBeSavedAndReopened(@TempDir Path temp) throws IOException {
        Model edited = VertexRemover.remove(cube(), List.of(7));
        Path file = temp.resolve("cube-edited.obj");
        ObjWriter.write(edited, file);
        Model saved = ObjReader.read(file);
        assertEquals(7, saved.vertices().size());
        assertEquals(3, saved.polygons().size());
        assertEquals(edited.entries(), saved.entries());
    }
}
