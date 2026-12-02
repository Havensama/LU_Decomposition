package com.mycompany.ludecompositioncalculator;

/** Number formatting shared by the solver and the GUI. */
final class Fmt {
    static final int FRACTION = 1, DECIMAL = 2, AUTO = 3;
    static int mode = FRACTION;

    private Fmt() { }

    static String raw(Fraction x, int m) {
        if (m == FRACTION) return x.toFractionString();
        if (m == DECIMAL) return x.toDecimalString(4);
        return x.isTerminating(4) ? x.toDecimalString(4) : x.toFractionString();
    }

    /** Uses a real minus sign (\u2212) so it looks like math. */
    static String f(Fraction x) {
        return minus(raw(x, mode));
    }

    static String f(Fraction x, int m) {
        return minus(raw(x, m));
    }

    static String p(Fraction x) {
        return "(" + f(x) + ")";
    }

    static String minus(String s) {
        return s.replace('-', '\u2212');
    }

    /** The other form of a value: "= 0.5", "\u2248 0.6667" or "exact 2/3" ("" if not useful). */
    static String extra(Fraction x) {
        if (x.isInteger()) return "";
        String main = raw(x, mode);
        if (mode == DECIMAL) return x.isTerminating(4) ? "" : "exact " + minus(x.toFractionString());
        if (main.contains("/")) return (x.isTerminating(4) ? "= " : "\u2248 ") + minus(x.toDecimalString(4));
        return "";
    }

    static String sub(String base, String index) {
        return base + "<sub>" + index + "</sub>";
    }

    /** x1 -> x<sub>1</sub>, y -> y (safe for HTML). */
    static String var(String name) {
        String safe = name.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        int k = safe.length();
        while (k > 0 && Character.isDigit(safe.charAt(k - 1))) k--;
        if (k == 0 || k == safe.length()) return "<i>" + safe + "</i>";
        return "<i>" + safe.substring(0, k) + "</i><sub>" + safe.substring(k) + "</sub>";
    }

    /** "10x1 + 2x2 \u2212 x3" as HTML. */
    static String linear(Fraction[] coef, String[] names, int m) {
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (int j = 0; j < names.length; j++) {
            Fraction c = coef[j];
            if (c.isZero()) continue;
            Fraction abs = c.abs();
            if (c.signum() < 0) sb.append(first ? "\u2212" : " \u2212 ");
            else if (!first) sb.append(" + ");
            if (!abs.isOne()) {
                String s = f(abs, m);
                sb.append(s.contains("/") ? "(" + s + ")" : s);
            }
            sb.append(var(names[j]));
            first = false;
        }
        if (first) sb.append("0");
        return sb.toString();
    }
}
