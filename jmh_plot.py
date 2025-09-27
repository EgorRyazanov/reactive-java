#!/usr/bin/env python3
"""
jmh_plot.py — Build quick charts from JMH JSON results.

Usage examples:
  python jmh_plot.py results.json
  python jmh_plot.py results.json --x loanCount --facet delayMs --outdir out
  python jmh_plot.py results.json --filter-bench ".*LoanStatisticsBenchmark.*" --save-csv jmh.csv

Notes:
- Expects input generated with: -rf json -rff results.json
- One chart per benchmark class/method; lines are split by --facet param (e.g., delayMs)
- x-axis should be a numeric @Param (e.g., loanCount)
"""

import argparse
import json
import re
from pathlib import Path
from collections import defaultdict

import matplotlib.pyplot as plt
import pandas as pd


def load_jmh_json(path: Path) -> pd.DataFrame:
    with path.open("r", encoding="utf-8") as f:
        data = json.load(f)

    rows = []
    for rec in data:
        # Some JMH JSON emitters put results inside "benchmarks"
        if isinstance(rec, dict) and "benchmarks" in rec and isinstance(rec["benchmarks"], list):
            for b in rec["benchmarks"]:
                rows.extend(_extract_rows_from_record(b))
        else:
            rows.extend(_extract_rows_from_record(rec))

    if not rows:
        return pd.DataFrame()

    df = pd.DataFrame(rows)
    # Try cast numeric columns
    for col in df.columns:
        if col in ("score", "scoreError", "forks", "threads"):
            df[col] = pd.to_numeric(df[col], errors="coerce")
    # Try cast @Param fields that look numeric
    param_cols = [c for c in df.columns if c.startswith("param_")]
    for c in param_cols:
        df[c] = pd.to_numeric(df[c], errors="ignore")
    return df


def _extract_rows_from_record(rec: dict):
    rows = []
    if not isinstance(rec, dict):
        return rows
    benchmark = rec.get("benchmark")  # e.g., loans.LoanStatisticsBenchmark.custom_collector
    mode = rec.get("mode")
    threads = rec.get("threads")
    forks = rec.get("forks")
    params = rec.get("params") or {}
    pm = rec.get("primaryMetric") or rec.get("primaryMetric".lower()) or {}
    score = pm.get("score")
    scoreError = pm.get("scoreError")
    scoreUnit = pm.get("scoreUnit")

    row = {
        "benchmark": benchmark,
        "mode": mode,
        "threads": threads,
        "forks": forks,
        "score": score,
        "scoreError": scoreError,
        "unit": scoreUnit,
    }
    # Flatten params as param_<name>
    for k, v in params.items():
        row[f"param_{k}"] = v
    rows.append(row)
    return rows


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("json_path", help="Path to JMH JSON file (from -rf json -rff ...)")
    ap.add_argument("--x", default="loanCount", help="Which @Param to use on X axis (default: loanCount)")
    ap.add_argument("--facet", default="delayMs", help="Which @Param splits lines (default: delayMs)")
    ap.add_argument("--filter-bench", default=None, help="Regex to filter benchmark full names")
    ap.add_argument("--metric", default="score", choices=["score"], help="Metric to plot (default: score)")
    ap.add_argument("--outdir", default="jmh_plots", help="Directory to save plots")
    ap.add_argument("--save-csv", default=None, help="Also save a flattened CSV table to this path")
    args = ap.parse_args()

    json_path = Path(args.json_path)
    df = load_jmh_json(json_path)
    if df.empty:
        print("No data parsed from JSON. Check the input file and format (-rf json).")
        return

    # Filter by benchmark regex if provided
    if args.filter_bench:
        rx = re.compile(args.filter_bench)
        df = df[df["benchmark"].astype(str).apply(lambda s: bool(rx.search(s)))]
        if df.empty:
            print("No rows matched --filter-bench regex.")
            return

    # Derive short benchmark name: class.method
    def short_name(full):
        if not isinstance(full, str):
            return str(full)
        parts = full.split(".")
        if len(parts) >= 2:
            return f"{parts[-2]}.{parts[-1]}"
        return full

    df["bench_short"] = df["benchmark"].apply(short_name)

    # Ensure x/facet columns exist
    xcol = f"param_{args.x}"
    fcol = f"param_{args.facet}"
    if xcol not in df.columns:
        raise SystemExit(f"Column for X not found: {xcol}. Available param_*: {[c for c in df.columns if c.startswith('param_')]}")
    if fcol not in df.columns:
        print(f"Facet column '{fcol}' not found; using a single line per benchmark.")
        df[fcol] = "all"

    # Optional CSV export
    if args.save_csv:
        Path(args.save_csv).parent.mkdir(parents=True, exist_ok=True)
        df.to_csv(args.save_csv, index=False)
        print(f"Saved CSV: {args.save_csv}")

    outdir = Path(args.outdir)
    outdir.mkdir(parents=True, exist_ok=True)

    # Plot: one figure per benchmark, lines by facet values
    for bench, g in df.groupby("bench_short"):
        fig = plt.figure()  # one chart per figure
        # For each facet, plot a line sorted by X
        for facet_value, gg in g.groupby(fcol):
            gg_sorted = gg.sort_values(by=xcol)
            plt.plot(gg_sorted[xcol], gg_sorted[args.metric], marker="o", label=str(facet_value))
        plt.xlabel(args.x)
        plt.ylabel(f"{args.metric} ({g['unit'].iloc[0] if 'unit' in g.columns and pd.notna(g['unit'].iloc[0]) else ''})")
        plt.title(bench)
        if g[fcol].nunique() > 1:
            plt.legend(title=args.facet, loc="best")
        out_path = outdir / f"{bench.replace('.', '_')}.png"
        plt.tight_layout()
        plt.savefig(out_path, dpi=150)
        plt.close(fig)
        print(f"Saved: {out_path}")


if __name__ == "__main__":
    main()


