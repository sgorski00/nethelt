package pl.sgorski.nethelt.webapi.benchmark;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.net.Inet4Address;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import pl.sgorski.nethelt.webapi.NetheltWebBackendApplication;
import pl.sgorski.nethelt.webapi.features.agent.dto.command.AgentCreateCommand;
import pl.sgorski.nethelt.webapi.features.agent.service.AgentWebService;
import pl.sgorski.nethelt.webapi.features.auth.dto.response.JwtResponse;
import pl.sgorski.nethelt.webapi.features.device.domain.Device;
import pl.sgorski.nethelt.webapi.features.device.domain.DeviceType;
import pl.sgorski.nethelt.webapi.features.device.repository.DeviceRepository;
import pl.sgorski.nethelt.webapi.features.monitoring_task.domain.TaskType;
import pl.sgorski.nethelt.webapi.features.monitoring_task.repository.MonitoringTaskRepository;
import pl.sgorski.nethelt.webapi.features.network.domain.Network;
import pl.sgorski.nethelt.webapi.features.network.repository.NetworkRepository;
import pl.sgorski.nethelt.webapi.features.user.domain.User;
import pl.sgorski.nethelt.webapi.features.user.repository.UserRepository;
import pl.sgorski.nethelt.webapi.notification.service.NotificationPreferencesService;
import pl.sgorski.nethelt.webapi.utils.TestMonitoringTaskFactory;
import tools.jackson.databind.json.JsonMapper;

/**
 * Compares response times without a cache, with Caffeine and with Redis. Three instances of the
 * application run at the same time against one PostgreSQL database, and the measurement rounds
 * alternate between them, so a slower moment of the machine affects every variant alike.
 *
 * <p>Not part of the normal build. Run with {@code make benchmark}, results go to {@code
 * docs/benchmarks/cache}.
 */
@Tag("benchmark")
class CacheBenchmark {

  private static final List<String> VARIANTS = List.of("none", "caffeine", "redis");
  private static final List<Integer> TASK_COUNTS = List.of(10, 50, 200);
  private static final int WARMUP = Integer.getInteger("benchmark.warmup", 1_000);
  private static final int ROUNDS = Integer.getInteger("benchmark.rounds", 5);
  private static final int REQUESTS_PER_ROUND = Integer.getInteger("benchmark.requests", 1_000);
  private static final int SERVICE_CALLS_PER_ROUND = 10_000;
  private static final Path OUTPUT =
      Path.of(System.getProperty("benchmark.output", "../docs/benchmarks/cache"));

  private static final String POSTGRES_IMAGE = "postgres:18.2-alpine";
  private static final String REDIS_IMAGE = "redis:8.2-alpine";

  private final HttpClient httpClient =
      HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
  private final JsonMapper jsonMapper = JsonMapper.builder().build();

  @Test
  void compareCacheProviders() throws Exception {
    try (var postgres = new PostgreSQLContainer(POSTGRES_IMAGE);
        var redis = new GenericContainer<>(REDIS_IMAGE).withExposedPorts(6379)) {
      postgres.start();
      redis.start();

      var apps = new LinkedHashMap<String, App>();
      try {
        for (var variant : VARIANTS) {
          apps.put(variant, start(variant, postgres, redis));
        }
        var scenarios = seed(apps.get("none"));
        var results = measure(apps, scenarios);
        write(results);
      } finally {
        apps.values().forEach(app -> app.context().close());
      }
    }
  }

  private App start(String variant, PostgreSQLContainer postgres, GenericContainer<?> redis) {
    var context =
        new SpringApplicationBuilder(
                NetheltWebBackendApplication.class, RedisCacheBenchmarkConfig.class)
            .profiles("test")
            .run(
                "--server.port=0",
                "--spring.main.banner-mode=off",
                "--spring.datasource.url=" + postgres.getJdbcUrl(),
                "--spring.datasource.username=" + postgres.getUsername(),
                "--spring.datasource.password=" + postgres.getPassword(),
                "--spring.cache.type=" + variant,
                "--spring.data.redis.host=" + redis.getHost(),
                "--spring.data.redis.port=" + redis.getMappedPort(6379),
                "--ai.analysis.cron=-",
                "--logging.level.root=WARN",
                "--logging.level.pl.sgorski.nethelt=WARN");
    var port = context.getEnvironment().getRequiredProperty("local.server.port");
    return new App(variant, context, "http://localhost:" + port + "/api");
  }

