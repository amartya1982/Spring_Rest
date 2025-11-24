package com.example.demo.controller;

import com.example.demo.circuit.CircuitBreakerManager;
import com.example.demo.circuit.SimpleCircuitBreaker;
import com.example.demo.model.Status;
import com.example.demo.service.ExternalService;
import com.example.demo.service.PaymentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class RestTestController {

    private static final Logger log = LoggerFactory.getLogger(RestTestController.class);

    private final ExternalService externalService;
    private final PaymentService paymentService;
    private final CircuitBreakerManager cbManager;

    public RestTestController(ExternalService externalService,
                              PaymentService paymentService,
                              CircuitBreakerManager cbManager) {
        this.externalService = externalService;
        this.paymentService = paymentService;
        this.cbManager = cbManager;
    }

    @GetMapping("/testRest")
    public String greet(@RequestParam(value = "name", defaultValue = " Working Framework") String name) {
        return String.format("Hey, %s!", name);
    }

    @GetMapping("/status")
    public Status getStatus() {
        return new Status("OK", "Application is running successfully");
    }

    /**
     * Test endpoint for external service with random failures
     */
    @GetMapping("/external/{input}")
    public ResponseEntity<String> callExternalService(@PathVariable String input) {
        log.info("Received request to call external service with: {}", input);
        String result = externalService.callExternalAPI(input);
        return ResponseEntity.ok(result);
    }

    /**
     * Test endpoint with controlled failure
     */
    @GetMapping("/external/controlled")
    public ResponseEntity<String> callWithControlledFailure(
            @RequestParam(defaultValue = "false") boolean shouldFail) {
        log.info("Received request with controlled failure: {}", shouldFail);
        String result = externalService.callExternalAPIWithControlledFailure(shouldFail);
        return ResponseEntity.ok(result);
    }

    /**
     * Test endpoint for slow service
     */
    @GetMapping("/external/slow/{input}")
    public ResponseEntity<String> callSlowService(@PathVariable String input)
            throws InterruptedException {
        log.info("Received request to call slow service with: {}", input);
        String result = externalService.callSlowExternalAPI(input);
        return ResponseEntity.ok(result);
    }

    /**
     * Test payment processing
     */
    @PostMapping("/payment")
    public ResponseEntity<PaymentService.PaymentResponse> processPayment(
            @RequestParam String userId,
            @RequestParam BigDecimal amount,
            @RequestParam(defaultValue = "USD") String currency) {

        log.info("Received payment request for user: {}, amount: {}", userId, amount);

        PaymentService.PaymentRequest request = new PaymentService.PaymentRequest(userId, amount, currency);

        PaymentService.PaymentResponse response = paymentService.processPayment(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/circuit-breaker/status")
    public ResponseEntity<Map<String, Object>> getCircuitBreakerStatus(
            @RequestParam(defaultValue = "externalService") String serviceName) {

        SimpleCircuitBreaker cb = cbManager.getCircuitBreaker(serviceName);
        Map<String, Object> status = new HashMap<>();
        status.put("name", cb.getName());
        status.put("state", cb.getState().toString());
        return ResponseEntity.ok(status);
    }

    @PostMapping("/circuit-breaker/reset")
    public ResponseEntity<String> resetCircuitBreaker(
            @RequestParam(defaultValue = "externalService") String serviceName,
            HttpServletRequest request) {
        // Perform role check manually to avoid @PreAuthorize resolution issues in some IDEs/environments
        if (!request.isUserInRole("ADMIN")) {
            return ResponseEntity.status(403).body("Forbidden: requires ADMIN role");
        }

        SimpleCircuitBreaker cb = cbManager.getCircuitBreaker(serviceName);
        cb.reset();
        return ResponseEntity.ok("Circuit breaker '" + serviceName + "' has been reset to CLOSED state");
    }

    @PostMapping("/circuit-breaker/open")
    public ResponseEntity<String> openCircuitBreaker(
            @RequestParam(defaultValue = "externalService") String serviceName,
            HttpServletRequest request) {
        if (!request.isUserInRole("ADMIN")) {
            return ResponseEntity.status(403).body("Forbidden: requires ADMIN role");
        }

        SimpleCircuitBreaker cb = cbManager.getCircuitBreaker(serviceName);
        cb.reset();
        cb.tryHalfOpenIfElapsed();
        return ResponseEntity.ok("Circuit breaker '" + serviceName + "' manually toggled");
    }

    @GetMapping("/circuit-breaker/all")
    public ResponseEntity<Map<String, String>> getAllCircuitBreakers() {
        Map<String, String> all = new HashMap<>();
        cbManager.getAll().forEach((k, v) -> all.put(k, v.getState().toString()));
        return ResponseEntity.ok(all);
    }
}