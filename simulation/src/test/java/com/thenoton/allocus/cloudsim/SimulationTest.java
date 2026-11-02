// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.cloudsim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.thenoton.allocus.model.Placement;
import com.thenoton.allocus.model.Scenario;
import com.thenoton.allocus.policy.AllocationPolicy;
import java.util.Arrays;
import java.util.List;
import org.cloudbus.cloudsim.Host;
import org.cloudbus.cloudsim.Vm;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SimulationTest {

    @Test
    @DisplayName("Requests are placed in arrival order, and one that fits nowhere is rejected")
    void placesRequestsInArrivalOrder() {
        Placement placement = Simulation.run(Scenario.reference(), FirstCandidate::new);

        assertEquals(Arrays.asList("R1", "R2", "R3", "R4"), placement.requests());
        assertEquals("H1", placement.hostOf("R1"));
        assertEquals("H1", placement.hostOf("R2"));
        assertEquals("H2", placement.hostOf("R3"));
        assertTrue(placement.isRejected("R4"));
    }

    @Test
    @DisplayName("The time the algorithm spent deciding is measured")
    void measuresDecisionTime() {
        assertTrue(Simulation.run(Scenario.reference(), FirstCandidate::new).decisionNanos() > 0);
    }

    @Test
    @DisplayName("Each run starts from a fresh datacenter")
    void runsAreIndependent() {
        Placement first = Simulation.run(Scenario.reference(), FirstCandidate::new);
        Placement second = Simulation.run(Scenario.reference(), FirstCandidate::new);

        assertEquals(first.toString(), second.toString());
    }

    private static final class FirstCandidate extends AllocationPolicy {
        FirstCandidate(List<Host> hosts) {
            super(hosts);
        }

        @Override
        protected Host selectHost(Vm vm, List<Host> candidates) {
            return candidates.get(0);
        }
    }
}
