package com.odontocita.security;

import java.time.Clock;
import java.time.Instant;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LoginThrottleTest {

    @Test
    void capsAttemptsPerAddressAndExpiresWindow() {
        var clock = mock(Clock.class);
        when(clock.millis()).thenReturn(Instant.EPOCH.toEpochMilli());
        var throttle = new LoginThrottle(clock);
        for (int i = 0; i < 10; i++) {
            assertTrue(throttle.allow("192.0.2.1"));
        }
        assertFalse(throttle.allow("192.0.2.1"));
        assertTrue(throttle.allow("192.0.2.2"));
        when(clock.millis()).thenReturn(300_000L);
        assertTrue(throttle.allow("192.0.2.1"));
    }
}
