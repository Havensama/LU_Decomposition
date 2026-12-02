package com.mycompany.ludecompositioncalculator;

import java.util.ArrayList;
import java.util.List;

/**
 * Does the LU decomposition (Doolittle method) and records every step
 * as a list of {@link Step} pages that the GUI can show.
 *
 *   PART 1  [A] -> [U] by Gaussian elimination, multipliers -> [L]
 *   PART 2  check [L][U] = [A]
 *   PART 3  [L]{D} = {B} (forward), [U]{X} = {D} (backward)
 */
final class LUSolver {

    static final class Solution {
        final List<Step> steps = new ArrayList<>();
        int n;
        boolean singular;
        Fraction[] x;
        int swaps;

        List<Question> allQuestions() {
            List<Question> list = new ArrayList<>();
            for (Step s : steps) list.addAll(s.questions());
            return list;
        }
    }

    private static final String P1 = "PART 1 \u00b7 FIND [L] AND [U]";
    private static final String P2 = "PART 2 \u00b7 PROVE [L][U] = [A]";
    private static final String P3 = "PART 3 \u00b7 SOLVE THE SYSTEM";

    private LUSolver() { }

    static Solution solve(Fraction[][] A0, Fraction[] B0, String[] vars) {
        final int n = A0.length;
        Solution sol = new Solution();
        sol.n = n;

        Fraction[][] a = copy(A0);
        Fraction[] b = B0.clone();
        int[] eqNo = new int[n];
        for (int i = 0; i < n; i++) eqNo[i] = i + 1;
        List<String> notes = new ArrayList<>();
        int swaps = arrange(a, b, eqNo, notes);
        sol.swaps = Math.max(swaps, 0);

        // ============================== GIVEN ==============================
        Step g = new Step("START", "The given system", "Given system");
        g.add(new Step.Text("We solve it with <b>LU decomposition</b> (Doolittle method): factor "
                + "[A] = [L][U], then solve two easy triangular systems.", true));
        g.add(new Step.Heading("Equations"));
        for (int i = 0; i < n; i++) {
            g.add(new Step.Equation("(" + (i + 1) + ")&nbsp;&nbsp;&nbsp;" + Fmt.linear(A0[i], vars, Fmt.AUTO)
                    + " = " + Fmt.f(B0[i], Fmt.AUTO)));
        }
        g.add(new Step.Heading("Matrix form&nbsp;&nbsp; [A]{X} = {B}"));
        g.add(new Step.Matrices(mat(A0, Fmt.AUTO, null, null), sym(vars), "=", vec(B0, Fmt.AUTO, MatrixData.NONE)));

        if (swaps < 0) {
            g.add(new Step.Callout(String.join("<br>", notes)
                    + "<br><br><b>[A] is singular (its determinant is 0).</b> The system has no unique solution, "
                    + "so LU decomposition cannot solve it.", Step.Kind.BAD));
            sol.singular = true;
            sol.steps.add(g);
            return sol;
        }
        g.add(new Step.Callout("<b>Plan</b><br>"
                + "1.&nbsp; Find [L] and [U] using Gaussian elimination<br>"
                + "2.&nbsp; Prove that [L][U] = [A]<br>"
                + "3.&nbsp; Forward substitution [L]{D} = {B}, then backward substitution [U]{X} = {D}",
                Step.Kind.INFO));
        if (swaps > 0) {
            StringBuilder sb = new StringBuilder("<b>Pivot check</b><br>");
            sb.append(String.join("<br>", notes));
            sb.append("<br>The swap does not change the answer. The system is solved in this order:");
            for (int i = 0; i < n; i++) {
                sb.append("<br>&nbsp;&nbsp;(").append(eqNo[i]).append(")&nbsp; ")
                        .append(Fmt.linear(a[i], vars, Fmt.AUTO)).append(" = ").append(Fmt.f(b[i], Fmt.AUTO));
            }
            g.add(new Step.Callout(sb.toString(), Step.Kind.WARN));
        }
        sol.steps.add(g);

        // ============================== PART 1 ==============================
        Fraction[][] U = copy(a);
        Fraction[][] L = identity(n);

        for (int k = 0; k < n - 1; k++) {
            Step s = new Step(P1, "Step " + (k + 1) + ": make zeros below the pivot " + Fmt.f(U[k][k]),
                    "Step " + (k + 1) + " \u00b7 column " + (k + 1));
            s.add(new Step.Text("The pivot is <b>" + Fmt.f(U[k][k]) + "</b> (row " + (k + 1) + ", column " + (k + 1)
                    + "). Every number below it must become 0.", true));
            s.add(new Step.Legend());

            int[][] st = new int[n][n];
            st[k][k] = MatrixData.PIVOT;
            for (int i = k + 1; i < n; i++) st[i][k] = MatrixData.TARGET;
            s.add(new Step.Matrices(mat(U, Fmt.mode, st, null)));

            s.add(new Step.Heading("Multipliers:&nbsp; l<sub>ik</sub> = (number to eliminate) \u00f7 (pivot)"));
            Fraction[] m = new Fraction[n];
            String[] opNotes = new String[n];
            for (int i = k + 1; i < n; i++) {
                m[i] = U[i][k].div(U[k][k]);
                L[i][k] = m[i];
                String lab = Fmt.sub("l", "" + (i + 1) + (k + 1));
                Question q = new Question("l" + (i + 1) + (k + 1), lab, m[i]);
                s.add(new Step.Result(lab + " = " + Fmt.p(U[i][k]) + " \u00f7 " + Fmt.p(U[k][k]),
                        Fmt.f(m[i]), Fmt.extra(m[i]), q));
                opNotes[i] = m[i].isZero() ? "already 0, no change" : rowOp(m[i].neg(), k, i);
            }

            s.add(new Step.Heading("Row operations:&nbsp; (\u2212l<sub>ik</sub>)R<sub>" + (k + 1)
                    + "</sub> + R<sub>i</sub> \u2192 R<sub>i</sub>"));
            s.add(new Step.Matrices(mat(U, Fmt.mode, st, opNotes)));

            Fraction[][] next = copy(U);
            int[][] st2 = new int[n][n];
            for (int i = k + 1; i < n; i++) {
                if (m[i].isZero()) {
                    st2[i][k] = MatrixData.ZERO;
                    continue;
                }
                Fraction c = m[i].neg();
                s.add(new Step.Heading("New row " + (i + 1) + ":&nbsp; " + rowOp(c, k, i)));
                for (int j = k; j < n; j++) {
                    Fraction nv = U[i][j].add(c.mul(U[k][j]));
                    String expr = "(" + (i + 1) + "," + (j + 1) + ")&nbsp;&nbsp;&nbsp;" + Fmt.f(U[i][j]) + " + "
                            + Fmt.p(c) + Fmt.p(U[k][j]);
                    if (j == k) {
                        s.add(new Step.Result(expr, "0", "eliminated", null));
                        next[i][j] = Fraction.ZERO;
                        st2[i][j] = MatrixData.ZERO;
                    } else {
                        Question q = new Question("e" + (k + 1) + "_" + (i + 1) + (j + 1),
                                "entry (" + (i + 1) + "," + (j + 1) + ")", nv);
                        s.add(new Step.Result(expr, Fmt.f(nv), Fmt.extra(nv), q));
                        next[i][j] = nv;
                        st2[i][j] = MatrixData.NEW;
                    }
                }
            }
            U = next;
            s.add(new Step.Heading("Result after step " + (k + 1)));
            s.add(new Step.Matrices(mat(U, Fmt.mode, st2, null)));
            sol.steps.add(s);
        }

        int[][] lStyle = new int[n][n];
        for (int i = 0; i < n; i++)
            for (int j = 0; j < i; j++) lStyle[i][j] = MatrixData.MULT;

        Step lu = new Step(P1, "Answer: [L] and [U]", "[L] and [U]");
        lu.add(new Step.Text("<b>[U]</b> is the final upper-triangular matrix. <b>[L]</b> has 1's on its diagonal, "
                + "and each multiplier goes in the position it eliminated.", true));
        if (n <= 4) {
            lu.add(new Step.Matrices("[L] =", mat(L, Fmt.mode, lStyle, null), "      [U] =", mat(U, Fmt.mode, null, null)));
        } else {
            lu.add(new Step.Matrices("[L] =", mat(L, Fmt.mode, lStyle, null)));
            lu.add(new Step.Matrices("[U] =", mat(U, Fmt.mode, null, null)));
        }
        sol.steps.add(lu);

        // ============================== PART 2 ==============================
        Step pr = new Step(P2, "Prove that [L][U] = [A]", "Proof: [L][U] = [A]");
        pr.add(new Step.Text("Multiply each <b>row</b> of [L] by each <b>column</b> of [U]. "
                + "Every result must match the same position in [A].", true));
        pr.add(new Step.Matrices("[L][U] =", mat(L, Fmt.mode, lStyle, null), mat(U, Fmt.mode, null, null)));
        Fraction[][] prod = new Fraction[n][n];
        boolean allMatch = true;
        for (int i = 0; i < n; i++) {
            pr.add(new Step.Heading("Row " + (i + 1) + " of [L]"));
            for (int j = 0; j < n; j++) {
                StringBuilder terms = new StringBuilder();
                Fraction sum = Fraction.ZERO;
                for (int t = 0; t < n; t++) {
                    if (t > 0) terms.append(" + ");
                    terms.append(Fmt.p(L[i][t])).append(Fmt.p(U[t][j]));
                    sum = sum.add(L[i][t].mul(U[t][j]));
                }
                prod[i][j] = sum;
                boolean ok = sum.equals(a[i][j]);
                if (!ok) allMatch = false;
                pr.add(new Step.Check("column " + (j + 1) + ":&nbsp;&nbsp; " + terms + " = <b>" + Fmt.f(sum) + "</b>", ok));
            }
        }
        int[][] okStyle = new int[n][n];
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++) okStyle[i][j] = prod[i][j].equals(a[i][j]) ? MatrixData.OK : MatrixData.TARGET;
        pr.add(new Step.Matrices("[L][U] =", mat(prod, Fmt.mode, okStyle, null), "= [A]"));
        pr.add(allMatch
                ? new Step.Callout("Every entry matches, so <b>[L][U] = [A]</b>. The decomposition is correct!"
                        + (swaps > 0 ? " (with the rows in the swapped order)" : ""), Step.Kind.GOOD)
                : new Step.Callout("Some entries do not match.", Step.Kind.BAD));
        sol.steps.add(pr);

