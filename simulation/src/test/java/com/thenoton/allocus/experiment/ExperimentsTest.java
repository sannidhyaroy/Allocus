// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.experiment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ExperimentsTest {

    @Test
    @DisplayName("One row per mix, load, seed and algorithm, with as many fields as the header")
    void writesOneRowPerRun(@TempDir Path directory) throws IOException {
        Experiments.run(directory, new double[] {1.0}, 2);

        List<String> comparison = Files.readAllLines(directory.resolve("comparison.csv"));
        List<String> decisionTime = Files.readAllLines(directory.resolve("decision-time.csv"));
        int runs = 2 * 1 * 2 * 4;
        assertEquals(1 + runs, comparison.size());
        assertEquals(1 + runs, decisionTime.size());

        int columns = comparison.get(0).split(",").length;
        for (String row : comparison.subList(1, comparison.size())) {
            assertEquals(columns, row.split(",").length, row);
        }
        assertTrue(comparison.get(1).startsWith("balanced,1.0,1,Round Robin,"));
    }

    @Test
    @DisplayName("The balance weight sweep has a row per weight, and weight 0 measures exactly like Best Fit")
    void balanceWeightSweep(@TempDir Path directory) throws IOException {
        Experiments.run(directory, new double[] {1.0}, 1);

        List<String> sweep = Files.readAllLines(directory.resolve("balance-weight.csv"));
        assertEquals(1 + 2 * Experiments.BALANCE_WEIGHTS.length, sweep.size());

        List<String> comparison = Files.readAllLines(directory.resolve("comparison.csv"));
        for (String mix : new String[] {"balanced", "skewed"}) {
            String bestFit = measurementsOf(comparison, mix + ",1.0,1,Best Fit,");
            String unweighted = measurementsOf(sweep, mix + ",1.0,1,0.0,");
            assertEquals(bestFit, unweighted);
        }
    }

    @Test
    @DisplayName("The reference trace has a row per algorithm, request and host, and one chosen host per placement")
    void referenceTrace(@TempDir Path directory) throws IOException {
        Experiments.run(directory, new double[] {1.0}, 1);

        List<String> trace = Files.readAllLines(directory.resolve("reference-trace.csv"));
        assertEquals(1 + 4 * 4 * 3, trace.size());
        assertTrue(trace.contains("Best Fit,1,R1,2,4,10,H3,4,8,30,true,1.666667,0.078567,1.666667,true"));

        long chosen = trace.stream().filter(row -> row.endsWith(",true")).count();
        assertEquals(4 + 3 + 4 + 3, chosen);
    }

    @Test
    @DisplayName("Running again writes exactly the same comparison")
    void comparisonIsReproducible(@TempDir Path first, @TempDir Path second) throws IOException {
        Experiments.run(first, new double[] {1.2}, 1);
        Experiments.run(second, new double[] {1.2}, 1);

        assertEquals(
                Files.readAllLines(first.resolve("comparison.csv")),
                Files.readAllLines(second.resolve("comparison.csv")));
    }

    /** The measurements of the row starting with {@code prefix}, without the prefix. */
    private static String measurementsOf(List<String> rows, String prefix) {
        for (String row : rows) {
            if (row.startsWith(prefix)) {
                return row.substring(prefix.length());
            }
        }
        throw new AssertionError("No row starts with " + prefix);
    }
}
