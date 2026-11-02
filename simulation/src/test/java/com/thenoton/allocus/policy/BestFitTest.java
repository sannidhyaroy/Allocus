// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.policy;

import static org.junit.jupiter.api.Assertions.assertEquals;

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

class BestFitTest {

    @Test
    @DisplayName("Reference scenario: R1 to H3, R2 and R3 to H2, which leaves H1 free for R4")
    void referenceScenario() {
        Placement placement = Simulation.run(Scenario.reference(), BestFit::new);

        assertEquals("H3", placement.hostOf("R1"));
        assertEquals("H2", placement.hostOf("R2"));
        assertEquals("H2", placement.hostOf("R3"));
        assertEquals("H1", placement.hostOf("R4"));
    }

    @Test
    @DisplayName("The host left with the least spare capacity wins, wherever it is in the order")
    void prefersTheSnuggestHost() {
        Scenario scenario = new Scenario(
                Arrays.asList(
                        new HostSpec("big", new Resources(16, 32, 100)), new HostSpec("snug", new Resources(2, 4, 10))),
                Collections.singletonList(new VmRequest("R", new Resources(2, 4, 10))));

        assertEquals("snug", Simulation.run(scenario, BestFit::new).hostOf("R"));
    }

    @Test
    @DisplayName("Spare capacity adds up each resource's leftover as a fraction of the host")
    void spareCapacityIsAFractionPerResource() {
        Host host = CloudSimFactory.host(0, new HostSpec("H1", new Resources(8, 8, 40)));
        Vm vm = CloudSimFactory.vm(0, 1, new VmRequest("R1", new Resources(2, 4, 10)));

        assertEquals(6.0 / 8 + 4.0 / 8 + 30.0 / 40, BestFit.spareAfter(vm, host), 1e-9);
    }
}
