// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.policy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.thenoton.allocus.cloudsim.Simulation;
import com.thenoton.allocus.model.HostSpec;
import com.thenoton.allocus.model.Placement;
import com.thenoton.allocus.model.Resources;
import com.thenoton.allocus.model.Scenario;
import com.thenoton.allocus.model.VmRequest;
import java.util.Arrays;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RoundRobinTest {

    @Test
    @DisplayName("Reference scenario: R1 to R3 go to H1, H2 and H3 in turn, and R4 fits exactly into what H1 has left")
    void referenceScenario() {
        Placement placement = Simulation.run(Scenario.reference(), RoundRobin::new);

        assertEquals("H1", placement.hostOf("R1"));
        assertEquals("H2", placement.hostOf("R2"));
        assertEquals("H3", placement.hostOf("R3"));
        assertEquals("H1", placement.hostOf("R4"));
    }

    @Test
    @DisplayName("Hosts take turns and the turn wraps around")
    void hostsTakeTurns() {
        Scenario scenario = new Scenario(
                Arrays.asList(host("A", 4), host("B", 4), host("C", 4)),
                Arrays.asList(request("R1"), request("R2"), request("R3"), request("R4")));
        Placement placement = Simulation.run(scenario, RoundRobin::new);

        assertEquals("A", placement.hostOf("R1"));
        assertEquals("B", placement.hostOf("R2"));
        assertEquals("C", placement.hostOf("R3"));
        assertEquals("A", placement.hostOf("R4"));
    }

    @Test
    @DisplayName("A host without room is skipped, and the turn continues after the host that was used")
    void skipsAHostWithoutRoom() {
        Scenario scenario = new Scenario(
                Arrays.asList(host("A", 4), host("B", 0), host("C", 4)),
                Arrays.asList(request("R1"), request("R2"), request("R3")));
        Placement placement = Simulation.run(scenario, RoundRobin::new);

        assertEquals("A", placement.hostOf("R1"));
        assertEquals("C", placement.hostOf("R2"));
        assertEquals("A", placement.hostOf("R3"));
    }

    private static HostSpec host(String name, int cores) {
        return new HostSpec(name, new Resources(cores, 8, 40));
    }

    private static VmRequest request(String name) {
        return new VmRequest(name, new Resources(1, 1, 1));
    }
}
