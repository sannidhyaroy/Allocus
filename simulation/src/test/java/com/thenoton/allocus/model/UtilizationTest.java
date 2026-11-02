// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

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

    private static Placement placement(String r1, String r2, String r3, String r4) {
        Map<String, String> hostByRequest = new LinkedHashMap<>();
        hostByRequest.put("R1", r1);
        hostByRequest.put("R2", r2);
        hostByRequest.put("R3", r3);
        hostByRequest.put("R4", r4);
        return new Placement(hostByRequest);
    }
}
