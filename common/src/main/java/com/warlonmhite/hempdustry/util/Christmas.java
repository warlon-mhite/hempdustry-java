package com.warlonmhite.hempdustry.util;

import java.time.Clock;
import java.time.Month;
import java.time.MonthDay;
import java.util.List;
import com.google.common.collect.ImmutableList;

/**
 * Christmas, as vanilla keeps it: 24, 25 and 26 December, the days its chests are gift-wrapped
 * ({@code SpecialDates.CHRISTMAS_RANGE}, read by {@code ChestRenderer} and the chest's item model). Each side
 * reads its own clock, as vanilla's chest does: what a client draws follows the player's date, what the
 * server sends follows the server's.
 *
 * <p>Only ever a look: nothing read here gives an item, a block or an advancement, and nothing it changes
 * stays in the world after the day.
 */
public final class Christmas {
    /** The days, in the order of the calendar. The Stash Jar's item definitions name the same three. */
    public static final List<MonthDay> DAYS = ImmutableList.of(
            MonthDay.of(Month.DECEMBER, 24), MonthDay.of(Month.DECEMBER, 25), MonthDay.of(Month.DECEMBER, 26));

    private static volatile Clock clock = Clock.systemDefaultZone();

    private Christmas() {
    }

    /** Whether it is Christmas by this side's clock. */
    public static boolean today() {
        return on(clock);
    }

    /** Whether it is Christmas by {@code clock}, in its own time zone. */
    public static boolean on(Clock clock) {
        return DAYS.contains(MonthDay.now(clock));
    }

    /**
     * Runs {@code action} with this side's date read off {@code during} instead of the real one, and puts the
     * real clock back after it. How a test sets the day: what it runs happens inside the call, on one thread.
     */
    public static void during(Clock during, Runnable action) {
        Clock was = clock;
        clock = during;
        try {
            action.run();
        } finally {
            clock = was;
        }
    }
}
