// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.cloudsim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.thenoton.allocus.model.Decision;
import com.thenoton.allocus.model.HostOption;
import com.thenoton.allocus.model.Placement;
import com.thenoton.allocus.model.Scenario;
import com.thenoton.allocus.policy.Algorithm;
import com.thenoton.allocus.policy.BestFit;
import com.thenoton.allocus.policy.FirstFit;
import com.thenoton.allocus.policy.ResourceAware;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DecisionTraceTest {
    private static final double CLOSE = 1e-9;

    @Test
    @DisplayName("Best Fit's first decision: H3 would be left with the least spare capacity")
    void bestFitFirstDecision() {
        Decision r1 =
                Simulation.trace(Scenario.reference(), BestFit::new).decisions().get(0);

        assertEquals("R1", r1.request());
        assertEquals("H3", r1.chosen());
        List<HostOption> options = r1.options();
        assertEquals(6.0 / 8 + 4.0 / 8 + 30.0 / 40, options.get(0).spare(), CLOSE);
        assertEquals(4.0 / 6 + 6.0 / 10 + 30.0 / 40, options.get(1).spare(), CLOSE);
        assertEquals(2.0 / 4 + 4.0 / 8 + 20.0 / 30, options.get(2).spare(), CLOSE);
        for (HostOption option : options) {
            assertEquals(option.spare(), option.score(), CLOSE);
        }
    }

    @Test
    @DisplayName("Resource-aware sends R2 to H1, which scores lower than H2 once imbalance counts, and H3 has no room")
    void resourceAwareSecondDecision() {
        Decision r2 = Simulation.trace(Scenario.reference(), ResourceAware::new)
                .decisions()
                .get(1);

        assertEquals("H1", r2.chosen());
        HostOption h1 = r2.options().get(0);
        HostOption h2 = r2.options().get(1);
        HostOption h3 = r2.options().get(2);
        assertTrue(h1.score() < h2.score());
        assertEquals(h1.spare() + ResourceAware.DEFAULT_BALANCE_WEIGHT * h1.imbalance(), h1.score(), CLOSE);
        assertFalse(h3.fits());
        assertNull(h3.score());
        assertEquals(2, h3.free().cores());
    }

    @Test
    @DisplayName("First Fit's last decision: no host has six cores left, so R4 is rejected and nothing is scored")
    void firstFitRejectsR4() {
        Decision r4 = Simulation.trace(Scenario.reference(), FirstFit::new)
                .decisions()
                .get(3);

        assertEquals("R4", r4.request());
        assertNull(r4.chosen());
        for (HostOption option : r4.options()) {
            assertFalse(option.fits());
            assertNull(option.score());
        }
        assertEquals(2, r4.options().get(0).free().cores());
    }

    @Test
    @DisplayName("Recording decisions doesn't change any placement, and a plain run records none")
    void recordingChangesNothing() {
        for (Algorithm algorithm : Algorithm.values()) {
            Placement traced = Simulation.trace(Scenario.reference(), algorithm.factory());
            Placement plain = Simulation.run(Scenario.reference(), algorithm.factory());

            assertEquals(plain.toString(), traced.toString(), algorithm.displayName());
            assertEquals(4, traced.decisions().size());
            assertTrue(plain.decisions().isEmpty());
        }
    }
}
