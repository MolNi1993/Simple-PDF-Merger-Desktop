package app.simplepdfmerger;

import java.io.IOException;

/**
 * Keeps the computer from going to sleep while a merge is running; the screen may still turn off.
 * Must be opened and closed on the same thread, because Windows ties the request to the thread.
 */
final class KeepAwake implements AutoCloseable {
    private Process inhibitor;

    KeepAwake(RunLog log) {
        try {
            if (Dirs.WINDOWS) Windows.setThreadExecutionState(Windows.ES_CONTINUOUS | Windows.ES_SYSTEM_REQUIRED);
            // "cat" ends as soon as this process closes its input or dies, and with it the block on sleeping.
            else inhibitor = new ProcessBuilder("systemd-inhibit", "--what=sleep:idle", "--who=" + Main.NAME, "--why=Merging PDF files", "--mode=block", "cat")
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        } catch (IOException ex) { log.info("KEEP AWAKE", "not available: " + ex.getMessage()); }
        catch (Throwable ex) { log.error("KEEP AWAKE", ex); }
    }

    @Override public void close() {
        if (inhibitor != null) {
            try { inhibitor.getOutputStream().close(); } catch (IOException ignored) { /* already ended */ }
            inhibitor.destroy();
        }
        if (Dirs.WINDOWS) try { Windows.setThreadExecutionState(Windows.ES_CONTINUOUS); } catch (Throwable ignored) { /* ends with the thread */ }
    }
}
