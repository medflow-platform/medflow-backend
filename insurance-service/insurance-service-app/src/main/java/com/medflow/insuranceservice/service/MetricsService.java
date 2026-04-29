package com.medflow.insuranceservice.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class MetricsService {

    private final MeterRegistry meterRegistry;

    private final Counter claimsCreatedCounter;
    private final Counter claimsApprovedCounter;
    private final Counter claimsRejectedCounter;
    private final Counter claimsFlaggedCounter;
    private final Counter fraudDetectedCounter;
    private final Counter ocrSuccessCounter;
    private final Counter ocrFailureCounter;

    public MetricsService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;

        this.claimsCreatedCounter = Counter.builder("insurance.claims.created")
                .description("Total claims created")
                .register(meterRegistry);

        this.claimsApprovedCounter = Counter.builder("insurance.claims.approved")
                .description("Total claims approved")
                .register(meterRegistry);

        this.claimsRejectedCounter = Counter.builder("insurance.claims.rejected")
                .description("Total claims rejected")
                .register(meterRegistry);

        this.claimsFlaggedCounter = Counter.builder("insurance.claims.flagged")
                .description("Total claims flagged")
                .register(meterRegistry);

        this.fraudDetectedCounter = Counter.builder("insurance.fraud.detected")
                .description("Total fraud detections")
                .register(meterRegistry);

        this.ocrSuccessCounter = Counter.builder("insurance.ocr.success")
                .description("Total successful OCR operations")
                .register(meterRegistry);

        this.ocrFailureCounter = Counter.builder("insurance.ocr.failure")
                .description("Total failed OCR operations")
                .register(meterRegistry);
    }

    public void recordClaimCreated() {
        claimsCreatedCounter.increment();
    }

    public void recordClaimApproved() {
        claimsApprovedCounter.increment();
    }

    public void recordClaimRejected() {
        claimsRejectedCounter.increment();
    }

    public void recordClaimFlagged() {
        claimsFlaggedCounter.increment();
    }

    public void recordFraudDetected() {
        fraudDetectedCounter.increment();
    }

    public void recordOcrSuccess() {
        ocrSuccessCounter.increment();
    }

    public void recordOcrFailure() {
        ocrFailureCounter.increment();
    }

    public Timer.Sample startTimer() {
        return Timer.start(meterRegistry);
    }

    public void recordProcessingTime(Timer.Sample sample, String operation) {
        sample.stop(Timer.builder("insurance.operation.duration")
                .tag("operation", operation)
                .description("Time taken for insurance operations")
                .register(meterRegistry));
    }
}
