// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus;

import com.thenoton.allocus.cloudsim.Simulation;
import com.thenoton.allocus.model.HostSpec;
import com.thenoton.allocus.model.Placement;
import com.thenoton.allocus.model.Scenario;
import com.thenoton.allocus.model.Usage;
import com.thenoton.allocus.model.Utilization;
import com.thenoton.allocus.model.VmRequest;
import com.thenoton.allocus.policy.Algorithm;

/** Runs every algorithm on the reference scenario and prints where each request went and what it uses. */
public final class Main {
    private Main() {}

    public static void main(String[] args) {
        Scenario scenario = Scenario.reference();
        printScenario(scenario);

        System.out.println("Placements and datacenter utilization");
        System.out.printf("%-16s", "Algorithm");
        for (VmRequest request : scenario.requests()) {
            System.out.printf("%-5s", request.name());
        }
        System.out.printf("%8s %8s %8s %10s %8s%n", "Placed", "Cores", "Memory", "Bandwidth", "Hosts");
        for (Algorithm algorithm : Algorithm.values()) {
            Placement placement = Simulation.run(scenario, algorithm.factory());
            Utilization utilization = new Utilization(scenario, placement);
            Usage datacenter = utilization.ofDatacenter();
            System.out.printf("%-16s", algorithm.displayName());
            for (VmRequest request : scenario.requests()) {
                String host = placement.hostOf(request.name());
                System.out.printf("%-5s", host == null ? "-" : host);
            }
            System.out.printf(
                    "%8s %7.1f%% %7.1f%% %9.1f%% %8d%n",
                    utilization.placed() + "/" + scenario.requests().size(),
                    datacenter.cores() * 100,
                    datacenter.ram() * 100,
                    datacenter.bandwidth() * 100,
                    utilization.activeHosts());
        }

        for (Algorithm algorithm : Algorithm.values()) {
            Utilization utilization = new Utilization(scenario, Simulation.run(scenario, algorithm.factory()));
            System.out.println();
            System.out.println(algorithm.displayName() + ": utilization per host");
            for (HostSpec host : scenario.hosts()) {
                System.out.printf("  %-4s %s%n", host.name(), utilization.ofHost(host.name()));
            }
        }
    }

    private static void printScenario(Scenario scenario) {
        System.out.println("Hosts");
        for (HostSpec host : scenario.hosts()) {
            System.out.println("  " + host);
        }
        System.out.println("Requests, in arrival order");
        for (VmRequest request : scenario.requests()) {
            System.out.println("  " + request);
        }
        System.out.println();
    }
}
