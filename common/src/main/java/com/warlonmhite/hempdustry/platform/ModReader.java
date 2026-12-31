package com.warlonmhite.hempdustry.platform;

import com.warlonmhite.hempdustry.Hempdustry;

/**
 * A call into another mod's API, compiled against one build of it and found at run time by its mod id only. Another
 * build may lack a method or a class the call names; the call then fails with a {@link LinkageError} (a
 * {@code NoSuchMethodError}, a {@code NoClassDefFoundError}) on the server thread, where nothing would catch it and the
 * server would stop. A reader that fails is left off from then on, with one warning, and the mod reads as if that mod
 * were not installed: a backpack worn in its slot, or kept in its own format, is then simply not seen.
 */
public final class ModReader {
    private final String mod;
    private volatile boolean failed;

    /** A reader of {@code mod}, named as the warning names it. */
    public ModReader(String mod) {
        this.mod = mod;
    }

    /** Runs {@code call}, unless an earlier one failed; a failure leaves this reader off. */
    public void read(Runnable call) {
        if (failed) {
            return;
        }
        try {
            call.run();
        } catch (LinkageError | RuntimeException e) {
            failed = true;
            Hempdustry.LOGGER.warn("This build of {} is not the one the mod knows; what a player keeps in it is not read "
                    + "until the game restarts", mod, e);
        }
    }

    /** Whether a call failed and this reader is off. */
    public boolean failed() {
        return failed;
    }
}
