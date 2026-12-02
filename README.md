# LU Decomposition Calculator

A Java (Swing) desktop application that solves systems of linear equations using **LU Decomposition (Doolittle Method)** and shows every step of the solution, the same way it is solved on paper.

![Main window](docs/screenshots/main-window.png)

## Features

- Solves systems of **2 to 8** linear equations
- Accepts integers, decimals and fractions as input (e.g. `4`, `-2.5`, `3/10`)
- Shows every step: multipliers, row operations, **[L]** and **[U]**, the proof that **[L][U] = [A]**, forward and backward substitution
- Uses **exact fractions**, so there is no round-off error
- Draws matrices like on paper: brackets, stacked fractions and color highlights
- Number format: fractions, decimals or auto
- Swaps equations automatically when a pivot is zero
- Detects singular matrices (no unique solution)
- Checks the answer by substituting it into the original equations
- **Practice mode:** the user answers each step and the program checks it
- Saves the full solution as a text file
- Includes a console (text-based) version

## The Method

The coefficient matrix is factored into a lower triangular matrix **[L]** (with 1's on its diagonal) and an upper triangular matrix **[U]**:

$$[A]\{X\} = \{B\}, \qquad [A] = [L][U]$$

1. **Find [L] and [U]** using Gaussian elimination. Each multiplier is stored in [L]:

$$l_{ik} = \frac{a_{ik}}{a_{kk}}, \qquad R_i \leftarrow R_i - l_{ik}R_k$$

2. **Prove** that $[L][U] = [A]$.

3. **Forward substitution:** solve $[L]\{D\} = \{B\}$ from top to bottom:

$$d_i = b_i - \sum_{j=1}^{i-1} l_{ij}\,d_j$$

4. **Backward substitution:** solve $[U]\{X\} = \{D\}$ from bottom to top:

$$x_i = \frac{d_i - \sum_{j=i+1}^{n} u_{ij}\,x_j}{u_{ii}}$$

## Requirements

- **JDK 17** or newer
- **Apache NetBeans** (recommended) or Maven

## How to Run

**Apache NetBeans**

1. Clone or download this repository.
2. In NetBeans, choose **File → Open Project** and select the project folder.
3. Press **Run Project (F6)**.

**Command line (without an IDE)**

```bash
javac -d out src/main/java/com/mycompany/ludecompositioncalculator/*.java
java -cp out com.mycompany.ludecompositioncalculator.LUCalculatorApp
```

To run the console version instead:

```bash
java -cp out com.mycompany.ludecompositioncalculator.LUDecompositionCalculator
```

## How to Use

1. Choose the number of unknowns.
2. Type each equation's coefficients and constant in the grid.
3. Press **Solve step by step** (or press Enter).
4. Use **Next step**, the step list, or the ← → keys to go through the solution.

## Sample Output

Sample system:

$$
\begin{aligned}
2x_1 + x_2 - x_3 &= 8 \\
-3x_1 - x_2 + 2x_3 &= -11 \\
-2x_1 + x_2 + 2x_3 &= -3
\end{aligned}
$$

Answer: $x_1 = 2,\ x_2 = 3,\ x_3 = -1$

| Step 1: Elimination | [L] and [U] |
|---|---|
| ![Step 1](docs/screenshots/step-1-elimination.png) | ![L and U](docs/screenshots/l-and-u.png) |

| Proof: [L][U] = [A] | Forward substitution |
|---|---|
| ![Proof](docs/screenshots/proof-lu-equals-a.png) | ![Forward substitution](docs/screenshots/forward-substitution.png) |

| Backward substitution | Answer and check |
|---|---|
| ![Backward substitution](docs/screenshots/backward-substitution.png) | ![Answer](docs/screenshots/answer-and-check.png) |

**Practice mode**

![Practice mode](docs/screenshots/practice-mode.png)

| Zero pivot: equations swapped | Singular matrix |
|---|---|
| ![Zero pivot](docs/screenshots/zero-pivot-swap.png) | ![Singular matrix](docs/screenshots/singular-matrix.png) |

## Project Structure

```
LU_Decomposition/
├── pom.xml
├── docs/screenshots/
└── src/main/java/com/mycompany/ludecompositioncalculator/
    ├── LUCalculatorApp.java            Main class (program window)
    ├── LUSolver.java                   LU decomposition, forward and backward substitution
    ├── Fraction.java                   Exact fraction arithmetic
    ├── Step.java                       One step of the solution
    ├── MatrixData.java                 Data of one matrix
    ├── Question.java                   Practice mode question
    ├── Fmt.java                        Number formatting
    ├── MatrixView.java                 Draws the matrices
    ├── UI.java                         Colors, fonts and buttons
    └── LUDecompositionCalculator.java  Console version
```

## About

Final project for **NCP 3108 – Numerical Methods**, BS Computer Engineering, University of the East – Caloocan.
