package com.mycompany.ludecompositioncalculator;

/** The numbers of one matrix, ready to draw. */
final class MatrixData {
    static final int NONE = 0, PIVOT = 1, TARGET = 2, ZERO = 3, NEW = 4, MULT = 5, OK = 6;

    final String[][] cells;
    final int[][] styles;
    final String[] notes;      // row operation written beside each row (may be null)
    final boolean symbolic;    // x1, d1 ... (drawn in italics with subscripts)

    MatrixData(String[][] cells, int[][] styles, String[] notes, boolean symbolic) {
        this.cells = cells;
        this.styles = styles != null ? styles : new int[cells.length][cells[0].length];
        this.notes = notes;
        this.symbolic = symbolic;
    }

    int rows() {
        return cells.length;
    }

    int cols() {
        return cells[0].length;
    }
}
