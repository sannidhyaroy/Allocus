// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.model;

/** A fraction each of cores, memory and bandwidth, between 0 and 1, such as the share in use or the share placed. */
public final class Usage {
    private final double cores;
    private final double ram;
    private final double bandwidth;

    Usage(Resources used, Resources capacity) {
        this.cores = fraction(used.cores(), capacity.cores());
        this.ram = fraction(used.ramGb(), capacity.ramGb());
        this.bandwidth = fraction(used.bandwidthMbps(), capacity.bandwidthMbps());
    }

    public double cores() {
        return cores;
    }

    public double ram() {
        return ram;
    }

    public double bandwidth() {
        return bandwidth;
    }

    /** The three fractions averaged, treating cores, memory and bandwidth as equally important. */
    public double average() {
        return (cores + ram + bandwidth) / 3;
    }

    private static double fraction(int used, int capacity) {
        return capacity == 0 ? 0 : (double) used / capacity;
    }

    @Override
    public String toString() {
        return String.format("cores %.1f%%, memory %.1f%%, bandwidth %.1f%%", cores * 100, ram * 100, bandwidth * 100);
    }
}
