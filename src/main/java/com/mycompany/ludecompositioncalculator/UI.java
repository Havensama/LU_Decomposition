package com.mycompany.ludecompositioncalculator;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.ButtonModel;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.border.EmptyBorder;

/** Colours, fonts and small custom-painted components for the calculator. */
final class UI {

    private UI() { }

    // ---------------------------------------------------------------- colours
    static final Color BG = new Color(0xF3F4F9);
    static final Color CARD = Color.WHITE;
    static final Color BORDER = new Color(0xE2E5EE);
    static final Color TEXT = new Color(0x1E2235);
    static final Color MUTED = new Color(0x6B7088);
    static final Color ACCENT = new Color(0x4F46E5);
    static final Color ACCENT_HOVER = new Color(0x4338CA);
    static final Color ACCENT_DARK = new Color(0x312E81);
    static final Color ACCENT_SOFT = new Color(0xEEF0FF);
    static final Color ACCENT2 = new Color(0x7C3AED);
    static final Color GOOD = new Color(0x059669);
    static final Color GOOD_SOFT = new Color(0xDCFCE7);
    static final Color BAD = new Color(0xDC2626);
    static final Color BAD_SOFT = new Color(0xFEE2E2);
    static final Color WARN = new Color(0xD97706);
    static final Color WARN_SOFT = new Color(0xFEF3C7);

    // matrix highlight colours
    static final Color HL_PIVOT = new Color(0xFCD34D);
    static final Color HL_TARGET = new Color(0xFECACA);
    static final Color HL_ZERO = new Color(0xBBF7D0);
    static final Color HL_NEW = new Color(0xC7D2FE);
    static final Color HL_MULT = new Color(0xE9D5FF);
    static final Color HL_OK = new Color(0xD1FAE5);

    static Color styleColor(int style) {
        switch (style) {
            case MatrixData.PIVOT: return HL_PIVOT;
            case MatrixData.TARGET: return HL_TARGET;
            case MatrixData.ZERO: return HL_ZERO;
            case MatrixData.NEW: return HL_NEW;
            case MatrixData.MULT: return HL_MULT;
            case MatrixData.OK: return HL_OK;
            default: return null;
        }
    }

    // ---------------------------------------------------------------- fonts
    private static String family;

