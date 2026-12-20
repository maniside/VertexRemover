package com.cgvsu;

import com.cgvsu.model.Model;
import com.cgvsu.model.Model.Corner;
import com.cgvsu.model.Model.Vertex;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Set;

/** Both views share the same camera and scale, even when an extreme point is removed. */
final class MeshPreview extends JPanel {
    private static final Color INK = new Color(0x192E49);
    private static final Color RED = new Color(0xCC4236);
    private static final Color TEAL = new Color(0x00766B);
    private Model original;
    private Model result;
    private Set<Integer> selected = Set.of();
    private double yaw;
    private double pitch;
    private double centerX, centerY, centerZ, radius;

    MeshPreview() {
        setBackground(new Color(0xEFF3F8));
        setPreferredSize(new Dimension(900, 406));
        setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
        MouseAdapter rotation = new MouseAdapter() {
            private Point start;

            @Override public void mousePressed(MouseEvent e) {
                start = e.getPoint();
            }

            @Override public void mouseDragged(MouseEvent e) {
                yaw += (e.getX() - start.x) * .01;
                pitch += (e.getY() - start.y) * .01;
                start = e.getPoint();
                repaint();
            }
        };
        addMouseListener(rotation);
        addMouseMotionListener(rotation);
    }

    void load(Model model) {
        original = model;
        yaw = -.55;
        pitch = .37;
        double minX = Double.POSITIVE_INFINITY, minY = minX, minZ = minX;
        double maxX = Double.NEGATIVE_INFINITY, maxY = maxX, maxZ = maxX;
        for (Vertex v : model.vertices()) {
            minX = Math.min(minX, v.x());
            minY = Math.min(minY, v.y());
            minZ = Math.min(minZ, v.z());
            maxX = Math.max(maxX, v.x());
            maxY = Math.max(maxY, v.y());
            maxZ = Math.max(maxZ, v.z());
        }
        if (!model.vertices().isEmpty()) {
            centerX = minX / 2 + maxX / 2;
            centerY = minY / 2 + maxY / 2;
            centerZ = minZ / 2 + maxZ / 2;
            radius = Math.hypot(Math.hypot(maxX - centerX, maxY - centerY), maxZ - centerZ);
            if (radius == 0) radius = 1;
        }
        showResult(model, Set.of());
    }

    void showResult(Model model, Set<Integer> numbers) {
        result = model;
        selected = Set.copyOf(numbers);
        repaint();
    }

    @Override protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (original == null) return;
        Graphics2D canvas = (Graphics2D) g.create();
        canvas.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int width = (getWidth() - 12) / 2;
        drawMesh(canvas, original, "Исходная модель", width, INK, selected);
        canvas.translate(width + 12, 0);
        drawMesh(canvas, result, "Результат", width, TEAL, Set.of());
        canvas.dispose();
    }

    private void drawMesh(Graphics2D g, Model mesh, String title, int width, Color color,
                          Set<Integer> removed) {
        g.setColor(Color.WHITE);
        g.fillRoundRect(0, 0, width, getHeight(), 18, 18);
        g.setColor(color);
        g.setFont(getFont().deriveFont(Font.BOLD, 18f));
        g.drawString(title, 20, 32);
        g.setFont(getFont().deriveFont(14f));
        g.setColor(new Color(0x52667C));
        g.drawString("Вершин " + mesh.vertices().size() + "     Полигонов " + mesh.polygons().size(), 20, 55);
        if (mesh.vertices().isEmpty()) {
            g.drawString("Нет вершин", width / 2 - 40, getHeight() / 2 + 30);
            return;
        }

        Point[] points = new Point[mesh.vertices().size() + 1];
        double scale = Math.min(width - 80, getHeight() - 125) / 2.0;
        double cy = Math.cos(yaw), sy = Math.sin(yaw);
        double cp = Math.cos(pitch), sp = Math.sin(pitch);
        int index = 1;
        for (Vertex v : mesh.vertices()) {
            double x = (v.x() - centerX) / radius;
            double y = (v.y() - centerY) / radius;
            double z = (v.z() - centerZ) / radius;
            double horizontal = x * cy + z * sy;
            double vertical = y * cp - (z * cy - x * sy) * sp;
            points[index++] = new Point((int) Math.round(width / 2.0 + horizontal * scale),
                    (int) Math.round((getHeight() + 54) / 2.0 - vertical * scale));
        }

        g.setColor(color);
        g.setStroke(new BasicStroke(mesh.polygons().size() < 500 ? 1.8f : 1f));
        for (Model.Polygon polygon : mesh.polygons()) {
            List<Corner> corners = polygon.corners();
            Point prev = points[corners.get(corners.size() - 1).vertex()];
            for (Corner c : corners) {
                Point p = points[c.vertex()];
                g.drawLine(prev.x, prev.y, p.x, p.y);
                prev = p;
            }
        }
        g.setFont(getFont().deriveFont(Font.BOLD, 12f));
        FontMetrics metrics = g.getFontMetrics();
        boolean labels = points.length <= 41;
        for (int i = 1; i < points.length; i++) {
            Point p = points[i];
            boolean marked = removed.contains(i);
            g.setColor(marked ? RED : color);
            int r = labels ? (marked ? 14 : 11) : (marked ? 6 : 2);
            g.fillOval(p.x - r, p.y - r, 2 * r, 2 * r);
            if (labels) {
                String label = Integer.toString(i);
                g.setColor(Color.WHITE);
                g.drawString(label, p.x - metrics.stringWidth(label) / 2,
                        p.y + (metrics.getAscent() - metrics.getDescent()) / 2);
            }
        }
    }
}
