package com.orimind.arcadebox.client.ui;

/** Функции плавности для анимаций. Аргумент t ожидается в диапазоне 0..1. */
public final class Easing {

    private Easing() {}

    public static float clamp01(float t) {
        return t < 0f ? 0f : (t > 1f ? 1f : t);
    }

    public static float clamp(float v, float min, float max) {
        return v < min ? min : (v > max ? max : v);
    }

    public static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    public static float outCubic(float t) {
        float f = 1f - clamp01(t);
        return 1f - f * f * f;
    }

    public static float inOutCubic(float t) {
        float x = clamp01(t);
        if (x < 0.5f) {
            return 4f * x * x * x;
        }
        float f = -2f * x + 2f;
        return 1f - (f * f * f) / 2f;
    }

    public static float outBack(float t) {
        float x = clamp01(t);
        float c1 = 1.70158f;
        float c3 = c1 + 1f;
        float f = x - 1f;
        return 1f + c3 * f * f * f + c1 * f * f;
    }

    public static float outElastic(float t) {
        float x = clamp01(t);
        if (x <= 0f || x >= 1f) {
            return x;
        }
        float c4 = (float) (2.0 * Math.PI / 3.0);
        return (float) (Math.pow(2.0, -10.0 * x) * Math.sin((x * 10.0 - 0.75) * c4) + 1.0);
    }

    /** Плавная пульсация 0..1..0 для «дыхания» подсветки. */
    public static float pulse(float seconds, float speed) {
        return 0.5f + 0.5f * (float) Math.sin(seconds * speed);
    }

    /** Экспоненциальное сглаживание значения, не зависящее от FPS. */
    public static float approach(float current, float target, float speed, float dt) {
        float k = 1f - (float) Math.exp(-speed * dt);
        return current + (target - current) * k;
    }
}
