// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.policy;

import com.thenoton.allocus.cloudsim.FreeCapacity;
import java.util.List;
import org.cloudbus.cloudsim.Host;
import org.cloudbus.cloudsim.Vm;

/**
 * Places each request on the host it would leave with the least spare capacity, so hosts fill up before emptier ones are
 * used. Ties go to the earlier host.
 */
public final class BestFit extends AllocationPolicy {

    public BestFit(List<? extends Host> hosts) {
        super(hosts);
    }

    @Override
    protected Host selectHost(Vm vm, List<Host> candidates) {
        Host best = null;
        double leastSpare = Double.POSITIVE_INFINITY;
        for (Host host : candidates) {
            double spare = spareAfter(vm, host);
            if (spare < leastSpare) {
                best = host;
                leastSpare = spare;
            }
        }
        return best;
    }

    /**
     * What the host would have left of each resource after taking the VM, as fractions of its capacity, added up.
     * Fractions keep one resource's units, such as Mbps, from outweighing the others.
     */
    static double spareAfter(Vm vm, Host host) {
        return (FreeCapacity.cores(host) - vm.getNumberOfPes()) / (double) host.getNumberOfPes()
                + (FreeCapacity.ramMb(host) - vm.getRam()) / (double) host.getRam()
                + (FreeCapacity.bandwidthMbps(host) - vm.getBw()) / (double) host.getBw();
    }
}
