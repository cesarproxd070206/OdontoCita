package com.odontocita.security;

import java.time.Clock;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

public final class LoginThrottle {

    public static final int WINDOW_SECONDS = 300;
    private static final int MAX_ATTEMPTS = 10;
    private static final int MAX_ADDRESSES = 4096;

    private final Map<String, Window> addresses = new HashMap<>();
    private final Clock clock;

    public LoginThrottle(Clock clock) {
        this.clock = clock;
    }

    public synchronized boolean allow(String address) {
        long now = clock.millis();
        addresses.values().removeIf(window -> window.endsAt <= now);
        Window window = addresses.get(address);
        if (window == null) {
            if (addresses.size() >= MAX_ADDRESSES) {
                return false;
            }
            window = new Window(now + Duration.ofSeconds(WINDOW_SECONDS).toMillis());
            addresses.put(address, window);
        }
        if (window.attempts >= MAX_ATTEMPTS) {
            return false;
        }
        window.attempts++;
        return true;
    }

    private static final class Window {

        private final long endsAt;
        private int attempts;

        private Window(long endsAt) {
            this.endsAt = endsAt;
        }
    }
}
