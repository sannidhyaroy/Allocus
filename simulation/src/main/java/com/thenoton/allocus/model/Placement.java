// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Where each request of a scenario ended up, in arrival order. */
public final class Placement {
    private final Map<String, String> hostByRequest;
    private final long decisionNanos;
    private final List<Decision> decisions;

    /** @param hostByRequest request names to host names, in arrival order; {@code null} for a rejected request */
    public Placement(Map<String, String> hostByRequest) {
        this(hostByRequest, 0, Collections.<Decision>emptyList());
    }

    /**
     * @param decisionNanos how long the algorithm took to decide all the placements
     * @param decisions how each request was decided, if they were recorded
     */
    public Placement(Map<String, String> hostByRequest, long decisionNanos, List<Decision> decisions) {
        this.hostByRequest = Collections.unmodifiableMap(new LinkedHashMap<>(hostByRequest));
        this.decisionNanos = decisionNanos;
        this.decisions = Collections.unmodifiableList(new ArrayList<>(decisions));
    }

    /** How each request was decided, in arrival order; empty unless the run recorded decisions. */
    public List<Decision> decisions() {
        return decisions;
    }

    /** How long the algorithm took to decide all the placements, in nanoseconds. */
    public long decisionNanos() {
        return decisionNanos;
    }

    public List<String> requests() {
        return new ArrayList<>(hostByRequest.keySet());
    }

    /** The name of the host the request was placed on, or {@code null} if it was rejected. */
    public String hostOf(String request) {
        if (!hostByRequest.containsKey(request)) {
            throw new IllegalArgumentException("No request named " + request);
        }
        return hostByRequest.get(request);
    }

    public boolean isRejected(String request) {
        return hostOf(request) == null;
    }

    @Override
    public String toString() {
        return hostByRequest.toString();
    }
}
