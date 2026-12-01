package net.zic.ascension.world_protection.restoration;

public record RestorationOrder(long eligibleAt, int height) implements Comparable<RestorationOrder> {
    private static final int WAVE_TICKS = 20;
    private static final int LAYER_HEIGHT = 4;
    private static final int UNORDERED_HEIGHT = Integer.MIN_VALUE;

    public static RestorationOrder of(long deadline, int height, boolean progressive) {
        if (!progressive) {
            return new RestorationOrder(deadline, UNORDERED_HEIGHT);
        }
        long remainder = Math.floorMod(deadline, WAVE_TICKS);
        long offset = remainder == 0 ? 0 : WAVE_TICKS - remainder;
        long eligibleAt = deadline > Long.MAX_VALUE - offset ? Long.MAX_VALUE : deadline + offset;
        return new RestorationOrder(eligibleAt, height);
    }

    public boolean progressive() {
        return height != UNORDERED_HEIGHT;
    }

    public int layer() {
        return Math.floorDiv(height, LAYER_HEIGHT);
    }

    @Override
    public int compareTo(RestorationOrder other) {
        int time = Long.compare(eligibleAt, other.eligibleAt);
        return time != 0 ? time : Integer.compare(height, other.height);
    }
}
