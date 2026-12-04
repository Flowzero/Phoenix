package com.example.scratched.lab3.variant4;

import java.util.Locale;

/**
 * Java adaptation of the algorithm from Testirovanie_PO.pdf, Lab 3, Variant 4.
 * The control-flow decisions and return codes are preserved.
 */
public final class QuadraticEquationSolver {

    public static final class Result {
        public final int exitCode;
        public final String message;
        public final boolean hasRealRoots;
        public final double x1;
        public final double x2;

        private Result(int exitCode, String message, boolean hasRealRoots, double x1, double x2) {
            this.exitCode = exitCode;
            this.message = message;
            this.hasRealRoots = hasRealRoots;
            this.x1 = x1;
            this.x2 = x2;
        }
    }

    private QuadraticEquationSolver() {}

    public static Result solve(double a, double b, double c) {
        if (a == 0.0) {
            return new Result(
                    1,
                    "Коэффициент a должен быть ненулевым.\n",
                    false,
                    Double.NaN,
                    Double.NaN
            );
        }

        double d = b * b - 4.0 * a * c;

        if (d < 0.0) {
            return new Result(
                    0,
                    "Решений нет.\n",
                    false,
                    Double.NaN,
                    Double.NaN
            );
        } else {
            d = Math.sqrt(d);
            double x1 = (-b + d) / (2.0 * a);
            double x2 = (-b - d) / (2.0 * a);
            String message = String.format(
                    Locale.US,
                    "Решения уравнения: x1 = %f, x2 = %f%n",
                    x1,
                    x2
            );
            return new Result(0, message, true, x1, x2);
        }
    }
}
