# Allocus

Traditional and resource-aware virtual machine allocation, compared in CloudSim 5.0.

## Overview

Allocus places virtual machine requests, each needing CPU cores, memory and network bandwidth, onto the physical hosts of a simulated datacenter, and compares four ways of choosing the host:

- **Round Robin**: the hosts take turns; each request goes to the next host after the previous one's that has room
- **First Fit**: the first host, in host order, that has room
- **Best Fit**: the host the request would leave with the least spare capacity, so hosts fill up before emptier ones are used
- **Resource-aware**: Best Fit that avoids leaving hosts lopsided, since a host with full memory but idle cores can't use those cores

Each algorithm is a CloudSim `VmAllocationPolicy`, and every placement is made by CloudSim itself. The algorithms are compared on a small reference scenario that can be checked by hand, and on 3,300 simulations of generated workloads.

## How Resource-aware Scores a Host

For a request $r$ and a host $h$ with capacity $C$ and free capacity $F$ for each resource $k$ (cores, memory, bandwidth):

$$\text{spare}(h) = \sum_k \frac{F_k - r_k}{C_k}$$

$$\text{imbalance}(h) = \text{standard deviation over } k \text{ of } 1 - \frac{F_k - r_k}{C_k}$$

$$\text{score}(h) = \text{spare}(h) + \lambda \cdot \text{imbalance}(h)$$

The host with the lowest score wins, and ties go to the earlier host. Best Fit uses $\text{spare}$ alone, so $\lambda = 0$ is exactly Best Fit; the default is $\lambda = 3$, where a sweep of $\lambda$ shows most of the gain with the lowest imbalance.

## Results

### Reference Scenario

Three hosts, H1 (8 cores, 8 GB, 40 Mbps), H2 (6, 10, 40) and H3 (4, 8, 30), and four requests in arrival order: R1 (2 cores, 4 GB, 10 Mbps), R2 (4, 2, 20), R3 (1, 8, 5) and R4 (6, 4, 30).

| Algorithm | R1 | R2 | R3 | R4 | Placed | Cores | Memory | Bandwidth |
|---|---|---|---|---|---|---|---|---|
| Round Robin | H1 | H2 | H3 | H1 | 4/4 | 72.2% | 69.2% | 59.1% |
| First Fit | H1 | H1 | H2 | rejected | 3/4 | 38.9% | 53.8% | 31.8% |
| Best Fit | H3 | H2 | H2 | H1 | 4/4 | 72.2% | 69.2% | 59.1% |
| Resource-aware | H3 | H1 | H2 | rejected | 3/4 | 38.9% | 53.8% | 31.8% |

Deciding one request at a time, no algorithm can know that a six-core request arrives last: Best Fit places it only because it fills the small hosts first, and Round Robin by the luck of the order.

### Generated Workloads

20 hosts of six shapes, loads from 0.6 to 1.4 of the hosts' cores, 30 seeds per load, with a balanced mix of requests shaped like the reference ones and a skewed mix that adds requests leaning hard on one resource. At load 1.0 on the balanced mix:

| Algorithm | Accepted demand | Utilization | Load imbalance |
|---|---|---|---|
| Round Robin | 73.9% | 68.9% | 0.164 |
| First Fit | 74.0% | 69.3% | 0.164 |
| Best Fit | 64.0% | 59.7% | 0.173 |
| Resource-aware | **79.8%** | **74.9%** | **0.132** |

From load 0.8 upwards, resource-aware placement accepts the largest share of the requested resources and reaches the highest utilization on both mixes, while Best Fit, which leaves hosts lopsided, does worst. Every algorithm decides in under a microsecond per request.

## Architecture

```
Scenario (hosts + requests in arrival order)
    │
    ├── CloudSimFactory        hosts and VMs: 1000-MIPS cores, space-shared host scheduling
    │
    └── Simulation.run(scenario, policy)
            CloudSim 5.0 Datacenter + DatacenterBroker
            AllocationPolicy   finds the hosts a VM fits on (FreeCapacity), the algorithm picks one
              ├── RoundRobin
              ├── FirstFit
              ├── BestFit
              └── ResourceAware
            → Placement → Utilization
                │
                ├── Main            the four algorithms on the reference scenario
                └── Experiments     generated workloads → results/*.csv → notebooks/results.py
```

CloudSim 5.0's own free-core counts are wrong for space-shared hosts (no VM scheduler marks a core busy, and `VmSchedulerSpaceShared` leaves a core's MIPS available once a host's last core is taken), so `FreeCapacity` counts cores from the VMs on each host instead. A test pins down both behaviours.

## Features

