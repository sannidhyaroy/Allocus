// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.policy;

import java.util.List;
import java.util.function.Function;
import org.cloudbus.cloudsim.Host;

/** The four allocation algorithms being compared, traditional ones first. */
public enum Algorithm {
    ROUND_ROBIN("Round Robin", RoundRobin::new),
    FIRST_FIT("First Fit", FirstFit::new),
    BEST_FIT("Best Fit", BestFit::new),
    RESOURCE_AWARE("Resource-aware", ResourceAware::new);

    private final String displayName;
    private final Function<List<Host>, AllocationPolicy> factory;

    Algorithm(String displayName, Function<List<Host>, AllocationPolicy> factory) {
        this.displayName = displayName;
        this.factory = factory;
    }

    public String displayName() {
        return displayName;
    }

    /** Builds the algorithm's policy for a datacenter's hosts. */
    public Function<List<Host>, AllocationPolicy> factory() {
        return factory;
    }
}