  /** One network with its own agent per task count, the tasks are split over three types. */
  private List<Scenario> seed(App app) throws Exception {
    var context = app.context();
    var transactionTemplate = context.getBean(TransactionTemplate.class);
    var agentWebService = context.getBean(AgentWebService.class);
    var scenarios = new ArrayList<Scenario>();
    for (var taskCount : TASK_COUNTS) {
      var ids =
          transactionTemplate.execute(
              status -> {
                var user =
                    context
                        .getBean(UserRepository.class)
                        .save(new User(UUID.randomUUID() + "@example.com", "hash"));
                var network =
                    context
                        .getBean(NetworkRepository.class)
                        .save(new Network(user, "Benchmark " + taskCount, null));
                var types = TaskType.values();
                for (var i = 0; i < taskCount; i++) {
                  var device =
                      context
                          .getBean(DeviceRepository.class)
                          .save(
                              new Device(
                                  network,
                                  "Device " + i,
                                  Inet4Address.ofLiteral("10.0." + (i / 250) + "." + (i % 250 + 1)),
                                  DeviceType.LAN_CLIENT));
                  context
                      .getBean(MonitoringTaskRepository.class)
                      .save(
                          TestMonitoringTaskFactory.createTask(
                              device, types[i % types.length], Duration.ofSeconds(30)));
                }
                return new long[] {user.getId(), network.getId()};
              });
      var rawToken =
          agentWebService.createAgentAndRetrieveRawToken(new AgentCreateCommand(ids[1], "Agent"));
      scenarios.add(new Scenario(taskCount, ids[0], authenticate(app, rawToken)));
    }
    return scenarios;
  }

  private String authenticate(App app, String rawToken) throws Exception {
    var body = jsonMapper.writeValueAsString(Map.of("token", rawToken));
    var request =
        HttpRequest.newBuilder(URI.create(app.baseUrl() + "/client/agent/authenticate"))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build();
    var response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    assertEquals(201, response.statusCode(), response.body());
    return jsonMapper.readValue(response.body(), JwtResponse.class).token();
  }

  private List<Result> measure(Map<String, App> apps, List<Scenario> scenarios) {
    var operations = new ArrayList<Operation>();
    for (var scenario : scenarios) {
      operations.add(
          new Operation(
              "GET /client/monitoring-tasks (" + scenario.taskCount() + " tasks)",
              "HTTP",
              app -> timeRequest(get(app, "/client/monitoring-tasks", scenario), 200)));
    }
    var smallest = scenarios.getFirst();
    operations.add(
        new Operation(
            "GET /client/discovery-scan/pending",
            "HTTP",
            app -> timeRequest(get(app, "/client/discovery-scan/pending", smallest), 204)));
    operations.add(
        new Operation(
            "POST /client/agent/heartbeat",
            "HTTP",
            app -> timeRequest(post(app, "/client/agent/heartbeat", smallest), 204)));
    operations.add(
        new Operation(
            "NotificationPreferencesService.getEnabledChannels",
            "service",
            app -> {
              var service = app.context().getBean(NotificationPreferencesService.class);
              var start = System.nanoTime();
              service.getEnabledChannels(smallest.userId());
              return System.nanoTime() - start;
            }));

    var results = new ArrayList<Result>();
    for (var operation : operations) {
      var samples = new LinkedHashMap<String, long[]>();
      var perRound =
          operation.layer().equals("HTTP") ? REQUESTS_PER_ROUND : SERVICE_CALLS_PER_ROUND;
      for (var app : apps.values()) {
        repeat(app, operation, WARMUP);
        samples.put(app.variant(), new long[perRound * ROUNDS]);
      }
      for (var round = 0; round < ROUNDS; round++) {
        var order = rotated(new ArrayList<>(apps.values()), round);
        for (var app : order) {
          var target = samples.get(app.variant());
          for (var i = 0; i < perRound; i++) {
            target[round * perRound + i] = operation.call().applyAsLong(app);
          }
        }
      }
      var baseline = Stats.of(samples.get("none"));
      samples.forEach(
          (variant, values) ->
              results.add(new Result(operation, variant, Stats.of(values), baseline)));
    }
    return results;
  }

  private static void repeat(App app, Operation operation, int times) {
    for (var i = 0; i < times; i++) {
      operation.call().applyAsLong(app);
    }
  }

  private static <T> List<T> rotated(List<T> list, int distance) {
    Collections.rotate(list, distance);
    return list;
  }

  private HttpRequest get(App app, String path, Scenario scenario) {
    return agentRequest(app, path, scenario).GET().build();
  }

