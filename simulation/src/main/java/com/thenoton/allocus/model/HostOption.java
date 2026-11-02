// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.model;

/** One host as an algorithm saw it while deciding where a request goes. */
public final class HostOption {
    private final String host;
    private final Resources free;
    private final boolean fits;
    private final Double spare;
    private final Double imbalance;
    private final Double score;

    /**
     * @param spare the spare capacity the host would have left, as Best Fit measures it; {@code null} if it doesn't fit
     * @param imbalance how unevenly its resources would be used afterwards; {@code null} if it doesn't fit
     * @param score the algorithm's own score, lower being better; {@code null} if it doesn't fit or the algorithm
     *     doesn't score hosts
     */
    public HostOption(String host, Resources free, boolean fits, Double spare, Double imbalance, Double score) {
        this.host = host;
        this.free = free;
        this.fits = fits;
        this.spare = spare;
        this.imbalance = imbalance;
        this.score = score;
    }

    public String host() {
        return host;
    }

    /** What the host had free before the decision. */
    public Resources free() {
        return free;
    }

    public boolean fits() {
        return fits;
    }

    public Double spare() {
        return spare;
    }

    public Double imbalance() {
        return imbalance;
    }

    public Double score() {
        return score;
    }
}
