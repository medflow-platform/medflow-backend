package com.medflow.dmrservice.client;

import com.medflow.dmrservice.dto.UserServiceValidateAccessCodeRequest;
import com.medflow.dmrservice.dto.UserServiceValidateAccessCodeResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
@RequiredArgsConstructor
public class UserServiceClient {

    private final RestTemplate restTemplate;

    @Value("${integration.user-service.base-url:http://localhost:8080}")
    private String userServiceBaseUrl;

    public UserServiceValidateAccessCodeResponse validateAccessCode(String code) {
        String url = userServiceBaseUrl + "/api/v1/internal/access-codes/validate";
        UserServiceValidateAccessCodeRequest request = UserServiceValidateAccessCodeRequest.builder()
                .code(code)
                .build();

        ResponseEntity<UserServiceValidateAccessCodeResponse> response = restTemplate.postForEntity(
                url,
                request,
                UserServiceValidateAccessCodeResponse.class
        );

        return response.getBody();
    }
}
