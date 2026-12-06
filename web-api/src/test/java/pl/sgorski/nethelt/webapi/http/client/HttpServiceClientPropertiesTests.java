package pl.sgorski.nethelt.webapi.http.client;

import static org.junit.jupiter.api.Assertions.*;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.ResourceAccessException;
import pl.sgorski.nethelt.webapi.config.PostgresIntegrationTest;
import pl.sgorski.nethelt.webapi.http.client.ai_model.AiModelClient;
import pl.sgorski.nethelt.webapi.http.client.ai_model.dto.request.PredictRequest;
import pl.sgorski.nethelt.webapi.http.client.github.GithubClient;

/** The clients are configured only by spring.http.serviceclient.* properties. */
public class HttpServiceClientPropertiesTests extends PostgresIntegrationTest {

  private static final HttpServer SERVER = startServer();
  private static final AtomicReference<Headers> LAST_HEADERS = new AtomicReference<>();
  private static volatile long responseDelayMs = 0;

  @Autowired private AiModelClient aiModelClient;
  @Autowired private GithubClient githubClient;

  @DynamicPropertySource
  static void properties(DynamicPropertyRegistry registry) {
    var url = "http://localhost:" + SERVER.getAddress().getPort();
    registry.add("spring.http.serviceclient.ai-model.base-url", () -> url);
    registry.add("spring.http.serviceclient.ai-model.default-header.[X-Api-Key]", () -> "test-key");
    registry.add("spring.http.serviceclient.github.base-url", () -> url);
    registry.add("spring.http.serviceclient.github.read-timeout", () -> "300ms");
  }

  @AfterAll
  static void stopServer() {
    SERVER.stop(0);
  }

  @Test
  void aiModelClient_shouldUseBaseUrlAndApiKeyFromProperties() {
    responseDelayMs = 0;

    var response = aiModelClient.predict(new PredictRequest("MEDIUM", List.of(), Map.of()));

    assertEquals("test-model", response.modelVersion());
    assertEquals("test-key", LAST_HEADERS.get().getFirst("X-Api-Key"));
  }

  @Test
  void githubClient_shouldSendDefaultHeadersFromProperties() {
    responseDelayMs = 0;

    githubClient.fetchEmails("Bearer token");

    assertEquals("application/vnd.github+json", LAST_HEADERS.get().getFirst("Accept"));
    assertEquals("2026-03-10", LAST_HEADERS.get().getFirst("X-GitHub-Api-Version"));
  }

  @Test
  void githubClient_shouldGiveUp_afterReadTimeoutFromProperties() {
    responseDelayMs = 3000;
    var started = System.nanoTime();

    assertThrows(ResourceAccessException.class, () -> githubClient.fetchEmails("Bearer token"));
    assertTrue(Duration.ofNanos(System.nanoTime() - started).toMillis() < 2000);
  }

  private static HttpServer startServer() {
    try {
      var server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
      server.createContext(
          "/predict", e -> answer(e, "{\"model_version\":\"test-model\",\"results\":[]}"));
      server.createContext("/user/emails", e -> answer(e, "[]"));
      server.setExecutor(Executors.newCachedThreadPool());
      server.start();
      return server;
    } catch (IOException e) {
      throw new IllegalStateException(e);
    }
  }

  private static void answer(HttpExchange exchange, String body) throws IOException {
    LAST_HEADERS.set(exchange.getRequestHeaders());
    try {
      Thread.sleep(responseDelayMs);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
    var bytes = body.getBytes(StandardCharsets.UTF_8);
    exchange.getResponseHeaders().add("Content-Type", "application/json");
    exchange.sendResponseHeaders(200, bytes.length);
    try (var out = exchange.getResponseBody()) {
      out.write(bytes);
    } catch (IOException ignored) {
      // the client gave up waiting
    }
  }
}
