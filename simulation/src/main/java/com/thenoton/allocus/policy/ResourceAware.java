// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.policy;

import com.thenoton.allocus.cloudsim.FreeCapacity;
import java.util.List;
import org.cloudbus.cloudsim.Host;
import org.cloudbus.cloudsim.Vm;

/**
 * Best Fit that avoids leaving hosts lopsided. A host with its memory full but cores idle can't use those cores for
 * anything, so each candidate is scored by its spare capacity after placement (as in {@link BestFit}) plus a penalty for
 * how unevenly its cores, memory and bandwidth would be used. The lowest score wins; ties go to the earlier host.
 */
public final class ResourceAware extends AllocationPolicy {
    /** A starting point; the experiments compare other weights, and 0 turns this into Best Fit. */
    public static final double DEFAULT_BALANCE_WEIGHT = 3.0;

    private final double balanceWeight;

    public ResourceAware(List<? extends Host> hosts) {
        this(hosts, DEFAULT_BALANCE_WEIGHT);
    }

    public ResourceAware(List<? extends Host> hosts, double balanceWeight) {
        super(hosts);
        this.balanceWeight = balanceWeight;
    }

    @Override
    protected Host selectHost(Vm vm, List<Host> candidates) {
        Host best = null;
        double lowestScore = Double.POSITIVE_INFINITY;
        for (Host host : candidates) {
            double score = BestFit.spareAfter(vm, host) + balanceWeight * imbalanceAfter(vm, host);
            if (score < lowestScore) {
                best = host;
                lowestScore = score;
            }
        }
        return best;
    }

    /** The standard deviation of the host's core, memory and bandwidth utilization after taking the VM. */
    static double imbalanceAfter(Vm vm, Host host) {
        double cores = 1 - (FreeCapacity.cores(host) - vm.getNumberOfPes()) / (double) host.getNumberOfPes();
        double ram = 1 - (FreeCapacity.ramMb(host) - vm.getRam()) / (double) host.getRam();
        double bandwidth = 1 - (FreeCapacity.bandwidthMbps(host) - vm.getBw()) / (double) host.getBw();
        double mean = (cores + ram + bandwidth) / 3;
        double variance = ((cores - mean) * (cores - mean)
                        + (ram - mean) * (ram - mean)
                        + (bandwidth - mean) * (bandwidth - mean))
                / 3;
        return Math.sqrt(variance);
    }
}
