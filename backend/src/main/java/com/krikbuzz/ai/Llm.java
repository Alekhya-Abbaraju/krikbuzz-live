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

@Component
public class Llm {
    private final ObjectMapper mapper;
    private final String key;
    private final String model;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();

    public Llm(ObjectMapper mapper, @Value("${llm.key:}") String key, @Value("${llm.model}") String model) {
        this.mapper = mapper;
        this.key = key;
        this.model = model;
    }

    public boolean enabled() { return !key.isBlank(); }

    public Optional<String> ask(String instruction, String data) {
        if (key.isBlank()) {
            System.out.println("GEMINI: no key");
            return Optional.empty();
        }
        try {
            String body = mapper.writeValueAsString(Map.of(
                    "systemInstruction", Map.of("parts", List.of(Map.of("text", instruction))),
                    "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", data))))));
            HttpRequest request = HttpRequest.newBuilder(URI.create(
                            "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent"))
                    .timeout(Duration.ofSeconds(8))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", key)
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                System.out.println("GEMINI " + response.statusCode() + ": " + response.body());
                return Optional.empty();
            }
            String text = mapper.readTree(response.body())
                    .path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("").trim();
            return text.isEmpty() ? Optional.empty() : Optional.of(text);
        } catch (Exception e) {
            System.out.println("GEMINI failed: " + e);
            return Optional.empty();
        }
    }
}
