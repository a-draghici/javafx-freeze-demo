# JavaFX UI Freeze Demo (Maven, cross-platform)

Demo repo for diagnosing and fixing JavaFX UI freezes using a repeatable workflow:
**repro → evidence (thread dump + JFR) → root cause → fix → verification**.

This repository is intentionally small and enterprise-friendly: it shows *how I work* on UI freeze issues,
not a full product.

---

## What this demo contains

- A minimal JavaFX app with:
    - a **bad** button that triggers a UI freeze by doing blocking work on the **JavaFX Application Thread**
    - a **good** button that runs the same work in the background and keeps the UI responsive
    - a small heartbeat indicator to visibly show responsiveness

- `profiling-notes/` with short, structured notes:
    - `01-repro.md` – environment + steps to reproduce
    - `02-thread-dump.md` – thread dump capture + key evidence
    - `03-jfr.md` – JFR capture + what to look for
    - `04-root-cause-and-fix.md` – root cause + fix summary + verification

---

## Requirements

- JDK 17+ recommended (works best with 17/21)
- Maven 3.8+
- Internet access (the demo uses `https://github.com/a-draghici/javafx-freeze-demo/tree/main` for a small download)

---

## Run

```bash
mvn -v
mvn -q javafx:run
```

If your environment requires explicit JavaFX configuration, ensure you are using a standard JDK + Maven setup.
This demo uses `javafx-maven-plugin`.

---

## Reproduce the UI freeze

1) Start the app:

- `mvn -q javafx:run`

2) Click:

- **"Trigger UI Freeze (bad)"**

Expected behavior (for the *bad* path):

- UI becomes unresponsive for several seconds (heartbeat/ticks stop updating)
- window may stop repainting during the freeze

---

## Verify the fix behavior

Click:

- **"Non-blocking version (good)"**

Expected behavior:

- UI remains responsive (heartbeat continues, window repaints)
- operation completes and updates the status when done

---

## Evidence capture (cross-platform)

### 1) Find the PID

```bash
jps -l
```

### 2) Thread dump (during the freeze)

While the UI is frozen:

```bash
jcmd <PID> Thread.print > threaddump.txt
```

What you should see:

- `JavaFX Application Thread` is executing blocking work (download/parsing) instead of processing UI events.

### 3) JFR recording (during the freeze)

```bash
jcmd <PID> JFR.start name=freeze settings=profile duration=120s filename=freeze.jfr
```

What to look for:

- hot methods on `JavaFX Application Thread`
- CPU hotspots and/or I/O activity during the freeze window

---

## Notes on typical real-world JavaFX freeze causes

Common enterprise patterns:

- blocking I/O on FX thread (HTTP, DB, file reads, decompression)
- heavy parsing/transforms on FX thread
- expensive cell factories (TableView/ListView)
- CSS/layout thrash
- `Platform.runLater` floods and binding cascades
- lock contention / deadlocks involving FX thread

This demo uses a simplified blocking-work scenario to keep reproduction deterministic.

---

## Repository layout

```
src/main/java/.../MainApp.java        # the demo app (bad vs good paths)
profiling-notes/                      # short "profiling notes" deliverables
  01-repro.md
  02-thread-dump.md
  03-jfr.md
  04-root-cause-and-fix.md
```

---

## License

Use this demo freely as a template for internal diagnostics and documentation.
