package com.orimind.arcadebox.game.plinko;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Физика Плинко в нормализованных координатах 0..1.
 * Экран умножает x и y на размеры доски, поэтому игра не зависит от разрешения.
 */
public final class PlinkoSim {

    public static final int ROWS = 10;
    public static final float[] MULTIPLIERS = {9f, 3f, 1.5f, 0.8f, 0.4f, 0.3f, 0.4f, 0.8f, 1.5f, 3f, 9f};
    public static final int SLOTS = MULTIPLIERS.length;
    public static final int BET = 50;

    private static final float GRAVITY = 1.15f;
    private static final float KICK = 0.22f;
    private static final float BOUNCE_DAMP = 0.45f;

    public static final class Ball {
        public float x;
        public float y;
        public float vx;
        public float vy;
        public int nextRow;
        public int slot = -1;
        public float fade = 1f;

        Ball(float x) {
            this.x = x;
            this.y = 0f;
        }
    }

    private final Random random = new Random();

    public final List<Ball> balls = new ArrayList<>();
    public int balance = 1000;
    public int lastWin;
    public float lastMultiplier;
    public float winFlash;

    public boolean canDrop() {
        return balance >= BET;
    }

    public boolean drop() {
        if (!canDrop()) {
            return false;
        }
        balance -= BET;
        float jitter = (random.nextFloat() - 0.5f) * 0.02f;
        balls.add(new Ball(0.5f + jitter));
        return true;
    }

    public void reset() {
        balls.clear();
        balance = 1000;
        lastWin = 0;
        lastMultiplier = 0f;
        winFlash = 0f;
    }

    /** Y-координата ряда пегов, 0..1. */
    public static float rowY(int row) {
        return (row + 1) / (float) (ROWS + 2);
    }

    /** Количество пегов в ряду. */
    public static int pegsInRow(int row) {
        return row + 3;
    }

    public void update(float dt) {
        float step = Math.min(dt, 0.05f);
        if (winFlash > 0f) {
            winFlash = Math.max(0f, winFlash - step * 1.5f);
        }

        Iterator<Ball> it = balls.iterator();
        while (it.hasNext()) {
            Ball ball = it.next();

            if (ball.slot >= 0) {
                ball.fade -= step * 2f;
                if (ball.fade <= 0f) {
                    it.remove();
                }
                continue;
            }

            ball.vy += GRAVITY * step;
            ball.y += ball.vy * step;
            ball.x += ball.vx * step;
            ball.vx *= (1f - 2.2f * step);

            if (ball.x < 0.01f) {
                ball.x = 0.01f;
                ball.vx = Math.abs(ball.vx);
            } else if (ball.x > 0.99f) {
                ball.x = 0.99f;
                ball.vx = -Math.abs(ball.vx);
            }

            if (ball.nextRow < ROWS && ball.y >= rowY(ball.nextRow)) {
                ball.nextRow++;
                ball.vx = (random.nextBoolean() ? 1f : -1f) * (KICK * (0.7f + random.nextFloat() * 0.6f));
                ball.vy *= BOUNCE_DAMP;
            }

            if (ball.y >= 1f) {
                ball.y = 1f;
                land(ball);
            }
        }
    }

    private void land(Ball ball) {
        int slot = (int) (ball.x * SLOTS);
        if (slot < 0) {
            slot = 0;
        } else if (slot >= SLOTS) {
            slot = SLOTS - 1;
        }
        ball.slot = slot;
        lastMultiplier = MULTIPLIERS[slot];
        lastWin = Math.round(BET * lastMultiplier);
        balance += lastWin;
        winFlash = 1f;
    }
}