        // ============================== PART 3: FORWARD ==============================
        String[] dn = new String[n];
        for (int i = 0; i < n; i++) dn[i] = "d" + (i + 1);

        Step fw = new Step(P3, "Forward substitution:  [L]{D} = {B}", "Forward substitution");
        fw.add(new Step.Text("Let [U]{X} = {D}. Then [L]{D} = {B}, which is easy to solve from the <b>top down</b>.", true));
        fw.add(new Step.Matrices(mat(L, Fmt.mode, lStyle, null), sym(dn), "=", vec(b, Fmt.mode, MatrixData.NONE)));
        fw.add(new Step.Heading("Multiply out [L]{D}"));
        for (int i = 0; i < n; i++) fw.add(new Step.Equation(Fmt.linear(L[i], dn, Fmt.mode) + " = " + Fmt.f(b[i])));
        fw.add(new Step.Heading("Solve from the top down"));
        Fraction[] d = new Fraction[n];
        for (int i = 0; i < n; i++) {
            Fraction s = b[i];
            StringBuilder expr = new StringBuilder(Fmt.f(b[i]));
            boolean hasTerms = false;
            for (int j = 0; j < i; j++) {
                if (L[i][j].isZero()) continue;
                expr.append(" \u2212 ").append(Fmt.p(L[i][j])).append(Fmt.p(d[j]));
                s = s.sub(L[i][j].mul(d[j]));
                hasTerms = true;
            }
            d[i] = s;
            String lab = Fmt.sub("d", "" + (i + 1));
            Question q = new Question("d" + (i + 1), lab, d[i]);
            fw.add(new Step.Result(hasTerms ? lab + " = " + expr : lab, Fmt.f(d[i]), Fmt.extra(d[i]), q));
        }
        fw.add(new Step.Matrices("{D} =", vec(d, Fmt.mode, MatrixData.NEW)));
        sol.steps.add(fw);

