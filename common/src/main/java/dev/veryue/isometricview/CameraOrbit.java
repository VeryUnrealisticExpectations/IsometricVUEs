package dev.veryue.isometricview;

import java.util.ArrayDeque;
import java.util.Queue;

public class CameraOrbit {

    private static final float INITIAL_YAW = 45.0F;
    private static final float QUARTER_TURN = 90.0F;
    private static final long TURN_DURATION_MS = 300L;

    private final Queue<Integer> pendingTurns = new ArrayDeque<>();
    private int quarterTurns;
    private int turnDirection;
    private long turnStartedAt;
    private float yaw = INITIAL_YAW;

    public void queueTurn(boolean left) {
        pendingTurns.add(left ? 1 : -1);
    }

    public float getYaw() {
        return yaw;
    }

    public float updateYaw(long now) {
        if (turnDirection != 0 && now - turnStartedAt >= TURN_DURATION_MS) {
            quarterTurns = Math.floorMod(quarterTurns + turnDirection, 4);
            turnDirection = 0;
        }
        if (turnDirection == 0 && !pendingTurns.isEmpty()) {
            turnDirection = pendingTurns.remove();
            turnStartedAt = now;
        }

        float startYaw = INITIAL_YAW + quarterTurns * QUARTER_TURN;
        if (turnDirection == 0) {
            yaw = startYaw;
        } else {
            float progress = (float)(now - turnStartedAt) / TURN_DURATION_MS;
            float eased = progress * progress * (3.0F - 2.0F * progress);
            yaw = startYaw + turnDirection * QUARTER_TURN * eased;
        }
        return yaw;
    }

    public void reset() {
        pendingTurns.clear();
        quarterTurns = 0;
        turnDirection = 0;
        yaw = INITIAL_YAW;
    }
}
