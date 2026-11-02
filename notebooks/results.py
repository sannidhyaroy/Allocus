# SPDX-License-Identifier: AGPL-3.0-or-later
import marimo

__generated_with = "0.25.2"
app = marimo.App(width="medium", app_title="Allocus results")


@app.cell
def _():
    import altair as alt
    import marimo as mo
    import pandas as pd

    return alt, mo, pd


@app.cell
def _(mo):
    mo.md("""
    # Allocus: experiment results

    Round Robin, First Fit, Best Fit and resource-aware allocation, each run through CloudSim 5.0 on generated
    workloads: 20 hosts, loads from 0.6 to 1.4 of the hosts' cores, 30 seeds per load. A load of 1.0 asks for every
    core in the datacenter, and anything above that has to be partly rejected. Lines are means over the seeds; bands
    are 95% confidence intervals. Hover for exact values, and click an algorithm in a legend to highlight it.
    """)
    return


@app.cell
def _(mo, pd):
    results = mo.notebook_dir().parent / "results"
    algorithms = ["Round Robin", "First Fit", "Best Fit", "Resource-aware"]

    def with_averages(frame):
        frame = frame.copy()
        frame["accepted_demand"] = frame[["accepted_cores", "accepted_ram", "accepted_bandwidth"]].mean(axis=1)
        return frame

    comparison = with_averages(pd.read_csv(results / "comparison.csv"))
    balance_weight = with_averages(pd.read_csv(results / "balance-weight.csv"))
    decision_time = pd.read_csv(results / "decision-time.csv")
    return algorithms, balance_weight, comparison, decision_time


@app.cell
def _(mo):
    mix = mo.ui.dropdown(options={"Balanced": "balanced", "Skewed": "skewed"}, value="Balanced", label="Workload mix")
    mix
    return (mix,)


@app.cell
def _(alt, algorithms):
    colour = alt.Color("algorithm:N", title="Algorithm", sort=algorithms, scale=alt.Scale(domain=algorithms))
    highlight = alt.selection_point(fields=["algorithm"], bind="legend")

    def against_load(frame, field, title, axis_format=".0%"):
        base = alt.Chart(frame).encode(
            x=alt.X("load:Q", title="Load (requested cores ÷ host cores)", scale=alt.Scale(domain=[0.6, 1.4])),
            color=colour,
            opacity=alt.condition(highlight, alt.value(1.0), alt.value(0.15)),
        )
        line = base.mark_line(point=True).encode(
            y=alt.Y(f"mean({field}):Q", title=title, axis=alt.Axis(format=axis_format)),
            tooltip=[
                alt.Tooltip("algorithm:N", title="Algorithm"),
                alt.Tooltip("load:Q", title="Load"),
                alt.Tooltip(f"mean({field}):Q", title=title, format=axis_format),
            ],
        )
        band = base.mark_errorband(extent="ci").encode(y=alt.Y(f"{field}:Q", title=title))
        return (band + line).add_params(highlight).properties(width=560, height=300, title=title)

    return against_load, colour, highlight


@app.cell
def _(mo):
    mo.md("""
    ## Accepted demand

    The share of the requested cores, memory and bandwidth that was placed, averaged over the three resources. Unlike
    counting requests, rejecting an eight-core request weighs more here than rejecting a one-core one.
    """)
    return


@app.cell
def _(against_load, comparison, mix):
    against_load(comparison[comparison["mix"] == mix.value], "accepted_demand", "Accepted demand")
    return


@app.cell
def _(mo):
    mo.md("""
    ## Utilization

    The share of the datacenter's cores, memory and bandwidth in use after placement, averaged over the three.
    """)
    return


@app.cell
def _(against_load, comparison, mix):
    against_load(comparison[comparison["mix"] == mix.value], "utilization_average", "Datacenter utilization")
    return


@app.cell
def _(mo):
    mo.md("""
    ## Load imbalance

    The standard deviation of the hosts' average utilization: 0 when every host is equally busy. Lower is better.
    """)
    return


@app.cell
def _(against_load, comparison, mix):
    against_load(comparison[comparison["mix"] == mix.value], "load_imbalance", "Load imbalance", axis_format=".2f")
    return