  private HttpRequest post(App app, String path, Scenario scenario) {
    return agentRequest(app, path, scenario).POST(HttpRequest.BodyPublishers.noBody()).build();
  }

  private static HttpRequest.Builder agentRequest(App app, String path, Scenario scenario) {
    return HttpRequest.newBuilder(URI.create(app.baseUrl() + path))
        .header("Authorization", "Agent " + scenario.agentToken())
        .header("X-API-Version", "1");
  }

  private long timeRequest(HttpRequest request, int expectedStatus) {
    try {
      var start = System.nanoTime();
      var response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
      var elapsed = System.nanoTime() - start;
      assertEquals(expectedStatus, response.statusCode(), request.uri().toString());
      return elapsed;
    } catch (IOException | InterruptedException e) {
      throw new IllegalStateException(e);
    }
  }

  private void write(List<Result> results) throws IOException {
    Files.createDirectories(OUTPUT);
    var csv = new StringBuilder("operation,layer,variant,samples,mean_ms,p50_ms,p95_ms,p99_ms,");
    csv.append("mean_change_pct,p50_change_pct,p95_change_pct\n");
    for (var result : results) {
      var s = result.stats();
      csv.append(
          String.format(
              Locale.ROOT,
              "\"%s\",%s,%s,%d,%.4f,%.4f,%.4f,%.4f,%.1f,%.1f,%.1f%n",
              result.operation().name(),
              result.operation().layer(),
              result.variant(),
              s.samples(),
              s.meanMs(),
              s.p50Ms(),
              s.p95Ms(),
              s.p99Ms(),
              result.meanChange(),
              result.p50Change(),
              result.p95Change()));
    }
    Files.writeString(OUTPUT.resolve("results.csv"), csv);
    Files.writeString(OUTPUT.resolve("results.md"), markdown(results));
  }

  private static String markdown(List<Result> results) {
    var md = new StringBuilder("# Cache benchmark results\n\n");
    md.append("Generated by `CacheBenchmark` on ").append(LocalDate.now()).append(".\n\n");
    md.append("| Setting | Value |\n|---|---|\n");
    md.append("| Java | ").append(Runtime.version()).append(" |\n");
    md.append("| OS | ")
        .append(System.getProperty("os.name"))
        .append(' ')
        .append(System.getProperty("os.version"))
        .append(" |\n");
    md.append("| CPU | ").append(cpuModel()).append(" |\n");
    md.append("| Cores | ").append(Runtime.getRuntime().availableProcessors()).append(" |\n");
    md.append("| PostgreSQL | `").append(POSTGRES_IMAGE).append("` |\n");
    md.append("| Redis | `").append(REDIS_IMAGE).append("` |\n");
    md.append("| Warm-up | ").append(WARMUP).append(" calls per variant |\n");
    md.append("| Measured | ")
        .append(ROUNDS)
        .append(" rounds × ")
        .append(REQUESTS_PER_ROUND)
        .append(" HTTP requests (")
        .append(SERVICE_CALLS_PER_ROUND)
        .append(" service calls) per variant |\n\n");
    md.append("Times in milliseconds. Change is relative to `none`, negative means faster.\n");

    String current = null;
    for (var result : results) {
      if (!result.operation().name().equals(current)) {
        current = result.operation().name();
        md.append("\n## `")
            .append(current)
            .append("` (")
            .append(result.operation().layer())
            .append(")\n\n");
        md.append("| Variant | Mean | p50 | p95 | p99 | Mean change | p50 change | p95 change |\n");
        md.append("|---|---:|---:|---:|---:|---:|---:|---:|\n");
      }
      var s = result.stats();
      md.append(
          String.format(
              Locale.ROOT,
              "| %s | %.3f | %.3f | %.3f | %.3f | %+.1f%% | %+.1f%% | %+.1f%% |%n",
              result.variant(),
              s.meanMs(),
              s.p50Ms(),
              s.p95Ms(),
              s.p99Ms(),
              result.meanChange(),
              result.p50Change(),
              result.p95Change()));
    }
    return md.toString();
  }

  private static String cpuModel() {
    try (var lines = Files.lines(Path.of("/proc/cpuinfo"))) {
      return lines
          .filter(line -> line.startsWith("model name"))
          .map(line -> line.substring(line.indexOf(':') + 1).trim())
          .findFirst()
          .orElse("unknown");
    } catch (IOException e) {
      return "unknown";
    }
  }
}
