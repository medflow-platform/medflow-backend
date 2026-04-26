package com.medflow.stockservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    public void sendApprovalEmail(String to, Long requestId) {

        SimpleMailMessage message = new SimpleMailMessage();

        message.setTo(to);
        message.setSubject("Request Approved ✅");

        message.setText(
                "Hello,\n\n" +
                        "Your request has been approved.\n\n" +
                        "Please wait for delivery.\n\n" +
                        "MedFlow Team"
        );

        mailSender.send(message);
    }
}
