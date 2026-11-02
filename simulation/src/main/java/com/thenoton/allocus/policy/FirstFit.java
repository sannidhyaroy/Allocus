// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.policy;

import java.util.List;
import org.cloudbus.cloudsim.Host;
import org.cloudbus.cloudsim.Vm;

/** Places each request on the first host, in host order, that has room for it. */
public final class FirstFit extends AllocationPolicy {

    public FirstFit(List<? extends Host> hosts) {
        super(hosts);
    }

    @Override
    protected Host selectHost(Vm vm, List<Host> candidates) {
        return candidates.get(0);
    }
}
