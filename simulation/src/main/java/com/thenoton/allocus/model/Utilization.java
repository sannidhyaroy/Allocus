// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.model;

import java.util.LinkedHashMap;
import java.util.Map;

/** How much of each host, and of the datacenter as a whole, a placement uses. */
public final class Utilization {
    private final Map<String, Resources> capacityByHost = new LinkedHashMap<>();
    private final Map<String, Resources> usedByHost = new LinkedHashMap<>();
    private final Resources requested;
    private final int placed;
    private final int rejected;

    public Utilization(Scenario scenario, Placement placement) {
        for (HostSpec host : scenario.hosts()) {
            capacityByHost.put(host.name(), host.capacity());
            usedByHost.put(host.name(), new Resources(0, 0, 0));
        }
        Resources requestedTotal = new Resources(0, 0, 0);
        int placedCount = 0;
        for (VmRequest request : scenario.requests()) {
            requestedTotal = requestedTotal.plus(request.demand());
            String host = placement.hostOf(request.name());
            if (host != null) {
                usedByHost.put(host, usedByHost.get(host).plus(request.demand()));
                placedCount++;
            }
        }
        this.requested = requestedTotal;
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
        Resources capacity = new Resources(0, 0, 0);
        for (Resources hostCapacity : capacityByHost.values()) {
            capacity = capacity.plus(hostCapacity);
        }
        return new Usage(placedDemand(), capacity);
    }

    /**
     * The share of the requested cores, memory and bandwidth that was placed. Unlike counting requests, rejecting an
     * eight-core request weighs more here than rejecting a one-core one.
     */
    public Usage acceptedDemand() {
        return new Usage(placedDemand(), requested);
    }

    /**
     * How unevenly the work is spread: the standard deviation of the hosts' average utilization, idle hosts included. 0
     * means every host is equally busy.
     */
    public double loadImbalance() {
        double sum = 0;
        double sumOfSquares = 0;
        for (String host : capacityByHost.keySet()) {
            double average = ofHost(host).average();
            sum += average;
            sumOfSquares += average * average;
        }
        double mean = sum / capacityByHost.size();
        return Math.sqrt(Math.max(0, sumOfSquares / capacityByHost.size() - mean * mean));
    }

    private Resources placedDemand() {
        Resources used = new Resources(0, 0, 0);
        for (Resources hostUsed : usedByHost.values()) {
            used = used.plus(hostUsed);
        }
        return used;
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
