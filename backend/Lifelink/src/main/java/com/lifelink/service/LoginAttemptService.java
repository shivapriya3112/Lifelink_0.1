package com.lifelink.service;

import com.lifelink.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Simple in-memory throttle: 5 failed logins per email locks login for 15 minutes. */
@Service
public class LoginAttemptService {
    private static final int MAX = 5;
    private static final Duration LOCK = Duration.ofMinutes(15);
    private record State(int fails, Instant first) {}
    private final Map<String, State> attempts = new ConcurrentHashMap<>();

    public void check(String key) {
        State s = attempts.get(key);
        if (s == null) return;
        if (Instant.now().isAfter(s.first().plus(LOCK))) { attempts.remove(key); return; }
        if (s.fails() >= MAX) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Too many failed attempts. Try again in a few minutes.");
        }
    }

    public void failed(String key) {
        attempts.merge(key, new State(1, Instant.now()),
                (old, fresh) -> Instant.now().isAfter(old.first().plus(LOCK)) ? fresh : new State(old.fails() + 1, old.first()));
    }

    public void succeeded(String key) { attempts.remove(key); }
}
