package com.example.scratched.lab3.variant4;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Three basis-path tests plus one boundary test for D = 0. */
public class Variant4QuadraticBasisPathTest {

    @Test
    public void p1_zeroLeadingCoefficientReturnsError() {
        QuadraticEquationSolver.Result result =
                QuadraticEquationSolver.solve(0.0, 2.0, 1.0);

        assertEquals(1, result.exitCode);
        assertFalse(result.hasRealRoots);
        assertEquals("Коэффициент a должен быть ненулевым.\n", result.message);
    }

    @Test
    public void p2_negativeDiscriminantHasNoRealRoots() {
        QuadraticEquationSolver.Result result =
                QuadraticEquationSolver.solve(1.0, 0.0, 1.0);

        assertEquals(0, result.exitCode);
        assertFalse(result.hasRealRoots);
        assertEquals("Решений нет.\n", result.message);
    }

    @Test
    public void p3_positiveDiscriminantCalculatesTwoRoots() {
        QuadraticEquationSolver.Result result =
                QuadraticEquationSolver.solve(1.0, -3.0, 2.0);

        assertEquals(0, result.exitCode);
        assertTrue(result.hasRealRoots);
        assertEquals(2.0, result.x1, 1e-9);
        assertEquals(1.0, result.x2, 1e-9);
        assertEquals(
                "Решения уравнения: x1 = 2.000000, x2 = 1.000000\n",
                result.message
        );
    }

    @Test
    public void boundaryZeroDiscriminantProducesRepeatedRoot() {
        QuadraticEquationSolver.Result result =
                QuadraticEquationSolver.solve(1.0, 2.0, 1.0);

        assertEquals(0, result.exitCode);
        assertTrue(result.hasRealRoots);
        assertEquals(-1.0, result.x1, 1e-9);
        assertEquals(-1.0, result.x2, 1e-9);
    }
}
