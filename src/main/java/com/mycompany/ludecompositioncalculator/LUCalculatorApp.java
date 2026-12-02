package com.mycompany.ludecompositioncalculator;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.swing.AbstractAction;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListModel;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.JViewport;
import javax.swing.KeyStroke;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.Scrollable;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * ==========================================================================
 *  LU DECOMPOSITION CALCULATOR  -  GUI version (Swing)
 * ==========================================================================
 *  Left side : type the system [A]{X} = {B}, choose options, press Solve.
 *  Right side: the solution, one step per page (Given, elimination steps,
 *              [L] and [U], proof, forward / backward substitution, answer).
 *
 *  Practice mode turns every value into a question: type your answer,
 *  press Enter, and the next part of the step appears.
 * ==========================================================================
 */
public class LUCalculatorApp extends JFrame {

    private int lastViewportWidth = -1;

    // ---- input ----
    private int n = 3;
    private JSpinner sizeSpinner;
    private JTextField varsField;
    private JPanel gridHolder;
    private JTextField[][] fields;       // n rows x (n + 1) columns, last column = b
    private JLabel[] varHeaders;
    private JLabel inputMsg;

    // ---- solution ----
    private LUSolver.Solution solution;
    private Fraction[][] lastA;
    private Fraction[] lastB;
    private String[] lastVars;
    private int current = 0;
    private boolean practice = false;
    private boolean updatingList = false;
    private JTextField focusAfterRender;

    // ---- right side ----
    private final DefaultListModel<Step> stepModel = new DefaultListModel<>();
    private JList<Step> stepList;
    private JScrollPane stepScroll;
    private UI.FlatButton prevBtn, nextBtn;
    private JLabel counterLabel;
    private UI.Progress progress;
    private JLabel scoreLabel;
    private JPanel scoreRow;
    private JLabel statusLabel;

