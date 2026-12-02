package com.mycompany.ludecompositioncalculator;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Scanner;
import java.util.Set;

/**
 * ==========================================================================
 *  LU DECOMPOSITION CALCULATOR  -  Step by Step (Doolittle Method)
 * ==========================================================================
 *
 *  Solves a system  [A]{X} = {B}  the same way it is done by hand:
 *
 *    PART 1  Find [L] and [U]      (Gaussian elimination, multipliers -> L)
 *    PART 2  Prove [L][U] = [A]    (row-by-column multiplication)
 *    PART 3  Solve the system      (forward substitution  [L]{D} = {B},
 *                                   backward substitution [U]{X} = {D})
 *
 *  Features
 *    - Exact fraction arithmetic (no rounding errors): 3/4, -7/9 ...
 *    - Display as fractions, decimals, or "auto" (decimals when exact)
 *    - Step pause: press Enter to reveal the next step
 *    - Practice mode: the program asks YOU for each value and checks it
 *    - Automatic equation swapping when a pivot becomes 0
 *    - Checks the answer by substituting back into the original equations
 *    - Saves the full solution to a .txt file
 *
 *  Compile & run:
 *    javac LUDecompositionCalculator.java
 *    java LUDecompositionCalculator
 *
 *  Works on Java 8 and newer.
 * ==========================================================================
 */
public class LUDecompositionCalculator {

    // ------------------------------------------------------------------
    // Settings
    // ------------------------------------------------------------------
    static final int FRACTION = 1, DECIMAL = 2, AUTO = 3;
    static final int MAX_N = 8;

    static int display = FRACTION;        // how numbers are shown
    static boolean stepPause = true;      // pause after each step
    static boolean practiceMode = false;  // user answers each value

    // Flags that only last for one solving run
    static boolean pauseThisRun;
    static boolean quizThisRun;
    static int quizAsked, quizCorrect;

    // The current system  [A]{X} = {B}
    static int n = 0;
    static Fraction[][] A;
    static Fraction[] B;
    static String[] vars;
    static String systemName = "";

    static final Scanner sc = new Scanner(System.in);
    static final StringBuilder log = new StringBuilder();   // for "save to file"
    static boolean haveSolution = false;

    // ==================================================================
    //  MAIN MENU
    // ==================================================================
    public static void main(String[] args) {
        System.out.println();
        System.out.println("  Welcome! Choose [1] to type your system of equations,");
        System.out.println("  then [2] to see it solved step by step.");

        while (true) {
            printMenu();
            String choice = readLine("  Choose an option: ");
            if (choice.equals("1")) {
                enterSystem();
            } else if (choice.equals("2")) {
                solveStepByStep();
            } else if (choice.equals("3")) {
                chooseDisplay();
            } else if (choice.equals("4")) {
                stepPause = !stepPause;
                System.out.println("  Step pause is now " + onOff(stepPause) + ".");
            } else if (choice.equals("5")) {
                practiceMode = !practiceMode;
                System.out.println("  Practice mode is now " + onOff(practiceMode) + ".");
                if (practiceMode) {
                    System.out.println("  While solving, you will be asked for each value before it is shown.");
                    System.out.println("  Type a fraction or decimal (e.g. 3/4 or 0.75). Enter = show answer, q = stop quiz.");
                }
            } else if (choice.equals("6")) {
                quickAnswer();
            } else if (choice.equals("7")) {
                saveToFile();
            } else if (choice.equals("0")) {
                System.out.println("  Goodbye!");
                return;
            } else {
                System.out.println("  Invalid option. Please type a number from the menu.");
            }
        }
    }

    static void printMenu() {
        System.out.println();
        System.out.println(rep('=', 66));
        System.out.println("     LU DECOMPOSITION CALCULATOR  -  step by step (Doolittle)");
        System.out.println(rep('=', 66));
        if (n == 0) {
            System.out.println("  Current system: (none)");
        } else {
            System.out.println("  Current system: " + systemName);
            for (int i = 0; i < n; i++) {
                System.out.println("     (" + (i + 1) + ")  " + linear(A[i], vars, AUTO) + " = " + fmt(B[i], AUTO));
            }
        }
        System.out.println(rep('-', 66));
        System.out.println("  [1] Enter a new system of equations");
        System.out.println("  [2] SOLVE STEP BY STEP  (L & U, proof, forward & backward subst.)");
        System.out.println("  [3] Number format ............ " + displayName(display));
        System.out.println("  [4] Pause after each step .... " + onOff(stepPause));
        System.out.println("  [5] Practice mode ............ " + onOff(practiceMode)
                + "   (you answer, I check)");
        System.out.println("  [6] Quick answer only (L, U, D, X - no steps)");
        System.out.println("  [7] Save last solution to a text file");
        System.out.println("  [0] Exit");
        System.out.println(rep('-', 66));
    }

