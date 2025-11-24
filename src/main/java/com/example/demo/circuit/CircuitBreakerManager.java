package com.example.demo.circuit;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class CircuitBreakerManager {

    private final Map<String, SimpleCircuitBreaker> map = new ConcurrentHashMap<>();

    public SimpleCircuitBreaker getCircuitBreaker(String name) {
        return map.computeIfAbsent(name, n -> new SimpleCircuitBreaker(n, 3, Duration.ofSeconds(10)));
    }

    public Map<String, SimpleCircuitBreaker> getAll() {
        return map;
    }
}

