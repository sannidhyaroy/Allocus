// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.policy;

import java.util.List;
import org.cloudbus.cloudsim.Host;
import org.cloudbus.cloudsim.Vm;

/**
 * Lets the hosts take turns: each request goes to the first host with room for it, starting from the host after the
 * one the previous request went to and wrapping around.
 */
public final class RoundRobin extends AllocationPolicy {
    private int next = 0;

    public RoundRobin(List<? extends Host> hosts) {
        super(hosts);
    }

    @Override
    protected Host selectHost(Vm vm, List<Host> candidates) {
        List<Host> hosts = getHostList();
        for (int step = 0; step < hosts.size(); step++) {
            int index = (next + step) % hosts.size();
            Host host = hosts.get(index);
            if (candidates.contains(host)) {
                next = (index + 1) % hosts.size();
                return host;
            }
        }
        return null;
    }
}
