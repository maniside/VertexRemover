package com.cgvsu;

import com.cgvsu.edit.VertexRemover;
import com.cgvsu.edit.VertexSelection;
import com.cgvsu.model.Model;
import com.cgvsu.obj.ObjReader;
import com.cgvsu.obj.ObjWriter;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;

public final class Main {
    private final JFrame window = new JFrame("Удаление вершин OBJ");
    private final MeshPreview preview = new MeshPreview();
    private final JTextField input = new JTextField();
    private final JLabel fileName = new JLabel();
    private final JLabel status = new JLabel();
    private final JButton save = new JButton("Сохранить OBJ…");
    private final JFileChooser files = new JFileChooser(new File("."));
    private Model original;
    private Model result;
    private String baseName;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Main().start());
    }

    private void start() {
        files.setFileFilter(new FileNameExtensionFilter("Модели OBJ", "obj"));
        JButton open = new JButton("Открыть OBJ…");
        JButton reset = new JButton("Сбросить");
        JButton apply = new JButton("Удалить");
        open.addActionListener(e -> open());
        reset.addActionListener(e -> reset());
        apply.addActionListener(e -> apply());
        save.addActionListener(e -> save());
        input.addActionListener(e -> apply());
        input.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { invalidateResult(); }
            @Override public void removeUpdate(DocumentEvent e) { invalidateResult(); }
            @Override public void changedUpdate(DocumentEvent e) { invalidateResult(); }
        });

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBorder(BorderFactory.createEmptyBorder(20, 24, 18, 24));
        root.setBackground(preview.getBackground());
        JPanel header = row();
        JLabel title = new JLabel("Удаление вершин");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 24f));
        title.setForeground(new Color(0x192E49));
        header.add(title, BorderLayout.WEST);
        header.add(fileName);
        header.add(open, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);
        root.add(preview);

        JPanel footer = row();
        JPanel controls = row();
        controls.add(new JLabel("Номера вершин"), BorderLayout.WEST);
        input.setFont(input.getFont().deriveFont(17f));
        input.setMargin(new Insets(6, 8, 6, 8));
        controls.add(input);
        JPanel actions = new JPanel(new GridLayout(1, 3, 8, 0));
        actions.setOpaque(false);
        actions.add(apply);
        actions.add(reset);
        actions.add(save);
        controls.add(actions, BorderLayout.EAST);
        footer.add(controls, BorderLayout.NORTH);
        footer.add(status);
        JLabel tip = new JLabel("Пример ввода  1, 3-5     •     Для вращения перетащите модель мышью");
        tip.setForeground(new Color(0x52667C));
        footer.add(tip, BorderLayout.SOUTH);
        root.add(footer, BorderLayout.SOUTH);

        window.setContentPane(root);
        window.getRootPane().setDefaultButton(apply);
        window.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        window.setMinimumSize(new Dimension(800, 510));
        window.pack();
        window.setLocationRelativeTo(null);
        window.setVisible(true);
        try (var reader = new BufferedReader(new InputStreamReader(
                Main.class.getResourceAsStream("/cube.obj"), StandardCharsets.UTF_8))) {
            load(ObjReader.read(reader), "cube.obj", true);
        } catch (IOException ex) {
            error(ex.getMessage());
        }
    }

    private static JPanel row() {
        JPanel panel = new JPanel(new BorderLayout(14, 10));
        panel.setOpaque(false);
        return panel;
    }

    private void open() {
        if (files.showOpenDialog(window) != JFileChooser.APPROVE_OPTION) return;
        Path path = files.getSelectedFile().toPath();
        try {
            load(ObjReader.read(path), path.getFileName().toString(), false);
        } catch (IOException ex) {
            error("Не удалось открыть файл. " + ex.getMessage());
        }
    }

    private void load(Model model, String name, boolean demo) {
        original = model;
        baseName = name.replaceFirst("(?i)\\.obj$", "");
        fileName.setText((demo ? "Пример  •  " : "Файл  •  ") + name);
        preview.load(model);
        reset();
    }

    private void reset() {
        input.setText("");
        invalidateResult();
        input.requestFocusInWindow();
    }

    private void invalidateResult() {
        result = null;
        save.setEnabled(false);
        preview.showResult(original, Set.of());
        status.setForeground(new Color(0x324962));
        int count = original.vertices().size();
        status.setText(count == 0 ? "В модели нет вершин. Откройте другой файл."
                : "Введите номера от 1 до " + count + " по исходной модели и нажмите «Удалить».");
    }

    private void apply() {
        try {
            Set<Integer> numbers = VertexSelection.parse(input.getText(), original.vertices().size());
            if (numbers.isEmpty()) throw new IllegalArgumentException("Укажите хотя бы одну вершину.");
            result = VertexRemover.remove(original, numbers);
            preview.showResult(result, numbers);
            int lostFaces = original.polygons().size() - result.polygons().size();
            status.setForeground(new Color(0x00766B));
            status.setText("Удалено вершин " + numbers.size() + "     Удалено полигонов " + lostFaces
                    + (result.vertices().isEmpty() ? "     Модель пуста." : "     Исходный файл не изменён."));
            save.setEnabled(true);
        } catch (IllegalArgumentException ex) {
            error(ex.getMessage());
        }
    }

    private void save() {
        files.setSelectedFile(new File(files.getCurrentDirectory(), baseName + "-edited.obj"));
        if (files.showSaveDialog(window) != JFileChooser.APPROVE_OPTION) return;
        Path path = files.getSelectedFile().toPath();
        if (!path.toString().toLowerCase(Locale.ROOT).endsWith(".obj")) {
            path = Path.of(path + ".obj");
        }
        try {
            ObjWriter.write(result, path);
            status.setForeground(new Color(0x00766B));
            status.setText("Сохранено в " + path);
        } catch (FileAlreadyExistsException ex) {
            error("Файл уже существует. Выберите другое имя.");
        } catch (IOException ex) {
            error("Не удалось сохранить файл. " + ex.getMessage());
        }
    }

    private void error(String message) {
        status.setForeground(new Color(0xB5362B));
        status.setText(message);
    }
}