        // ============================== PART 3: BACKWARD ==============================
        Step bw = new Step(P3, "Backward substitution:  [U]{X} = {D}", "Backward substitution");
        bw.add(new Step.Text("Now solve [U]{X} = {D}, starting from the <b>last</b> equation and going up.", true));
        bw.add(new Step.Matrices(mat(U, Fmt.mode, null, null), sym(vars), "=", vec(d, Fmt.mode, MatrixData.NONE)));
        bw.add(new Step.Heading("Multiply out [U]{X}"));
        for (int i = 0; i < n; i++) bw.add(new Step.Equation(Fmt.linear(U[i], vars, Fmt.mode) + " = " + Fmt.f(d[i])));
        bw.add(new Step.Heading("Solve from the bottom up"));
        Fraction[] x = new Fraction[n];
        for (int i = n - 1; i >= 0; i--) {
            Fraction s = d[i];
            StringBuilder top = new StringBuilder(Fmt.f(d[i]));
            boolean hasTerms = false;
            for (int j = i + 1; j < n; j++) {
                if (U[i][j].isZero()) continue;
                top.append(" \u2212 ").append(Fmt.p(U[i][j])).append(Fmt.p(x[j]));
                s = s.sub(U[i][j].mul(x[j]));
                hasTerms = true;
            }
            x[i] = s.div(U[i][i]);
            String lab = Fmt.var(vars[i]);
            String expr = hasTerms
                    ? lab + " = [ " + top + " ] \u00f7 " + Fmt.p(U[i][i])
                    : lab + " = " + Fmt.p(d[i]) + " \u00f7 " + Fmt.p(U[i][i]);
            bw.add(new Step.Result(expr, Fmt.f(x[i]), Fmt.extra(x[i]), new Question("x" + (i + 1), lab, x[i])));
        }
        bw.add(new Step.Matrices("{X} =", vec(x, Fmt.mode, MatrixData.NEW)));
        sol.steps.add(bw);

