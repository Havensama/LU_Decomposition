package com.mycompany.ludecompositioncalculator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * One page of the step-by-step solution. A step is a list of blocks
 * (text, equations, matrices, results...). The GUI draws them and the
 * text exporter writes them to a .txt file.
 */
final class Step {

    final String section;     // e.g. "PART 1 \u00b7 FIND [L] AND [U]"
    final String title;       // big title on the page
    final String shortTitle;  // name in the left step list
    final List<Block> blocks = new ArrayList<>();

    Step(String section, String title, String shortTitle) {
        this.section = section;
        this.title = title;
        this.shortTitle = shortTitle;
    }

    Step add(Block b) {
        blocks.add(b);
        return this;
    }

    List<Question> questions() {
        List<Question> list = new ArrayList<>();
        for (Block b : blocks) {
            if (b instanceof Result r && r.q() != null) list.add(r.q());
        }
        return list;
    }

    boolean allAnswered() {
        for (Question q : questions()) if (q.state == Question.State.UNANSWERED) return false;
        return true;
    }

    // ------------------------------------------------------------------
    // Block types
    // ------------------------------------------------------------------
    interface Block { }

    /** Small bold sub-heading. */
    record Heading(String text) implements Block { }

    /** A paragraph (simple HTML allowed: <b>, <sub>, <br>). */
    record Text(String html, boolean muted) implements Block { }

    /** One line of math, e.g. "10x<sub>1</sub> + 2x<sub>2</sub> = 27". */
    record Equation(String html) implements Block { }

    /** "expression = value". If q is not null it becomes a question in practice mode. */
    record Result(String exprHtml, String value, String extra, Question q) implements Block { }

    /** A line with a green check or red X. */
    record Check(String exprHtml, boolean ok) implements Block { }

    /** Coloured box: INFO, WARN, GOOD, BAD. */
    record Callout(String html, Kind kind) implements Block { }

    enum Kind { INFO, WARN, GOOD, BAD }

    /** A row of matrices and labels, e.g.  [L]  [U]  =  [A]. Items are MatrixData or String. */
    record Matrices(List<Object> items) implements Block {
        Matrices(Object... items) {
            this(Arrays.asList(items));
        }
    }

    /** Big answer chips: x1 = 1/2 ... */
    record Answers(String[] names, String[] values, String[] extras) implements Block { }

    /** Colour legend for the elimination steps. */
    record Legend() implements Block { }

    /** Practice score (only shown in practice mode). */
    record Score() implements Block { }
}
