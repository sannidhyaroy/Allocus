# SPDX-License-Identifier: AGPL-3.0-or-later
"""Averages the experiment results in results/ into the small tables the report plots, in report/data/.

Run from the repository root with `uv run report/summarize.py`.
"""

from pathlib import Path

import pandas as pd

ROOT = Path(__file__).resolve().parent.parent
RESULTS = ROOT / "results"
DATA = ROOT / "report" / "data"

# Short column prefixes for pgfplots, which reads columns by name.
SHORT = {"Round Robin": "rr", "First Fit": "ff", "Best Fit": "bf", "Resource-aware": "ra"}
MEASURES = {"accepted_demand": "accepted", "utilization_average": "utilization", "load_imbalance": "imbalance"}


def with_accepted_demand(frame: pd.DataFrame) -> pd.DataFrame:
    accepted = frame[["accepted_cores", "accepted_ram", "accepted_bandwidth"]].mean(axis=1)
    return frame.assign(accepted_demand=accepted)


def main() -> None:
    DATA.mkdir(exist_ok=True)
    comparison = with_accepted_demand(pd.read_csv(RESULTS / "comparison.csv"))
    sweep = with_accepted_demand(pd.read_csv(RESULTS / "balance-weight.csv"))
    decision_time = pd.read_csv(RESULTS / "decision-time.csv")

    for mix, rows in comparison.groupby("mix"):
        means = rows.groupby(["load", "algorithm"])[list(MEASURES)].mean().unstack("algorithm")
        table = pd.DataFrame(index=means.index)
        for algorithm, short in SHORT.items():
            for measure, name in MEASURES.items():
                table[f"{short}_{name}"] = means[(measure, algorithm)]
        table.round(6).to_csv(DATA / f"load-{mix}.csv")

    for mix, rows in sweep[sweep["load"] >= 0.8].groupby("mix"):
        table = rows.groupby("balance_weight")[list(MEASURES)].mean().rename(columns=MEASURES)
        table.round(6).to_csv(DATA / f"balance-weight-{mix}.csv")

    per_request = decision_time["decision_microseconds"] / decision_time["requests"]
    timing = per_request.groupby(decision_time["algorithm"]).agg(["median", "mean"]).reindex(list(SHORT))
    timing.round(3).to_csv(DATA / "decision-time.csv", index_label="algorithm")

    spread = comparison.groupby(["mix", "load", "algorithm"])["accepted_demand"].agg(["std", "count"])
    widest = (1.96 * spread["std"] / spread["count"] ** 0.5).max()
    print(f"Wrote {len(list(DATA.glob('*.csv')))} tables to {DATA}")
    print(f"Widest 95% confidence half-width of accepted demand: {widest:.4f}")


if __name__ == "__main__":
    main()
