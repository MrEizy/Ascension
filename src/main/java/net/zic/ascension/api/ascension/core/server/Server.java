package net.zic.ascension.api.ascension.core.server;

/**
 * A Server which operates on Components, it has a list of required components
 */
public class Server {
    private boolean enabled;

    public Server(boolean enabled) {
        this.enabled = enabled;
    }

    public void disable() {
        enabled = false;
    }

    public void enable() {
        enabled = true;
    }
}

