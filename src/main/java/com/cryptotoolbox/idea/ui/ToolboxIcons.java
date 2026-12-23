package com.cryptotoolbox.idea.ui;

import com.cryptotoolbox.idea.crypto.Algorithm;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Vector icons painted with Graphics2D so they stay crisp at every DPI and follow theme colors.
 */
public final class ToolboxIcons {
    private ToolboxIcons() {
    }

    @FunctionalInterface
    public interface Painter {
        void paint(Graphics2D g, int size, Color color);
    }

    private static final float STROKE = 2.05f;

    // ----------------------------------------------------------- public painters

    public static Painter lock() {
        return (g, size, color) -> drawLock(g, 0, 0, size, color, null, false);
    }

    public static Painter unlock() {
        return (g, size, color) -> drawLock(g, 0, 0, size, color, null, true);
    }

    public static Painter key() {
        return (g, size, color) -> drawKey(g, 0, 0, size, color);
    }

    public static Painter hash() {
        return (g, size, color) -> drawHash(g, 0, 0, size, color);
    }

    public static Painter copy() {
        return (g, size, color) -> drawCopy(g, 0, 0, size, color);
    }

    public static Painter trash() {
        return (g, size, color) -> drawTrash(g, 0, 0, size, color);
    }

    public static Painter eye() {
        return (g, size, color) -> drawEye(g, 0, 0, size, color, false);
    }

    public static Painter eyeOff() {
        return (g, size, color) -> drawEye(g, 0, 0, size, color, true);
    }

    public static Painter gear() {
        return (g, size, color) -> drawGear(g, 0, 0, size, color);
    }

    public static Painter chevronDown() {
        return (g, size, color) -> drawChevronDown(g, 0, 0, size, color);
    }

    public static Painter checkCircle() {
        return (g, size, color) -> drawStatusCircle(g, 0, 0, size, color, 0);
    }

    public static Painter errorCircle() {
        return (g, size, color) -> drawStatusCircle(g, 0, 0, size, color, 1);
    }

    public static Painter infoCircle() {
        return (g, size, color) -> drawStatusCircle(g, 0, 0, size, color, 2);
    }

    public static Painter warningCircle() {
        return (g, size, color) -> drawStatusCircle(g, 0, 0, size, color, 3);
    }

    public static Painter sparkle() {
        return (g, size, color) -> drawSparkle(g, 0, 0, size, color);
    }

    public static void paintSidebar(Graphics2D g, Algorithm.IconKind kind, int x, int y, int size,
                                    Color color, Color cutout) {
        switch (kind) {
            case LOCK:
                drawLock(g, x, y, size, color, cutout, false);
                break;
            case KEY:
                drawKey(g, x, y, size, color);
                break;
            case HASH:
                drawHash(g, x, y, size, color);
                break;
            case HMAC:
                drawHmac(g, x, y, size, color, cutout);
                break;
            case BASE64:
                drawBase64(g, x, y, size, color);
                break;
            case URL_ENCODE:
                drawUrlEncode(g, x, y, size, color);
                break;
            case URL_DECODE:
                drawUrlDecode(g, x, y, size, color);
                break;
            default:
                break;
        }
    }

    // ----------------------------------------------------------- header shield

    public static void paintShieldLogo(Graphics2D g, int x, int y, int width, int height) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.translate(x, y);
        g2.scale(width / 64.0, height / 70.0);

        Path2D shield = new Path2D.Double();
        shield.moveTo(32, 2.5);
        shield.quadTo(45.5, 9.0, 60.5, 11.0);
        shield.lineTo(60.5, 31.0);
        shield.curveTo(60.5, 47.0, 48.5, 60.0, 32, 67.5);
        shield.curveTo(15.5, 60.0, 3.5, 47.0, 3.5, 31.0);
        shield.lineTo(3.5, 11.0);
        shield.quadTo(18.5, 9.0, 32, 2.5);
        shield.closePath();

        GradientPaint gradient = new GradientPaint(14, 4, new Color(0x73A9FF), 50, 66, new Color(0x2F67E8));
        g2.setPaint(gradient);
        g2.fill(shield);

