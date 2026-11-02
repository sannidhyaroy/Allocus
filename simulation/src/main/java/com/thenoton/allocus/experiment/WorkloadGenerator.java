// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.experiment;

import com.thenoton.allocus.model.HostSpec;
import com.thenoton.allocus.model.Resources;
import com.thenoton.allocus.model.Scenario;
import com.thenoton.allocus.model.VmRequest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** Random scenarios for the experiments. The same arguments always give the same scenario. */
public final class WorkloadGenerator {

    /** Which request shapes a workload draws from. */
    public enum Mix {
        /** Requests shaped like the reference scenario's four. */
        BALANCED(new Resources(2, 4, 10), new Resources(4, 2, 20), new Resources(1, 8, 5), new Resources(6, 4, 30)),
        /** Those, plus requests that lean hard on one resource: memory, cores or bandwidth. */
        SKEWED(
                new Resources(2, 4, 10),
                new Resources(4, 2, 20),
                new Resources(1, 8, 5),
                new Resources(6, 4, 30),
                new Resources(1, 16, 5),
                new Resources(8, 2, 10),
                new Resources(2, 2, 60));

        private final List<Resources> shapes;

        Mix(Resources... shapes) {
            this.shapes = Arrays.asList(shapes);
        }

        public List<Resources> shapes() {
            return shapes;
        }
    }

    /** The reference scenario's three hosts, a larger general-purpose one, and two that lean towards one resource. */
    static final List<Resources> HOST_SHAPES = Arrays.asList(
            new Resources(8, 8, 40),
            new Resources(6, 10, 40),
            new Resources(4, 8, 30),
            new Resources(16, 32, 100),
            new Resources(8, 32, 20),
            new Resources(16, 8, 60));

    private WorkloadGenerator() {}

    /**
     * @param load how many cores are requested, as a share of all the hosts' cores: 1.0 asks for every core, and more
     *     overloads the datacenter
     */
    public static Scenario generate(int hostCount, double load, Mix mix, long seed) {
        Random random = new Random(seed);

        List<HostSpec> hosts = new ArrayList<>();
        int totalCores = 0;
        for (int i = 1; i <= hostCount; i++) {
            Resources capacity = HOST_SHAPES.get(random.nextInt(HOST_SHAPES.size()));
            hosts.add(new HostSpec("H" + i, capacity));
            totalCores += capacity.cores();
        }

        List<VmRequest> requests = new ArrayList<>();
        int requestedCores = 0;
        while (requestedCores < load * totalCores) {
            Resources demand = mix.shapes().get(random.nextInt(mix.shapes().size()));
            requests.add(new VmRequest("R" + (requests.size() + 1), demand));
            requestedCores += demand.cores();
        }
        return new Scenario(hosts, requests);
    }
}
