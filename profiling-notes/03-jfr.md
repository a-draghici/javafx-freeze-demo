# JFR evidence

During freeze:

- jcmd <PID> JFR.start name=freeze settings=profile duration=120s filename=freeze.jfr

What to look for:

- Hot methods on "JavaFX Application Thread"
- I/O events / Socket read
- CPU hotspots: expensiveCpuWork
  
Outcome:
- Confirms UI thread spent most time in downloadSomeBytesBlocking + expensiveCpuWork.
