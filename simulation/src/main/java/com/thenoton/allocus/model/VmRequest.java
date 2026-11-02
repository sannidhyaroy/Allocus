// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.model;

/** A request for a virtual machine and the resources it needs. */
public final class VmRequest {
    private final String name;
    private final Resources demand;

    public VmRequest(String name, Resources demand) {
        this.name = name;
        this.demand = demand;
    }

    public String name() {
        return name;
    }

    public Resources demand() {
        return demand;
    }

    @Override
    public String toString() {
        return name + " (" + demand + ")";
    }
}
