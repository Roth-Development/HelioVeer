package it.helioveer.app;

/**
 * Android-independent policy. Times are elapsed realtime, never the adjustable wall clock.
 *
 * <p>Reconnect policy:
 * <ul>
 *   <li>{@code 2 -> 0 -> 2} and {@code 2 -> 1 -> 2} immediately start a new session.</li>
 *   <li>Continuous {@code connection < 0} lasting at least {@link #UNAVAILABLE_THRESHOLD_MS}
 *       elapsed realtime starts a new session when {@code connection == 2} returns; shorter
 *       provider glitches do not interrupt the active session.</li>
 *   <li>Fast {@code 2 -> 2} reconnects where the provider never reports {@code 0}, {@code 1},
 *       or a sustained {@code < 0} state are a known provider-level boundary and remain
 *       idempotent within the same solar slot and target.</li>
 * </ul>
 */
public final class AutomationState {
    public static final long UNAVAILABLE_THRESHOLD_MS = 5000L;
    public boolean connected, pending, inFlight, temporary;
    public long generation, notified = -1, dismissed = -1, retryAt, unavailableSince = -1;
    public String slot = "", target = "night";

    public boolean reconcile(int connection, String newSlot, String desired) {
        return reconcile(connection, newSlot, desired, 0);
    }

    public boolean reconcile(int connection, String newSlot, String desired, long now) {
        if (connection < 0) {
            if (unavailableSince < 0 || now < unavailableSince) unavailableSince = now;
            return false;
        }
        boolean sustainedUnavailable = unavailableSince >= 0 && now >= unavailableSince
                && now - unavailableSince >= UNAVAILABLE_THRESHOLD_MS;
        unavailableSince = -1;
        boolean wasConnected = connected;
        connected = connection == 2;
        if (!connected) {
            inFlight = false;
            pending = temporary;
            retryAt = 0;
            return false;
        }
        boolean newSession = !wasConnected || sustainedUnavailable;
        boolean newTime = !slot.isEmpty() && (!slot.equals(newSlot)||!target.equals(desired));
        target = desired;
        slot = newSlot;
        if (newSession || newTime) {
            generation++;
            pending = true;
            retryAt = 0;
            return true;
        }
        return false;
    }

    public boolean canStart(boolean enabled, boolean unlocked, long now) {
        return enabled && connected && pending && !inFlight && unlocked && now >= retryAt;
    }
    public boolean shouldNotify(boolean enabled) {
        return enabled && connected && pending && notified != generation && dismissed != generation;
    }
    public void markNotified() { notified = generation; }
    public void dismiss(long event) { if (event == generation) dismissed = event; }
    public void start() { inFlight = true; }
    public void interrupted(long now) { inFlight = false; pending = true; retryAt = now + 30000L; }
    public void completed(long event) {
        if (event != generation) return;
        inFlight = false;
        pending = false; temporary = false; retryAt = 0;
    }
    public void recoverAfterProcessDeath() { if (inFlight) { pending = true; inFlight = false; } }
}
