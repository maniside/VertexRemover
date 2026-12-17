package com.cgvsu.obj;

import com.cgvsu.model.Model;
import com.cgvsu.model.Model.*;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Objects;

public final class ObjWriter {
    private ObjWriter() {}

    /** Writes a new UTF-8 file. Existing files are never overwritten. */
    public static void write(Model model, Path path) throws IOException {
        Objects.requireNonNull(model);
        try (BufferedWriter out = Files.newBufferedWriter(path, StandardOpenOption.CREATE_NEW)) {
            for (Entry entry : model.entries()) {
                if (entry instanceof Vertex v) {
                    out.write("v " + v.x() + " " + v.y() + " " + v.z());
                    for (double value : v.extra()) out.write(" " + value);
                } else if (entry instanceof Polygon polygon) {
                    out.write("f");
                    for (Corner c : polygon.corners()) {
                        out.write(" " + c.vertex());
                        if (c.texture() != 0 || c.normal() != 0) out.write("/");
                        if (c.texture() != 0) out.write(Integer.toString(c.texture()));
                        if (c.normal() != 0) out.write("/" + c.normal());
                    }
                } else if (entry instanceof Directive d) {
                    out.write(d.key());
                    if (!d.value().isEmpty()) out.write(" " + d.value());
                }
                out.newLine();
            }
        }
    }
}