    // ==================================================================
    //  INPUT
    // ==================================================================
    static void enterSystem() {
        System.out.println();
        System.out.println("  ---- ENTER A NEW SYSTEM ----");
        int size;
        while (true) {
            String s = readLine("  How many equations / unknowns? (2-" + MAX_N + "): ");
            try {
                size = Integer.parseInt(s);
                if (size >= 2 && size <= MAX_N) break;
            } catch (NumberFormatException e) {
                // fall through to the message below
            }
            System.out.println("  Please type a whole number from 2 to " + MAX_N + ".");
        }

        String[] names = defaultNames(size);
        String s = readLine("  Variable names [" + join(names, " ") + "]  (Enter to keep, or type e.g. x y z): ");
        if (!s.isEmpty()) {
            String[] parts = s.split("[\\s,]+");
            Set<String> unique = new HashSet<String>();
            for (String p : parts) unique.add(p);
            if (parts.length == size && unique.size() == size) {
                names = parts;
            } else {
                System.out.println("  You need exactly " + size + " different names - keeping " + join(names, " ") + ".");
            }
        }

        System.out.println();
        System.out.println("  Type each equation as its " + size + " coefficients followed by the constant,");
        System.out.println("  separated by spaces. Integers, decimals and fractions all work.");
        System.out.println("  Example:  2x1 - x2 + 3x3 = 5   ->   2 -1 3 5");
        System.out.println();

        Fraction[][] a = new Fraction[size][size];
        Fraction[] b = new Fraction[size];
        for (int i = 0; i < size; i++) readRow(i, size, names, a, b);

        // Let the user fix typing mistakes
        while (true) {
            System.out.println();
            System.out.println("  You entered:");
            for (int i = 0; i < size; i++) {
                System.out.println("     (" + (i + 1) + ")  " + linear(a[i], names, AUTO) + " = " + fmt(b[i], AUTO));
            }
            String c = readLine("  Press Enter if this is correct, or type an equation number to re-type it: ");
            if (c.isEmpty()) break;
            try {
                int r = Integer.parseInt(c);
                if (r >= 1 && r <= size) {
                    readRow(r - 1, size, names, a, b);
                    continue;
                }
            } catch (NumberFormatException e) {
                // fall through
            }
            System.out.println("  Type a number from 1 to " + size + ", or just press Enter.");
        }

        n = size;
        A = a;
        B = b;
        vars = names;
        systemName = "Custom system (" + size + " x " + size + ")";
        haveSolution = false;
        System.out.println("  System saved. Choose [2] to solve it step by step.");
    }

    static void readRow(int i, int size, String[] names, Fraction[][] a, Fraction[] b) {
        StringBuilder hint = new StringBuilder();
        for (int j = 0; j < size; j++) hint.append("a").append(i + 1).append(j + 1).append(' ');
        hint.append("b").append(i + 1);
        while (true) {
            String s = readLine("  Equation " + (i + 1) + "  [" + hint + "]: ");
            String[] parts = s.isEmpty() ? new String[0] : s.split("[\\s,]+");
            if (parts.length != size + 1) {
                System.out.println("    Need " + (size + 1) + " numbers (" + size + " coefficients + 1 constant). You typed "
                        + parts.length + ".");
                continue;
            }
            String bad = null;
            Fraction[] row = new Fraction[size + 1];
            for (int j = 0; j <= size; j++) {
                try {
                    row[j] = Fraction.parse(parts[j]);
                } catch (RuntimeException e) {
                    bad = parts[j];
                    break;
                }
            }
            if (bad != null) {
                System.out.println("    Couldn't read \"" + bad + "\". Use numbers like 4, -2.5 or 3/10.");
                continue;
            }
            for (int j = 0; j < size; j++) a[i][j] = row[j];
            b[i] = row[size];
            return;
        }
    }

    static void chooseDisplay() {
        System.out.println();
        System.out.println("  Number format:");
        System.out.println("   [1] Fractions  e.g. 3/4, -5/2, 7/9");
        System.out.println("   [2] Decimals   e.g. 0.75, -2.5, 0.7778");
        System.out.println("   [3] Auto       decimals when they end (0.75), fractions when they repeat (7/9)");
        String c = readLine("  Choose 1, 2 or 3: ");
        if (c.equals("1")) display = FRACTION;
        else if (c.equals("2")) display = DECIMAL;
        else if (c.equals("3")) display = AUTO;
        else {
            System.out.println("  No change.");
            return;
        }
        System.out.println("  Number format set to: " + displayName(display));
        System.out.println("  (The math is always done with exact fractions, so answers are never rounded.)");
    }

