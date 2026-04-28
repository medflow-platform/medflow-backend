package com.medflow.insuranceservice.service;

import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.param.PaymentIntentCreateParams;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Service
public class PaymentService {

    @Value("${stripe.api.key}")
    private String stripeApiKey;

    @PostConstruct
    public void init() {
        Stripe.apiKey = stripeApiKey;
    }

    /**
     * Creates a Stripe PaymentIntent for the given refund amount.
     * Returns a map containing client_secret and payment_intent_id.
     */
    public Map<String, String> createPaymentIntent(BigDecimal amount, String currency, Long claimId, String patientName) {
        // Mock Stripe payment for local testing when no real API key is provided
        if (Stripe.apiKey == null || "sk_test_placeholder".equals(Stripe.apiKey)) {
            Map<String, String> mockResult = new HashMap<>();
            mockResult.put("client_secret", "pi_mock_secret_" + claimId + "_" + System.currentTimeMillis());
            mockResult.put("payment_intent_id", "pi_mock_" + claimId + "_" + System.currentTimeMillis());
            return mockResult;
        }

        try {
            long amountInCents = amount.multiply(BigDecimal.valueOf(100)).longValue();

            PaymentIntentCreateParams params = PaymentIntentCreateParams.builder()
                    .setAmount(amountInCents)
                    .setCurrency(currency.toLowerCase())
                    .setDescription("Insurance refund for claim #" + claimId + " - Patient: " + patientName)
                    .putMetadata("claim_id", claimId.toString())
                    .putMetadata("patient_name", patientName)
                    .setAutomaticPaymentMethods(
                            PaymentIntentCreateParams.AutomaticPaymentMethods.builder()
                                    .setEnabled(true)
                                    .build()
                    )
                    .build();

            PaymentIntent paymentIntent = PaymentIntent.create(params);

            Map<String, String> result = new HashMap<>();
            result.put("client_secret", paymentIntent.getClientSecret());
            result.put("payment_intent_id", paymentIntent.getId());
            return result;
        } catch (StripeException e) {
            throw new RuntimeException("Failed to create Stripe PaymentIntent: " + e.getMessage(), e);
        }
    }
}
