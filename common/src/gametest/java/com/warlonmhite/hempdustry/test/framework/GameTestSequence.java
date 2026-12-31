package com.warlonmhite.hempdustry.test.framework;

import net.minecraft.gametest.framework.GameTestAssertException;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Steps of a test taken one after the other, the newer lines' {@code GameTestSequence} for the part of it the
 * tests use: a step that waits holds the ones after it back, tick after tick, until it runs without an assertion
 * failing; every step that can run in a tick does. At the test's timeout, the failure of the step still waited for
 * is the test's.
 */
public final class GameTestSequence {
    private final GameTestInfo parent;
    private final Deque<Step> steps = new ArrayDeque<>();
    /** The tick the last step ended on, which an idle after it counts from. */
    private long lastTick;

    /** What a step does; it is over when this returns, and tried again next tick when an assertion fails in it. */
    private interface Step {
        void run(long tick);
    }

    GameTestSequence(GameTestInfo parent) {
        this.parent = parent;
        this.lastTick = parent.getTick();
    }

    /** Tries {@code criterion} every tick until no assertion fails in it. */
    public GameTestSequence thenWaitUntil(Runnable criterion) {
        steps.add(tick -> criterion.run());
        return this;
    }

    /** Lets {@code ticks} ticks pass after the step before. */
    public GameTestSequence thenIdle(int ticks) {
        return thenExecuteAfter(ticks, () -> { });
    }

    /** Runs {@code action} once; an assertion failing in it fails the test. */
    public GameTestSequence thenExecute(Runnable action) {
        steps.add(tick -> runOnce(action));
        return this;
    }

    /** Runs {@code action} once, {@code ticks} ticks after the step before; an assertion failing in it fails the test. */
    public GameTestSequence thenExecuteAfter(int ticks, Runnable action) {
        steps.add(tick -> {
            if (tick < lastTick + ticks) {
                throw new GameTestAssertException("Waiting");
            }
            runOnce(action);
        });
        return this;
    }

    /** The test passes once every step before this one is over. */
    public void thenSucceed() {
        steps.add(tick -> parent.succeed());
    }

    /** One tick: every step that can run now does. {@code last} is the test's timeout: a step still waiting then fails it. */
    void tick(long tick, boolean last) {
        while (!steps.isEmpty() && !parent.isDone()) {
            try {
                steps.peek().run(tick);
            } catch (GameTestAssertException waiting) {
                if (last) {
                    parent.fail(waiting);
                }
                return;
            } catch (Throwable t) {
                parent.fail(t);
                return;
            }
            steps.poll();
            lastTick = tick;
        }
    }

    private void runOnce(Runnable action) {
        try {
            action.run();
        } catch (GameTestAssertException failed) {
            parent.fail(failed);
        }
    }
}
