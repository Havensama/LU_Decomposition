package com.mycompany.ludecompositioncalculator;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import javax.swing.JComponent;

/**
 * Draws a matrix like on paper: square brackets, fractions stacked
 * (numerator over denominator), coloured highlights for the pivot,
 * new values, etc., and the row operation written beside each row.
 */
final class MatrixView extends JComponent {

    private static final int BRACKET = 12;   // space for each bracket
    private static final int NOTE_GAP = 18;

    private final MatrixData d;
    private final Font big = UI.font(Font.PLAIN, 17f);
    private final Font small = UI.font(Font.PLAIN, 14f);
    private final Font symbol = UI.font(Font.ITALIC, 17f);
    private final Font subscript = UI.font(Font.PLAIN, 11.5f);
    private final Font note = UI.font(Font.BOLD, 13.5f);

    private final int[] colW, rowH;
    private int noteW;

    MatrixView(MatrixData d) {
        this.d = d;
        setOpaque(false);
        colW = new int[d.cols()];
        rowH = new int[d.rows()];
        measure();
    }

    // ------------------------------------------------------------------ measuring
    private boolean stacked(String s) {
        return !d.symbolic && s.indexOf('/') > 0;
    }

    /** Splits "\u22123/4" into {sign, "3", "4"}. */
    private static String[] fractionParts(String s) {
        String sign = "";
        if (s.startsWith("\u2212") || s.startsWith("-")) {
            sign = "\u2212";
            s = s.substring(1);
        }
        int k = s.indexOf('/');
        return new String[] { sign, s.substring(0, k), s.substring(k + 1) };
    }

    private int digitHeight(Font f) {
        return Math.round(f.getSize2D() * 0.72f);
    }

    private Dimension cellSize(String s) {
        if (d.symbolic) {
            String[] p = splitSymbol(s);
            int w = getFontMetrics(symbol).stringWidth(p[0]) + getFontMetrics(subscript).stringWidth(p[1]) + 2;
            return new Dimension(w, digitHeight(symbol) + 8);
        }
        if (stacked(s)) {
            String[] p = fractionParts(s);
            FontMetrics fm = getFontMetrics(small);
            int w = Math.max(fm.stringWidth(p[1]), fm.stringWidth(p[2])) + 6 + (p[0].isEmpty() ? 0 : 13);
            return new Dimension(w, digitHeight(small) * 2 + 14);
        }
        FontMetrics fm = getFontMetrics(big);
        return new Dimension(fm.stringWidth(s), digitHeight(big));
    }

    private void measure() {
        for (int i = 0; i < d.rows(); i++) {
            for (int j = 0; j < d.cols(); j++) {
                Dimension c = cellSize(d.cells[i][j]);
                colW[j] = Math.max(colW[j], Math.max(c.width + 24, 40));
                rowH[i] = Math.max(rowH[i], Math.max(c.height + 16, 36));
            }
        }
        noteW = 0;
        if (d.notes != null) {
            FontMetrics fm = getFontMetrics(note);
            for (String n : d.notes) if (n != null) noteW = Math.max(noteW, fm.stringWidth(n) + NOTE_GAP);
        }
    }

    /** Gives matrices that sit side by side the same row heights, so their rows line up. */
    static void alignRows(java.util.List<MatrixView> views) {
        int rows = 0;
        for (MatrixView v : views) rows = Math.max(rows, v.rowH.length);
        int[] h = new int[rows];
        for (MatrixView v : views)
            if (v.rowH.length == rows)
                for (int i = 0; i < rows; i++) h[i] = Math.max(h[i], v.rowH[i]);
        for (MatrixView v : views)
            if (v.rowH.length == rows) System.arraycopy(h, 0, v.rowH, 0, rows);
    }

    private int matrixWidth() {
        int w = 2 * BRACKET;
        for (int c : colW) w += c;
        return w;
    }

