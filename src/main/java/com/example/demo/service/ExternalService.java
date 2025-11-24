package com.example.demo.service;

import com.example.demo.circuit.CircuitBreakerManager;
import com.example.demo.circuit.SimpleCircuitBreaker;
import com.example.demo.exception.ServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Random;
import java.util.function.Function;
import java.util.function.Supplier;

@Service
public class ExternalService {

    private static final Logger log = LoggerFactory.getLogger(ExternalService.class);

    private final Random random = new Random();
    private static final String SERVICE_NAME = "externalService";

    private final SimpleCircuitBreaker circuit;

    public ExternalService(CircuitBreakerManager manager) {
        this.circuit = manager.getCircuitBreaker(SERVICE_NAME);
    }

    /**
     * Method protected by Circuit Breaker
     */
    public String callExternalAPI(String input) {
        log.info("Calling external API with input: {}", input);

        Supplier<String> action = () -> {
            // Simulate random failures (50% failure rate)
            if (random.nextBoolean()) {
                log.error("External API call failed!");
                throw new ServiceException(HttpStatus.SERVICE_UNAVAILABLE, "External service unavailable");
            }

            log.info("External API call succeeded");
            return "Success: " + input;
        };

        Function<Throwable, String> fallback = (t) -> {
            String reason = t == null ? "unknown" : t.getMessage();
            log.warn("Fallback method called for input: {}. Reason: {}", input, reason);
            return "Fallback response: Service temporarily unavailable for " + input;
        };

        return circuit.execute(action, fallback);
    }

    /**
     * Method that simulates a slow external service
     */
    public String callSlowExternalAPI(String input) throws InterruptedException {
        log.info("Calling slow external API with input: {}", input);

        Supplier<String> action = () -> {
            try {
                Thread.sleep(3000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new ServiceException(HttpStatus.INTERNAL_SERVER_ERROR, "Interrupted", e);
            }

            if (random.nextInt(10) > 7) {
                throw new ServiceException(HttpStatus.GATEWAY_TIMEOUT, "Slow service timeout");
            }

            return "Slow service response: " + input;
        };

        Function<Throwable, String> fallback = (t) -> {
            String reason = t == null ? "unknown" : t.getMessage();
            log.warn("Slow service fallback called. Reason: {}", reason);
            return "Cached response for: " + input;
        };

        return circuit.execute(action, fallback);
    }

    /**
     * Method to demonstrate controlled failures
     */
    public String callExternalAPIWithControlledFailure(boolean shouldFail) {
        log.info("Calling external API with controlled failure: {}", shouldFail);

        Supplier<String> action = () -> {
            if (shouldFail) {
                log.error("Intentional failure triggered");
                throw new ServiceException(HttpStatus.SERVICE_UNAVAILABLE, "Controlled failure");
            }
            return "Success: No failure";
        };

        Function<Throwable, String> fallback = (t) -> {
            String reason = t == null ? "unknown" : t.getMessage();
            log.warn("Fallback for controlled failure. Reason: {}", reason);
            return "Fallback due to controlled failure";
        };

        return circuit.execute(action, fallback);
    }
}