    // ==================================================================
    //  STEP-BY-STEP SOLVER
    // ==================================================================
    static void solveStepByStep() {
        if (n == 0) {
            System.out.println("  Please enter a system first (option 1).");
            return;
        }
        log.setLength(0);
        pauseThisRun = stepPause;
        quizThisRun = practiceMode;
        quizAsked = 0;
        quizCorrect = 0;

        Fraction[][] a = copy(A);
        Fraction[] b = copy(B);
        int[] eqNo = new int[n];
        for (int i = 0; i < n; i++) eqNo[i] = i + 1;

        // ---------------- GIVEN ----------------
        title("LU DECOMPOSITION - STEP BY STEP (Doolittle Method)");
        sub("Given");
        for (int i = 0; i < n; i++) {
            out("    (" + (i + 1) + ")  " + linear(A[i], vars, AUTO) + " = " + fmt(B[i], AUTO));
        }
        out();
        out("  Matrix form   [A]{X} = {B}");
        out();
        printBlocks(label("    "), matBlock(A, AUTO), label("  "), symBlock(vars), label(" = "), vecBlock(B, AUTO));
        out();
        out("  Plan:  [A] = [L][U]");
        out("         [L] = lower triangular, 1's on the diagonal, multipliers below");
        out("         [U] = upper triangular, the result of Gaussian elimination");
        out("         then  [L]{D} = {B}  (forward substitution)");
        out("         and   [U]{X} = {D}  (backward substitution)");

        // ---------------- PIVOT CHECK ----------------
        List<String> notes = new ArrayList<String>();
        int swaps = arrangeForLU(a, b, eqNo, notes);
        if (swaps < 0) {
            sub("Pivot check");
            for (String s : notes) out("  " + s);
            out();
            out("  The matrix [A] is SINGULAR (its determinant is 0).");
            out("  The system has no unique solution, so LU decomposition cannot solve it.");
            haveSolution = true;
            return;
        }
        if (swaps > 0) {
            sub("Pivot check");
            for (String s : notes) out("  " + s);
            out();
            out("  The system is solved in this order (same answer, different row order):");
            for (int i = 0; i < n; i++) {
                out("    (" + eqNo[i] + ")  " + linear(a[i], vars, AUTO) + " = " + fmt(b[i], AUTO));
            }
        }
        pause();

        // ---------------- PART 1 ----------------
        title("PART 1:  FIND [L] AND [U]");
        Fraction[][] U = copy(a);
        Fraction[][] L = identity(n);
        out("  Use row operations to make zeros below each pivot.");
        out("  Multiplier  l(ik) = (number to eliminate) / (pivot)  -> goes into [L].");
        out("  Row operation:  (-l)R(pivot row) + R(i) -> R(i)");
        out();
        printBlocks(label("  [A] = "), matBlock(U, display));
        pause();

        for (int k = 0; k < n - 1; k++) {
            sub("Step " + (k + 1) + " of " + (n - 1) + ":  zeros below the pivot in column " + (k + 1)
                    + "  (pivot = " + f(U[k][k]) + ")");
            Fraction[] m = new Fraction[n];
            String[] opNotes = new String[n];

            out("  Multipliers:");
            for (int i = k + 1; i < n; i++) {
                m[i] = U[i][k].div(U[k][k]);
                show("    l" + idx(i, k) + " = " + p(U[i][k]) + " / " + p(U[k][k]), "l" + idx(i, k), m[i]);
                L[i][k] = m[i];
                if (m[i].isZero()) opNotes[i] = "already 0, no change";
                else opNotes[i] = rowOp(m[i].neg(), k, i);
            }
            out();
            out("  Row operations:");
            out();
            printBlocks(label("    "), matBlock(U, display), notesBlock(opNotes));
            out();

            for (int i = k + 1; i < n; i++) {
                if (m[i].isZero()) continue;
                Fraction c = m[i].neg();
                out("  New R" + (i + 1) + ":   " + rowOp(c, k, i));
                for (int j = k; j < n; j++) {
                    Fraction newVal = U[i][j].add(c.mul(U[k][j]));
                    String expr = "    (" + (i + 1) + "," + (j + 1) + "):  " + f(U[i][j]) + " + " + p(c) + p(U[k][j]);
                    if (j == k) {
                        out(expr + " = 0      <- eliminated");
                        newVal = Fraction.ZERO;
                    } else {
                        show(expr, "entry (" + (i + 1) + "," + (j + 1) + ")", newVal);
                    }
                    U[i][j] = newVal;
                }
                out();
            }
            out("  Result after step " + (k + 1) + ":");
            out();
            printBlocks(label("    "), matBlock(U, display));
            pause();
        }

        sub("Answer for Part 1");
        out("  [U] = the final upper-triangular matrix");
        out("  [L] = 1's on the diagonal + the multipliers in their positions");
        out();
        printBlocks(label("  [U] = "), matBlock(U, display));
        out();
        printBlocks(label("  [L] = "), matBlock(L, display));
        pause();

        // ---------------- PART 2 ----------------
        title("PART 2:  PROVE [L][U] = [A]");
        printBlocks(label("  [L][U] = "), matBlock(L, display), label("  "), matBlock(U, display));
        out();
        out("  Multiply each ROW of [L] by each COLUMN of [U]:");
        Fraction[][] prod = new Fraction[n][n];
        boolean allMatch = true;
        for (int i = 0; i < n; i++) {
            out();
            out("  Row " + (i + 1) + ":");
            for (int j = 0; j < n; j++) {
                StringBuilder sb = new StringBuilder();
                Fraction sum = Fraction.ZERO;
                for (int t = 0; t < n; t++) {
                    if (t > 0) sb.append(" + ");
                    sb.append(p(L[i][t])).append(p(U[t][j]));
                    sum = sum.add(L[i][t].mul(U[t][j]));
                }
                prod[i][j] = sum;
                boolean ok = sum.equals(a[i][j]);
                if (!ok) allMatch = false;
                out("    col " + (j + 1) + ":  " + sb + " = " + f(sum)
                        + (ok ? "   OK" : "   MISMATCH (expected " + f(a[i][j]) + ")"));
            }
        }
        out();
        printBlocks(label("  [L][U] = "), matBlock(prod, display), label(allMatch ? "  = [A]" : "  != [A]"));
        out();
        if (allMatch) {
            out("  Every entry matches, so [L][U] = [A].  Proven!"
                    + (swaps > 0 ? "  (using the swapped row order)" : ""));
        } else {
            out("  Something does not match - please check the input.");
        }
        pause();

        // ---------------- PART 3 : FORWARD ----------------
        title("PART 3:  SOLVE THE SYSTEM");
        sub("Forward substitution:   [L]{D} = {B}");
        String[] dn = new String[n];
        for (int i = 0; i < n; i++) dn[i] = "d" + (i + 1);
        printBlocks(label("    "), matBlock(L, display), label("  "), symBlock(dn), label(" = "), vecBlock(b, display));
        out();
        out("  Multiply out [L]{D}:");
        for (int i = 0; i < n; i++) out("    " + linear(L[i], dn, display) + " = " + res(b[i]));
        out();
        out("  Solve from the TOP down:");
        Fraction[] d = new Fraction[n];
        for (int i = 0; i < n; i++) {
            Fraction s = b[i];
            StringBuilder expr = new StringBuilder(f(b[i]));
            boolean hasTerms = false;
            for (int j = 0; j < i; j++) {
                if (L[i][j].isZero()) continue;
                expr.append(" - ").append(p(L[i][j])).append(p(d[j]));
                s = s.sub(L[i][j].mul(d[j]));
                hasTerms = true;
            }
            d[i] = s;
            if (hasTerms) show("    d" + (i + 1) + " = " + expr, "d" + (i + 1), d[i]);
            else show("    d" + (i + 1), "d" + (i + 1), d[i]);
        }
        out();
        printBlocks(label("  {D} = "), vecBlock(d, display));
        pause();

        // ---------------- PART 3 : BACKWARD ----------------
        sub("Backward substitution:   [U]{X} = {D}");
        printBlocks(label("    "), matBlock(U, display), label("  "), symBlock(vars), label(" = "), vecBlock(d, display));
        out();
        out("  Multiply out [U]{X}:");
        for (int i = 0; i < n; i++) out("    " + linear(U[i], vars, display) + " = " + res(d[i]));
        out();
        out("  Solve from the BOTTOM up:");
        Fraction[] x = new Fraction[n];
        for (int i = n - 1; i >= 0; i--) {
            Fraction s = d[i];
            StringBuilder top = new StringBuilder(f(d[i]));
            boolean hasTerms = false;
            for (int j = i + 1; j < n; j++) {
                if (U[i][j].isZero()) continue;
                top.append(" - ").append(p(U[i][j])).append(p(x[j]));
                s = s.sub(U[i][j].mul(x[j]));
                hasTerms = true;
            }
            x[i] = s.div(U[i][i]);
            String expr = hasTerms
                    ? "    " + vars[i] + " = [ " + top + " ] / " + p(U[i][i])
                    : "    " + vars[i] + " = " + p(d[i]) + " / " + p(U[i][i]);
            show(expr, vars[i], x[i]);
        }
        out();
        printBlocks(label("  {X} = "), vecBlock(x, display));
        pause();

        // ---------------- FINAL ANSWER + CHECK ----------------
        title("FINAL ANSWER");
        for (int i = 0; i < n; i++) out("    " + vars[i] + " = " + res(x[i]));
        sub("Check: substitute back into the ORIGINAL equations");
        boolean allOk = true;
        for (int i = 0; i < n; i++) {
            StringBuilder sb = new StringBuilder();
            Fraction sum = Fraction.ZERO;
            for (int j = 0; j < n; j++) {
                if (j > 0) sb.append(" + ");
                sb.append(p(A[i][j])).append(p(x[j]));
                sum = sum.add(A[i][j].mul(x[j]));
            }
            boolean ok = sum.equals(B[i]);
            if (!ok) allOk = false;
            out("    (" + (i + 1) + ")  " + sb + " = " + fmt(sum, AUTO) + (ok ? "   OK" : "   NOT EQUAL to " + fmt(B[i], AUTO)));
        }
        out(allOk ? "  All equations are satisfied - the solution is correct!" : "  Check failed.");
        out();
        printDeterminant(U, swaps);

        if (practiceMode && quizAsked > 0) {
            int pct = (int) Math.round(100.0 * quizCorrect / quizAsked);
            out();
            out("  PRACTICE SCORE:  " + quizCorrect + " / " + quizAsked + "   (" + pct + "%)");
            out(pct == 100 ? "  Perfect! You're ready for the exam."
                    : pct >= 75 ? "  Great job! Review the ones you missed."
                    : pct >= 50 ? "  Good effort. Solve it again to practice."
                    : "  Keep practicing - turn practice mode off once to study the steps first.");
        }
        haveSolution = true;
        System.out.println();
        System.out.println("  (Tip: option [7] saves this whole solution to a text file.)");
    }

