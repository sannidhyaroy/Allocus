// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class UtilizationTest {
    private static final double EXACT = 1e-9;

    @Test
    @DisplayName("All four placed: the datacenter uses 13 of 18 cores, 18 of 26 GB and 65 of 110 Mbps")
    void everythingPlaced() {
        Utilization utilization = new Utilization(Scenario.reference(), placement("H3", "H2", "H2", "H1"));

        Usage datacenter = utilization.ofDatacenter();
        assertEquals(13.0 / 18, datacenter.cores(), EXACT);
        assertEquals(18.0 / 26, datacenter.ram(), EXACT);
        assertEquals(65.0 / 110, datacenter.bandwidth(), EXACT);
        assertEquals(4, utilization.placed());
        assertEquals(0, utilization.rejected());
        assertEquals(3, utilization.activeHosts());
    }

    @Test
    @DisplayName("A host's use is what its requests need over what it has: H2 with R2 and R3")
    void perHost() {
        Utilization utilization = new Utilization(Scenario.reference(), placement("H3", "H2", "H2", "H1"));

        Usage h2 = utilization.ofHost("H2");
        assertEquals(5.0 / 6, h2.cores(), EXACT);
        assertEquals(1.0, h2.ram(), EXACT);
        assertEquals(25.0 / 40, h2.bandwidth(), EXACT);
    }

    @Test
    @DisplayName("A rejected request uses nothing, and an empty host isn't active")
    void rejectedRequestUsesNothing() {
        Utilization utilization = new Utilization(Scenario.reference(), placement("H1", "H1", "H2", null));

        Usage datacenter = utilization.ofDatacenter();
        assertEquals(7.0 / 18, datacenter.cores(), EXACT);
        assertEquals(14.0 / 26, datacenter.ram(), EXACT);
        assertEquals(35.0 / 110, datacenter.bandwidth(), EXACT);
        assertEquals(1, utilization.rejected());
        assertEquals(2, utilization.activeHosts());
    }

    @Test
    @DisplayName("Accepted demand is the share of requested cores, memory and bandwidth that was placed")
    void acceptedDemand() {
        Utilization utilization = new Utilization(Scenario.reference(), placement("H1", "H1", "H2", null));

        Usage accepted = utilization.acceptedDemand();
        assertEquals(7.0 / 13, accepted.cores(), EXACT);
        assertEquals(14.0 / 18, accepted.ram(), EXACT);
        assertEquals(35.0 / 65, accepted.bandwidth(), EXACT);
    }

    @Test
    @DisplayName("Load imbalance is the standard deviation of the hosts' average utilization")
    void loadImbalance() {
        Utilization utilization = new Utilization(Scenario.reference(), placement("H3", "H2", "H2", "H1"));
        double h1 = (6.0 / 8 + 4.0 / 8 + 30.0 / 40) / 3;
        double h2 = (5.0 / 6 + 10.0 / 10 + 25.0 / 40) / 3;
        double h3 = (2.0 / 4 + 4.0 / 8 + 10.0 / 30) / 3;
        double mean = (h1 + h2 + h3) / 3;
        double expected =
                Math.sqrt(((h1 - mean) * (h1 - mean) + (h2 - mean) * (h2 - mean) + (h3 - mean) * (h3 - mean)) / 3);

        assertEquals(expected, utilization.loadImbalance(), EXACT);
    }

    @Test
    @DisplayName("Equally busy hosts have no load imbalance")
    void noImbalanceWhenEquallyBusy() {
        Scenario twins = new Scenario(
                Arrays.asList(new HostSpec("A", new Resources(4, 4, 10)), new HostSpec("B", new Resources(4, 4, 10))),
                Arrays.asList(
                        new VmRequest("R1", new Resources(2, 2, 5)), new VmRequest("R2", new Resources(2, 2, 5))));
        Map<String, String> hostByRequest = new LinkedHashMap<>();
        hostByRequest.put("R1", "A");
        hostByRequest.put("R2", "B");

        assertEquals(0.0, new Utilization(twins, new Placement(hostByRequest)).loadImbalance(), EXACT);
    }

    private static Placement placement(String r1, String r2, String r3, String r4) {
        Map<String, String> hostByRequest = new LinkedHashMap<>();
        hostByRequest.put("R1", r1);
        hostByRequest.put("R2", r2);
        hostByRequest.put("R3", r3);
        hostByRequest.put("R4", r4);
        return new Placement(hostByRequest);
    }
}
