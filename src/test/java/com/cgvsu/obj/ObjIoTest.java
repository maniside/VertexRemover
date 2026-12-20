package com.cgvsu.obj;

import com.cgvsu.edit.VertexRemover;
import com.cgvsu.model.Model;
import com.cgvsu.model.Model.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ObjIoTest {
    @TempDir Path temp;
    private static final String TRIANGLE = "v 0 0 0\nv 1 0 0\nv 0 1 0\n";

    private Model parse(String text) throws IOException {
        return ObjReader.read(Files.writeString(temp.resolve("модель.obj"), text));
    }

    @Test
    void loadEditExportAndReloadPreservesAttributesAndGroups() throws IOException {
        Model model = parse("""
                # Пример
                mtllib colors.mtl
                o Mesh
                v 9 9 9
                v 0 0 0 1 0 0
                v 1 0 0
                v 1 1 0
                v 0 1 0
                vt 0 0
                vt 0.5 1
                vn 0 0 1
                g Top
                f 1 2 3
                usemtl blue
                s off
                f 2/2/1 3/1/1 4/2/1 5/1/1
                """);
        Model result = VertexRemover.remove(model, List.of(1));
        Path out = temp.resolve("изменённая модель.obj");
        ObjWriter.write(result, out);
        assertEquals(result.entries(), ObjReader.read(out).entries());
        assertEquals(1, result.polygons().size());
        assertEquals(List.of(1.0, 0.0, 0.0), result.vertices().get(0).extra());
        String text = Files.readString(out);
        assertTrue(text.contains("f 1/2/1 2/1/1 3/2/1 4/1/1"));
        assertTrue(text.contains("usemtl blue"));
        assertTrue(text.contains("# Пример"));
    }

    @Test
    void relativeNumbersAreResolvedBeforeLaterVerticesAreRead() throws IOException {
        Model model = parse("\uFEFF" + TRIANGLE + "vt .2 .3\nvn 0 0 1\n"
                + "  f\t-3/-1/-1  -2/-1/-1 -1/-1/-1 # face\nv 1e1 0 3\n");
        assertEquals(List.of(new Corner(1, 1, 1), new Corner(2, 1, 1), new Corner(3, 1, 1)),
                model.polygons().get(0).corners());
        assertEquals(10, model.vertices().get(3).x());
    }

    @ParameterizedTest
    @ValueSource(strings = {"f 1 2 3", "f 1/1 2/1 3/1", "f 1//1 2//1 3//1", "f 1/1/1 2/1/1 3/1/1"})
    void writesAllCornerFormats(String face) throws IOException {
        Model mesh = parse(TRIANGLE + "vt 1 0\nvn 0 0 1\n" + face);
        Path out = temp.resolve("saved.obj");
        ObjWriter.write(mesh, out);
        assertTrue(Files.readString(out).endsWith(face + System.lineSeparator()));
        assertEquals(mesh.entries(), ObjReader.read(out).entries());
    }

    @ParameterizedTest
    @ValueSource(strings = {"f 1 2", "f 0 1 2", "f 1 2 4", "f -4 -2 -1", "f a 2 3",
            "f 1/1 2 3", "f 1//1 2 3", "f 1/ 2 3", "f 1///1 2 3", "f 1// 2 3",
            "v 1 2", "v NaN 0 0", "vt x", "vn 0 1", "v 1e999 0 0", "l 1 2", "p 3"})
    void reportsLineOfInvalidOrUnsupportedRecord(String line) {
        IOException ex = assertThrows(IOException.class, () -> parse(TRIANGLE + line));
        assertTrue(ex.getMessage().contains("Строка 4"));
    }

    @Test
    void emptyFileAndFullDeletionRoundTrip() throws IOException {
        assertTrue(parse("").entries().isEmpty());
        Model mesh = parse(TRIANGLE + "f 1 2 3");
        Path out = temp.resolve("empty.obj");
        ObjWriter.write(VertexRemover.remove(mesh, List.of(1, 2, 3)), out);
        assertTrue(ObjReader.read(out).entries().isEmpty());
    }

    @Test
    void refusesToOverwriteExistingFile() throws IOException {
        Path existing = Files.writeString(temp.resolve("source.obj"), TRIANGLE);
        assertThrows(FileAlreadyExistsException.class,
                () -> ObjWriter.write(new Model(List.of()), existing));
        assertEquals(TRIANGLE, Files.readString(existing));
        assertThrows(IOException.class, () -> ObjReader.read(temp.resolve("missing.obj")));
    }
}
