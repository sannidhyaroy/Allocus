// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.cloudsim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.thenoton.allocus.model.HostSpec;
import com.thenoton.allocus.model.Resources;
import com.thenoton.allocus.model.VmRequest;
import org.cloudbus.cloudsim.Host;
import org.cloudbus.cloudsim.Vm;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FreeCapacityTest {

    @Test
    @DisplayName("Placing a VM takes its cores, memory and bandwidth from the host")
    void placingAVmReducesWhatIsLeft() {
        Host host = host(8, 8, 40);
        assertTrue(host.vmCreate(vm(0, 2, 4, 10)));

        assertEquals(6, FreeCapacity.cores(host));
        assertEquals(4 * 1024, FreeCapacity.ramMb(host));
        assertEquals(30, FreeCapacity.bandwidthMbps(host));
    }

    @Test
    @DisplayName("A host whose cores are all taken fits nothing, although CloudSim's own checks say otherwise")
    void fullHostFitsNothing() {
        Host host = host(4, 8, 40);
        assertTrue(host.vmCreate(vm(0, 4, 2, 10)));
        Vm oneCore = vm(1, 1, 1, 1);

        assertEquals(0, FreeCapacity.cores(host));
        assertFalse(FreeCapacity.fits(oneCore, host));

        assertEquals(4, host.getNumberOfFreePes());
        assertTrue(host.isSuitableForVm(oneCore));
    }

    @Test
    @DisplayName("A VM needing more memory than is left doesn't fit, even with cores to spare")
    void memoryLimitsAFit() {
        Host host = host(8, 8, 40);
        assertTrue(host.vmCreate(vm(0, 1, 6, 5)));

        assertFalse(FreeCapacity.fits(vm(1, 1, 4, 5), host));
    }

    private static Host host(int cores, int ramGb, int bandwidthMbps) {
        return CloudSimFactory.host(0, new HostSpec("H", new Resources(cores, ramGb, bandwidthMbps)));
    }

    private static Vm vm(int id, int cores, int ramGb, int bandwidthMbps) {
        return CloudSimFactory.vm(id, 1, new VmRequest("R" + id, new Resources(cores, ramGb, bandwidthMbps)));
    }
}