    static String family() {
        if (family == null) {
            Set<String> have = new HashSet<>(Arrays.asList(
                    GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
            family = "SansSerif";
            for (String f : new String[] { "Segoe UI", "Inter", "Roboto", "Helvetica Neue", "Arial" }) {
                if (have.contains(f)) {
                    family = f;
                    break;
                }
            }
        }
        return family;
    }

    static Font font(int style, float size) {
        return new Font(family(), style, 12).deriveFont(size);
    }

    static JLabel label(String text, int style, float size, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font(style, size));
        l.setForeground(color);
        return l;
    }

    static JLabel html(String html, int style, float size, Color color) {
        return label("<html>" + html + "</html>", style, size, color);
    }

    /** Swing's HTML makes "px" widths 1.3x wider, so convert real pixels to the CSS value. */
    static int cssWidth(int pixels) {
        return Math.round(pixels / 1.3f);
    }

    static Graphics2D smooth(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g2;
    }

    /** Makes a component line up on the left in a BoxLayout column. */
    static <T extends JComponent> T left(T c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    // ---------------------------------------------------------------- panels
    /** A flow row that never grows taller than it needs. */
    static class Row extends JPanel {
        Row(int hgap) {
            super(new FlowLayout(FlowLayout.LEFT, hgap, 0));
            setOpaque(false);
            setAlignmentX(Component.LEFT_ALIGNMENT);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
    }

    /** White rounded card with a soft shadow. */
    static class Card extends JPanel {
        Card(LayoutManager lm) {
            super(lm);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            int w = getWidth(), h = getHeight();
            for (int i = 0; i < 4; i++) {
                g2.setColor(new Color(30, 35, 80, 5 + i * 2));
                g2.fillRoundRect(i / 2, i + 1, w - i, h - i - 1, 18, 18);
            }
            g2.setColor(CARD);
            g2.fillRoundRect(0, 0, w - 1, h - 3, 16, 16);
            g2.setColor(BORDER);
            g2.drawRoundRect(0, 0, w - 1, h - 3, 16, 16);
            g2.dispose();
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
    }

    /** Rounded panel with a fill colour (used for chips, callouts). */
    static class RoundPanel extends JPanel {
        Color fill, bar;
        int arc;

        RoundPanel(LayoutManager lm, Color fill, Color bar, int arc) {
            super(lm);
            this.fill = fill;
            this.bar = bar;
            this.arc = arc;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            if (bar != null) {
                g2.setColor(bar);
                g2.fillRoundRect(0, 0, 5, getHeight(), 5, 5);
            }
            g2.dispose();
        }

        @Override
        public Dimension getMaximumSize() {
            return getPreferredSize();
        }
    }

    /** Coloured message box with an icon. */
    static RoundPanel callout(String html, Step.Kind kind, int textWidth) {
        Color soft, strong;
        switch (kind) {
            case GOOD: soft = GOOD_SOFT; strong = GOOD; break;
            case BAD: soft = BAD_SOFT; strong = BAD; break;
            case WARN: soft = WARN_SOFT; strong = WARN; break;
            default: soft = ACCENT_SOFT; strong = ACCENT; break;
        }
        RoundPanel p = new RoundPanel(new FlowLayout(FlowLayout.LEFT, 10, 0), soft, strong, 12);
        p.setBorder(new EmptyBorder(12, 14, 12, 16));
        Icon icon = kind == Step.Kind.GOOD ? checkIcon(true, 20)
                : kind == Step.Kind.BAD ? checkIcon(false, 20)
                : letterIcon(kind == Step.Kind.WARN ? "!" : "i", strong, 20);
        JLabel ic = new JLabel(icon);
        ic.setAlignmentY(0f);
        p.add(ic);
        JLabel text = html("<div style='width:" + cssWidth(textWidth) + "px'>" + html + "</div>", Font.PLAIN, 14f, TEXT);
        p.add(text);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        return p;
    }

    /** Small rounded label: "Correct", "Shown"... */
    static JLabel pill(String text, Color bg, Color fg) {
        JLabel l = new JLabel(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = smooth(g);
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        l.setFont(font(Font.BOLD, 12f));
        l.setForeground(fg);
        l.setBorder(new EmptyBorder(3, 10, 3, 10));
        return l;
    }

    /** Header background: indigo-to-violet gradient. */
    static class GradientPanel extends JPanel {
        GradientPanel(LayoutManager lm) {
            super(lm);
            setOpaque(true);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            g2.setPaint(new GradientPaint(0, 0, ACCENT, getWidth(), getHeight(), ACCENT2));
            g2.fillRect(0, 0, getWidth(), getHeight());
            // decorative circles
            g2.setColor(new Color(255, 255, 255, 18));
            g2.fillOval(getWidth() - 220, -90, 260, 260);
            g2.fillOval(getWidth() - 380, 20, 140, 140);
            g2.dispose();
        }
    }

    // ---------------------------------------------------------------- buttons
    enum Kind { PRIMARY, SECONDARY, GHOST }

    static class FlatButton extends JButton {
        final Kind kind;

        FlatButton(String text, Kind kind) {
            super(text);
            this.kind = kind;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setFont(font(Font.BOLD, 13f));
            setForeground(kind == Kind.PRIMARY ? Color.WHITE : kind == Kind.SECONDARY ? TEXT : ACCENT);
            setBorder(new EmptyBorder(9, 16, 9, 16));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            ButtonModel m = getModel();
            int w = getWidth(), h = getHeight();
            if (kind == Kind.PRIMARY) {
                Color c = !isEnabled() ? new Color(0xC7CBEA)
                        : m.isPressed() ? ACCENT_DARK : m.isRollover() ? ACCENT_HOVER : ACCENT;
                g2.setColor(c);
                g2.fillRoundRect(0, 0, w, h, 12, 12);
            } else if (kind == Kind.SECONDARY) {
                g2.setColor(m.isPressed() ? new Color(0xE6E8F2) : m.isRollover() ? new Color(0xF4F5FB) : Color.WHITE);
                g2.fillRoundRect(0, 0, w - 1, h - 1, 12, 12);
                g2.setColor(m.isRollover() ? new Color(0xC9CDDD) : BORDER);
                g2.drawRoundRect(0, 0, w - 1, h - 1, 12, 12);
            } else if (m.isRollover() && isEnabled()) {
                g2.setColor(ACCENT_SOFT);
                g2.fillRoundRect(0, 0, w, h, 12, 12);
            }
            g2.dispose();
            super.paintComponent(g);
        }

        @Override
        public void setEnabled(boolean b) {
            super.setEnabled(b);
            if (kind == Kind.PRIMARY) setForeground(Color.WHITE);
        }
    }

    /** One part of a segmented control (Fractions | Decimals | Auto). */
    static class SegmentButton extends JToggleButton {
        SegmentButton(String text) {
            super(text);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setFont(font(Font.BOLD, 12.5f));
            setBorder(new EmptyBorder(7, 10, 7, 10));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addItemListener(e -> setForeground(isSelected() ? Color.WHITE : TEXT));
            setForeground(TEXT);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            int w = getWidth(), h = getHeight();
            if (isSelected()) {
                g2.setColor(ACCENT);
                g2.fillRoundRect(0, 0, w, h, 10, 10);
            } else {
                g2.setColor(getModel().isRollover() ? new Color(0xF4F5FB) : Color.WHITE);
                g2.fillRoundRect(0, 0, w - 1, h - 1, 10, 10);
                g2.setColor(BORDER);
                g2.drawRoundRect(0, 0, w - 1, h - 1, 10, 10);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** iOS-style on/off switch. */
    static class Switch extends JComponent {
        private boolean on;
        private final List<Runnable> listeners = new ArrayList<>();

        Switch() {
            setPreferredSize(new Dimension(46, 26));
            setMaximumSize(new Dimension(46, 26));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFocusable(true);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    toggle();
                }
            });
            addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    if (e.getKeyCode() == KeyEvent.VK_SPACE) toggle();
                }
            });
        }

        void toggle() {
            on = !on;
            repaint();
            for (Runnable r : listeners) r.run();
        }

        boolean isOn() {
            return on;
        }

        void onChange(Runnable r) {
            listeners.add(r);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            int w = getWidth(), h = getHeight();
            g2.setColor(on ? ACCENT : new Color(0xCBD0DC));
            g2.fillRoundRect(0, 0, w, h, h, h);
            g2.setColor(Color.WHITE);
            int k = h - 6;
            g2.fillOval(on ? w - k - 3 : 3, 3, k, k);
            g2.dispose();
        }
    }

    /** Thin progress bar. */
    static class Progress extends JComponent {
        double value;

        Progress() {
            setPreferredSize(new Dimension(220, 6));
        }

        void setValue(double v) {
            value = v;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            int w = getWidth(), h = getHeight();
            g2.setColor(new Color(0xE6E8F2));
            g2.fillRoundRect(0, 0, w, h, h, h);
            g2.setPaint(new GradientPaint(0, 0, ACCENT, w, 0, ACCENT2));
            g2.fillRoundRect(0, 0, (int) Math.round(w * value), h, h, h);
            g2.dispose();
        }
    }

    // ---------------------------------------------------------------- icons
    /** Green circle with a check mark, or red circle with an X. */
    static Icon checkIcon(boolean ok, int size) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = smooth(g);
                g2.translate(x, y);
                g2.setColor(ok ? GOOD : BAD);
                g2.fillOval(0, 0, size, size);
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(size / 9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                Path2D p = new Path2D.Double();
                if (ok) {
                    p.moveTo(size * 0.28, size * 0.52);
                    p.lineTo(size * 0.44, size * 0.68);
                    p.lineTo(size * 0.73, size * 0.36);
                } else {
                    p.moveTo(size * 0.33, size * 0.33);
                    p.lineTo(size * 0.67, size * 0.67);
                    p.moveTo(size * 0.67, size * 0.33);
                    p.lineTo(size * 0.33, size * 0.67);
                }
                g2.draw(p);
                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return size;
            }

            @Override
            public int getIconHeight() {
                return size;
            }
        };
    }

