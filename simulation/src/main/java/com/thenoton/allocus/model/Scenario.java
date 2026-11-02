// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** A set of hosts and the requests that arrive for them, in arrival order. */
public final class Scenario {
    private final List<HostSpec> hosts;
    private final List<VmRequest> requests;

    public Scenario(List<HostSpec> hosts, List<VmRequest> requests) {
        this.hosts = Collections.unmodifiableList(new ArrayList<>(hosts));
        this.requests = Collections.unmodifiableList(new ArrayList<>(requests));
    }

    /**
     * Four requests of different shapes on a three-host pool. About 70% of the pool's CPU is requested, and each host
     * has a different shape (CPU-rich, memory-rich, small), so which host a request lands on matters.
     */
    public static Scenario reference() {
        return new Scenario(
                Arrays.asList(
                        new HostSpec("H1", new Resources(8, 8, 40)),
                        new HostSpec("H2", new Resources(6, 10, 40)),
                        new HostSpec("H3", new Resources(4, 8, 30))),
                Arrays.asList(
                        new VmRequest("R1", new Resources(2, 4, 10)),
                        new VmRequest("R2", new Resources(4, 2, 20)),
                        new VmRequest("R3", new Resources(1, 8, 5)),
                        new VmRequest("R4", new Resources(6, 4, 30))));
    }

    public List<HostSpec> hosts() {
        return hosts;
    }

    public List<VmRequest> requests() {
        return requests;
    }
}