    // ==================================================================
    //  QUICK ANSWER (no steps)
    // ==================================================================
    static void quickAnswer() {
        if (n == 0) {
            System.out.println("  Please enter a system first (option 1).");
            return;
        }
        log.setLength(0);
        Fraction[][] a = copy(A);
        Fraction[] b = copy(B);
        int[] eqNo = new int[n];
        for (int i = 0; i < n; i++) eqNo[i] = i + 1;
        List<String> notes = new ArrayList<String>();
        int swaps = arrangeForLU(a, b, eqNo, notes);

        title("QUICK ANSWER");
        for (String s : notes) out("  Note: " + s);
        if (swaps < 0) {
            out("  The matrix is singular (det = 0): no unique solution.");
            haveSolution = true;
            return;
        }
        Fraction[][][] lu = luSilent(a);
        Fraction[][] L = lu[0], U = lu[1];
        Fraction[] d = forwardSilent(L, b);
        Fraction[] x = backwardSilent(U, d);

        String[] dn = new String[n];
        for (int i = 0; i < n; i++) dn[i] = "d" + (i + 1);
        out();
        printBlocks(label("  [L] = "), matBlock(L, display));
        out();
        printBlocks(label("  [U] = "), matBlock(U, display));
        out();
        printBlocks(label("  {D} = "), vecBlock(d, display));
        out();
        for (int i = 0; i < n; i++) out("    " + vars[i] + " = " + res(x[i]));
        out();
        printDeterminant(U, swaps);
        haveSolution = true;
    }