        // Soft inner highlight along the top edge.
        Graphics2D inner = (Graphics2D) g2.create();
        inner.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        inner.setColor(new Color(255, 255, 255, 52));
        Path2D highlight = new Path2D.Double();
        highlight.moveTo(10.5, 13.6);
        highlight.quadTo(20.0, 13.0, 30.5, 8.4);
        inner.draw(highlight);
        inner.dispose();

        // Lock body.
        g2.setColor(new Color(255, 255, 255));
        RoundRectangle2D body = new RoundRectangle2D.Double(21.5, 34.5, 21.0, 17.0, 8.0, 8.0);
        g2.fill(body);

        // Shackle.
        Graphics2D shackle = (Graphics2D) g2.create();
        shackle.setStroke(new BasicStroke(4.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        shackle.setColor(new Color(255, 255, 255));
        shackle.draw(new Arc2D.Double(24.6, 21.5, 14.8, 17.0, 0, 180, Arc2D.OPEN));
        shackle.draw(new java.awt.geom.Line2D.Double(24.6, 30.0, 24.6, 36.0));
        shackle.draw(new java.awt.geom.Line2D.Double(39.4, 30.0, 39.4, 36.0));
        shackle.dispose();

        // Keyhole cutout, colored like the blue shield behind it.
        g2.setColor(new Color(0x2E63DF));
        g2.fill(new Ellipse2D.Double(30.0, 39.2, 4.0, 4.0));
        g2.fill(new RoundRectangle2D.Double(31.1, 41.6, 1.8, 5.2, 1.8, 1.8));
        g2.dispose();
    }

    // ----------------------------------------------------------- canonical drawer

    private static Graphics2D begin(Graphics2D g, int x, int y, int size) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.translate(x, y);
        double scale = size / 24.0;
        g2.scale(scale, scale);
        return g2;
    }

    private static BasicStroke stroke(float width) {
        return new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    }

    private static void drawLock(Graphics2D g, int x, int y, int size, Color color, Color cutout, boolean open) {
        Graphics2D g2 = begin(g, x, y, size);
        g2.setColor(color);
        g2.setStroke(stroke(2.25f));
        if (open) {
            Path2D shackle = new Path2D.Double();
            shackle.moveTo(7.4, 10.6);
            shackle.lineTo(7.4, 8.4);
            shackle.append(new Arc2D.Double(7.0, 2.0, 10.0, 12.0, 20, 160, Arc2D.OPEN), false);
            shackle.lineTo(17.0, 5.4);
            g2.draw(shackle);
        } else {
            Path2D shackle = new Path2D.Double();
            shackle.moveTo(7.3, 10.8);
            shackle.lineTo(7.3, 8.2);
            shackle.append(new Arc2D.Double(7.3, 2.2, 9.4, 12.0, 0, 180, Arc2D.OPEN), false);
            shackle.lineTo(16.7, 10.8);
            g2.draw(shackle);
        }
        g2.fill(new RoundRectangle2D.Double(4.8, 10.2, 14.4, 10.6, 4.4, 4.4));
        if (cutout != null) {
            g2.setColor(cutout);
            g2.fill(new Ellipse2D.Double(10.85, 13.1, 2.3, 2.3));
            g2.fill(new RoundRectangle2D.Double(11.05, 14.15, 1.9, 3.7, 1.9, 1.9));
        }
        g2.dispose();
    }

    private static void drawKey(Graphics2D g, int x, int y, int size, Color color) {
        Graphics2D g2 = begin(g, x, y, size);
        g2.setColor(color);
        g2.setStroke(stroke(2.15f));
        g2.draw(new Ellipse2D.Double(3.2, 13.2, 8.2, 8.2));
        g2.draw(new java.awt.geom.Line2D.Double(10.1, 14.5, 20.3, 4.3));
        g2.draw(new java.awt.geom.Line2D.Double(15.1, 9.5, 17.6, 12.0));
        g2.draw(new java.awt.geom.Line2D.Double(18.1, 6.5, 20.4, 8.8));
        g2.dispose();
    }

    private static void drawHash(Graphics2D g, int x, int y, int size, Color color) {
        Graphics2D g2 = begin(g, x, y, size);
        g2.setColor(color);
        g2.setStroke(stroke(2.15f));
        g2.draw(new java.awt.geom.Line2D.Double(9.6, 3.8, 7.3, 20.2));
        g2.draw(new java.awt.geom.Line2D.Double(16.7, 3.8, 14.4, 20.2));
        g2.draw(new java.awt.geom.Line2D.Double(4.2, 9.2, 20.5, 9.2));
        g2.draw(new java.awt.geom.Line2D.Double(3.5, 14.8, 19.8, 14.8));
        g2.dispose();
    }

