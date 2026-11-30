package com.jobmatch;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Boots the whole app on a random port against Testcontainers PostgreSQL and talks to it over
 * real HTTP. The LLM is forced to the deterministic fake provider, so no API key is needed.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "app.llm.provider=fake")
@Import(TestcontainersConfig.class)
public abstract class ApiTestBase {

    protected static final JsonMapper JSON = JsonMapper.builder().build();
    protected static final HttpClient HTTP = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    protected static final String JOB = """
            Senior Backend Engineer - Acme Corp
            Requirements:
            - 3+ years of Java and Spring Boot
            - PostgreSQL and REST APIs
            - Docker
            Nice to have: Kubernetes, React
            """;

    protected static final String CV = """
            Jane Doe - Backend Developer
            4 years building services in Java with Spring Boot.
            Designed REST APIs backed by PostgreSQL.
            Built a dashboard in React.
            """;

    @Value("${local.server.port}")
    protected int port;

    protected record Resp(int status, JsonNode body) {
        public String reason() {
            return body != null && body.has("reason") ? body.get("reason").asString() : null;
        }
    }

    protected Resp call(String method, String path, Object body) {
        try {
            String json = body == null ? null : body instanceof String s ? s : JSON.writeValueAsString(body);
            HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                    .timeout(Duration.ofSeconds(60))
                    .method(method, json == null ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofString(json));
            if (json != null) b.header("Content-Type", "application/json");
            HttpResponse<String> r = HTTP.send(b.build(), HttpResponse.BodyHandlers.ofString());
            JsonNode node = r.body() == null || r.body().isBlank() ? null : JSON.readTree(r.body());
            return new Resp(r.statusCode(), node);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    protected Resp get(String path) { return call("GET", path, null); }
    protected Resp post(String path, Object body) { return call("POST", path, body); }
    protected Resp put(String path, Object body) { return call("PUT", path, body); }
    protected Resp patch(String path, Object body) { return call("PATCH", path, body); }
    protected Resp delete(String path) { return call("DELETE", path, null); }
}
