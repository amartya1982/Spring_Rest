package com.example.demo.circuit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * A tiny, single-thread-safe circuit breaker for demo purposes.
 */
public class SimpleCircuitBreaker {

    private static final Logger log = LoggerFactory.getLogger(SimpleCircuitBreaker.class);

    public enum State { CLOSED, OPEN, HALF_OPEN }

    private final String name;
    private final int failureThreshold;
    private final Duration waitDuration;

    private volatile State state = State.CLOSED;
    private final AtomicInteger consecutiveFailures = new AtomicInteger(0);
    private volatile Instant openAt = Instant.EPOCH;

    public SimpleCircuitBreaker(String name, int failureThreshold, Duration waitDuration) {
        this.name = name;
        this.failureThreshold = Math.max(1, failureThreshold);
        this.waitDuration = waitDuration == null ? Duration.ofSeconds(30) : waitDuration;
    }

    public <T> T execute(Supplier<T> action, Function<Throwable, T> fallback) {
        // Check state; if open and not elapsed, short-circuit
        if (isOpen()) {
            log.debug("Circuit '{}' is OPEN - short-circuiting call", name);
            return fallback.apply(new IllegalStateException("Circuit is open"));
        }

        try {
            T result = action.get();
            onSuccess();
            return result;
        } catch (Throwable t) {
            onFailure();
            log.debug("Action threw, applying fallback: {}", t.toString());
            return fallback.apply(t);
        }
    }

    private synchronized void onFailure() {
        int failures = consecutiveFailures.incrementAndGet();
        log.debug("Circuit '{}' failure count -> {}", name, failures);
        if (state == State.HALF_OPEN || failures >= failureThreshold) {
            transitionToOpen();
        }
    }

    private synchronized void onSuccess() {
        if (state == State.HALF_OPEN) {
            // success in half-open -> close
            reset();
            return;
        }
        consecutiveFailures.set(0);
    }

    private void transitionToOpen() {
        if (state != State.OPEN) {
            state = State.OPEN;
            openAt = Instant.now();
            log.warn("Circuit '{}' transitioned to OPEN", name);
        }
    }

    public synchronized void reset() {
        state = State.CLOSED;
        consecutiveFailures.set(0);
        openAt = Instant.EPOCH;
        log.info("Circuit '{}' reset to CLOSED", name);
    }

    public synchronized void tryHalfOpenIfElapsed() {
        if (state == State.OPEN) {
            Instant now = Instant.now();
            if (openAt.plus(waitDuration).isBefore(now)) {
                state = State.HALF_OPEN;
                log.info("Circuit '{}' transitioned to HALF_OPEN", name);
            }
        }
    }

    public boolean isOpen() {
        if (state == State.OPEN) {
            tryHalfOpenIfElapsed();
            return state == State.OPEN;
        }
        return false;
    }

    public State getState() {
        tryHalfOpenIfElapsed();
        return state;
    }

    public String getName() { return name; }
}

