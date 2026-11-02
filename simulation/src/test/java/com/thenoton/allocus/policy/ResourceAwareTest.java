// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.policy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.thenoton.allocus.cloudsim.CloudSimFactory;
import com.thenoton.allocus.cloudsim.Simulation;
import com.thenoton.allocus.model.HostSpec;
import com.thenoton.allocus.model.Placement;
import com.thenoton.allocus.model.Resources;
import com.thenoton.allocus.model.Scenario;
import com.thenoton.allocus.model.VmRequest;
import java.util.Arrays;
import java.util.Collections;
import org.cloudbus.cloudsim.Host;
import org.cloudbus.cloudsim.Vm;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ResourceAwareTest {

    @Test
    @DisplayName("Reference scenario: R2 goes to H1 to keep H2 even, which leaves no host with six cores for R4")
    void referenceScenario() {
        Placement placement = Simulation.run(Scenario.reference(), ResourceAware::new);

        assertEquals("H3", placement.hostOf("R1"));
        assertEquals("H1", placement.hostOf("R2"));
        assertEquals("H2", placement.hostOf("R3"));
        assertTrue(placement.isRejected("R4"));
    }

    @Test
    @DisplayName("A host left evenly used beats a slightly tighter one left lopsided, which Best Fit would pick")
    void prefersBalancedOverLopsided() {
        Scenario scenario = new Scenario(
                Arrays.asList(
                        new HostSpec("lopsided", new Resources(2, 4, 100)),
                        new HostSpec("even", new Resources(4, 4, 20))),
                Collections.singletonList(new VmRequest("R", new Resources(2, 2, 10))));

        assertEquals("lopsided", Simulation.run(scenario, BestFit::new).hostOf("R"));
        assertEquals("even", Simulation.run(scenario, ResourceAware::new).hostOf("R"));
    }

    @Test
    @DisplayName("With no balance penalty it places exactly like Best Fit")
    void zeroWeightIsBestFit() {
        Placement bestFit = Simulation.run(Scenario.reference(), BestFit::new);
        Placement unweighted = Simulation.run(Scenario.reference(), hosts -> new ResourceAware(hosts, 0));

        assertEquals(bestFit.toString(), unweighted.toString());
    }

    @Test
    @DisplayName("Imbalance is the standard deviation of core, memory and bandwidth use after placement")
    void imbalanceIsTheSpreadOfUtilization() {
        Host host = CloudSimFactory.host(0, new HostSpec("H", new Resources(4, 4, 20)));
        Vm even = CloudSimFactory.vm(0, 1, new VmRequest("even", new Resources(2, 2, 10)));
        Vm lopsided = CloudSimFactory.vm(1, 1, new VmRequest("lopsided", new Resources(4, 0, 0)));

        assertEquals(0.0, ResourceAware.imbalanceAfter(even, host), 1e-9);
        assertEquals(Math.sqrt(2.0 / 9), ResourceAware.imbalanceAfter(lopsided, host), 1e-9);
    }
}