    private static void drawHmac(Graphics2D g, int x, int y, int size, Color color, Color cutout) {
        Graphics2D g2 = begin(g, x, y, size);
        g2.setColor(color);
        g2.setStroke(stroke(2.1f));
        g2.draw(new java.awt.geom.Line2D.Double(9.2, 3.8, 7.2, 17.4));
        g2.draw(new java.awt.geom.Line2D.Double(15.8, 3.8, 13.8, 17.4));
        g2.draw(new java.awt.geom.Line2D.Double(4.4, 8.6, 19.6, 8.6));
        g2.draw(new java.awt.geom.Line2D.Double(3.8, 13.2, 19.0, 13.2));
        // Small verified badge in the lower-right corner.
        g2.fill(new Ellipse2D.Double(14.0, 14.0, 8.6, 8.6));
        g2.setColor(cutout != null ? cutout : new Color(0x1A1B1F));
        g2.setStroke(stroke(1.9f));
        g2.draw(new java.awt.geom.Line2D.Double(16.2, 18.2, 17.8, 19.8));
        g2.draw(new java.awt.geom.Line2D.Double(17.8, 19.8, 20.4, 16.8));
        g2.dispose();
    }

    private static void drawBase64(Graphics2D g, int x, int y, int size, Color color) {
        Graphics2D g2 = begin(g, x, y, size);
        g2.setColor(color);
        g2.setStroke(stroke(1.95f));
        g2.draw(new RoundRectangle2D.Double(3.8, 3.8, 16.4, 16.4, 5.2, 5.2));
        g2.setStroke(stroke(1.75f));
        g2.draw(new java.awt.geom.Line2D.Double(12.0, 7.3, 12.0, 16.7));
        g2.draw(new java.awt.geom.Line2D.Double(7.9, 9.6, 16.1, 14.4));
        g2.draw(new java.awt.geom.Line2D.Double(16.1, 9.6, 7.9, 14.4));
        g2.dispose();
    }

    private static void drawUrlEncode(Graphics2D g, int x, int y, int size, Color color) {
        Graphics2D g2 = begin(g, x, y, size);
        g2.setColor(color);
        g2.setStroke(stroke(1.95f));
        g2.draw(new RoundRectangle2D.Double(9.0, 9.0, 6.0, 6.0, 2.0, 2.0));
        // Four outward diagonals with arrow heads.
        g2.draw(new java.awt.geom.Line2D.Double(8.8, 8.8, 4.0, 4.0));
        g2.draw(new java.awt.geom.Line2D.Double(3.9, 8.7, 3.9, 3.9));
        g2.draw(new java.awt.geom.Line2D.Double(3.9, 3.9, 8.7, 3.9));
        g2.draw(new java.awt.geom.Line2D.Double(15.2, 8.8, 20.0, 4.0));
        g2.draw(new java.awt.geom.Line2D.Double(15.3, 3.9, 20.1, 3.9));
        g2.draw(new java.awt.geom.Line2D.Double(20.1, 3.9, 20.1, 8.7));
        g2.draw(new java.awt.geom.Line2D.Double(8.8, 15.2, 4.0, 20.0));
        g2.draw(new java.awt.geom.Line2D.Double(3.9, 15.3, 3.9, 20.1));
        g2.draw(new java.awt.geom.Line2D.Double(3.9, 20.1, 8.7, 20.1));
        g2.draw(new java.awt.geom.Line2D.Double(15.2, 15.2, 20.0, 20.0));
        g2.draw(new java.awt.geom.Line2D.Double(20.1, 15.3, 20.1, 20.1));
        g2.draw(new java.awt.geom.Line2D.Double(20.1, 20.1, 15.3, 20.1));
        g2.dispose();
    }

