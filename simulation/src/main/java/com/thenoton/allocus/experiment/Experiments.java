// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.experiment;

import com.thenoton.allocus.cloudsim.Simulation;
import com.thenoton.allocus.experiment.WorkloadGenerator.Mix;
import com.thenoton.allocus.model.Decision;
import com.thenoton.allocus.model.HostOption;
import com.thenoton.allocus.model.Placement;
import com.thenoton.allocus.model.Resources;
import com.thenoton.allocus.model.Scenario;
import com.thenoton.allocus.model.Usage;
import com.thenoton.allocus.model.Utilization;
import com.thenoton.allocus.policy.Algorithm;
import com.thenoton.allocus.policy.ResourceAware;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;

/**
 * Runs every algorithm on generated workloads and writes the results as CSV. A seed draws the same hosts at every load
 * and mix, so the algorithms are always compared on the same hardware.
 */
public final class Experiments {
    static final int HOSTS = 20;
    static final double[] LOADS = {0.6, 0.8, 1.0, 1.2, 1.4};
    static final int SEEDS = 30;

    /** Weights for the resource-aware balance penalty; 0 places exactly like Best Fit. */
    static final double[] BALANCE_WEIGHTS = {0, 0.5, 1, 2, 3, 5, 8};

    private static final String MEASUREMENT_COLUMNS = "requests,placed,rejected,"
            + "accepted_cores,accepted_ram,accepted_bandwidth,"
            + "utilization_cores,utilization_ram,utilization_bandwidth,utilization_average,"
            + "active_hosts,load_imbalance";

    private Experiments() {}

    /** @param args the directory to write the CSV files into */
    public static void main(String[] args) throws IOException {
        Path directory = Paths.get(args.length > 0 ? args[0] : "results")
                .toAbsolutePath()
                .normalize();
        run(directory, LOADS, SEEDS);
        System.out.println(
                "Wrote comparison.csv, decision-time.csv, balance-weight.csv and reference-trace.csv to " + directory);
    }

    static void run(Path directory, double[] loads, int seeds) throws IOException {
        Files.createDirectories(directory);
        writeReferenceTrace(directory.resolve("reference-trace.csv"));
        try (PrintWriter comparison = writer(directory.resolve("comparison.csv"));
                PrintWriter decisionTime = writer(directory.resolve("decision-time.csv"));
                PrintWriter balanceWeight = writer(directory.resolve("balance-weight.csv"))) {
            comparison.println("mix,load,seed,algorithm," + MEASUREMENT_COLUMNS);
            decisionTime.println("mix,load,seed,algorithm,requests,decision_microseconds");
            balanceWeight.println("mix,load,seed,balance_weight," + MEASUREMENT_COLUMNS);

            for (Mix mix : Mix.values()) {
                for (double load : loads) {
                    for (int seed = 1; seed <= seeds; seed++) {
                        Scenario scenario = WorkloadGenerator.generate(HOSTS, load, mix, seed);
                        for (Algorithm algorithm : Algorithm.values()) {
                            Placement placement = Simulation.run(scenario, algorithm.factory());
                            Utilization utilization = new Utilization(scenario, placement);
                            String key = String.format(
                                    Locale.ROOT,
                                    "%s,%.1f,%d,%s,%d",
                                    mix.name().toLowerCase(Locale.ROOT),
                                    load,
                                    seed,
                                    algorithm.displayName(),
                                    scenario.requests().size());
                            comparison.println(key + "," + measurements(utilization));
                            decisionTime.println(
                                    String.format(Locale.ROOT, "%s,%.1f", key, placement.decisionNanos() / 1_000.0));
                        }
                        for (double weight : BALANCE_WEIGHTS) {
                            Placement placement = Simulation.run(scenario, hosts -> new ResourceAware(hosts, weight));
                            balanceWeight.println(String.format(
                                    Locale.ROOT,
                                    "%s,%.1f,%d,%.1f,%d,%s",
                                    mix.name().toLowerCase(Locale.ROOT),
                                    load,
                                    seed,
                                    weight,
                                    scenario.requests().size(),
                                    measurements(new Utilization(scenario, placement))));
                        }
                    }
                }
            }
        }
    }

    /** Every decision on the reference scenario: one row per algorithm, request and host, empty where nothing applies. */
    private static void writeReferenceTrace(Path file) throws IOException {
        try (PrintWriter trace = writer(file)) {
            trace.println("algorithm,step,request,request_cores,request_ram,request_bandwidth,"
                    + "host,free_cores,free_ram,free_bandwidth,fits,spare,imbalance,score,chosen");
            Scenario scenario = Scenario.reference();
            for (Algorithm algorithm : Algorithm.values()) {
                List<Decision> decisions =
                        Simulation.trace(scenario, algorithm.factory()).decisions();
                for (int step = 0; step < decisions.size(); step++) {
                    Decision decision = decisions.get(step);
                    Resources demand = scenario.requests().get(step).demand();
                    for (HostOption option : decision.options()) {
                        trace.println(String.format(
                                Locale.ROOT,
                                "%s,%d,%s,%d,%d,%d,%s,%d,%d,%d,%b,%s,%s,%s,%b",
                                algorithm.displayName(),
                                step + 1,
                                decision.request(),
                                demand.cores(),
                                demand.ramGb(),
                                demand.bandwidthMbps(),
                                option.host(),
                                option.free().cores(),
                                option.free().ramGb(),
                                option.free().bandwidthMbps(),
                                option.fits(),
                                orEmpty(option.spare()),
                                orEmpty(option.imbalance()),
                                orEmpty(option.score()),
                                option.host().equals(decision.chosen())));
                    }
                }
            }
        }
    }

    private static String orEmpty(Double value) {
        return value == null ? "" : String.format(Locale.ROOT, "%.6f", value);
    }

    private static String measurements(Utilization utilization) {
        Usage accepted = utilization.acceptedDemand();
        Usage datacenter = utilization.ofDatacenter();
        return String.format(
                Locale.ROOT,
                "%d,%d,%.6f,%.6f,%.6f,%.6f,%.6f,%.6f,%.6f,%d,%.6f",
                utilization.placed(),
                utilization.rejected(),
                accepted.cores(),
                accepted.ram(),
                accepted.bandwidth(),
                datacenter.cores(),
                datacenter.ram(),
                datacenter.bandwidth(),
                datacenter.average(),
                utilization.activeHosts(),
                utilization.loadImbalance());
    }

    private static PrintWriter writer(Path file) throws IOException {
        return new PrintWriter(Files.newBufferedWriter(file, StandardCharsets.UTF_8));
    }
}