    static void printDeterminant(Fraction[][] U, int swaps) {
        Fraction det = Fraction.ONE;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            det = det.mul(U[i][i]);
            if (i > 0) sb.append(" x ");
            sb.append(p(U[i][i]));
        }
        if (swaps % 2 == 1) det = det.neg();
        out("  Bonus: det(A) = " + (swaps % 2 == 1 ? "-[ " + sb + " ]" : sb.toString())
                + " = " + res(det) + "   (product of U's diagonal"
                + (swaps % 2 == 1 ? ", sign flipped by the row swap" : "") + ")");
    }

    // ==================================================================
    //  CORE MATH
    // ==================================================================

    /**
     * Runs the elimination silently. If a pivot becomes 0, swaps that equation with a
     * lower one that has a non-zero entry, then tries again.
     * Returns the number of swaps, or -1 if the matrix is singular.
     */
    static int arrangeForLU(Fraction[][] a, Fraction[] b, int[] eqNo, List<String> notes) {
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
                notes.add("Pivot (" + (badK + 1) + "," + (badK + 1) + ") is 0 and there is no non-zero entry below it.");
                return -1;
            }
            notes.add("Pivot (" + (badK + 1) + "," + (badK + 1) + ") becomes 0, and we can't divide by 0."
                    + " Swapping equation " + eqNo[badK] + " with equation " + eqNo[swapRow] + ".");
            Fraction[] tr = a[badK]; a[badK] = a[swapRow]; a[swapRow] = tr;
            Fraction tb = b[badK]; b[badK] = b[swapRow]; b[swapRow] = tb;
            int te = eqNo[badK]; eqNo[badK] = eqNo[swapRow]; eqNo[swapRow] = te;
            swaps++;
        }
        return -1;
    }

    /** Doolittle LU without printing. Returns {L, U}. Assumes non-zero pivots. */
    static Fraction[][][] luSilent(Fraction[][] a) {
        Fraction[][] U = copy(a);
        Fraction[][] L = identity(n);
        for (int k = 0; k < n - 1; k++) {
            for (int i = k + 1; i < n; i++) {
                Fraction m = U[i][k].div(U[k][k]);
                L[i][k] = m;
                for (int j = k; j < n; j++) U[i][j] = U[i][j].sub(m.mul(U[k][j]));
            }
        }
        return new Fraction[][][] { L, U };
    }

    static Fraction[] forwardSilent(Fraction[][] L, Fraction[] b) {
        Fraction[] d = new Fraction[n];
        for (int i = 0; i < n; i++) {
            Fraction s = b[i];
            for (int j = 0; j < i; j++) s = s.sub(L[i][j].mul(d[j]));
            d[i] = s;
        }
        return d;
    }

    static Fraction[] backwardSilent(Fraction[][] U, Fraction[] d) {
        Fraction[] x = new Fraction[n];
        for (int i = n - 1; i >= 0; i--) {
            Fraction s = d[i];
            for (int j = i + 1; j < n; j++) s = s.sub(U[i][j].mul(x[j]));
            x[i] = s.div(U[i][i]);
        }
        return x;
    }

    // ==================================================================
    //  PRACTICE MODE
    // ==================================================================

    /** Prints "expr = value", or in practice mode asks the user for the value first. */
    static void show(String expr, String name, Fraction value) {
        if (!quizThisRun) {
            out(expr + " = " + res(value));
            return;
        }
        out(expr + " = ?");
        while (true) {
            String s = readLine("      Your answer for " + name + " (Enter = show, q = stop quiz): ");
            if (s.isEmpty()) {
                quizAsked++;
                out("      -> " + name + " = " + res(value));
                return;
            }
            if (s.equalsIgnoreCase("q")) {
                quizThisRun = false;
                out("      -> " + name + " = " + res(value) + "    (quiz stopped, the rest is shown automatically)");
                return;
            }
            try {
                Fraction guess = Fraction.parse(s);
                quizAsked++;
                if (closeEnough(guess, value)) {
                    quizCorrect++;
                    out("      You said " + s + "  ->  CORRECT!   " + name + " = " + res(value));
                } else {
                    out("      You said " + s + "  ->  not quite.  " + name + " = " + res(value));
                }
                return;
            } catch (RuntimeException e) {
                System.out.println("      Can't read that. Examples: 3/4   -2/3   0.75   8");
            }
        }
    }

    /** Exact match, or a decimal answer rounded to about 2 decimal places. */
    static boolean closeEnough(Fraction guess, Fraction exact) {
        if (guess.equals(exact)) return true;
        double g = guess.toDouble(), e = exact.toDouble();
        return Math.abs(g - e) <= 0.006 + 1e-4 * Math.abs(e);
    }

    // ==================================================================
    //  FORMATTING
    // ==================================================================
    static String fmt(Fraction x, int mode) {
        if (mode == FRACTION) return x.toFractionString();
        if (mode == DECIMAL) return x.toDecimalString(4);
        return x.isTerminating(4) ? x.toDecimalString(4) : x.toFractionString();   // AUTO
    }

    static String f(Fraction x) {
        return fmt(x, display);
    }

    /** Value in parentheses, used for products: (-3/10)(27) */
    static String p(Fraction x) {
        return "(" + f(x) + ")";
    }

    /** A result value, with its other form added when it helps. */
    static String res(Fraction x) {
        String main = f(x);
        if (x.isInteger()) return main;
        if (display == DECIMAL) {
            return x.isTerminating(4) ? main : main + "   (exact: " + x.toFractionString() + ")";
        }
        if (main.contains("/")) {
            return main + "   (" + (x.isTerminating(4) ? "= " : "~ ") + x.toDecimalString(4) + ")";
        }
        return main;
    }

    /** Builds "10x1 + 2x2 - x3" style text. */
    static String linear(Fraction[] coef, String[] names, int mode) {
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (int j = 0; j < names.length; j++) {
            Fraction c = coef[j];
            if (c.isZero()) continue;
            Fraction abs = c.abs();
            if (c.signum() < 0) sb.append(first ? "-" : " - ");
            else if (!first) sb.append(" + ");
            if (!abs.isOne()) {
                String s = fmt(abs, mode);
                sb.append(s.contains("/") ? "(" + s + ")" : s);
            }
            sb.append(names[j]);
            first = false;
        }
        if (first) sb.append("0");
        return sb.toString();
    }

    /** "(3/10)R1 + R2 -> R2" */
    static String rowOp(Fraction c, int pivotRow, int row) {
        String coef;
        if (c.isOne()) coef = "";
        else if (c.neg().isOne()) coef = "-";
        else coef = p(c);
        return coef + "R" + (pivotRow + 1) + " + R" + (row + 1) + " -> R" + (row + 1);
    }

    static String idx(int i, int j) {
        return "" + (i + 1) + (j + 1);
    }

    // ---- side-by-side matrix printing ----
    static String[] matBlock(Fraction[][] M, int mode) {
        String[][] cells = new String[M.length][M[0].length];
        for (int i = 0; i < M.length; i++)
            for (int j = 0; j < M[0].length; j++) cells[i][j] = fmt(M[i][j], mode);
        return cellBlock(cells, false);
    }

    static String[] vecBlock(Fraction[] v, int mode) {
        String[][] cells = new String[v.length][1];
        for (int i = 0; i < v.length; i++) cells[i][0] = fmt(v[i], mode);
        return cellBlock(cells, false);
    }

    static String[] symBlock(String[] names) {
        String[][] cells = new String[names.length][1];
        for (int i = 0; i < names.length; i++) cells[i][0] = names[i];
        return cellBlock(cells, true);
    }

    static String[] cellBlock(String[][] cells, boolean leftAlign) {
        int rows = cells.length, cols = cells[0].length;
        int[] w = new int[cols];
        for (int i = 0; i < rows; i++)
            for (int j = 0; j < cols; j++) w[j] = Math.max(w[j], cells[i][j].length());
        String[] lines = new String[rows];
        for (int i = 0; i < rows; i++) {
            StringBuilder sb = new StringBuilder("[ ");
            for (int j = 0; j < cols; j++) {
                if (j > 0) sb.append("   ");
                sb.append(leftAlign ? padRight(cells[i][j], w[j]) : padLeft(cells[i][j], w[j]));
            }
            sb.append(" ]");
            lines[i] = sb.toString();
        }
        return lines;
    }

    static String[] notesBlock(String[] notes) {
        String[] lines = new String[n];
        for (int i = 0; i < n; i++) lines[i] = notes[i] == null ? "" : "   " + notes[i];
        return lines;
    }

    /** Text shown on the middle row only, blank on the others. */
    static String[] label(String text) {
        String[] lines = new String[n];
        int mid = (n - 1) / 2;
        for (int i = 0; i < n; i++) lines[i] = (i == mid) ? text : rep(' ', text.length());
        return lines;
    }

    static void printBlocks(String[]... blocks) {
        for (int r = 0; r < n; r++) {
            StringBuilder sb = new StringBuilder();
            for (String[] block : blocks) sb.append(block[r]);
            out(rtrim(sb.toString()));
        }
    }

    // ==================================================================
    //  SMALL HELPERS
    // ==================================================================
    static void out(String s) {
        System.out.println(s);
        log.append(s).append(System.lineSeparator());
    }

    static void out() {
        out("");
    }

    static void title(String s) {
        out();
        out(rep('=', 72));
        out("  " + s);
        out(rep('=', 72));
    }

    static void sub(String s) {
        out();
        out("  " + s);
        out("  " + rep('-', s.length()));
    }

    static void pause() {
        if (!pauseThisRun) return;
        String s = readLine("\n      [Enter] next step     [a] show all remaining steps  > ");
        if (s.equalsIgnoreCase("a")) pauseThisRun = false;
    }

    static String readLine(String prompt) {
        System.out.print(prompt);
        System.out.flush();
        if (!sc.hasNextLine()) {
            System.out.println();
            System.out.println("  Input closed. Goodbye!");
            System.exit(0);
        }
        return sc.nextLine().trim();
    }

    static void saveToFile() {
        if (!haveSolution || log.length() == 0) {
            System.out.println("  Solve a system first (option 2 or 6), then save it.");
            return;
        }
        String name = readLine("  File name [LU_Solution.txt]: ");
        if (name.isEmpty()) name = "LU_Solution.txt";
        if (!name.contains(".")) name = name + ".txt";
        PrintWriter pw = null;
        try {
            pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(name), "UTF-8"));
            pw.print(log);
            pw.flush();
            System.out.println("  Saved to: " + new File(name).getAbsolutePath());
        } catch (IOException e) {
            System.out.println("  Could not save the file: " + e.getMessage());
        } finally {
            if (pw != null) pw.close();
        }
    }

    static String[] defaultNames(int size) {
        String[] names = new String[size];
        for (int i = 0; i < size; i++) names[i] = "x" + (i + 1);
        return names;
    }

    static Fraction[][] copy(Fraction[][] m) {
        Fraction[][] c = new Fraction[m.length][];
        for (int i = 0; i < m.length; i++) c[i] = m[i].clone();
        return c;
    }

    static Fraction[] copy(Fraction[] v) {
        return v.clone();
    }

    static Fraction[][] identity(int size) {
        Fraction[][] I = new Fraction[size][size];
        for (int i = 0; i < size; i++)
            for (int j = 0; j < size; j++) I[i][j] = (i == j) ? Fraction.ONE : Fraction.ZERO;
        return I;
    }

    static String rep(char c, int k) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < k; i++) sb.append(c);
        return sb.toString();
    }

    static String padLeft(String s, int w) {
        return rep(' ', w - s.length()) + s;
    }

    static String padRight(String s, int w) {
        return s + rep(' ', w - s.length());
    }

    static String rtrim(String s) {
        int end = s.length();
        while (end > 0 && s.charAt(end - 1) == ' ') end--;
        return s.substring(0, end);
    }

    static String join(String[] parts, String sep) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) sb.append(sep);
            sb.append(parts[i]);
        }
        return sb.toString();
    }

    static String onOff(boolean b) {
        return b ? "ON" : "OFF";
    }

    static String displayName(int mode) {
        if (mode == FRACTION) return "Fractions";
        if (mode == DECIMAL) return "Decimals";
        return "Auto";
    }

    // ==================================================================
    //  EXACT FRACTION CLASS
    // ==================================================================
    static final class Fraction {
        static final Fraction ZERO = new Fraction(BigInteger.ZERO, BigInteger.ONE);
        static final Fraction ONE = new Fraction(BigInteger.ONE, BigInteger.ONE);

        final BigInteger num, den;   // always reduced, den > 0

        Fraction(BigInteger n, BigInteger d) {
            if (d.signum() == 0) throw new ArithmeticException("Division by zero");
            if (d.signum() < 0) {
                n = n.negate();
                d = d.negate();
            }
            BigInteger g = n.gcd(d);
            if (g.signum() != 0 && !g.equals(BigInteger.ONE)) {
                n = n.divide(g);
                d = d.divide(g);
            }
            num = n;
            den = d;
        }

        static Fraction of(long v) {
            return new Fraction(BigInteger.valueOf(v), BigInteger.ONE);
        }

        /** Reads "4", "-2.5", "3/10", "-0.5/2" ... */
        static Fraction parse(String s) {
            s = s.trim().replace('\u2212', '-');
            if (s.isEmpty()) throw new NumberFormatException("empty");
            int slash = s.indexOf('/');
            if (slash >= 0) {
                Fraction top = parse(s.substring(0, slash));
                Fraction bottom = parse(s.substring(slash + 1));
                if (bottom.isZero()) throw new NumberFormatException("zero denominator");
                return top.div(bottom);
            }
            BigDecimal bd = new BigDecimal(s);
            int scale = bd.scale();
            if (scale >= 0) return new Fraction(bd.unscaledValue(), BigInteger.TEN.pow(scale));
            return new Fraction(bd.unscaledValue().multiply(BigInteger.TEN.pow(-scale)), BigInteger.ONE);
        }

        Fraction add(Fraction o) {
            return new Fraction(num.multiply(o.den).add(o.num.multiply(den)), den.multiply(o.den));
        }

        Fraction sub(Fraction o) {
            return add(o.neg());
        }

        Fraction mul(Fraction o) {
            return new Fraction(num.multiply(o.num), den.multiply(o.den));
        }

        Fraction div(Fraction o) {
            if (o.isZero()) throw new ArithmeticException("Division by zero");
            return new Fraction(num.multiply(o.den), den.multiply(o.num));
        }

        Fraction neg() {
            return new Fraction(num.negate(), den);
        }

        Fraction abs() {
            return num.signum() < 0 ? neg() : this;
        }

        int signum() {
            return num.signum();
        }

        boolean isZero() {
            return num.signum() == 0;
        }

        boolean isOne() {
            return num.equals(BigInteger.ONE) && den.equals(BigInteger.ONE);
        }

        boolean isInteger() {
            return den.equals(BigInteger.ONE);
        }

        /** True if the decimal form ends within the given number of places (e.g. 7/4 = 1.75). */
        boolean isTerminating(int places) {
            return BigInteger.TEN.pow(places).mod(den).signum() == 0;
        }

        double toDouble() {
            return new BigDecimal(num).divide(new BigDecimal(den), MathContext.DECIMAL64).doubleValue();
        }

        String toFractionString() {
            return isInteger() ? num.toString() : num + "/" + den;
        }

        String toDecimalString(int places) {
            BigDecimal v = new BigDecimal(num).divide(new BigDecimal(den), places, RoundingMode.HALF_UP)
                    .stripTrailingZeros();
            if (v.signum() == 0) return "0";
            return v.toPlainString();
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Fraction)) return false;
            Fraction f = (Fraction) o;
            return num.equals(f.num) && den.equals(f.den);
        }

        @Override
        public int hashCode() {
            return num.hashCode() * 31 + den.hashCode();
        }

        @Override
        public String toString() {
            return toFractionString();
        }
    }
}
