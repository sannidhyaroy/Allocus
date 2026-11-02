// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.model;

/** An amount of the three resources the allocators compare: CPU cores, memory and network bandwidth. */
public final class Resources {
    private final int cores;
    private final int ramGb;
    private final int bandwidthMbps;

    public Resources(int cores, int ramGb, int bandwidthMbps) {
        if (cores < 0 || ramGb < 0 || bandwidthMbps < 0) {
            throw new IllegalArgumentException(
                    "Resources cannot be negative: " + cores + " cores, " + ramGb + " GB, " + bandwidthMbps + " Mbps");
        }
        this.cores = cores;
        this.ramGb = ramGb;
        this.bandwidthMbps = bandwidthMbps;
    }

    public int cores() {
        return cores;
    }

    public int ramGb() {
        return ramGb;
    }

    public int bandwidthMbps() {
        return bandwidthMbps;
    }

    public Resources plus(Resources other) {
        return new Resources(cores + other.cores, ramGb + other.ramGb, bandwidthMbps + other.bandwidthMbps);
    }

    @Override
    public String toString() {
        return cores + (cores == 1 ? " core, " : " cores, ") + ramGb + " GB, " + bandwidthMbps + " Mbps";
    }
}