    // ======================================================================
    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // keep the default look and feel
            }
            new LUCalculatorApp().setVisible(true);
        });
    }

    public LUCalculatorApp() {
        super("LU Decomposition Calculator");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setIconImage(UI.appIcon(64));

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UI.BG);
        root.add(buildHeader(), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(16, 0));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(16, 16, 6, 16));
        body.add(buildLeft(), BorderLayout.WEST);
        body.add(buildRight(), BorderLayout.CENTER);
        root.add(body, BorderLayout.CENTER);
        root.add(buildStatusBar(), BorderLayout.SOUTH);
        setContentPane(root);
        installKeys();

        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        setSize(Math.min(1380, screen.width - 40), Math.min(880, screen.height - 70));
        setMinimumSize(new Dimension(1050, 640));
        setLocationRelativeTo(null);

        showEmptyState();
        SwingUtilities.invokeLater(() -> fields[0][0].requestFocusInWindow());
    }

    // ======================================================================
    //  HEADER
    // ======================================================================
    private JComponent buildHeader() {
        UI.GradientPanel header = new UI.GradientPanel(new BorderLayout());
        header.setBorder(new EmptyBorder(14, 22, 14, 22));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        left.setOpaque(false);
        left.add(new JLabel(new javax.swing.ImageIcon(UI.appIcon(46))));
        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        texts.add(UI.label("LU Decomposition Calculator", Font.BOLD, 23f, Color.WHITE));
        texts.add(UI.label("Doolittle method  \u00b7  [A] = [L][U]  \u00b7  exact fractions, step by step",
                Font.PLAIN, 13.5f, new Color(255, 255, 255, 215)));
        left.add(texts);
        header.add(left, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 12));
        right.setOpaque(false);
        right.add(UI.pill("Find L & U", new Color(255, 255, 255, 40), Color.WHITE));
        right.add(UI.pill("Prove LU = A", new Color(255, 255, 255, 40), Color.WHITE));
        right.add(UI.pill("Forward & backward substitution", new Color(255, 255, 255, 40), Color.WHITE));
        header.add(right, BorderLayout.EAST);
        return header;
    }

    // ======================================================================
    //  LEFT: INPUT + OPTIONS
    // ======================================================================
    private JComponent buildLeft() {
        JPanel col = new JPanel();
        col.setOpaque(false);
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
        col.add(UI.left(buildInputCard()));
        col.add(Box.createVerticalStrut(14));
        col.add(UI.left(buildOptionsCard()));
        col.setBorder(new EmptyBorder(0, 0, 8, 4));

        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(col, BorderLayout.NORTH);

        JScrollPane sp = new JScrollPane(holder) {
            @Override
            public Dimension getPreferredSize() {
                Dimension d = col.getPreferredSize();
                return new Dimension(Math.max(390, d.width) + getVerticalScrollBar().getPreferredSize().width, 100);
            }
        };
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    private JComponent sectionTitle(String number, String text) {
        UI.Row row = new UI.Row(10);
        JLabel badge = new JLabel(number, SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = UI.smooth(g);
                g2.setColor(UI.ACCENT_SOFT);
                g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        badge.setFont(UI.font(Font.BOLD, 13f));
        badge.setForeground(UI.ACCENT);
        badge.setPreferredSize(new Dimension(26, 26));
        row.add(badge);
        row.add(UI.label(text, Font.BOLD, 16f, UI.TEXT));
        return row;
    }

    private JComponent buildInputCard() {
        UI.Card card = new UI.Card(null);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(18, 20, 22, 20));

        card.add(sectionTitle("1", "Enter the system"));
        card.add(Box.createVerticalStrut(14));

        UI.Row sizeRow = new UI.Row(0);
        sizeRow.add(UI.label("Unknowns", Font.BOLD, 13f, UI.MUTED));
        sizeRow.add(Box.createHorizontalStrut(8));
        sizeSpinner = new JSpinner(new SpinnerNumberModel(3, 2, 8, 1));
        sizeSpinner.setFont(UI.font(Font.PLAIN, 14f));
        sizeSpinner.setPreferredSize(new Dimension(58, 32));
        sizeSpinner.addChangeListener(e -> rebuildGrid((Integer) sizeSpinner.getValue()));
        sizeRow.add(sizeSpinner);
        sizeRow.add(Box.createHorizontalStrut(18));
        sizeRow.add(UI.label("Variables", Font.BOLD, 13f, UI.MUTED));
        sizeRow.add(Box.createHorizontalStrut(8));
        varsField = new JTextField("x1 x2 x3", 10);
        styleField(varsField);
        varsField.setHorizontalAlignment(SwingConstants.LEFT);
        varsField.setPreferredSize(new Dimension(130, 32));
        varsField.getDocument().addDocumentListener(simpleListener(this::updateVarHeaders));
        sizeRow.add(varsField);
        card.add(sizeRow);
        card.add(Box.createVerticalStrut(14));

        gridHolder = new JPanel(new BorderLayout());
        gridHolder.setOpaque(false);
        gridHolder.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(gridHolder);
        rebuildGrid(3);

        card.add(Box.createVerticalStrut(8));
        card.add(UI.left(UI.html("Integers, decimals or fractions, e.g. 4, \u22122.5, 3/10", Font.PLAIN, 12.5f, UI.MUTED)));
        inputMsg = UI.left(UI.label(" ", Font.BOLD, 12.5f, UI.BAD));
        card.add(inputMsg);
        card.add(Box.createVerticalStrut(10));

        JPanel btns = new JPanel(new BorderLayout(8, 0));
        btns.setOpaque(false);
        UI.FlatButton clear = new UI.FlatButton("Clear", UI.Kind.SECONDARY);
        clear.setBorder(new EmptyBorder(12, 22, 12, 22));
        clear.addActionListener(e -> clearInputs());
        btns.add(clear, BorderLayout.WEST);
        btns.setAlignmentX(Component.LEFT_ALIGNMENT);
        btns.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        card.add(btns);

        UI.FlatButton solveBtn = new UI.FlatButton("Solve step by step", UI.Kind.PRIMARY);
        solveBtn.setIcon(UI.arrowIcon(true, Color.WHITE));
        solveBtn.setHorizontalTextPosition(SwingConstants.LEFT);
        solveBtn.setIconTextGap(10);
        solveBtn.setFont(UI.font(Font.BOLD, 15f));
        solveBtn.setBorder(new EmptyBorder(12, 16, 12, 16));
        solveBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        solveBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        solveBtn.addActionListener(e -> solve());
        btns.add(solveBtn, BorderLayout.CENTER);
        return card;
    }

    private JComponent buildOptionsCard() {
        UI.Card card = new UI.Card(null);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(18, 20, 22, 20));

        card.add(sectionTitle("2", "Options"));
        card.add(Box.createVerticalStrut(14));

        card.add(UI.left(UI.label("Number format", Font.BOLD, 13f, UI.TEXT)));
        card.add(Box.createVerticalStrut(7));
        JPanel seg = new JPanel(new GridLayout(1, 3, 6, 0));
        seg.setOpaque(false);
        ButtonGroup group = new ButtonGroup();
        String[] names = { "Fractions", "Decimals", "Auto" };
        int[] modes = { Fmt.FRACTION, Fmt.DECIMAL, Fmt.AUTO };
        for (int i = 0; i < 3; i++) {
            UI.SegmentButton b = new UI.SegmentButton(names[i]);
            final int mode = modes[i];
            b.addActionListener(e -> {
                Fmt.mode = mode;
                resolveKeepingAnswers();
            });
            group.add(b);
            seg.add(b);
            if (i == 0) b.setSelected(true);
        }
        seg.setAlignmentX(Component.LEFT_ALIGNMENT);
        seg.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        card.add(seg);
        card.add(Box.createVerticalStrut(6));
        card.add(UI.left(UI.html("3/4 &nbsp;\u00b7&nbsp; 0.75 &nbsp;\u00b7&nbsp; Auto = decimals when they end, "
                + "fractions when they repeat", Font.PLAIN, 12f, UI.MUTED)));
        card.add(Box.createVerticalStrut(18));

        UI.Row practiceRow = new UI.Row(0);
        UI.Switch sw = new UI.Switch();
        sw.onChange(() -> setPractice(sw.isOn()));
        practiceRow.add(sw);
        practiceRow.add(Box.createHorizontalStrut(12));
        JPanel ptxt = new JPanel();
        ptxt.setOpaque(false);
        ptxt.setLayout(new BoxLayout(ptxt, BoxLayout.Y_AXIS));
        ptxt.add(UI.label("Practice mode", Font.BOLD, 13.5f, UI.TEXT));
        ptxt.add(UI.label("You type each value, then I check it", Font.PLAIN, 12f, UI.MUTED));
        practiceRow.add(ptxt);
        card.add(practiceRow);
        card.add(Box.createVerticalStrut(10));

        scoreRow = new UI.Row(8);
        scoreLabel = UI.pill("Score 0 / 0", UI.ACCENT_SOFT, UI.ACCENT);
        scoreRow.add(scoreLabel);
        UI.FlatButton restart = new UI.FlatButton("Restart quiz", UI.Kind.GHOST);
        restart.setBorder(new EmptyBorder(5, 8, 5, 8));
        restart.setFont(UI.font(Font.BOLD, 12f));
        restart.addActionListener(e -> restartQuiz());
        scoreRow.add(restart);
        scoreRow.setVisible(false);
        card.add(scoreRow);
        card.add(Box.createVerticalStrut(16));

        UI.FlatButton save = new UI.FlatButton("Save solution as .txt", UI.Kind.SECONDARY);
        save.setAlignmentX(Component.LEFT_ALIGNMENT);
        save.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        save.addActionListener(e -> saveSolution());
        card.add(save);
        return card;
    }

    // ---------------- input grid ----------------
    private void rebuildGrid(int newN) {
        String[][] old = null;
        int oldN = 0;
        if (fields != null) {
            oldN = fields.length;
            old = new String[oldN][oldN + 1];
            for (int i = 0; i < oldN; i++)
                for (int j = 0; j <= oldN; j++) old[i][j] = fields[i][j].getText();
        }
        if (varsField != null && (varsField.getText().trim().isEmpty()
                || varsField.getText().trim().equals(String.join(" ", defaultNames(oldN))))) {
            varsField.setText(String.join(" ", defaultNames(newN)));
        }
        n = newN;
        fields = new JTextField[n][n + 1];
        varHeaders = new JLabel[n];
        int fw = n <= 4 ? 62 : n <= 6 ? 54 : 48;

        JPanel g = new JPanel(new GridBagLayout());
        g.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 3, 3, 3);
        c.gridy = 0;
        for (int j = 0; j < n; j++) {
            c.gridx = j + 1;
            varHeaders[j] = UI.label("", Font.BOLD, 13f, UI.MUTED);
            varHeaders[j].setHorizontalAlignment(SwingConstants.CENTER);
            g.add(varHeaders[j], c);
        }
        c.gridx = n + 2;
        JLabel bh = UI.label("b", Font.BOLD | Font.ITALIC, 13f, UI.MUTED);
        g.add(bh, c);

        for (int i = 0; i < n; i++) {
            c.gridy = i + 1;
            c.gridx = 0;
            g.add(UI.label("(" + (i + 1) + ")", Font.PLAIN, 12f, UI.MUTED), c);
            for (int j = 0; j <= n; j++) {
                JTextField f = new JTextField();
                styleField(f);
                f.setPreferredSize(new Dimension(fw, 34));
                if (old != null && i < oldN && j < oldN) f.setText(old[i][j]);
                if (old != null && i < oldN && j == n) f.setText(old[i][oldN]);
                f.getDocument().addDocumentListener(simpleListener(() -> f.setBorder(fieldBorder(UI.BORDER))));
                f.addActionListener(e -> solve());
                fields[i][j] = f;
                c.gridx = (j == n) ? n + 2 : j + 1;
                g.add(f, c);
            }
            c.gridx = n + 1;
            g.add(UI.label("=", Font.BOLD, 15f, UI.MUTED), c);
        }
        gridHolder.removeAll();
        gridHolder.add(g, BorderLayout.WEST);
        updateVarHeaders();
        gridHolder.revalidate();
        gridHolder.repaint();
        if (solution == null && stepScroll != null) showEmptyState();
        SwingUtilities.invokeLater(() -> {
            JComponent p = (JComponent) getContentPane();
            p.revalidate();
            p.repaint();
        });
    }

    private void updateVarHeaders() {
        if (varHeaders == null) return;
        String[] names = parseVars(n, false);
        for (int j = 0; j < n; j++) varHeaders[j].setText("<html>" + Fmt.var(names[j]) + "</html>");
    }

    private static Border fieldBorder(Color c) {
        return new CompoundBorder(new LineBorder(c, 1, true), new EmptyBorder(3, 6, 3, 6));
    }

    private void styleField(JTextField f) {
        f.setFont(UI.font(Font.PLAIN, 14.5f));
        f.setHorizontalAlignment(SwingConstants.CENTER);
        f.setForeground(UI.TEXT);
        f.setBackground(Color.WHITE);
        f.setBorder(fieldBorder(UI.BORDER));
        f.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                if (!UI.BAD.equals(borderColor(f))) f.setBorder(fieldBorder(UI.ACCENT));
                f.selectAll();
            }

            @Override
            public void focusLost(FocusEvent e) {
                if (!UI.BAD.equals(borderColor(f))) f.setBorder(fieldBorder(UI.BORDER));
            }
        });
    }

    private static Color borderColor(JTextField f) {
        if (f.getBorder() instanceof CompoundBorder cb && cb.getOutsideBorder() instanceof LineBorder lb) {
            return lb.getLineColor();
        }
        return null;
    }

    private void clearInputs() {
        for (JTextField[] row : fields)
            for (JTextField f : row) {
                f.setText("");
                f.setBorder(fieldBorder(UI.BORDER));
            }
        inputMsg.setText(" ");
        showEmptyState();
        fields[0][0].requestFocusInWindow();
        setStatus("Cleared. Type your coefficients, then press Solve.");
    }

    private static String[] defaultNames(int size) {
        String[] s = new String[size];
        for (int i = 0; i < size; i++) s[i] = "x" + (i + 1);
        return s;
    }

    private String[] parseVars(int size, boolean fixField) {
        String t = varsField == null ? "" : varsField.getText().trim();
        String[] parts = t.isEmpty() ? new String[0] : t.split("[\\s,]+");
        Set<String> unique = new HashSet<>();
        boolean ok = parts.length == size;
        for (String p : parts) {
            if (!p.matches("[A-Za-z_][A-Za-z0-9_]{0,5}") || !unique.add(p)) ok = false;
        }
        if (ok) return parts;
        if (fixField && varsField != null) varsField.setText(String.join(" ", defaultNames(size)));
        return defaultNames(size);
    }

    // ======================================================================
    //  RIGHT: STEPS
    // ======================================================================
    private JComponent buildRight() {
        UI.Card card = new UI.Card(new BorderLayout());
        card.setBorder(new EmptyBorder(1, 1, 4, 1));

        // step list
        stepList = new JList<>(stepModel);
        stepList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        stepList.setCellRenderer(new StepRenderer());
        stepList.setOpaque(false);
        stepList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !updatingList && stepList.getSelectedIndex() >= 0) {
                showStep(stepList.getSelectedIndex());
            }
        });
        JPanel listPanel = new JPanel(new BorderLayout());
        listPanel.setOpaque(false);
        listPanel.setPreferredSize(new Dimension(226, 100));
        listPanel.setBorder(new MatteBorder(0, 0, 0, 1, UI.BORDER));
        JLabel lt = UI.label("STEPS", Font.BOLD, 11.5f, UI.MUTED);
        lt.setBorder(new EmptyBorder(18, 20, 8, 10));
        listPanel.add(lt, BorderLayout.NORTH);
        JScrollPane ls = new JScrollPane(stepList);
        ls.setBorder(null);
        ls.setOpaque(false);
        ls.getViewport().setOpaque(false);
        listPanel.add(ls, BorderLayout.CENTER);
        card.add(listPanel, BorderLayout.WEST);

        // step content
        stepScroll = new JScrollPane();
        stepScroll.setBorder(null);
        stepScroll.setOpaque(false);
        stepScroll.getViewport().setOpaque(false);
        stepScroll.getVerticalScrollBar().setUnitIncrement(18);
        stepScroll.getHorizontalScrollBar().setUnitIncrement(18);
        stepScroll.getViewport().addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                int w = stepScroll.getViewport().getWidth();
                if (solution != null && Math.abs(w - lastViewportWidth) > 24) render(true, false);
            }
        });
        card.add(stepScroll, BorderLayout.CENTER);

        // navigation bar
        JPanel nav = new JPanel(new BorderLayout(12, 0));
        nav.setOpaque(false);
        nav.setBorder(new CompoundBorder(new MatteBorder(1, 0, 0, 0, UI.BORDER), new EmptyBorder(10, 16, 8, 16)));
        prevBtn = new UI.FlatButton("Previous", UI.Kind.SECONDARY);
        prevBtn.setIcon(UI.arrowIcon(false, UI.TEXT));
        prevBtn.setIconTextGap(8);
        prevBtn.addActionListener(e -> go(-1));
        nextBtn = new UI.FlatButton("Next step", UI.Kind.PRIMARY);
        nextBtn.setIcon(UI.arrowIcon(true, Color.WHITE));
        nextBtn.setHorizontalTextPosition(SwingConstants.LEFT);
        nextBtn.setIconTextGap(8);
        nextBtn.addActionListener(e -> go(1));
        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        counterLabel = UI.label("", Font.BOLD, 13f, UI.TEXT);
        counterLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        progress = new UI.Progress();
        progress.setAlignmentX(Component.CENTER_ALIGNMENT);
        progress.setMaximumSize(new Dimension(220, 6));
        stack.add(counterLabel);
        stack.add(Box.createVerticalStrut(6));
        stack.add(progress);
        center.add(stack);
        nav.add(prevBtn, BorderLayout.WEST);
        nav.add(center, BorderLayout.CENTER);
        nav.add(nextBtn, BorderLayout.EAST);
        card.add(nav, BorderLayout.SOUTH);
        return card;
    }

    private JComponent buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.setBorder(new EmptyBorder(2, 22, 8, 22));
        statusLabel = UI.label(" ", Font.PLAIN, 12.5f, UI.MUTED);
        bar.add(statusLabel, BorderLayout.WEST);
        bar.add(UI.label("Tip: use the \u2190 \u2192 arrow keys to move between steps", Font.PLAIN, 12f, UI.MUTED),
                BorderLayout.EAST);
        return bar;
    }

    private void installKeys() {
        JComponent root = getRootPane();
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, 0), "prevStep");
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0), "nextStep");
        root.getActionMap().put("prevStep", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                go(-1);
            }
        });
        root.getActionMap().put("nextStep", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                go(1);
            }
        });
    }

    // ======================================================================
    //  SOLVING
    // ======================================================================
    private void solve() {
        Fraction[][] A = new Fraction[n][n];
        Fraction[] B = new Fraction[n];
        boolean ok = true;
        JTextField firstBad = null;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j <= n; j++) {
                JTextField f = fields[i][j];
                try {
                    String t = f.getText().trim();
                    if (t.isEmpty()) throw new NumberFormatException("empty");
                    Fraction v = Fraction.parse(t);
                    if (j < n) A[i][j] = v;
                    else B[i] = v;
                    f.setBorder(fieldBorder(f.hasFocus() ? UI.ACCENT : UI.BORDER));
                } catch (RuntimeException ex) {
                    f.setBorder(fieldBorder(UI.BAD));
                    ok = false;
                    if (firstBad == null) firstBad = f;
                }
            }
        }
        if (!ok) {
            inputMsg.setText("<html><div style='width:" + UI.cssWidth(330) + "px'>Fix the red boxes. Use numbers like 4, "
                    + "\u22122.5 or 3/10 (type 0 for a missing term).</div></html>");
            setStatus("Some boxes are empty or not numbers.");
            firstBad.requestFocusInWindow();
            return;
        }
        inputMsg.setText(" ");
        lastA = A;
        lastB = B;
        lastVars = parseVars(n, true);
        solution = LUSolver.solve(lastA, lastB, lastVars);
        fillStepList();
        updateScore();
        showStep(0);
        if (solution.singular) {
            setStatus("This matrix is singular (det = 0), so there is no unique solution.");
        } else {
            setStatus("Solved a " + n + " \u00d7 " + n + " system in " + solution.steps.size()
                    + " steps. Use Next or click a step on the left."
                    + (solution.swaps > 0 ? "  (Equations were swapped because a pivot was 0.)" : ""));
        }
    }

    /** Re-builds the steps (e.g. after changing the number format) but keeps practice answers. */
    private void resolveKeepingAnswers() {
        if (lastA == null) return;
        Map<String, Question> old = new HashMap<>();
        for (Question q : solution.allQuestions()) old.put(q.id, q);
        solution = LUSolver.solve(lastA, lastB, lastVars);
        for (Question q : solution.allQuestions()) {
            Question o = old.get(q.id);
            if (o != null) {
                q.state = o.state;
                q.userText = o.userText;
            }
        }
        fillStepList();
        showStep(Math.min(current, solution.steps.size() - 1), true);
    }

    /** What the right side shows before anything is solved. */
    private void showEmptyState() {
        solution = null;
        lastA = null;
        lastB = null;
        lastVars = null;
        updatingList = true;
        stepModel.clear();
        updatingList = false;
        prevBtn.setEnabled(false);
        nextBtn.setEnabled(false);
        counterLabel.setText("No steps yet");
        progress.setValue(0);
        updateScore();

        Page page = new Page();
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        page.setOpaque(false);
        page.setBorder(new EmptyBorder(22, 30, 34, 26));
        page.add(UI.left(UI.label("GET STARTED", Font.BOLD, 12f, UI.ACCENT)));
        page.add(Box.createVerticalStrut(4));
        page.add(UI.left(UI.label("Enter your system to begin", Font.BOLD, 24f, UI.TEXT)));
        page.add(Box.createVerticalStrut(14));

        String[][] a = new String[n][n], b = new String[n][1];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) a[i][j] = "a" + (i + 1) + (j + 1);
            b[i][0] = "b" + (i + 1);
        }
        Step.Block[] blocks = {
            new Step.Text("Type the coefficients and constants of your equations on the left, then press "
                    + "<b>Solve step by step</b> (or press Enter in any box). The solution appears here, one step at a time.", true),
            new Step.Heading("Your " + n + " \u00d7 " + n + " system&nbsp;&nbsp; [A]{X} = {B}"),
            new Step.Matrices(new MatrixData(a, null, null, true), LUSolver.sym(parseVars(n, false)), "=",
                    new MatrixData(b, null, null, true)),
            new Step.Callout("<b>What you will get</b><br>"
                    + "1.&nbsp; [L] and [U] by Gaussian elimination, with every multiplier and row operation<br>"
                    + "2.&nbsp; Proof that [L][U] = [A]<br>"
                    + "3.&nbsp; Forward substitution [L]{D} = {B}, then backward substitution [U]{X} = {D}<br>"
                    + "4.&nbsp; The final answer, checked in the original equations", Step.Kind.INFO),
            new Step.Text("Tip: turn on <b>Practice mode</b> to type each value yourself before it is shown.", true)
        };
        for (Step.Block blk : blocks) {
            page.add(UI.left(renderBlock(blk)));
            page.add(Box.createVerticalStrut(blk instanceof Step.Heading ? 4 : 10));
        }
        stepScroll.setViewportView(page);
        setStatus("Ready. Enter your system on the left.");
    }

    private void fillStepList() {
        updatingList = true;
        stepModel.clear();
        for (Step s : solution.steps) stepModel.addElement(s);
        updatingList = false;
    }

    // ======================================================================
    //  STEP NAVIGATION + RENDERING
    // ======================================================================
    private void go(int delta) {
        if (solution == null) return;
        int k = current + delta;
        if (k >= 0 && k < solution.steps.size()) showStep(k);
    }

    private void showStep(int index) {
        showStep(index, false);
    }

    private void showStep(int index, boolean keepScroll) {
        current = index;
        if (stepList.getSelectedIndex() != index) {
            updatingList = true;
            stepList.setSelectedIndex(index);
            stepList.ensureIndexIsVisible(index);
            updatingList = false;
        }
        int total = solution.steps.size();
        prevBtn.setEnabled(index > 0);
        nextBtn.setEnabled(index < total - 1);
        counterLabel.setText("Step " + (index + 1) + " of " + total);
        progress.setValue((index + 1) / (double) total);
        render(keepScroll, false);
        stepList.repaint();
    }

    private int firstIncompleteBefore(int index) {
        if (!practice) return -1;
        for (int i = 0; i < index; i++) if (!solution.steps.get(i).allAnswered()) return i;
        return -1;
    }

    /** Builds the page for the current step. */
    private void render(boolean keepScroll, boolean scrollToEnd) {
        if (solution == null) return;
        Step step = solution.steps.get(current);
        Page page = new Page();
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        page.setOpaque(false);
        page.setBorder(new EmptyBorder(22, 30, 34, 26));

        page.add(UI.left(UI.label(step.section, Font.BOLD, 12f, UI.ACCENT)));
        page.add(Box.createVerticalStrut(4));
        page.add(UI.left(UI.label(step.title, Font.BOLD, 24f, UI.TEXT)));
        page.add(Box.createVerticalStrut(14));

        focusAfterRender = null;
        int blocked = firstIncompleteBefore(current);
        if (blocked >= 0) {
            page.add(UI.callout("<b>This step is locked in practice mode.</b><br>Finish the questions in \u201c"
                    + solution.steps.get(blocked).shortTitle + "\u201d first, because this page shows those answers.",
                    Step.Kind.WARN, 460));
            page.add(Box.createVerticalStrut(12));
            UI.FlatButton goBtn = new UI.FlatButton("Go to " + solution.steps.get(blocked).shortTitle, UI.Kind.PRIMARY);
            goBtn.addActionListener(e -> showStep(blocked));
            page.add(UI.left(goBtn));
        } else {
            boolean stopped = false;
            for (Step.Block b : step.blocks) {
                JComponent c = renderBlock(b);
                if (c == null) continue;
                page.add(UI.left(c));
                page.add(Box.createVerticalStrut(b instanceof Step.Heading ? 4 : 8));
                if (b instanceof Step.Result r && practice && r.q() != null
                        && r.q().state == Question.State.UNANSWERED) {
                    stopped = true;
                    break;
                }
            }
            if (stopped) {
                page.add(Box.createVerticalStrut(10));
                page.add(UI.left(UI.label("The rest of this step appears after you answer.", Font.ITALIC, 13f, UI.MUTED)));
            } else if (practice && !step.questions().isEmpty() && current < solution.steps.size() - 1) {
                page.add(Box.createVerticalStrut(10));
                page.add(UI.callout("Step complete! Press <b>Next step</b> to continue.", Step.Kind.GOOD, 360));
            }
        }

        lastViewportWidth = stepScroll.getViewport().getWidth();
        int oldY = stepScroll.getVerticalScrollBar().getValue();
        stepScroll.setViewportView(page);
        JTextField focus = focusAfterRender;
        SwingUtilities.invokeLater(() -> {
            stepScroll.getVerticalScrollBar().setValue(keepScroll ? oldY : 0);
            stepScroll.getHorizontalScrollBar().setValue(0);
            if (focus != null) {
                Rectangle r = SwingUtilities.convertRectangle(focus.getParent(), focus.getBounds(), page);
                r.grow(0, 70);
                page.scrollRectToVisible(r);
                focus.requestFocusInWindow();
            } else if (scrollToEnd) {
                page.scrollRectToVisible(new Rectangle(0, page.getHeight() - 10, 10, 10));
            }
        });
    }

    private JComponent renderBlock(Step.Block b) {
        if (b instanceof Step.Heading h) {
            JLabel l = UI.html(h.text(), Font.BOLD, 14.5f, UI.TEXT);
            l.setBorder(new EmptyBorder(10, 0, 0, 0));
            return l;
        }
        if (b instanceof Step.Text t) {
            return UI.html("<div style='width:" + UI.cssWidth(textWidth()) + "px'>" + t.html() + "</div>", Font.PLAIN, 14f,
                    t.muted() ? UI.MUTED : UI.TEXT);
        }
        if (b instanceof Step.Equation e) {
            JLabel l = UI.html(e.html(), Font.PLAIN, 15.5f, UI.TEXT);
            l.setBorder(new EmptyBorder(0, 16, 0, 0));
            return l;
        }
        if (b instanceof Step.Result r) return renderResult(r);
        if (b instanceof Step.Check c) {
            JLabel l = UI.html(c.exprHtml(), Font.PLAIN, 14.5f, UI.TEXT);
            l.setIcon(UI.checkIcon(c.ok(), 18));
            l.setIconTextGap(10);
            l.setBorder(new EmptyBorder(0, 16, 0, 0));
            return l;
        }
        if (b instanceof Step.Callout c) return UI.callout(c.html(), c.kind(), textWidth() - 60);
        if (b instanceof Step.Matrices m) {
            UI.Row row = new UI.Row(10);
            row.setBorder(new EmptyBorder(4, 6, 4, 0));
            java.util.List<MatrixView> views = new java.util.ArrayList<>();
            for (Object o : m.items()) {
                if (o instanceof MatrixData md) {
                    MatrixView v = new MatrixView(md);
                    views.add(v);
                    row.add(v);
                } else {
                    row.add(UI.label(String.valueOf(o), Font.BOLD, 17f, UI.TEXT));
                }
            }
            MatrixView.alignRows(views);
            return row;
        }
        if (b instanceof Step.Answers a) {
            UI.Row row = new UI.Row(12);
            row.setBorder(new EmptyBorder(4, 0, 8, 0));
            for (int i = 0; i < a.names().length; i++) {
                UI.RoundPanel chip = new UI.RoundPanel(null, UI.ACCENT_SOFT, null, 16);
                chip.setLayout(new BoxLayout(chip, BoxLayout.Y_AXIS));
                chip.setBorder(new EmptyBorder(12, 20, 12, 20));
                JLabel v = UI.html(a.names()[i] + " = <b>" + a.values()[i] + "</b>", Font.PLAIN, 24f, UI.ACCENT_DARK);
                chip.add(v);
                chip.add(UI.label(a.extras()[i].isEmpty() ? " " : a.extras()[i], Font.PLAIN, 12.5f, UI.MUTED));
                row.add(chip);
            }
            return row;
        }
        if (b instanceof Step.Legend) {
            UI.Row row = new UI.Row(14);
            row.add(legendChip(UI.HL_PIVOT, "Pivot"));
            row.add(legendChip(UI.HL_TARGET, "To eliminate"));
            row.add(legendChip(UI.HL_ZERO, "Now 0"));
            row.add(legendChip(UI.HL_NEW, "New value"));
            return row;
        }
        if (b instanceof Step.Score) {
            if (!practice) return null;
            int[] s = scoreCounts();
            if (s[1] == 0) return null;
            int pct = (int) Math.round(100.0 * s[0] / s[1]);
            String msg = pct == 100 ? "Perfect! You're ready for the exam."
                    : pct >= 75 ? "Great job! Review the ones marked in red."
                    : pct >= 50 ? "Good effort. Try again with \u201cRestart quiz\u201d."
                    : "Keep practicing: turn practice mode off once to study the steps.";
            return UI.callout("<b>Practice score: " + s[0] + " / " + s[1] + " (" + pct + "%)</b><br>" + msg,
                    pct >= 75 ? Step.Kind.GOOD : Step.Kind.INFO, 420);
        }
        return null;
    }

    /** Paragraph width that fits the step viewer (so text wraps instead of scrolling). */
    private int textWidth() {
        int w = stepScroll.getViewport().getWidth();
        if (w <= 0) w = 640;
        int scrollBar = stepScroll.getVerticalScrollBar().isVisible() ? 0 : stepScroll.getVerticalScrollBar().getPreferredSize().width;
        return Math.max(300, Math.min(720, w - 96 - scrollBar));
    }

    private JComponent legendChip(Color color, String text) {
        JLabel l = UI.label(text, Font.PLAIN, 12.5f, UI.MUTED);
        l.setIcon(new javax.swing.Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = UI.smooth(g);
                g2.setColor(color);
                g2.fillRoundRect(x, y, 16, 16, 6, 6);
                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return 16;
            }

            @Override
            public int getIconHeight() {
                return 16;
            }
        });
        l.setIconTextGap(6);
        return l;
    }

    private JComponent renderResult(Step.Result r) {
        UI.Row row = new UI.Row(8);
        row.setBorder(new EmptyBorder(1, 16, 1, 0));
        Question q = r.q();
        row.add(UI.html(r.exprHtml() + " =", Font.PLAIN, 15.5f, UI.TEXT));

        if (q == null || !practice || q.state != Question.State.UNANSWERED) {
            row.add(UI.html("<b>" + r.value() + "</b>", Font.PLAIN, 15.5f, UI.ACCENT));
            if (!r.extra().isEmpty()) row.add(UI.label(r.extra(), Font.PLAIN, 13f, UI.MUTED));
            if (practice && q != null) {
                switch (q.state) {
                    case CORRECT -> row.add(UI.pill("Correct", UI.GOOD_SOFT, UI.GOOD));
                    case WRONG -> row.add(UI.pill("You wrote " + q.userText, UI.BAD_SOFT, UI.BAD));
                    default -> row.add(UI.pill("Shown", new Color(0xECEEF4), UI.MUTED));
                }
            }
            return row;
        }

        // ---- practice question ----
        JTextField tf = new JTextField(9);
        styleField(tf);
        tf.setPreferredSize(new Dimension(92, 34));
        tf.setBorder(fieldBorder(UI.ACCENT));
        JLabel hint = UI.label("", Font.BOLD, 12.5f, UI.BAD);
        Runnable check = () -> checkAnswer(q, tf, hint);
        tf.addActionListener(e -> check.run());
        UI.FlatButton checkBtn = new UI.FlatButton("Check", UI.Kind.PRIMARY);
        checkBtn.setBorder(new EmptyBorder(7, 12, 7, 12));
        checkBtn.addActionListener(e -> check.run());
        UI.FlatButton showBtn = new UI.FlatButton("Reveal", UI.Kind.GHOST);
        showBtn.setToolTipText("Show the answer (counts as not correct)");
        showBtn.setBorder(new EmptyBorder(7, 8, 7, 8));
        showBtn.addActionListener(e -> {
            q.state = Question.State.REVEALED;
            afterAnswer();
        });
        row.add(tf);
        row.add(checkBtn);
        row.add(showBtn);
        focusAfterRender = tf;
        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.add(row);
        hint.setBorder(new EmptyBorder(4, 16, 0, 0));
        box.add(UI.left(hint));
        return box;
    }

    private void checkAnswer(Question q, JTextField tf, JLabel hint) {
        String s = tf.getText().trim();
        if (s.isEmpty()) {
            hint.setText("Type your answer first");
            return;
        }
        Fraction guess;
        try {
            guess = Fraction.parse(s);
        } catch (RuntimeException ex) {
            hint.setText("Can't read that. Try 3/4, \u22122/3 or 0.75");
            return;
        }
        q.userText = Fmt.minus(s);
        q.state = q.accepts(guess) ? Question.State.CORRECT : Question.State.WRONG;
        afterAnswer();
    }

    private void afterAnswer() {
        updateScore();
        stepList.repaint();
        boolean done = solution.steps.get(current).allAnswered();
        render(true, done);
        if (done) setStatus("Step complete! Press Next step (or the \u2192 key).");
    }

    // ======================================================================
    //  PRACTICE MODE
    // ======================================================================
    private void setPractice(boolean on) {
        practice = on;
        scoreRow.setVisible(on);
        updateScore();
        if (solution != null) {
            stepList.repaint();
            render(false, false);
        }
        setStatus(on ? "Practice mode ON: type each value and press Enter. \u201cReveal\u201d if you get stuck."
                : "Practice mode OFF: every value is shown.");
        revalidate();
    }

    private void restartQuiz() {
        if (solution == null) return;
        for (Question q : solution.allQuestions()) {
            q.state = Question.State.UNANSWERED;
            q.userText = "";
        }
        updateScore();
        showStep(0);
        setStatus("Quiz restarted.");
    }

    private int[] scoreCounts() {
        int correct = 0, answered = 0;
        if (solution != null) {
            for (Question q : solution.allQuestions()) {
                if (q.state != Question.State.UNANSWERED) answered++;
                if (q.state == Question.State.CORRECT) correct++;
            }
        }
        return new int[] { correct, answered };
    }

    private void updateScore() {
        int[] s = scoreCounts();
        int total = solution == null ? 0 : solution.allQuestions().size();
        scoreLabel.setText("Score " + s[0] + " / " + s[1] + "   \u00b7   " + s[1] + " of " + total + " answered");
    }

    // ======================================================================
    //  SAVE
    // ======================================================================
    private void saveSolution() {
        if (solution == null) {
            setStatus("Solve a system first.");
            return;
        }
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Save solution");
        fc.setFileFilter(new FileNameExtensionFilter("Text file (*.txt)", "txt"));
        fc.setSelectedFile(new File("LU_Solution.txt"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File f = fc.getSelectedFile();
        if (!f.getName().contains(".")) f = new File(f.getParentFile(), f.getName() + ".txt");
        try {
            Files.writeString(f.toPath(), LUSolver.toText(solution), StandardCharsets.UTF_8);
            setStatus("Saved to " + f.getAbsolutePath());
        } catch (IOException ex) {
            setStatus("Could not save: " + ex.getMessage());
        }
    }

    private void setStatus(String s) {
        statusLabel.setText(s);
    }

    private static DocumentListener simpleListener(Runnable r) {
        return new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                r.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                r.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                r.run();
            }
        };
    }

    // ======================================================================
    //  HELPER CLASSES
    // ======================================================================
    /** Page that follows the viewport width but scrolls sideways for wide matrices. */
    private static final class Page extends JPanel implements Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) {
            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) {
            return Math.max(18, r.height - 60);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return getParent() instanceof JViewport vp && vp.getWidth() > getPreferredSize().width;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    /** One row in the step list: numbered circle + title + part. */
    private final class StepRenderer extends JPanel implements ListCellRenderer<Step> {
        private final JLabel title = UI.label("", Font.BOLD, 13.5f, UI.TEXT);
        private final JLabel part = UI.label("", Font.PLAIN, 11.5f, UI.MUTED);
        private int number;
        private boolean selected, done, locked;

        StepRenderer() {
            setLayout(new BorderLayout());
            setBorder(new EmptyBorder(9, 54, 9, 8));
            JPanel t = new JPanel();
            t.setOpaque(false);
            t.setLayout(new BoxLayout(t, BoxLayout.Y_AXIS));
            t.add(title);
            t.add(part);
            add(t, BorderLayout.CENTER);
            setOpaque(false);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends Step> list, Step s, int index,
                boolean isSelected, boolean hasFocus) {
            number = index + 1;
            selected = isSelected;
            done = practice && !s.questions().isEmpty() && s.allAnswered();
            locked = practice && firstIncompleteBefore(index) >= 0;
            title.setText(s.shortTitle);
            title.setForeground(isSelected ? UI.ACCENT : locked ? new Color(0xA0A4B8) : UI.TEXT);
            String sec = s.section.split(" \u00b7 ")[0];
            part.setText(sec.charAt(0) + sec.substring(1).toLowerCase() + (locked ? "  \u00b7  locked" : ""));
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = UI.smooth(g);
            if (selected) {
                g2.setColor(UI.ACCENT_SOFT);
                g2.fillRoundRect(8, 2, getWidth() - 16, getHeight() - 4, 12, 12);
                g2.setColor(UI.ACCENT);
                g2.fillRoundRect(8, 10, 4, getHeight() - 20, 4, 4);
            }
            int d = 26, x = 19, y = (getHeight() - d) / 2;
            if (done) {
                UI.checkIcon(true, d).paintIcon(this, g2, x, y);
            } else {
                g2.setColor(selected ? UI.ACCENT : locked ? new Color(0xF0F1F6) : new Color(0xE8EAF3));
                g2.fillOval(x, y, d, d);
                g2.setColor(selected ? Color.WHITE : locked ? new Color(0xA0A4B8) : UI.MUTED);
                g2.setFont(UI.font(Font.BOLD, 12f));
                String s = String.valueOf(number);
                int tw = g2.getFontMetrics().stringWidth(s);
                g2.drawString(s, x + (d - tw) / 2f, y + d / 2f + 4.5f);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