    @Override
    public Dimension getPreferredSize() {
        int h = 6;
        for (int r : rowH) h += r;
        return new Dimension(matrixWidth() + noteW + 2, h);
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    // ------------------------------------------------------------------ painting
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = UI.smooth(g);
        int top = 3;
        int y = top;
        for (int i = 0; i < d.rows(); i++) {
            int x = BRACKET;
            for (int j = 0; j < d.cols(); j++) {
                Color hl = UI.styleColor(d.styles[i][j]);
                if (hl != null) {
                    g2.setColor(hl);
                    g2.fillRoundRect(x + 3, y + 3, colW[j] - 6, rowH[i] - 6, 12, 12);
                }
                drawCell(g2, d.cells[i][j], x, y, colW[j], rowH[i]);
                x += colW[j];
            }
            if (d.notes != null && d.notes[i] != null) {
                g2.setFont(note);
                g2.setColor(UI.ACCENT);
                int base = y + rowH[i] / 2 + digitHeight(note) / 2;
                g2.drawString(d.notes[i], matrixWidth() + NOTE_GAP - 4, base);
            }
            y += rowH[i];
        }

        // brackets
        int bottom = y;
        int right = matrixWidth() - 3;
        g2.setColor(UI.TEXT);
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D l = new Path2D.Double();
        l.moveTo(10, top);
        l.lineTo(3, top);
        l.lineTo(3, bottom);
        l.lineTo(10, bottom);
        g2.draw(l);
        Path2D r = new Path2D.Double();
        r.moveTo(right - 7, top);
        r.lineTo(right, top);
        r.lineTo(right, bottom);
        r.lineTo(right - 7, bottom);
        g2.draw(r);
        g2.dispose();
    }

    private void drawCell(Graphics2D g2, String s, int x, int y, int w, int h) {
        int cy = y + h / 2;
        g2.setColor(UI.TEXT);
        if (d.symbolic) {
            String[] p = splitSymbol(s);
            FontMetrics fs = getFontMetrics(symbol), fsub = getFontMetrics(subscript);
            int tw = fs.stringWidth(p[0]) + fsub.stringWidth(p[1]) + 2;
            int sx = x + (w - tw) / 2;
            int base = cy + digitHeight(symbol) / 2;
            g2.setFont(symbol);
            g2.drawString(p[0], sx, base);
            g2.setFont(subscript);
            g2.drawString(p[1], sx + fs.stringWidth(p[0]) + 2, base + 4);
            return;
        }
        if (stacked(s)) {
            String[] p = fractionParts(s);
            FontMetrics fm = getFontMetrics(small);
            int fw = Math.max(fm.stringWidth(p[1]), fm.stringWidth(p[2])) + 6;
            int signW = p[0].isEmpty() ? 0 : 13;
            int sx = x + (w - fw - signW) / 2;
            if (signW > 0) {   // minus sign lined up with the fraction bar
                g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(sx + 1, cy, sx + 8, cy);
            }
            int fx = sx + signW;
            int dh = digitHeight(small);
            g2.setFont(small);
            g2.drawString(p[1], fx + (fw - fm.stringWidth(p[1])) / 2, cy - 4);
            g2.setStroke(new BasicStroke(1.4f));
            g2.drawLine(fx, cy, fx + fw, cy);
            g2.drawString(p[2], fx + (fw - fm.stringWidth(p[2])) / 2, cy + 4 + dh);
            return;
        }
        g2.setFont(big);
        FontMetrics fm = getFontMetrics(big);
        g2.drawString(s, x + (w - fm.stringWidth(s)) / 2, cy + digitHeight(big) / 2);
    }

    /** "x12" -> {"x", "12"}, "y" -> {"y", ""}. */
    private static String[] splitSymbol(String s) {
        int k = s.length();
        while (k > 0 && Character.isDigit(s.charAt(k - 1))) k--;
        if (k == 0) return new String[] { s, "" };
        return new String[] { s.substring(0, k), s.substring(k) };
    }
}
