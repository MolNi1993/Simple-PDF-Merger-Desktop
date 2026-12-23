package app.simplepdfmerger;

/** Thread-safe progress of the current run. */
final class Progress {
    private boolean running, success;
    private double fraction;
    private long started, finished;
    private Msg phase = new Msg("phase_ready");

    private static long now() { return System.nanoTime() / 1_000_000; }

    synchronized void begin() {
        running = true; success = false; fraction = 0; started = now(); finished = 0; phase = new Msg("phase_prepare");
    }

    synchronized void update(double value, Msg text) { fraction = Math.max(fraction, Math.min(.999, value)); phase = text; }

    synchronized void finish(boolean ok, Msg text) {
        running = false; success = ok; if (ok) fraction = 1; finished = now(); phase = text;
    }

    synchronized void reset() { running = false; success = false; fraction = 0; started = finished = 0; phase = new Msg("phase_ready"); }

    synchronized Snapshot snapshot() {
        long elapsed = started == 0 ? 0 : Math.max(0, (running ? now() : finished) - started);
        return new Snapshot(running, success, fraction, elapsed, phase);
    }

    record Snapshot(boolean running, boolean success, double fraction, long elapsed, Msg phase) {
        int percent() { return success ? 100 : Math.min(99, (int) (fraction * 100)); }

        String remaining(Texts texts) {
            if (success) return texts.duration(0);
            if (!running) return "—";
            if (fraction < .02 || elapsed < 1500) return texts.get("remaining_calc");
            return texts.get("remaining_approx", texts.duration(Math.max(1000, (long) (elapsed * (1 - fraction) / fraction))));
        }
    }
}
