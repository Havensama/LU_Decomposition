package com.mycompany.ludecompositioncalculator;

/** A value the student has to type in practice mode. */
final class Question {
    enum State { UNANSWERED, CORRECT, WRONG, REVEALED }

    final String id;
    final String labelHtml;
    final Fraction answer;
    State state = State.UNANSWERED;
    String userText = "";

    Question(String id, String labelHtml, Fraction answer) {
        this.id = id;
        this.labelHtml = labelHtml;
        this.answer = answer;
    }

    /** Exact match, or a decimal rounded to about 2 places. */
    boolean accepts(Fraction guess) {
        if (guess.equals(answer)) return true;
        double g = guess.toDouble(), e = answer.toDouble();
        return Math.abs(g - e) <= 0.006 + 1e-4 * Math.abs(e);
    }
}
