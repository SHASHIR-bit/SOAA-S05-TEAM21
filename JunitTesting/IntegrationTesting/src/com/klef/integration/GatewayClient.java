package com.klef.integration;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Small HTTP client that talks to the running system only through the API Gateway. */
class GatewayClient {

    static final ObjectMapper JSON = new ObjectMapper();

    private final String baseUrl;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    GatewayClient(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    /** A body-less call with one extra request header. */
    Response callWithHeader(String method, String path, String token, String header, String value) {
        return send(method, path, null, token, header, value);
    }

    /** One HTTP call; token may be null for public endpoints. */
    Response call(String method, String path, Object body, String token) {
        return send(method, path, body, token, null, null);
    }

    private Response send(String method, String path, Object body, String token, String header, String value) {
        try {
            HttpRequest.Builder req = HttpRequest.newBuilder(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(30))
                    .header("Accept", "application/json");
            if (token != null) {
                req.header("Authorization", "Bearer " + token);
            }
            if (header != null) {
                req.header(header, value);
            }
            if (body != null) {
                req.header("Content-Type", "application/json")
                   .method(method, HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)));
            } else {
                req.method(method, HttpRequest.BodyPublishers.noBody());
            }
            HttpResponse<String> res = http.send(req.build(), HttpResponse.BodyHandlers.ofString());
            return new Response(res.statusCode(), res.body());
        } catch (IOException e) {
            throw new IllegalStateException("Gateway unreachable at " + baseUrl + ": " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    /** True when the gateway answers its health endpoint. */
    boolean isUp() {
        try {
            return call("GET", "/actuator/health", null, null).status() == 200;
        } catch (IllegalStateException e) {
            return false;
        }
    }

    record Response(int status, String body) {
        JsonNode json() {
            try {
                return body == null || body.isBlank() ? JSON.nullNode() : JSON.readTree(body);
            } catch (IOException e) {
                throw new IllegalStateException("Response is not JSON (HTTP " + status + "): " + body, e);
            }
        }

        @Override
        public String toString() {
            return "HTTP " + status + " " + (body == null ? "" : body.substring(0, Math.min(body.length(), 300)));
        }
    }
}
