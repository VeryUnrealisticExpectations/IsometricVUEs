package dev.veryue.isometricview;

import net.minecraft.util.Mth;

public class CameraZoom {

    private static final double ZOOM_PER_SCROLL = 0.125;
    private static final long TRANSITION_MS = 220L;
    private static final float WIDE_PITCH = 45.0F;
    private static final float CLOSE_PITCH = 15.0F;
    private static final float CLOSE_DISTANCE_BASE = 2.0F;
    private static final float CLOSE_DISTANCE_SCALE = 0.25F;
    private static final float SHOULDER_OFFSET_RATIO = 0.85F / 4.0F;

    private float progress;
    private float start;
    private float target;
    private float manualTarget;
    private boolean screenZoom;
    private long startedAt;

    public void scroll(double amount, long now) {
        manualTarget = (float) Mth.clamp(manualTarget + amount * ZOOM_PER_SCROLL, 0.0, 1.0);
        updateTarget(now);
    }

    public void setScreenZoom(boolean enabled, long now) {
        screenZoom = enabled;
        updateTarget(now);
    }

    private void updateTarget(long now) {
        float next = screenZoom ? 1.0F : manualTarget;
        if (target == next) {
            return;
        }

        update(now);
        start = progress;
        target = next;
        startedAt = now;
    }

    public void update(long now) {
        if (progress != target) {
            float time = Mth.clamp((float)(now - startedAt) / TRANSITION_MS, 0.0F, 1.0F);
            progress = time == 1.0F ? target : Mth.lerp(time * time * (3.0F - 2.0F * time), start, target);
        }
    }

    public float distance(float wideDistance, int configuredCloseDistance) {
        return Mth.lerp(progress, wideDistance, closeDistance(wideDistance, configuredCloseDistance));
    }

    public float pitch() {
        return Mth.lerp(progress, WIDE_PITCH, CLOSE_PITCH);
    }

    public float shoulderOffset(float wideDistance, int configuredCloseDistance) {
        return progress * progress * closeDistance(wideDistance, configuredCloseDistance) * SHOULDER_OFFSET_RATIO;
    }

    public void reset() {
        progress = 0.0F;
        target = 0.0F;
        manualTarget = 0.0F;
        screenZoom = false;
    }

    private static float closeDistance(float wideDistance, int configuredCloseDistance) {
        float requestedDistance = configuredCloseDistance == 0
                ? CLOSE_DISTANCE_BASE + wideDistance * CLOSE_DISTANCE_SCALE : configuredCloseDistance;
        return Math.min(requestedDistance, wideDistance - 1.0F);
    }
}
