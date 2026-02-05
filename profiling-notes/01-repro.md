# Repro

Environment:

- OS: Windows 10 Enterprise LTSC x64 21H2
- JDK: Liberica 21.0.10
- JavaFX: 21

Run:

- mvn javafx:run

Steps:

1. Click "Trigger UI Freeze (bad)"
2. Observe heartbeat stops, UI doesn't repaint/respond.

Expected:

- UI remains responsive during operation.

Observed:

- UI freezes for ~8-10s.