    private static void drawUrlDecode(Graphics2D g, int x, int y, int size, Color color) {
        Graphics2D g2 = begin(g, x, y, size);
        g2.setColor(color);
        g2.setStroke(stroke(1.95f));
        g2.draw(new RoundRectangle2D.Double(8.6, 8.6, 6.8, 6.8, 2.2, 2.2));
        // Four inward arrows from the corners.
        g2.draw(new java.awt.geom.Line2D.Double(4.0, 4.0, 9.3, 9.3));
        g2.draw(new java.awt.geom.Line2D.Double(9.3, 5.1, 9.3, 9.3));
        g2.draw(new java.awt.geom.Line2D.Double(9.3, 9.3, 5.1, 9.3));
        g2.draw(new java.awt.geom.Line2D.Double(20.0, 4.0, 14.7, 9.3));
        g2.draw(new java.awt.geom.Line2D.Double(14.7, 5.1, 14.7, 9.3));
        g2.draw(new java.awt.geom.Line2D.Double(14.7, 9.3, 18.9, 9.3));
        g2.draw(new java.awt.geom.Line2D.Double(4.0, 20.0, 9.3, 14.7));
        g2.draw(new java.awt.geom.Line2D.Double(9.3, 18.9, 9.3, 14.7));
        g2.draw(new java.awt.geom.Line2D.Double(9.3, 14.7, 5.1, 14.7));
        g2.draw(new java.awt.geom.Line2D.Double(20.0, 20.0, 14.7, 14.7));
        g2.draw(new java.awt.geom.Line2D.Double(14.7, 18.9, 14.7, 14.7));
        g2.draw(new java.awt.geom.Line2D.Double(14.7, 14.7, 18.9, 14.7));
        g2.dispose();
    }

    private static void drawCopy(Graphics2D g, int x, int y, int size, Color color) {
        Graphics2D g2 = begin(g, x, y, size);
        g2.setColor(color);
        g2.setStroke(stroke(1.95f));
        g2.draw(new RoundRectangle2D.Double(8.6, 3.4, 11.6, 13.7, 2.8, 2.8));
        g2.draw(new RoundRectangle2D.Double(3.8, 7.0, 11.6, 13.7, 2.8, 2.8));
        g2.setStroke(stroke(1.6f));
        g2.draw(new java.awt.geom.Line2D.Double(7.0, 11.4, 12.2, 11.4));
        g2.draw(new java.awt.geom.Line2D.Double(7.0, 14.8, 11.2, 14.8));
        g2.dispose();
    }

    private static void drawTrash(Graphics2D g, int x, int y, int size, Color color) {
        Graphics2D g2 = begin(g, x, y, size);
        g2.setColor(color);
        g2.setStroke(stroke(1.85f));
        g2.draw(new java.awt.geom.Line2D.Double(4.2, 6.8, 19.8, 6.8));
        Path2D handle = new Path2D.Double();
        handle.moveTo(9.2, 6.8);
        handle.lineTo(9.2, 4.8);
        handle.quadTo(9.2, 3.9, 10.1, 3.9);
        handle.lineTo(13.9, 3.9);
        handle.quadTo(14.8, 3.9, 14.8, 4.8);
        handle.lineTo(14.8, 6.8);
        g2.draw(handle);
        Path2D body = new Path2D.Double();
        body.moveTo(6.3, 6.9);
        body.lineTo(7.3, 19.2);
        body.quadTo(7.4, 20.2, 8.4, 20.2);
        body.lineTo(15.6, 20.2);
        body.quadTo(16.6, 20.2, 16.7, 19.2);
        body.lineTo(17.7, 6.9);
        g2.draw(body);
        g2.setStroke(stroke(1.7f));
        g2.draw(new java.awt.geom.Line2D.Double(10.2, 10.3, 10.6, 16.7));
        g2.draw(new java.awt.geom.Line2D.Double(13.8, 10.3, 13.4, 16.7));
        g2.dispose();
    }

    private static void drawEye(Graphics2D g, int x, int y, int size, Color color, boolean off) {
        Graphics2D g2 = begin(g, x, y, size);
        g2.setColor(color);
        g2.setStroke(stroke(1.95f));
        Path2D eye = new Path2D.Double();
        eye.moveTo(2.3, 12.0);
        eye.quadTo(7.2, 4.9, 12.0, 4.9);
        eye.quadTo(16.8, 4.9, 21.7, 12.0);
        eye.quadTo(16.8, 19.1, 12.0, 19.1);
        eye.quadTo(7.2, 19.1, 2.3, 12.0);
        eye.closePath();
        g2.draw(eye);
        g2.draw(new Ellipse2D.Double(8.8, 8.8, 6.4, 6.4));
        g2.fill(new Ellipse2D.Double(10.8, 10.8, 2.4, 2.4));
        if (off) {
            g2.setStroke(stroke(2.15f));
            g2.draw(new java.awt.geom.Line2D.Double(4.2, 4.2, 19.8, 19.8));
        }
        g2.dispose();
    }

