// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.model;

import java.util.LinkedHashMap;
import java.util.Map;

/** How much of each host, and of the datacenter as a whole, a placement uses. */
public final class Utilization {
    private final Map<String, Resources> capacityByHost = new LinkedHashMap<>();
    private final Map<String, Resources> usedByHost = new LinkedHashMap<>();
    private final int placed;
    private final int rejected;

    public Utilization(Scenario scenario, Placement placement) {
        for (HostSpec host : scenario.hosts()) {
            capacityByHost.put(host.name(), host.capacity());
            usedByHost.put(host.name(), new Resources(0, 0, 0));
        }
        int placedCount = 0;
        for (VmRequest request : scenario.requests()) {
            String host = placement.hostOf(request.name());
            if (host != null) {
                usedByHost.put(host, usedByHost.get(host).plus(request.demand()));
                placedCount++;
            }
        }
        this.placed = placedCount;
        this.rejected = scenario.requests().size() - placedCount;
    }

    /** What the host's placed requests use, in cores, GB and Mbps. */
    public Resources usedBy(String host) {
        return usedByHost.get(host);
    }

    public Usage ofHost(String host) {
        return new Usage(usedByHost.get(host), capacityByHost.get(host));
    }

    /** All hosts together: total use over total capacity. */
    public Usage ofDatacenter() {
        Resources used = new Resources(0, 0, 0);
        Resources capacity = new Resources(0, 0, 0);
        for (String host : capacityByHost.keySet()) {
            used = used.plus(usedByHost.get(host));
            capacity = capacity.plus(capacityByHost.get(host));
        }
        return new Usage(used, capacity);
    }

    /** Hosts running at least one request. */
    public int activeHosts() {
        int active = 0;
        for (Resources used : usedByHost.values()) {
            if (used.cores() > 0 || used.ramGb() > 0 || used.bandwidthMbps() > 0) {
                active++;
            }
        }
        return active;
    }

    public int placed() {
        return placed;
    }

    public int rejected() {
        return rejected;
    }
}