    /** Coloured circle with a letter ("i", "!"). */
    static Icon letterIcon(String letter, Color color, int size) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = smooth(g);
                g2.translate(x, y);
                g2.setColor(color);
                g2.fillOval(0, 0, size, size);
                g2.setColor(Color.WHITE);
                g2.setFont(font(Font.BOLD, size * 0.62f));
                int tw = g2.getFontMetrics().stringWidth(letter);
                g2.drawString(letter, (size - tw) / 2f, size * 0.73f);
                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return size;
            }

            @Override
            public int getIconHeight() {
                return size;
            }
        };
    }

    /** Small chevron arrow for Previous / Next. */
    static Icon arrowIcon(boolean right, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = smooth(g);
                g2.translate(x, y);
                g2.setColor(c.isEnabled() ? color : new Color(0xB0B4C4));
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                Path2D p = new Path2D.Double();
                if (right) {
                    p.moveTo(3, 2);
                    p.lineTo(8, 7);
                    p.lineTo(3, 12);
                } else {
                    p.moveTo(8, 2);
                    p.lineTo(3, 7);
                    p.lineTo(8, 12);
                }
                g2.draw(p);
                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return 11;
            }

            @Override
            public int getIconHeight() {
                return 14;
            }
        };
    }

    /** The app logo: "LU" on a gradient rounded square. */
    static BufferedImage appIcon(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = smooth(img.getGraphics());
        g2.setPaint(new GradientPaint(0, 0, new Color(0x6366F1), size, size, ACCENT2));
        g2.fillRoundRect(0, 0, size, size, size / 3, size / 3);
        g2.setColor(new Color(255, 255, 255, 60));
        g2.setStroke(new BasicStroke(Math.max(1f, size / 22f)));
        g2.drawRoundRect(size / 10, size / 10, size - size / 5, size - size / 5, size / 5, size / 5);
        g2.setColor(Color.WHITE);
        g2.setFont(font(Font.BOLD, size * 0.42f));
        int tw = g2.getFontMetrics().stringWidth("LU");
        g2.drawString("LU", (size - tw) / 2f, size * 0.66f);
        g2.dispose();
        return img;
    }
}
