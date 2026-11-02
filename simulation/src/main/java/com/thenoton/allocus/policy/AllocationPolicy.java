// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.policy;

import com.thenoton.allocus.cloudsim.FreeCapacity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.cloudbus.cloudsim.Host;
import org.cloudbus.cloudsim.Vm;
import org.cloudbus.cloudsim.VmAllocationPolicy;

/**
 * The part every allocation algorithm shares: finding the hosts a VM fits on, creating it there and remembering where it
 * went. An algorithm only decides which of those hosts to use.
 */
public abstract class AllocationPolicy extends VmAllocationPolicy {
    private final Map<String, Host> hostOfVm = new HashMap<>();
    private final Map<String, Host> placements = new HashMap<>();
    private long decisionNanos;

    protected AllocationPolicy(List<? extends Host> hosts) {
        super(hosts);
    }

    /**
     * Picks the host for a VM.
     *
     * @param candidates the hosts the VM fits on, in the order the hosts were given; never empty
     * @return one of the candidates, or {@code null} to reject the VM
     */
    protected abstract Host selectHost(Vm vm, List<Host> candidates);

    @Override
    public boolean allocateHostForVm(Vm vm) {
        long start = System.nanoTime();
        Host chosen = decide(vm);
        decisionNanos += System.nanoTime() - start;
        return chosen != null && allocateHostForVm(vm, chosen);
    }

    private Host decide(Vm vm) {
        List<Host> candidates = new ArrayList<>();
        for (Host host : this.<Host>getHostList()) {
            if (FreeCapacity.fits(vm, host)) {
                candidates.add(host);
            }
        }
        return candidates.isEmpty() ? null : selectHost(vm, candidates);
    }

    /** Time spent finding candidates and choosing among them, summed over every VM; creating VMs isn't included. */
    public long decisionNanos() {
        return decisionNanos;
    }

    @Override
    public boolean allocateHostForVm(Vm vm, Host host) {
        if (!host.vmCreate(vm)) {
            return false;
        }
        hostOfVm.put(vm.getUid(), host);
        placements.put(vm.getUid(), host);
        return true;
    }

    /**
     * The host a VM was placed on, or {@code null} if it was rejected. Unlike {@link #getHost(Vm)}, this survives the
     * VM being released, as CloudSim's broker releases every VM when a simulation ends.
     */
    public Host placementOf(Vm vm) {
        return placements.get(vm.getUid());
    }

    /** Placements are final: VMs are never migrated. */
    @Override
    public List<Map<String, Object>> optimizeAllocation(List<? extends Vm> vmList) {
        return null;
    }

    @Override
    public void deallocateHostForVm(Vm vm) {
        Host host = hostOfVm.remove(vm.getUid());
        if (host != null) {
            host.vmDestroy(vm);
        }
    }

    @Override
    public Host getHost(Vm vm) {
        return hostOfVm.get(vm.getUid());
    }

    @Override
    public Host getHost(int vmId, int userId) {
        return hostOfVm.get(Vm.getUid(userId, vmId));
    }
}
