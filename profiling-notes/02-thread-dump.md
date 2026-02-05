# Thread dump evidence

1) Find PID:

- jps -l

2) During freeze:

- jcmd <PID> Thread.print > threaddump.txt

Key evidence:

- "JavaFX Application Thread" shows it is executing:
    - ro.a3y.demo.freezedemo.MainApp.downloadSomeBytesBlocking(...)
    - ro.a3y.demo.freezedemo.MainApp.expensiveCpuWork(...)

Conclusion:
- Blocking I/O + CPU work is running on FX thread -> freezes UI event processing.
