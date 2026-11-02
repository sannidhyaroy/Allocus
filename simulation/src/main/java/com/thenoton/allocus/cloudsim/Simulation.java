// SPDX-License-Identifier: AGPL-3.0-or-later
package com.thenoton.allocus.cloudsim;

import com.thenoton.allocus.model.Placement;
import com.thenoton.allocus.model.Scenario;
import com.thenoton.allocus.policy.AllocationPolicy;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.cloudbus.cloudsim.Datacenter;
import org.cloudbus.cloudsim.DatacenterBroker;
import org.cloudbus.cloudsim.DatacenterCharacteristics;
import org.cloudbus.cloudsim.Host;
import org.cloudbus.cloudsim.Log;
import org.cloudbus.cloudsim.Storage;
import org.cloudbus.cloudsim.Vm;
import org.cloudbus.cloudsim.core.CloudSim;

/** Runs a scenario through CloudSim with one allocation policy. */
public final class Simulation {
    private Simulation() {}

    /**
     * Places the scenario's requests, in arrival order, on a fresh datacenter built from its hosts.
     *
     * @param policyFactory builds the policy for the datacenter's hosts, such as {@code FirstFit::new}
     */
    public static Placement run(Scenario scenario, Function<List<Host>, ? extends AllocationPolicy> policyFactory) {
        return run(scenario, policyFactory, false);
    }

    /** Like {@link #run}, also recording how every request was decided, in {@link Placement#decisions()}. */
    public static Placement trace(Scenario scenario, Function<List<Host>, ? extends AllocationPolicy> policyFactory) {
        return run(scenario, policyFactory, true);
    }

    private static Placement run(
            Scenario scenario, Function<List<Host>, ? extends AllocationPolicy> policyFactory, boolean record) {
        Log.disable();
        CloudSim.init(1, Calendar.getInstance(), false);

        List<Host> hosts = new ArrayList<>();
        for (int id = 0; id < scenario.hosts().size(); id++) {
            hosts.add(CloudSimFactory.host(id, scenario.hosts().get(id)));
        }
        AllocationPolicy policy = policyFactory.apply(hosts);
        if (record) {
            policy.recordDecisions(
                    host -> scenario.hosts().get(host.getId()).name(),
                    vm -> scenario.requests().get(vm.getId()).name());
        }
        createDatacenter(hosts, policy);

        DatacenterBroker broker = createBroker();
        List<Vm> vms = new ArrayList<>();
        for (int id = 0; id < scenario.requests().size(); id++) {
            vms.add(CloudSimFactory.vm(id, broker.getId(), scenario.requests().get(id)));
        }
        broker.submitVmList(vms);

        CloudSim.startSimulation();
        CloudSim.stopSimulation();

        Map<String, String> hostByRequest = new LinkedHashMap<>();
        for (int id = 0; id < vms.size(); id++) {
            Host host = policy.placementOf(vms.get(id));
            String hostName =
                    host == null ? null : scenario.hosts().get(host.getId()).name();
            hostByRequest.put(scenario.requests().get(id).name(), hostName);
        }
        return new Placement(hostByRequest, policy.decisionNanos(), policy.decisions());
    }

    private static void createDatacenter(List<Host> hosts, AllocationPolicy policy) {
        DatacenterCharacteristics characteristics =
                new DatacenterCharacteristics("x86", "Linux", "Xen", hosts, 0.0, 0.0, 0.0, 0.0, 0.0);
        try {
            new Datacenter("Datacenter", characteristics, policy, new LinkedList<Storage>(), 0);
        } catch (Exception e) {
            throw new IllegalStateException("CloudSim could not create the datacenter", e);
        }
    }

    private static DatacenterBroker createBroker() {
        try {
            return new DatacenterBroker("Broker");
        } catch (Exception e) {
            throw new IllegalStateException("CloudSim could not create the broker", e);
        }
    }
}
