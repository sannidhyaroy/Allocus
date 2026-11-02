// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.policy;

import com.thenoton.allocus.cloudsim.CloudSimFactory;
import com.thenoton.allocus.cloudsim.FreeCapacity;
import com.thenoton.allocus.model.Decision;
import com.thenoton.allocus.model.HostOption;
import com.thenoton.allocus.model.Resources;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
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
    private Function<Host, String> hostNames;
    private Function<Vm, String> requestNames;
    private final List<Decision> decisions = new ArrayList<>();

    protected AllocationPolicy(List<? extends Host> hosts) {
        super(hosts);
    }

    /** Records every decision from now on, naming hosts and VMs as given. */
    public void recordDecisions(Function<Host, String> hostNames, Function<Vm, String> requestNames) {
        this.hostNames = hostNames;
        this.requestNames = requestNames;
    }

    /** The decisions recorded since {@link #recordDecisions} was called, in arrival order. */
    public List<Decision> decisions() {
        return decisions;
    }

    /**
     * Picks the host for a VM.
     *
     * @param candidates the hosts the VM fits on, in the order the hosts were given; never empty
     * @return one of the candidates, or {@code null} to reject the VM
     */
    protected abstract Host selectHost(Vm vm, List<Host> candidates);

    /** How an algorithm that scores hosts rates one for a VM, lower being better; {@code null} if it doesn't score. */
    protected Double score(Vm vm, Host host) {
        return null;
    }

    /** The candidate with the lowest {@link #score}; ties go to the earlier host. */
    protected final Host lowestScore(Vm vm, List<Host> candidates) {
        Host best = null;
        double lowest = Double.POSITIVE_INFINITY;
        for (Host host : candidates) {
            double score = score(vm, host);
            if (score < lowest) {
                best = host;
                lowest = score;
            }
        }
        return best;
    }

    @Override
    public boolean allocateHostForVm(Vm vm) {
        long start = System.nanoTime();
        Host chosen = decide(vm);
        decisionNanos += System.nanoTime() - start;
        if (hostNames != null) {
            decisions.add(describe(vm, chosen));
        }
        return chosen != null && allocateHostForVm(vm, chosen);
    }

    /** Every host as it stands before the VM is created, and what placing the VM there would mean. */
    private Decision describe(Vm vm, Host chosen) {
        List<HostOption> options = new ArrayList<>();
        for (Host host : this.<Host>getHostList()) {
            boolean fits = FreeCapacity.fits(vm, host);
            Resources free =
                    new Resources(FreeCapacity.cores(host), FreeCapacity.ramMb(host) / CloudSimFactory.MB_PER_GB, (int)
                            FreeCapacity.bandwidthMbps(host));
            options.add(new HostOption(
                    hostNames.apply(host),
                    free,
                    fits,
                    fits ? BestFit.spareAfter(vm, host) : null,
                    fits ? ResourceAware.imbalanceAfter(vm, host) : null,
                    fits ? score(vm, host) : null));
        }
        return new Decision(requestNames.apply(vm), options, chosen == null ? null : hostNames.apply(chosen));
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
