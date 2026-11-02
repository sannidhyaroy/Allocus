// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.cloudsim;

import com.thenoton.allocus.model.HostSpec;
import com.thenoton.allocus.model.Resources;
import com.thenoton.allocus.model.VmRequest;
import java.util.ArrayList;
import java.util.List;
import org.cloudbus.cloudsim.CloudletSchedulerTimeShared;
import org.cloudbus.cloudsim.Host;
import org.cloudbus.cloudsim.Pe;
import org.cloudbus.cloudsim.Vm;
import org.cloudbus.cloudsim.VmSchedulerSpaceShared;
import org.cloudbus.cloudsim.provisioners.BwProvisionerSimple;
import org.cloudbus.cloudsim.provisioners.PeProvisionerSimple;
import org.cloudbus.cloudsim.provisioners.RamProvisionerSimple;

/** Turns hosts and requests into CloudSim's {@link Host} and {@link Vm}. */
public final class CloudSimFactory {
    /** Every core runs at the same speed, so a request's cores map one-to-one onto a host's cores. */
    public static final int MIPS_PER_CORE = 1000;

    public static final int MB_PER_GB = 1024;

    /** VM image size and host disk, in MB. Storage isn't one of the compared resources, so it never runs out. */
    static final long VM_IMAGE_SIZE_MB = 1_000;

    static final long HOST_STORAGE_MB = 1_000_000;

    private CloudSimFactory() {}

    /** A host whose VM scheduler is space-shared: each core of a VM gets a whole core of the host. */
    public static Host host(int id, HostSpec spec) {
        Resources capacity = spec.capacity();
        List<Pe> cores = new ArrayList<>();
        for (int core = 0; core < capacity.cores(); core++) {
            cores.add(new Pe(core, new PeProvisionerSimple(MIPS_PER_CORE)));
        }
        return new Host(
                id,
                new RamProvisionerSimple(capacity.ramGb() * MB_PER_GB),
                new BwProvisionerSimple(capacity.bandwidthMbps()),
                HOST_STORAGE_MB,
                cores,
                new VmSchedulerSpaceShared(cores));
    }

    public static Vm vm(int id, int brokerId, VmRequest request) {
        Resources demand = request.demand();
        return new Vm(
                id,
                brokerId,
                MIPS_PER_CORE,
                demand.cores(),
                demand.ramGb() * MB_PER_GB,
                demand.bandwidthMbps(),
                VM_IMAGE_SIZE_MB,
                "Xen",
                new CloudletSchedulerTimeShared());
    }
}
