// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.model;

/** A physical server in the simulated datacenter. */
public final class HostSpec {
    private final String name;
    private final Resources capacity;

    public HostSpec(String name, Resources capacity) {
        this.name = name;
        this.capacity = capacity;
    }

    public String name() {
        return name;
    }

    public Resources capacity() {
        return capacity;
    }

    @Override
    public String toString() {
        return name + " (" + capacity + ")";
    }
}
