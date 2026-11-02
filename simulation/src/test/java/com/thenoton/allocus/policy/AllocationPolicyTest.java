// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.policy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.thenoton.allocus.cloudsim.CloudSimFactory;
import com.thenoton.allocus.cloudsim.FreeCapacity;
import com.thenoton.allocus.model.HostSpec;
import com.thenoton.allocus.model.Resources;
import com.thenoton.allocus.model.VmRequest;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.cloudbus.cloudsim.Host;
import org.cloudbus.cloudsim.Vm;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AllocationPolicyTest {
    private final Host small = CloudSimFactory.host(0, new HostSpec("small", new Resources(4, 8, 40)));
    private final Host large = CloudSimFactory.host(1, new HostSpec("large", new Resources(8, 8, 40)));

    @Test
    @DisplayName("Only the hosts a VM fits on are offered to the algorithm")
    void offersOnlyHostsWithRoom() {
        FirstCandidate policy = new FirstCandidate(Arrays.asList(small, large));

        assertTrue(policy.allocateHostForVm(vm(0, 6)));

        assertEquals(Collections.singletonList(large), policy.offered);
    }

    @Test
    @DisplayName("A VM that fits nowhere is rejected without asking the algorithm")
    void rejectsWhenNothingFits() {
        FirstCandidate policy = new FirstCandidate(Arrays.asList(small, large));
        Vm tooBig = vm(0, 10);

        assertFalse(policy.allocateHostForVm(tooBig));

        assertNull(policy.offered);
        assertNull(policy.getHost(tooBig));
    }

    @Test
    @DisplayName("A placed VM can be looked up and released")
    void remembersAndReleasesPlacements() {
        FirstCandidate policy = new FirstCandidate(Arrays.asList(small, large));
        Vm vm = vm(0, 2);

        assertTrue(policy.allocateHostForVm(vm));
        assertSame(small, policy.getHost(vm));
        assertSame(small, policy.getHost(vm.getId(), vm.getUserId()));

        policy.deallocateHostForVm(vm);
        assertNull(policy.getHost(vm));
        assertEquals(4, FreeCapacity.cores(small));
        assertSame(small, policy.placementOf(vm));
    }

    @Test
    @DisplayName("An algorithm rejects a VM by returning no host")
    void algorithmCanReject() {
        AllocationPolicy policy = new AllocationPolicy(Arrays.asList(small, large)) {
            @Override
            protected Host selectHost(Vm vm, List<Host> candidates) {
                return null;
            }
        };

        assertFalse(policy.allocateHostForVm(vm(0, 2)));
        assertEquals(4, FreeCapacity.cores(small));
    }

    private static Vm vm(int id, int cores) {
        return CloudSimFactory.vm(id, 1, new VmRequest("R" + id, new Resources(cores, 1, 1)));
    }

    /** Takes the first candidate and records what it was offered. */
    private static final class FirstCandidate extends AllocationPolicy {
        List<Host> offered;

        FirstCandidate(List<Host> hosts) {
            super(hosts);
        }

        @Override
        protected Host selectHost(Vm vm, List<Host> candidates) {
            offered = candidates;
            return candidates.get(0);
        }
    }
}
