graph:
    python jmh_plot.py build/jmh.json --x loanCount --facet delayMs --outdir plots --save-csv jmh.csv
    python jmh_plot.py build/jmh.json --filter-bench ".*(stream_api|loop|custom_collector).*"
