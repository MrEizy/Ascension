package net.zic.ascension.api.ascension.core.alchemy;

public final class AlchemyYield {
    public static final int MAX_PILLS = 3;

    private AlchemyYield() {
    }

    public static int pillCount(int ingredientCount, double multiplier) {
        if (ingredientCount <= 0) return 0;
        int baseCount = 1;
        double yield = Double.isFinite(multiplier) && multiplier > 0.0D ? multiplier : 1.0D;
        return (int) Math.max(1L, Math.min(MAX_PILLS, Math.round(baseCount * yield)));
    }
}
