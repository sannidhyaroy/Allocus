// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.experiment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.thenoton.allocus.experiment.WorkloadGenerator.Mix;
import com.thenoton.allocus.model.HostSpec;
import com.thenoton.allocus.model.Scenario;
import com.thenoton.allocus.model.VmRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WorkloadGeneratorTest {

    @Test
    @DisplayName("The same seed gives the same scenario, and another seed a different one")
    void seedDecidesTheScenario() {
        assertEquals(
                describe(WorkloadGenerator.generate(20, 1.0, Mix.SKEWED, 7)),
                describe(WorkloadGenerator.generate(20, 1.0, Mix.SKEWED, 7)));
        assertNotEquals(
                describe(WorkloadGenerator.generate(20, 1.0, Mix.SKEWED, 7)),
                describe(WorkloadGenerator.generate(20, 1.0, Mix.SKEWED, 8)));
    }

    @Test
    @DisplayName("Requests are drawn until the requested cores reach the load")
    void requestsReachTheLoad() {
        Scenario scenario = WorkloadGenerator.generate(20, 1.2, Mix.BALANCED, 1);
        int hostCores = 0;
        for (HostSpec host : scenario.hosts()) {
            hostCores += host.capacity().cores();
        }
        int requestedCores = 0;
        for (VmRequest request : scenario.requests()) {
            requestedCores += request.demand().cores();
        }

        assertEquals(20, scenario.hosts().size());
        assertTrue(requestedCores >= 1.2 * hostCores);
        int lastRequest =
                scenario.requests().get(scenario.requests().size() - 1).demand().cores();
        assertTrue(requestedCores - lastRequest < 1.2 * hostCores);
    }

    @Test
    @DisplayName("A balanced workload only uses the reference request shapes")
    void balancedUsesOnlyItsShapes() {
        String balancedShapes = Mix.BALANCED.shapes().toString();
        for (VmRequest request :
                WorkloadGenerator.generate(20, 1.0, Mix.BALANCED, 3).requests()) {
            assertTrue(balancedShapes.contains(request.demand().toString()));
        }
    }

    private static String describe(Scenario scenario) {
        return scenario.hosts() + " " + scenario.requests();
    }
}
