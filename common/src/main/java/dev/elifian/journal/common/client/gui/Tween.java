package dev.elifian.journal.common.client.gui;

import net.minecraft.Util;
import net.minecraft.util.Mth;

public final class Tween {

    private static final float NANOS_PER_SECOND = 1.0e9f;

    private long start;
    private float seconds;
    private boolean started;

    public void start(float duration) {
        start = Util.getNanos();
        seconds = duration;
        started = true;
    }

    public void startAfter(float delay, float duration) {
        start = Util.getNanos() + (long) (delay * NANOS_PER_SECOND);
        seconds = duration;
        started = true;
    }

    public void stop() {
        started = false;
    }

    public boolean started() {
        return started;
    }

    public boolean running() {
        return started && progress() < 1.0f;
    }

    public float progress() {
        if (!started) return 0.0f;
        return Math.clamp((Util.getNanos() - start) / NANOS_PER_SECOND / seconds, 0.0f, 1.0f);
    }

    public float value(Ease ease) {
        return ease.apply(progress());
    }

    @FunctionalInterface
    public interface Ease {

        Ease LINEAR = t -> t;
        Ease SINE_OUT = t -> Mth.sin(t * Mth.HALF_PI);
        Ease QUAD_IN_OUT = t -> t < 0.5f ? 2.0f * t * t : 1.0f - 2.0f * (1.0f - t) * (1.0f - t);

        float apply(float t);

        static Ease backOut(float overshoot) {
            return t -> 1.0f + (overshoot + 1.0f) * (t - 1.0f) * (t - 1.0f) * (t - 1.0f) + overshoot * (t - 1.0f) * (t - 1.0f);
        }

        static Ease backIn(float overshoot) {
            return t -> (overshoot + 1.0f) * t * t * t - overshoot * t * t;
        }
    }
}
