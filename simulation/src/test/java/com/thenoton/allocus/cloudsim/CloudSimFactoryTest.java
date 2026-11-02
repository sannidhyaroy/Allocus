// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.cloudsim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.thenoton.allocus.model.HostSpec;
import com.thenoton.allocus.model.Resources;
import com.thenoton.allocus.model.VmRequest;
import org.cloudbus.cloudsim.Host;
import org.cloudbus.cloudsim.Vm;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CloudSimFactoryTest {

    @Test
    @DisplayName("A host gets one core per CPU, its memory in MB and its bandwidth")
    void hostCarriesTheCapacity() {
        Host host = CloudSimFactory.host(0, new HostSpec("H1", new Resources(8, 8, 40)));

        assertEquals(8, host.getNumberOfPes());
        assertEquals(8 * 1024, host.getRam());
        assertEquals(40, host.getBw());
    }

    @Test
    @DisplayName("A VM asks for one core per CPU, its memory in MB and its bandwidth")
    void vmCarriesTheDemand() {
        Vm vm = CloudSimFactory.vm(3, 1, new VmRequest("R4", new Resources(6, 4, 30)));

        assertEquals(6, vm.getNumberOfPes());
        assertEquals(4 * 1024, vm.getRam());
        assertEquals(30, vm.getBw());
    }

    @Test
    @DisplayName("A VM fits on a host with enough cores, memory and bandwidth")
    void vmFitsOnALargeEnoughHost() {
        Host host = CloudSimFactory.host(0, new HostSpec("H1", new Resources(8, 8, 40)));
        Vm vm = CloudSimFactory.vm(3, 1, new VmRequest("R4", new Resources(6, 4, 30)));

        assertTrue(host.vmCreate(vm));
    }
}
