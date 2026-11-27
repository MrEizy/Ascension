package net.zic.ascension.world_protection.api;

public record WorldModificationResult(
        Status status,
        int modified,
        int extended,
        int unchanged,
        int protectedBlocks,
        int unavailable,
        int conflicts,
        int capacityRejected,
        int failed
) {
    public enum Status {
        COMPLETED,
        QUEUE_FULL,
        POSITION_LIMIT_REACHED,
        SERVER_STOPPED,
        FAILED
    }

    public int processed() {
        return modified + extended + unchanged + protectedBlocks + unavailable + conflicts + capacityRejected + failed;
    }
}
