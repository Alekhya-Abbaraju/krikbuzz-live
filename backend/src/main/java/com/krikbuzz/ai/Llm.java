package com.krikbuzz.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.concurrent.atomic.AtomicLong;
@Component
public class Llm {
    private final ObjectMapper mapper;
    private final String key;
    private final String model;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
    private final AtomicLong nextAllowedRequestTime = new AtomicLong(0);
    public Llm(ObjectMapper mapper, @Value("${llm.key:}") String key, @Value("${llm.model}") String model) {
        this.mapper = mapper;
        this.key = key;
        this.model = model;
    }
    public boolean canMakeRequest() {
        return System.currentTimeMillis() >= nextAllowedRequestTime.get();
    }
    public boolean enabled() { return !key.isBlank(); }

    public Optional<String> ask(String instruction, String data) {
        if (key.isBlank() || !canMakeRequest()) {
            return Optional.empty();
        }

        try {
            String body = mapper.writeValueAsString(Map.of(
                    "systemInstruction",
                    Map.of("parts", List.of(Map.of("text", instruction))),
                    "contents",
                    List.of(Map.of(
                            "role", "user",
                            "parts", List.of(Map.of("text", data))
                    ))
            ));

            HttpRequest request = HttpRequest.newBuilder(URI.create(
                            "https://generativelanguage.googleapis.com/v1beta/models/"
                                    + model + ":generateContent"))
                    .timeout(Duration.ofSeconds(8))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", key)
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            HttpResponse<String> response =
                    http.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                handleApiError(response.statusCode(), response.body());
                return Optional.empty();
            }

            String text = mapper.readTree(response.body())
                    .path("candidates")
                    .path(0)
                    .path("content")
                    .path("parts")
                    .path(0)
                    .path("text")
                    .asText("")
                    .trim();

            return text.isEmpty() ? Optional.empty() : Optional.of(text);

        } catch (Exception e) {
            System.out.println("GEMINI failed: " + e.getMessage());
            return Optional.empty();
        }
    }
    private void handleApiError(int status, String body) {
        long waitMillis = 0;

        try {
            JsonNode root = mapper.readTree(body);

            if (status == 429) {
                JsonNode details = root.path("error").path("details");

                for (JsonNode detail : details) {
                    if ("type.googleapis.com/google.rpc.RetryInfo"
                            .equals(detail.path("@type").asText())) {

                        String retry = detail.path("retryDelay").asText("60s");
                        long seconds = Long.parseLong(
                                retry.replace("s", "")
                        );

                        waitMillis = seconds * 1000;
                        break;
                    }
                }

                if (waitMillis == 0) {
                    waitMillis = Duration.ofMinutes(5).toMillis();
                }

            } else if (status == 503) {
                waitMillis = Duration.ofSeconds(30).toMillis();
            }

        } catch (Exception ignored) {
            waitMillis = status == 429
                    ? Duration.ofMinutes(5).toMillis()
                    : Duration.ofSeconds(30).toMillis();
        }

        if (waitMillis > 0) {
            nextAllowedRequestTime.set(
                    System.currentTimeMillis() + waitMillis + 60_000
            );
        }

        System.out.println("GEMINI " + status
                + ": requests paused for "
                + (waitMillis / 1000) + " seconds.");
    }
}
