package com.mycompany.ludecompositioncalculator;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * An exact fraction (numerator / denominator) so the LU steps never have rounding errors.
 * Always stored reduced, with a positive denominator.
 */
public final class Fraction {

    public static final Fraction ZERO = new Fraction(BigInteger.ZERO, BigInteger.ONE);
    public static final Fraction ONE = new Fraction(BigInteger.ONE, BigInteger.ONE);

    final BigInteger num, den;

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

    public static Fraction of(long v) {
        return new Fraction(BigInteger.valueOf(v), BigInteger.ONE);
    }

    /** Reads "4", "-2.5", "3/10", "\u22122/3" (unicode minus is OK too). */
    public static Fraction parse(String s) {
        s = s.trim().replace('\u2212', '-').replace(" ", "");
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

    public Fraction add(Fraction o) {
        return new Fraction(num.multiply(o.den).add(o.num.multiply(den)), den.multiply(o.den));
    }

    public Fraction sub(Fraction o) {
        return add(o.neg());
    }

    public Fraction mul(Fraction o) {
        return new Fraction(num.multiply(o.num), den.multiply(o.den));
    }

    public Fraction div(Fraction o) {
        if (o.isZero()) throw new ArithmeticException("Division by zero");
        return new Fraction(num.multiply(o.den), den.multiply(o.num));
    }

    public Fraction neg() {
        return new Fraction(num.negate(), den);
    }

    public Fraction abs() {
        return num.signum() < 0 ? neg() : this;
    }

    public int signum() {
        return num.signum();
    }

    public boolean isZero() {
        return num.signum() == 0;
    }

    public boolean isOne() {
        return num.equals(BigInteger.ONE) && den.equals(BigInteger.ONE);
    }

    public boolean isInteger() {
        return den.equals(BigInteger.ONE);
    }

    /** True if the decimal form ends within the given number of places (7/4 = 1.75). */
    public boolean isTerminating(int places) {
        return BigInteger.TEN.pow(places).mod(den).signum() == 0;
    }

    public double toDouble() {
        return new BigDecimal(num).divide(new BigDecimal(den), MathContext.DECIMAL64).doubleValue();
    }

    public String toFractionString() {
        return isInteger() ? num.toString() : num + "/" + den;
    }

    public String toDecimalString(int places) {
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