    private static void drawGear(Graphics2D g, int x, int y, int size, Color color) {
        Graphics2D g2 = begin(g, x, y, size);
        g2.setColor(color);
        g2.setStroke(stroke(2.35f));
        g2.draw(new Ellipse2D.Double(6.1, 6.1, 11.8, 11.8));
        g2.setStroke(stroke(3.0f));
        for (int i = 0; i < 8; i++) {
            double angle = Math.toRadians(i * 45.0);
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            g2.draw(new java.awt.geom.Line2D.Double(12 + cos * 7.2, 12 + sin * 7.2,
                    12 + cos * 9.7, 12 + sin * 9.7));
        }
        g2.dispose();
    }

    private static void drawChevronDown(Graphics2D g, int x, int y, int size, Color color) {
        Graphics2D g2 = begin(g, x, y, size);
        g2.setColor(color);
        g2.setStroke(stroke(2.2f));
        Path2D path = new Path2D.Double();
        path.moveTo(6.2, 9.3);
        path.lineTo(12.0, 15.1);
        path.lineTo(17.8, 9.3);
        g2.draw(path);
        g2.dispose();
    }

    private static void drawStatusCircle(Graphics2D g, int x, int y, int size, Color color, int kind) {
        Graphics2D g2 = begin(g, x, y, size);
        g2.setColor(color);
        g2.setStroke(stroke(2.0f));
        g2.draw(new Ellipse2D.Double(2.8, 2.8, 18.4, 18.4));
        if (kind == 0) {
            Path2D check = new Path2D.Double();
            check.moveTo(7.5, 12.3);
            check.lineTo(10.7, 15.4);
            check.lineTo(16.6, 8.7);
            g2.setStroke(stroke(2.25f));
            g2.draw(check);
        } else if (kind == 1) {
            g2.setStroke(stroke(2.25f));
            g2.draw(new java.awt.geom.Line2D.Double(12.0, 7.2, 12.0, 13.3));
            g2.fill(new Ellipse2D.Double(10.9, 15.4, 2.2, 2.2));
        } else if (kind == 2) {
            g2.fill(new Ellipse2D.Double(10.9, 7.2, 2.2, 2.2));
            g2.setStroke(stroke(2.25f));
            g2.draw(new java.awt.geom.Line2D.Double(12.0, 10.8, 12.0, 17.0));
        } else {
            Path2D triangle = new Path2D.Double();
            triangle.moveTo(12.0, 3.4);
            triangle.lineTo(21.4, 19.8);
            triangle.lineTo(2.6, 19.8);
            triangle.closePath();
            g2.draw(triangle);
            g2.setStroke(stroke(2.0f));
            g2.draw(new java.awt.geom.Line2D.Double(12.0, 9.3, 12.0, 14.2));
            g2.fill(new Ellipse2D.Double(10.95, 16.1, 2.1, 2.1));
        }
        g2.dispose();
    }

    private static void drawSparkle(Graphics2D g, int x, int y, int size, Color color) {
        Graphics2D g2 = begin(g, x, y, size);
        g2.setColor(color);
        Path2D star = new Path2D.Double();
        star.moveTo(12.0, 2.5);
        star.quadTo(13.0, 9.8, 21.5, 12.0);
        star.quadTo(13.0, 14.2, 12.0, 21.5);
        star.quadTo(11.0, 14.2, 2.5, 12.0);
        star.quadTo(11.0, 9.8, 12.0, 2.5);
        star.closePath();
        g2.fill(star);
        Path2D small = new Path2D.Double();
        small.moveTo(18.8, 2.2);
        small.quadTo(19.2, 4.6, 21.6, 5.0);
        small.quadTo(19.2, 5.4, 18.8, 7.8);
        small.quadTo(18.4, 5.4, 16.0, 5.0);
        small.quadTo(18.4, 4.6, 18.8, 2.2);
        small.closePath();
        g2.fill(small);
        g2.dispose();
    }
}
