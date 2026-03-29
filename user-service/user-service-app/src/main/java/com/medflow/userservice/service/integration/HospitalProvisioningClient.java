package com.medflow.userservice.service.integration;

import com.medflow.userservice.service.integration.dto.HospitalProvisionRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class HospitalProvisioningClient {

    private final RestTemplate restTemplate;

    @Value("${hospital.service.base-url:http://localhost:8085}")
    private String hospitalServiceBaseUrl;

    public void createHospitalForUser(String jwtToken, UUID userId, String hospitalName) {
        String url = hospitalServiceBaseUrl + "/api/hospitals/me";

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwtToken);

        HospitalProvisionRequest payload = HospitalProvisionRequest.builder()
                .userId(userId)
                .name(hospitalName)
                .build();

        try {
            restTemplate.exchange(url, HttpMethod.POST, new HttpEntity<>(payload, headers), Void.class);
            log.info("Hospital provisioned for userId={}", userId);
        } catch (RestClientException ex) {
            log.warn("Hospital provisioning failed for userId={}. User registration remains successful. Cause={}",
                    userId, ex.getMessage());
            log.debug("Hospital provisioning stack trace for userId={}", userId, ex);
        }
    }
}
