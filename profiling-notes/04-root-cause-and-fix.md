# Root cause and fix

Root cause:

- Event handler runs blocking I/O + CPU work on JavaFX Application Thread.

Fix:

- Move work to background thread (Task/Service/Executor) and update UI using Platform.runLater.

Verification:

- Heartbeat continues during operation.
- UI remains responsive.
