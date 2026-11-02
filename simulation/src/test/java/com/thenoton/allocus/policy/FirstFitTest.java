// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.policy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.thenoton.allocus.cloudsim.Simulation;
import com.thenoton.allocus.model.HostSpec;
import com.thenoton.allocus.model.Placement;
import com.thenoton.allocus.model.Resources;
import com.thenoton.allocus.model.Scenario;
import com.thenoton.allocus.model.VmRequest;
import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FirstFitTest {

    @Test
    @DisplayName("Reference scenario: R1 and R2 fill H1, R3 goes to H2, and no host has six cores left for R4")
    void referenceScenario() {
        Placement placement = Simulation.run(Scenario.reference(), FirstFit::new);

        assertEquals("H1", placement.hostOf("R1"));
        assertEquals("H1", placement.hostOf("R2"));
        assertEquals("H2", placement.hostOf("R3"));
        assertTrue(placement.isRejected("R4"));
    }

    @Test
    @DisplayName("The first host with room wins, even when a later one would fit more snugly")
    void ignoresBetterFitsFurtherAlong() {
        Scenario scenario = new Scenario(
                Arrays.asList(
                        new HostSpec("big", new Resources(16, 32, 100)), new HostSpec("snug", new Resources(2, 4, 10))),
                Collections.singletonList(new VmRequest("R", new Resources(2, 4, 10))));

        assertEquals("big", Simulation.run(scenario, FirstFit::new).hostOf("R"));
    }
}