        // ============================== ANSWER ==============================
        Step ans = new Step("RESULT", "Final answer", "Answer & check");
        String[] names = new String[n], values = new String[n], extras = new String[n];
        for (int i = 0; i < n; i++) {
            names[i] = Fmt.var(vars[i]);
            values[i] = Fmt.f(x[i]);
            extras[i] = Fmt.extra(x[i]);
        }
        ans.add(new Step.Answers(names, values, extras));
        ans.add(new Step.Heading("Check: substitute into the original equations"));
        boolean allOk = true;
        for (int i = 0; i < n; i++) {
            StringBuilder terms = new StringBuilder();
            Fraction sum = Fraction.ZERO;
            for (int j = 0; j < n; j++) {
                if (j > 0) terms.append(" + ");
                terms.append(Fmt.p(A0[i][j])).append(Fmt.p(x[j]));
                sum = sum.add(A0[i][j].mul(x[j]));
            }
            boolean ok = sum.equals(B0[i]);
            if (!ok) allOk = false;
            ans.add(new Step.Check("(" + (i + 1) + ")&nbsp;&nbsp; " + terms + " = <b>" + Fmt.f(sum, Fmt.AUTO) + "</b>", ok));
        }
        ans.add(allOk
                ? new Step.Callout("All equations are satisfied, so the solution is correct!", Step.Kind.GOOD)
                : new Step.Callout("The check failed.", Step.Kind.BAD));

