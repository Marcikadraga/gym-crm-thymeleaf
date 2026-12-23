package com.gym.frontend;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.context.annotation.RequestScope;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static java.nio.charset.StandardCharsets.UTF_8;

@Component
@RequestScope
public class GymApi {
    public record Account(String role, String username, String password) {
        public boolean trainer() { return role.equals("trainers"); }
        public String path() { return "/" + role + "/{username}"; }
        @Override public String toString() { return role; }
    }

    private final RestClient client;
    private final List<String> calls = new ArrayList<>();

    public GymApi(RestClient client) { this.client = client; }

    public List<String> calls() { return List.copyOf(calls); }

    public JsonNode get(Account account, String path) {
        return call(account, HttpMethod.GET, path, null, Map.of());
    }

    public JsonNode send(Account account, HttpMethod method, String path, Object body) {
        return call(account, method, path, body, Map.of());
    }

    public JsonNode trainings(Account account, Map<String, String> filters) {
        return call(account, HttpMethod.GET, account.path() + "/trainings", null, filters);
    }

    private JsonNode call(Account account, HttpMethod method, String path, Object body,
                          Map<String, String> filters) {
        var request = client.method(method).uri(builder -> {
            builder.path(path);
            filters.forEach((key, value) -> builder.queryParam(key, "{" + key + "}"));
            var variables = new java.util.HashMap<>(filters);
            if (account != null) variables.put("username", account.username());
            return builder.build(variables);
        });
        if (account != null) {
            request.headers(h -> h.setBasicAuth(account.username(), account.password(), UTF_8));
        }
        if (body != null) request.body(body);
        long start = System.nanoTime();
        try {
            var response = request.retrieve().toEntity(JsonNode.class);
            recordCall(method, path, response.getStatusCode().value(), response.getHeaders(), start);
            return response.getBody();
        } catch (RestClientResponseException error) {
            recordCall(method, path, error.getStatusCode().value(), error.getResponseHeaders(), start);
            throw error;
        }
    }

    private void recordCall(HttpMethod method, String path, int status, HttpHeaders headers, long start) {
        String id = headers == null ? null : headers.getFirst("X-Transaction-Id");
        long ms = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        calls.add(method + " /api" + path + "  →  " + status + "  ·  " + ms + " ms  ·  " + (id == null ? "–" : id));
    }
}
