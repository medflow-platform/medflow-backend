package com.medflow.dmrservice.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ZoomMeetingSdkService {

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Value("${zoom.sdk.key:}")
    private String zoomSdkKey;

    @Value("${zoom.sdk.secret:}")
    private String zoomSdkSecret;

    @Value("${zoom.s2s.account-id:}")
    private String zoomS2sAccountId;

    @Value("${zoom.s2s.client-id:}")
    private String zoomS2sClientId;

    @Value("${zoom.s2s.client-secret:}")
    private String zoomS2sClientSecret;

    @Value("${zoom.s2s.user-id:me}")
    private String zoomS2sUserId;

    public ZoomMeetingSession createMeeting(LocalDateTime consultationDate, String topic) {
        ensureZoomApiConfig();

        String accessToken = requestAccessToken();
        String url = "https://api.zoom.us/v2/users/"
                + URLEncoder.encode(zoomS2sUserId, StandardCharsets.UTF_8)
                + "/meetings";

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("topic", (topic == null || topic.isBlank()) ? "MedFlow Consultation" : topic);
        payload.put("type", 2);
        payload.put("duration", 60);
        payload.put("password", randomPasscode());
        payload.put("timezone", ZoneId.systemDefault().getId());
        if (consultationDate != null) {
            String startTimeUtc = consultationDate
                    .atZone(ZoneId.systemDefault())
                    .withZoneSameInstant(ZoneOffset.UTC)
                    .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
            payload.put("start_time", startTimeUtc);
        }

        Map<String, Object> settings = new LinkedHashMap<>();
        settings.put("join_before_host", true);
        settings.put("waiting_room", false);
        settings.put("approval_type", 2);
        settings.put("host_video", true);
        settings.put("participant_video", true);
        // E2EE disables live transcription, so keep enhanced encryption for transcript capture.
        settings.put("encryption_type", "enhanced_encryption");
        payload.put("settings", settings);

        String body;
        try {
            body = objectMapper.writeValueAsString(payload);
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to prepare Zoom meeting payload");
        }

        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .header("Authorization", "Bearer " + accessToken)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response;
        try {
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Could not reach Zoom API");
        }

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Zoom meeting creation failed with status " + response.statusCode()
            );
        }

        try {
            JsonNode root = objectMapper.readTree(response.body());
            String meetingNumber = root.path("id").asText("").trim();
            String passcode = root.path("password").asText("").trim();
            if (meetingNumber.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Zoom API returned an empty meeting id");
            }
            return new ZoomMeetingSession(meetingNumber, passcode);
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Failed to parse Zoom meeting response");
        }
    }

    public String createMeetingSignature(String meetingNumber, int role) {
        ensureSdkConfig();

        if (meetingNumber == null || meetingNumber.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Zoom meeting number is required");
        }

        long iat = Instant.now().getEpochSecond() - 30;
        long exp = iat + (2 * 60 * 60);

        return Jwts.builder()
            .claim("appKey", zoomSdkKey)
                .claim("mn", meetingNumber)
                .claim("role", role)
                .claim("iat", iat)
                .claim("exp", exp)
                .claim("tokenExp", exp)
            .signWith(SignatureAlgorithm.HS256, zoomSdkSecret.getBytes(StandardCharsets.UTF_8))
                .compact();
    }

    public String getSdkKey() {
        ensureSdkConfig();
        return zoomSdkKey;
    }

    private String requestAccessToken() {
        String tokenUrl = "https://zoom.us/oauth/token?grant_type=account_credentials&account_id="
                + URLEncoder.encode(zoomS2sAccountId, StandardCharsets.UTF_8);

        String basicAuth = Base64.getEncoder().encodeToString(
                (zoomS2sClientId + ":" + zoomS2sClientSecret).getBytes(StandardCharsets.UTF_8)
        );

        HttpRequest tokenRequest = HttpRequest.newBuilder(URI.create(tokenUrl))
                .header("Authorization", "Basic " + basicAuth)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

        HttpResponse<String> tokenResponse;
        try {
            tokenResponse = httpClient.send(tokenRequest, HttpResponse.BodyHandlers.ofString());
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Could not request Zoom OAuth token");
        }

        if (tokenResponse.statusCode() < 200 || tokenResponse.statusCode() >= 300) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Zoom OAuth token request failed with status " + tokenResponse.statusCode()
            );
        }

        try {
            JsonNode root = objectMapper.readTree(tokenResponse.body());
            String accessToken = root.path("access_token").asText("").trim();
            if (accessToken.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Zoom OAuth token response is missing access_token");
            }
            return accessToken;
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Failed to parse Zoom OAuth response");
        }
    }

    private void ensureSdkConfig() {
        if (isBlank(zoomSdkKey) || isBlank(zoomSdkSecret)) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Zoom SDK is not configured. Set zoom.sdk.key and zoom.sdk.secret"
            );
        }
    }

    private void ensureZoomApiConfig() {
        if (isBlank(zoomS2sAccountId) || isBlank(zoomS2sClientId) || isBlank(zoomS2sClientSecret) || isBlank(zoomS2sUserId)) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Zoom API is not configured. Set zoom.s2s.account-id, zoom.s2s.client-id, zoom.s2s.client-secret, and zoom.s2s.user-id"
            );
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String randomPasscode() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }

    public record ZoomMeetingSession(String meetingNumber, String passcode) {
    }
}
