// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** How an algorithm placed one request: every host as it saw them, and the one it chose. */
public final class Decision {
    private final String request;
    private final List<HostOption> options;
    private final String chosen;

    /** @param chosen the chosen host's name, or {@code null} if the request was rejected */
    public Decision(String request, List<HostOption> options, String chosen) {
        this.request = request;
        this.options = Collections.unmodifiableList(new ArrayList<>(options));
        this.chosen = chosen;
    }

    public String request() {
        return request;
    }

    /** Every host, in host order. */
    public List<HostOption> options() {
        return options;
    }

    public String chosen() {
        return chosen;
    }
}
