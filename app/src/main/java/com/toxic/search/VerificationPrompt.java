package com.toxic.search;

/** UI policy for a single HabboDex verification navigation. No challenge interaction. */
final class VerificationPrompt {
    static final long WAIT_MS = 30_000L;
    enum Action { START_SILENT, WAIT, SHOW_EXISTING_PAGE }
    private boolean confirmed, timedOut;

    void reset() { confirmed = timedOut = false; }
    void pageStarted() { confirmed = false; }
    void challengeReceived() { confirmed = true; }
    void timeout() { timedOut = true; }
    boolean manualAvailable() { return confirmed && timedOut; }

    Action decide(boolean tapped, boolean attempted, boolean running, boolean navigating) {
        if (running) return Action.WAIT;
        if (tapped && navigating && manualAvailable()) return Action.SHOW_EXISTING_PAGE;
        if (!attempted || tapped) return Action.START_SILENT;
        return Action.WAIT;
    }
}
