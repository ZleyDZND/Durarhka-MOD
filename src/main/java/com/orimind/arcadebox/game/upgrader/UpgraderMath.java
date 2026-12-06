package com.orimind.arcadebox.game.upgrader;

/** Шансы апгрейда: чем выше уровень, тем ниже шанс и выше риск потерять предмет. */
public final class UpgraderMath {

    private UpgraderMath() {}

    public static final int MAX_LEVEL = 10;
    public static final String LEVEL_KEY = "arcadebox_level";

    /** Шанс успеха 0..1 при попытке перейти с level на level + 1. */
    public static float successChance(int level) {
        float chance = 0.90f - level * 0.08f;
        if (chance < 0.05f) {
            chance = 0.05f;
        }
        if (chance > 0.95f) {
            chance = 0.95f;
        }
        return chance;
    }

    public static int successPercent(int level) {
        return Math.round(successChance(level) * 100f);
    }

    /** Насколько «ценнее» предмет на этом уровне. */
    public static float valueMultiplier(int level) {
        return 1f + level * 0.5f;
    }

    public static boolean canUpgrade(int level) {
        return level < MAX_LEVEL;
    }

    public static int clampLevel(int level) {
        if (level < 0) {
            return 0;
        }
        return Math.min(level, MAX_LEVEL);
    }

    /** Строка звёзд для имени предмета. */
    public static String stars(int level) {
        int count = clampLevel(level);
        StringBuilder sb = new StringBuilder(count);
        for (int i = 0; i < count; i++) {
            sb.append('\u2727');
        }
        return sb.toString();
    }
}
