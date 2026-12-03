package net.zic.ascension.world_protection.api;

public interface ModificationTicket extends AutoCloseable {
    enum Status {
        READY, DISABLED, MODIFIED, EXTENDED, UNCHANGED, PROTECTED, UNAVAILABLE, CONFLICT, CAPACITY_REJECTED, FAILED, CANCELLED
    }

    Status status();

    default boolean allowed() {
        return status() == Status.READY;
    }

    Status commit();

    @Override
    void close();
}
