package com.medflow.insuranceservice.service;

import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class SmsService {

    private static final Logger log = LoggerFactory.getLogger(SmsService.class);

    @Value("${twilio.account.sid}")
    private String accountSid;

    @Value("${twilio.auth.token}")
    private String authToken;

    @Value("${twilio.phone.number}")
    private String fromNumber;

    @PostConstruct
    public void init() {
        Twilio.init(accountSid, authToken);
    }

    public void sendRefundConfirmation(String toPhone, String patientName, double amount) {
        if (toPhone == null || toPhone.isBlank()) {
            log.warn("Cannot send SMS: phone number is empty for patient {}", patientName);
            return;
        }
        String normalized = normalizePhone(toPhone);
        try {
            String body = String.format(
                "Hello %s, your insurance refund of %.2f DT has been successfully processed. — MedFlow Team",
                patientName, amount
            );
            Message.creator(new PhoneNumber(normalized), new PhoneNumber(fromNumber), body).create();
            log.info("SMS sent to {} for refund of {}DT", normalized, amount);
        } catch (Exception e) {
            log.error("Failed to send SMS to {}: {}", normalized, e.getMessage());
        }
    }

    /** Test method — returns status string for debugging */
    public java.util.Map<String, String> testSend(String toPhone) {
        String normalized = normalizePhone(toPhone);
        try {
            Message msg = Message.creator(
                new PhoneNumber(normalized),
                new PhoneNumber(fromNumber),
                "[MedFlow Test] SMS integration is working! ✅"
            ).create();
            return java.util.Map.of(
                "status", "SUCCESS",
                "to", normalized,
                "from", fromNumber,
                "sid", msg.getSid(),
                "twilioStatus", msg.getStatus().toString()
            );
        } catch (Exception e) {
            return java.util.Map.of(
                "status", "ERROR",
                "to", normalized,
                "from", fromNumber,
                "error", e.getMessage() != null ? e.getMessage() : e.getClass().getName()
            );
        }
    }

    /**
     * Normalizes a Tunisian phone number to E.164 format (+216XXXXXXXX).
     * Handles: "53329487", "0053329487", "+21653329487", "21653329487"
     */
    private String normalizePhone(String phone) {
        String digits = phone.replaceAll("[\\s\\-().]", ""); // strip spaces/dashes
        if (digits.startsWith("+")) {
            return digits; // already E.164
        }
        if (digits.startsWith("00216")) {
            return "+" + digits.substring(2); // 00216... → +216...
        }
        if (digits.startsWith("216") && digits.length() >= 11) {
            return "+" + digits; // 216XXXXXXXX → +216XXXXXXXX
        }
        if (digits.startsWith("0") && digits.length() == 9) {
            return "+216" + digits.substring(1); // 0XXXXXXXX → +216XXXXXXXX
        }
        // Raw 8-digit Tunisian number
        return "+216" + digits;
    }
}

