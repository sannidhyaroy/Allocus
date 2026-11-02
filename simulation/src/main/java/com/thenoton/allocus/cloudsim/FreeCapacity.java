// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.cloudsim;

import org.cloudbus.cloudsim.Host;
import org.cloudbus.cloudsim.Vm;

/**
 * What a host has left: free cores, memory and bandwidth.
 *
 * <p>Cores are counted from the VMs on the host rather than taken from CloudSim. In CloudSim 5.0 no VM scheduler marks
 * a core busy, so {@link Host#getNumberOfFreePes()} always reports every core as free, and {@code
 * VmSchedulerSpaceShared} leaves one core's MIPS in its available MIPS once a host's last core is taken, which makes
 * {@link Host#isSuitableForVm(Vm)} accept VMs that no longer fit.
 */
public final class FreeCapacity {
    private FreeCapacity() {}

    public static int cores(Host host) {
        int used = 0;
        for (Vm vm : host.<Vm>getVmList()) {
            used += vm.getNumberOfPes();
        }
        return host.getNumberOfPes() - used;
    }

    public static int ramMb(Host host) {
        return host.getRamProvisioner().getAvailableRam();
    }

    public static long bandwidthMbps(Host host) {
        return host.getBwProvisioner().getAvailableBw();
    }

    /** Whether the host has enough free cores, memory and bandwidth for the VM. */
    public static boolean fits(Vm vm, Host host) {
        return cores(host) >= vm.getNumberOfPes() && ramMb(host) >= vm.getRam() && bandwidthMbps(host) >= vm.getBw();
    }
}