        Fraction det = Fraction.ONE;
        StringBuilder dsb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            det = det.mul(U[i][i]);
            if (i > 0) dsb.append(" \u00d7 ");
            dsb.append(Fmt.p(U[i][i]));
        }
        if (swaps % 2 == 1) det = det.neg();
        ans.add(new Step.Text("Bonus: det(A) = " + (swaps % 2 == 1 ? "\u2212[ " + dsb + " ]" : dsb.toString())
                + " = <b>" + Fmt.f(det) + "</b> &nbsp;(product of the diagonal of [U]"
                + (swaps % 2 == 1 ? ", sign flipped by the row swap" : "") + ")", true));
        ans.add(new Step.Score());
        sol.steps.add(ans);
        sol.x = x;
        return sol;
    }

    // ------------------------------------------------------------------
    // Pivot check: swap equations if a pivot becomes 0
    // ------------------------------------------------------------------
    /** Returns the number of swaps, or -1 if the matrix is singular. */
    static int arrange(Fraction[][] a, Fraction[] b, int[] eqNo, List<String> notes) {
        int n = a.length;
        int swaps = 0;
        for (int attempt = 0; attempt <= n; attempt++) {
            Fraction[][] U = copy(a);
            int badK = -1, swapRow = -1;
            for (int k = 0; k < n; k++) {
                if (U[k][k].isZero()) {
                    badK = k;
                    for (int r = k + 1; r < n; r++) {
                        if (!U[r][k].isZero()) {
                            swapRow = r;
                            break;
                        }
                    }
                    break;
                }
                for (int i = k + 1; i < n; i++) {
                    Fraction m = U[i][k].div(U[k][k]);
                    if (m.isZero()) continue;
                    for (int j = k; j < n; j++) U[i][j] = U[i][j].sub(m.mul(U[k][j]));
                }
            }
            if (badK < 0) return swaps;
            if (swapRow < 0) {
                notes.add("Pivot (" + (badK + 1) + "," + (badK + 1) + ") is 0 and there is no non-zero number below it.");
                return -1;
            }
            notes.add("Pivot (" + (badK + 1) + "," + (badK + 1) + ") becomes 0, and we can't divide by 0, "
                    + "so equation " + eqNo[badK] + " and equation " + eqNo[swapRow] + " were swapped.");
            Fraction[] tr = a[badK]; a[badK] = a[swapRow]; a[swapRow] = tr;
            Fraction tb = b[badK]; b[badK] = b[swapRow]; b[swapRow] = tb;
            int te = eqNo[badK]; eqNo[badK] = eqNo[swapRow]; eqNo[swapRow] = te;
            swaps++;
        }
        return -1;
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------
    static String rowOp(Fraction c, int pivotRow, int row) {
        String coef;
        if (c.isOne()) coef = "";
        else if (c.neg().isOne()) coef = "\u2212";
        else coef = Fmt.p(c);
        return coef + "R" + (pivotRow + 1) + " + R" + (row + 1) + " \u2192 R" + (row + 1);
    }

    static MatrixData mat(Fraction[][] M, int mode, int[][] styles, String[] notes) {
        String[][] cells = new String[M.length][M[0].length];
        for (int i = 0; i < M.length; i++)
            for (int j = 0; j < M[0].length; j++) cells[i][j] = Fmt.f(M[i][j], mode);
        return new MatrixData(cells, styles, notes, false);
    }

    static MatrixData vec(Fraction[] v, int mode, int style) {
        String[][] cells = new String[v.length][1];
        int[][] st = new int[v.length][1];
        for (int i = 0; i < v.length; i++) {
            cells[i][0] = Fmt.f(v[i], mode);
            st[i][0] = style;
        }
        return new MatrixData(cells, st, null, false);
    }

    static MatrixData sym(String[] names) {
        String[][] cells = new String[names.length][1];
        for (int i = 0; i < names.length; i++) cells[i][0] = names[i];
        return new MatrixData(cells, null, null, true);
    }

    static Fraction[][] copy(Fraction[][] m) {
        Fraction[][] c = new Fraction[m.length][];
        for (int i = 0; i < m.length; i++) c[i] = m[i].clone();
        return c;
    }

    static Fraction[][] identity(int n) {
        Fraction[][] I = new Fraction[n][n];
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++) I[i][j] = (i == j) ? Fraction.ONE : Fraction.ZERO;
        return I;
    }

    // ------------------------------------------------------------------
    // Plain-text export (for "Save solution")
    // ------------------------------------------------------------------
    static String toText(Solution sol) {
        StringBuilder out = new StringBuilder();
        String nl = System.lineSeparator();
        out.append("LU DECOMPOSITION - STEP BY STEP SOLUTION (Doolittle method)").append(nl);
        for (Step s : sol.steps) {
            out.append(nl).append("=".repeat(72)).append(nl);
            out.append("  ").append(s.section).append("  |  ").append(s.title).append(nl);
            out.append("=".repeat(72)).append(nl);
            for (Step.Block b : s.blocks) {
                if (b instanceof Step.Heading h) {
                    out.append(nl).append("  ").append(plain(h.text())).append(nl);
                } else if (b instanceof Step.Text t) {
                    out.append("  ").append(plain(t.html())).append(nl);
                } else if (b instanceof Step.Equation e) {
                    out.append("    ").append(plain(e.html())).append(nl);
                } else if (b instanceof Step.Result r) {
                    out.append("    ").append(plain(r.exprHtml())).append(" = ").append(r.value())
                            .append(r.extra().isEmpty() ? "" : "   (" + r.extra() + ")").append(nl);
                } else if (b instanceof Step.Check c) {
                    out.append("    ").append(plain(c.exprHtml())).append(c.ok() ? "   OK" : "   WRONG").append(nl);
                } else if (b instanceof Step.Callout c) {
                    out.append(nl).append("  ").append(plain(c.html()).replace("\n", nl + "  ")).append(nl);
                } else if (b instanceof Step.Matrices m) {
                    out.append(nl);
                    for (String line : asciiMatrices(m.items())) out.append("    ").append(line).append(nl);
                    out.append(nl);
                } else if (b instanceof Step.Answers a) {
                    for (int i = 0; i < a.names().length; i++) {
                        out.append("    ").append(plain(a.names()[i])).append(" = ").append(a.values()[i])
                                .append(a.extras()[i].isEmpty() ? "" : "   (" + a.extras()[i] + ")").append(nl);
                    }
                }
            }
        }
        return out.toString();
    }

    private static String plain(String html) {
        return html.replace("<br>", "\n")
                .replaceAll("<sub>(.*?)</sub>", "$1")
                .replaceAll("<[^>]+>", "")
                .replace("&nbsp;", " ")
                .replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&");
    }

    private static List<String> asciiMatrices(List<Object> items) {
        int rows = 1;
        for (Object o : items) if (o instanceof MatrixData md) rows = Math.max(rows, md.rows());
        StringBuilder[] lines = new StringBuilder[rows];
        for (int r = 0; r < rows; r++) lines[r] = new StringBuilder();
        int mid = (rows - 1) / 2;
        for (Object o : items) {
            if (o instanceof String label) {
                String t = " " + label.trim() + " ";
                for (int r = 0; r < rows; r++) lines[r].append(r == mid ? t : " ".repeat(t.length()));
            } else if (o instanceof MatrixData md) {
                int[] w = new int[md.cols()];
                for (String[] row : md.cells)
                    for (int j = 0; j < row.length; j++) w[j] = Math.max(w[j], row[j].length());
                for (int r = 0; r < rows; r++) {
                    StringBuilder sb = new StringBuilder("[ ");
                    for (int j = 0; j < md.cols(); j++) {
                        String c = r < md.rows() ? md.cells[r][j] : "";
                        if (j > 0) sb.append("   ");
                        sb.append(" ".repeat(w[j] - c.length())).append(c);
                    }
                    sb.append(" ]");
                    if (md.notes != null && r < md.rows() && md.notes[r] != null) sb.append("   ").append(md.notes[r]);
                    lines[r].append(sb);
                }
            }
        }
        List<String> result = new ArrayList<>();
        for (StringBuilder sb : lines) result.add(sb.toString().replaceAll("\\s+$", ""));
        return result;
    }
}