- Four allocation algorithms as CloudSim `VmAllocationPolicy` implementations, each only deciding which host to use
- Utilization per host and per resource, accepted demand, load imbalance, active hosts and decision time
- Seeded workload generator, so every experiment is reproducible
- A sweep of the resource-aware balance weight, with $\lambda = 0$ matching Best Fit row for row
- Interactive marimo notebooks: a step-by-step walkthrough of every decision on the reference scenario, and charts of the experiment results
- JUnit tests checking every algorithm against hand-worked placements

## Project Structure

```
Allocus/
├── simulation/                 # Maven project: CloudSim 5.0 on Java 8
│   ├── src/main/java/com/thenoton/allocus/
│   │   ├── model/              # hosts, requests, scenarios, placements, utilization
│   │   ├── cloudsim/           # CloudSim objects, free capacity, the simulation runner
│   │   ├── policy/             # the allocation algorithms
│   │   ├── experiment/         # workload generator and experiment runner
│   │   └── Main.java           # comparison on the reference scenario
│   ├── src/test/java/          # JUnit 5 tests
│   └── mvnw                    # Maven Wrapper (pins Maven 3.9.16)
├── notebooks/
│   ├── walkthrough.py          # the reference scenario, decision by decision
│   └── results.py              # charts of the experiment results
├── results/                    # experiment results as CSV
├── report/                     # the technical report, in LaTeX
├── tools/
│   ├── build-report.sh         # builds the report in a TeX Live container
│   └── git-hooks/              # scripts used by the git hooks
├── .pre-commit-config.yaml     # git hooks, run through prek
└── pyproject.toml              # notebooks and development tools, managed by uv
```

## Setup

Requires a JDK 8 (such as [Eclipse Temurin 8](https://adoptium.net/temurin/releases/?version=8)) and the [uv](https://docs.astral.sh/uv/) project manager by [Astral](https://astral.sh/). Maven isn't needed: the project brings its own through the Maven Wrapper, and finds the JDK 8 by itself in the usual install locations (`~/.jdks`, `/usr/lib/jvm`, SDKMAN and so on).

```bash
git clone https://github.com/sannidhyaroy/Allocus.git
cd Allocus
uv sync
uv run prek install
```

CloudSim 5.0 isn't on Maven Central. Build its `5.0` tag once and install it into your local Maven repository, outside this repository, using the project's Maven Wrapper and your JDK 8:

```bash
git clone --branch 5.0 https://github.com/Cloudslab/cloudsim.git
cd cloudsim
JAVA_HOME=/path/to/jdk8 /path/to/Allocus/simulation/mvnw clean install -DskipTests
```

The `5.0` tag is a pre-release whose `pom.xml` still says 4.0, so it installs as `org.cloudbus.cloudsim:cloudsim:4.0`.

<details><summary>Build CloudSim in IntelliJ IDEA instead? 👀</summary>

Open the cloned `cloudsim` folder as its own project, set its SDK to a JDK 8 under **File → Project Structure → Project**, and run the Maven goal `mvn clean install -DskipTests` from the Maven tool window.

</details>

## Usage

From `simulation/`:

Compare the four algorithms on the reference scenario:

```bash
./mvnw -q compile exec:exec
```

Run every experiment and write `results/`:

```bash
./mvnw -q compile exec:exec@experiments
```

Run the tests:

```bash
./mvnw -q test
```

From the repository root, step through the reference scenario, or chart the experiment results, in marimo's editor (or as an app with `run` instead of `edit`):

```bash
uv run marimo edit notebooks/walkthrough.py
uv run marimo edit notebooks/results.py
```

### Report

The report builds into `report/main.pdf` inside a TeX Live container, so it needs [Podman](https://podman.io/) rather than a TeX installation. The first build also builds the container image:

```bash
tools/build-report.sh
```

The title page carries the institute's seal when `report/figures/bit-mesra.png` is present. It isn't part of the repository; to include it:

```bash
curl -o report/figures/bit-mesra.png https://upload.wikimedia.org/wikipedia/en/d/d2/Birla_Institute_of_Technology_Mesra.png
```

### Editors

- **Zed**: the project's tasks (`Allocus: compare algorithms`, `Allocus: run experiments`, `Allocus: test`) run from the task picker.
- **PyCharm and IntelliJ IDEA**: open the repository root in either; both set up the uv project and the Maven project in `simulation/`. Set Maven to use the wrapper under **Build Tools → Maven → Maven home path**.

## Tech Stack

| Purpose | Library |
|---|---|
| Cloud simulation | CloudSim 5.0 |
| Language | Java 8 |
| Build | Maven, through the Maven Wrapper |
| Tests | JUnit 5 |
| Java formatting | Spotless, palantir-java-format |
| Notebooks | marimo |
| Data and charts | pandas, Altair |
| Python formatting and linting | ruff |
| Git hooks | prek |
| Python package management | uv |

## License

Allocus is licensed under the [GNU Affero General Public License v3.0](https://github.com/sannidhyaroy/Allocus/blob/main/LICENSE).
