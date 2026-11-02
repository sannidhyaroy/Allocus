// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ScenarioTest {

    @Test
    @DisplayName("The reference scenario holds its four requests in arrival order")
    void referenceScenarioHoldsItsRequestsInOrder() {
        List<VmRequest> requests = Scenario.reference().requests();

        assertEquals(4, requests.size());
        assertRequest(requests.get(0), "R1", 2, 4, 10);
        assertRequest(requests.get(1), "R2", 4, 2, 20);
        assertRequest(requests.get(2), "R3", 1, 8, 5);
        assertRequest(requests.get(3), "R4", 6, 4, 30);
    }

    @Test
    @DisplayName("Negative resources are rejected")
    void negativeResourcesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Resources(-1, 4, 10));
    }

    private static void assertRequest(VmRequest request, String name, int cores, int ramGb, int bandwidthMbps) {
        assertEquals(name, request.name());
        assertEquals(cores, request.demand().cores());
        assertEquals(ramGb, request.demand().ramGb());
        assertEquals(bandwidthMbps, request.demand().bandwidthMbps());
    }
}
