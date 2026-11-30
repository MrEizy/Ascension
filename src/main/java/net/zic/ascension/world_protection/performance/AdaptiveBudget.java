package net.zic.ascension.world_protection.performance;

public final class AdaptiveBudget {
    private static final long MIB = 1024L * 1024L;
    private static final long ESTIMATED_ADMISSION_BYTES = 512L;
    private static final int SAMPLE_INTERVAL = 256;
    private static final long MAX_WORK_NANOS = 8_000_000L;
    public static final int MAX_ATTEMPTS = 16_384;

    private long remainingAdmissions;
    private long headroom;
    private long reserve;
    private int admissionsSinceSample = SAMPLE_INTERVAL;
    private boolean pressured;
    private int starvedTicks;
    private long lastBudgetNanos;
    private long peakBudgetNanos;
    private long rejected;

    public void sampleMemory() {
        Runtime runtime = Runtime.getRuntime();
        sampleMemory(runtime.maxMemory(), runtime.totalMemory() - runtime.freeMemory());
    }

    void sampleMemory(long max, long used) {
        headroom = Math.max(0L, max - used);
        reserve = Math.min(max / 3, Math.max(64 * MIB, Math.min(512 * MIB, max / 8)));
        if (pressured) {
            pressured = headroom < reserve + reserve / 4;
        } else {
            pressured = headroom <= reserve;
        }
        remainingAdmissions = pressured ? 0L : Math.max(0L, headroom - reserve) / ESTIMATED_ADMISSION_BYTES;
        admissionsSinceSample = 0;
    }

    public boolean admit() {
        if (admissionsSinceSample >= SAMPLE_INTERVAL || remainingAdmissions == 0 && !pressured) {
            sampleMemory();
        }
        if (remainingAdmissions == 0) {
            rejected++;
            return false;
        }
        remainingAdmissions--;
        admissionsSinceSample++;
        return true;
    }

    public long restorationBudget(long targetTickNanos, long elapsedNanos) {
        long target = Math.max(1L, targetTickNanos);
        long spare = Math.max(0L, target - target / 5 - Math.max(0L, elapsedNanos));
        long budget = Math.min(MAX_WORK_NANOS, Math.min(target / 5, spare));
        if (budget == 0) {
            if (++starvedTicks >= 20) {
                budget = 1L;
                starvedTicks = 0;
            }
        } else {
            starvedTicks = 0;
        }
        lastBudgetNanos = budget;
        peakBudgetNanos = Math.max(peakBudgetNanos, budget);
        return budget;
    }

    public String report() {
        return " | budgetNs=" + lastBudgetNanos + " | peakBudgetNs=" + peakBudgetNanos
                + " | heapHeadroomMiB=" + headroom / MIB + " | heapReserveMiB=" + reserve / MIB
                + " | memoryPressure=" + pressured + " | memoryRejected=" + rejected;
    }
}
