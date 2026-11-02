# SPDX-License-Identifier: AGPL-3.0-or-later

import marimo

__generated_with = "0.25.2"
app = marimo.App(width="medium", app_title="Allocus walkthrough")


@app.cell
def _():
    import altair as alt
    import marimo as mo
    import pandas as pd

    return alt, mo, pd


@app.cell
def _(mo):
    mo.md("""
    # Allocus: the reference scenario, step by step

    Four requests arrive one at a time at a datacenter of three hosts, and each algorithm decides where each request
    goes. Every number below comes from CloudSim's own run: for each decision, what every host had free, whether the
    request fit, and how the algorithm rated it.
    """)
    return


@app.cell
def _(mo, pd):
    trace = pd.read_csv(mo.notebook_dir().parent / "results" / "reference-trace.csv")
    algorithms = list(dict.fromkeys(trace["algorithm"]))

    _first = trace[(trace["algorithm"] == algorithms[0]) & (trace["step"] == 1)]
    hosts = _first[["host", "free_cores", "free_ram", "free_bandwidth"]].rename(
        columns={"host": "Host", "free_cores": "Cores", "free_ram": "Memory (GB)", "free_bandwidth": "Bandwidth (Mbps)"}
    )
    requests = (
        trace[trace["algorithm"] == algorithms[0]]
        .drop_duplicates("step")[["request", "request_cores", "request_ram", "request_bandwidth"]]
        .rename(
            columns={
                "request": "Request",
                "request_cores": "Cores",
                "request_ram": "Memory (GB)",
                "request_bandwidth": "Bandwidth (Mbps)",
            }
        )
    )
    return algorithms, hosts, requests, trace


@app.cell
def _(hosts, mo, requests):
    mo.hstack(
        [
            mo.vstack([mo.md("### Hosts"), mo.ui.table(hosts, selection=None, show_column_summaries=False)]),
            mo.vstack(
                [
                    mo.md("### Requests, in arrival order"),
                    mo.ui.table(requests, selection=None, show_column_summaries=False),
                ]
            ),
        ],
        justify="start",
        gap=2,
    )
    return


@app.cell
def _(algorithms, mo):
    algorithm = mo.ui.radio(options=algorithms, value=algorithms[0], label="Algorithm", inline=True)
    step = mo.ui.slider(start=1, stop=4, step=1, value=1, label="Request", show_value=True)
    mo.vstack([algorithm, step])
    return algorithm, step


@app.cell
def _(algorithm, mo):
    rules = {
        "Round Robin": "The hosts take turns: the request goes to the first host with room, starting from the host "
        "after the one the previous request went to.",
        "First Fit": "The request goes to the first host, in host order, that has room for it.",
        "Best Fit": "The request goes to the host it would leave with the least spare capacity: for cores, memory "
        "and bandwidth, what would remain as a share of the host's capacity, added up. Lowest score wins.",
        "Resource-aware": "Best Fit's spare capacity plus 3 times the imbalance: how unevenly the host's cores, "
        "memory and bandwidth would be used afterwards. Lowest score wins.",
    }
    mo.callout(mo.md(f"**{algorithm.value}.** {rules[algorithm.value]}"), kind="info")
    return


@app.cell
def _(algorithm, step, trace):
    rows = trace[(trace["algorithm"] == algorithm.value) & (trace["step"] == step.value)]
    request = rows.iloc[0]
    chosen = rows[rows["chosen"]]["host"]
    chosen_host = chosen.iloc[0] if len(chosen) else None

    _earlier = trace[(trace["algorithm"] == algorithm.value) & (trace["step"] == step.value - 1) & trace["chosen"]]
    previous_host = _earlier["host"].iloc[0] if len(_earlier) else None
    return chosen_host, previous_host, request, rows


@app.cell
def _(algorithm, chosen_host, mo, previous_host, request, rows):
    _need = (
        f"**{request['request']}** needs {request['request_cores']} cores, {request['request_ram']} GB and "
        f"{request['request_bandwidth']} Mbps."
    )
    _with_room = ", ".join(rows[rows["fits"]]["host"]) or "none"
    if chosen_host is None:
        _outcome = f"No host has room for it, so **{request['request']} is rejected**."
    elif algorithm.value == "Round Robin":
        _start = "H1" if previous_host is None else f"the host after {previous_host}"
        _outcome = f"Starting from {_start}, the first host with room is **{chosen_host}**."
    elif algorithm.value == "First Fit":
        _outcome = f"The first host with room is **{chosen_host}**."
    else:
        _outcome = f"**{chosen_host}** has the lowest score."
    mo.md(f"{_need} Hosts with room: {_with_room}. {_outcome}")
    return


@app.cell
def _(mo, rows):
    _table = rows[["host", "free_cores", "free_ram", "free_bandwidth", "fits", "spare", "imbalance", "score", "chosen"]]
    _table = _table.assign(
        fits=_table["fits"].map({True: "yes", False: "no"}),
        chosen=_table["chosen"].map({True: "✔", False: ""}),
    ).rename(
        columns={
            "host": "Host",
            "free_cores": "Free cores",
            "free_ram": "Free memory (GB)",
            "free_bandwidth": "Free bandwidth (Mbps)",
            "fits": "Fits",
            "spare": "Spare after",
            "imbalance": "Imbalance after",
            "score": "Score",
            "chosen": "Chosen",
        }
    )
    mo.ui.table(
        _table.round(3),
        selection=None,
        show_column_summaries=False,
        format_mapping={"Spare after": "{:.3f}", "Imbalance after": "{:.3f}", "Score": "{:.3f}"},
    )
    return


@app.cell
def _(alt, hosts, rows):
    _capacity = hosts.set_index("Host")
    _used = []
    for _, _row in rows.iterrows():
        _total = _capacity.loc[_row["host"]]
        for _resource, _free, _all in [
            ("Cores", _row["free_cores"], _total["Cores"]),
            ("Memory", _row["free_ram"], _total["Memory (GB)"]),
            ("Bandwidth", _row["free_bandwidth"], _total["Bandwidth (Mbps)"]),
        ]:
            _used.append({"host": _row["host"], "resource": _resource, "used": 1 - _free / _all})
    alt.Chart(alt.Data(values=_used)).mark_bar().encode(
        x=alt.X("resource:N", title=None, sort=["Cores", "Memory", "Bandwidth"]),
        y=alt.Y(
            "used:Q", title="In use before this request", axis=alt.Axis(format=".0%"), scale=alt.Scale(domain=[0, 1])
        ),
        color=alt.Color("resource:N", title="Resource", sort=["Cores", "Memory", "Bandwidth"]),
        column=alt.Column("host:N", title=None),
        tooltip=[
            alt.Tooltip("host:N", title="Host"),
            alt.Tooltip("resource:N", title="Resource"),
            alt.Tooltip("used:Q", title="In use", format=".0%"),
        ],
    ).properties(width=150, height=220, title="Hosts before this request")
    return


@app.cell
def _(mo):
    mo.md("""
    ## Where every request went
    """)
    return


@app.cell
def _(algorithms, mo, trace):
    _decided = trace.groupby(["algorithm", "request"], sort=False).apply(
        lambda group: group.loc[group["chosen"], "host"].iloc[0] if group["chosen"].any() else "rejected",
        include_groups=False,
    )
    _summary = _decided.unstack("request").reindex(algorithms)
    _summary.index.name = "Algorithm"
    mo.ui.table(_summary.reset_index(), selection=None, show_column_summaries=False)
    return


if __name__ == "__main__":
    app.run()