@app.cell
def _(mo):
    mo.md("""
    ## Utilization per resource

    Cores, memory and bandwidth separately, at one load.
    """)
    return


@app.cell
def _(mo):
    load = mo.ui.slider(start=0.6, stop=1.4, step=0.2, value=1.0, label="Load", show_value=True)
    load
    return (load,)


@app.cell
def _(alt, algorithms, colour, comparison, load, mix):
    _rows = comparison[(comparison["mix"] == mix.value) & ((comparison["load"] - load.value).abs() < 1e-9)]
    _per_resource = _rows.melt(
        id_vars=["algorithm"],
        value_vars=["utilization_cores", "utilization_ram", "utilization_bandwidth"],
        var_name="resource",
        value_name="utilization",
    )
    _per_resource["resource"] = _per_resource["resource"].map(
        {"utilization_cores": "Cores", "utilization_ram": "Memory", "utilization_bandwidth": "Bandwidth"}
    )
    alt.Chart(_per_resource).mark_bar().encode(
        x=alt.X("algorithm:N", title=None, sort=algorithms, axis=alt.Axis(labels=False, ticks=False)),
        y=alt.Y("mean(utilization):Q", title="Utilization", axis=alt.Axis(format=".0%")),
        color=colour,
        column=alt.Column("resource:N", title=None, sort=["Cores", "Memory", "Bandwidth"]),
        tooltip=[
            alt.Tooltip("algorithm:N", title="Algorithm"),
            alt.Tooltip("resource:N", title="Resource"),
            alt.Tooltip("mean(utilization):Q", title="Utilization", format=".1%"),
        ],
    ).properties(width=170, height=260, title=f"Utilization per resource at load {load.value:.1f}")
    return


@app.cell
def _(mo):
    mo.md("""
    ## Balance weight

    Resource-aware allocation scores a host by Best Fit's spare capacity plus a weight times its imbalance. A weight of
    0 is Best Fit itself; the default is 3. Loads from 0.8 to 1.4 are pooled, since at 0.6 nearly everything fits.
    """)
    return


@app.cell
def _(alt, balance_weight, mix):
    _rows = balance_weight[(balance_weight["mix"] == mix.value) & (balance_weight["load"] >= 0.8)]

    def against_weight(field, title, axis_format):
        return (
            alt.Chart(_rows)
            .mark_line(point=True, color="#5470c6")
            .encode(
                x=alt.X("balance_weight:Q", title="Balance weight"),
                y=alt.Y(
                    f"mean({field}):Q", title=title, axis=alt.Axis(format=axis_format), scale=alt.Scale(zero=False)
                ),
                tooltip=[
                    alt.Tooltip("balance_weight:Q", title="Weight"),
                    alt.Tooltip(f"mean({field}):Q", title=title, format=axis_format),
                ],
            )
            .properties(width=270, height=240, title=title)
        )

    against_weight("accepted_demand", "Accepted demand", ".0%") | against_weight(
        "load_imbalance", "Load imbalance", ".3f"
    )
    return


@app.cell
def _(mo):
    mo.md("""
    ## Decision time

    How long each algorithm takes to choose a host, per request: finding the hosts with room and picking one, without
    CloudSim creating the VM. Medians over every run; the numbers vary from machine to machine.
    """)
    return


@app.cell
def _(alt, algorithms, colour, decision_time):
    _per_request = decision_time.assign(
        microseconds_per_request=decision_time["decision_microseconds"] / decision_time["requests"]
    )
    alt.Chart(_per_request).mark_bar().encode(
        x=alt.X("algorithm:N", title=None, sort=algorithms),
        y=alt.Y("median(microseconds_per_request):Q", title="Decision time per request (µs)"),
        color=colour,
        tooltip=[
            alt.Tooltip("algorithm:N", title="Algorithm"),
            alt.Tooltip("median(microseconds_per_request):Q", title="Median µs per request", format=".2f"),
        ],
    ).properties(width=420, height=260, title="Decision time per request")
    return


if __name__ == "__main__":
    app.run()
