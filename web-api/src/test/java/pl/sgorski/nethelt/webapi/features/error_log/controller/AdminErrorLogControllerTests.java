package pl.sgorski.nethelt.webapi.features.error_log.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import jakarta.servlet.Filter;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import pl.sgorski.nethelt.webapi.config.PostgresIntegrationTest;
import pl.sgorski.nethelt.webapi.features.auth.service.AccessTokenService;
import pl.sgorski.nethelt.webapi.features.error_log.domain.ErrorLog;
import pl.sgorski.nethelt.webapi.features.user.domain.User;
import pl.sgorski.nethelt.webapi.utils.TestUserFactory;

@Transactional
class AdminErrorLogControllerTests extends PostgresIntegrationTest {

  @Autowired private WebApplicationContext context;

  @Autowired
  @Qualifier("springSecurityFilterChain")
  private Filter springSecurityFilterChain;

  @Autowired private EntityManager entityManager;
  @Autowired private AccessTokenService accessTokenService;

  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    mockMvc =
        MockMvcBuilders.webAppContextSetup(context).addFilters(springSecurityFilterChain).build();
  }

  @Test
  void getErrorLogs_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
    mockMvc.perform(get("/admin/error-logs")).andExpect(status().isUnauthorized());
  }

  @Test
  void getErrorLogs_shouldReturnForbidden_whenUserIsNotAdmin() throws Exception {
    var user = persist(TestUserFactory.createLocalUser("error-logs-user@example.com"));

    mockMvc
        .perform(get("/admin/error-logs").header(HttpHeaders.AUTHORIZATION, bearer(user)))
        .andExpect(status().isForbidden());
  }

  @Test
  void getErrorLogs_shouldReturnFilteredPageNewestFirst_whenUserIsAdmin() throws Exception {
    var admin = persist(TestUserFactory.createAdmin("error-logs-admin@example.com"));
    persist(errorLog("2026-12-01T10:00:00Z", "controller-list older"));
    persist(errorLog("2026-12-02T10:00:00Z", "controller-list newer"));
    persist(errorLog("2026-12-05T10:00:00Z", "controller-list outside range"));

    mockMvc
        .perform(
            get("/admin/error-logs")
                .param("search", "controller-list")
                .param("from", "2026-12-01T00:00:00Z")
                .param("to", "2026-12-03T00:00:00Z")
                .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content", hasSize(2)))
        .andExpect(jsonPath("$.content[0].message").value("controller-list newer"))
        .andExpect(jsonPath("$.content[0].logger").value("pl.sgorski.Test"))
        .andExpect(jsonPath("$.content[0].requestMethod").value("GET"))
        .andExpect(jsonPath("$.content[0].requestPath").value("/api/networks"))
        .andExpect(jsonPath("$.content[0].stackTrace").doesNotExist())
        .andExpect(jsonPath("$.content[1].message").value("controller-list older"));
  }

  @Test
  void getErrorLog_shouldReturnDetailsWithStackTrace_whenUserIsAdmin() throws Exception {
    var admin = persist(TestUserFactory.createAdmin("error-log-details-admin@example.com"));
    var errorLog = persist(errorLog("2026-12-01T10:00:00Z", "controller-details"));

    mockMvc
        .perform(
            get("/admin/error-logs/{id}", errorLog.getId())
                .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(errorLog.getId()))
        .andExpect(jsonPath("$.occurredAt").value("2026-12-01T10:00:00Z"))
        .andExpect(jsonPath("$.message").value("controller-details"))
        .andExpect(jsonPath("$.stackTrace").value("java.lang.RuntimeException: boom"));
  }

  @Test
  void getErrorLog_shouldReturnNotFound_whenErrorLogDoesNotExist() throws Exception {
    var admin = persist(TestUserFactory.createAdmin("error-log-missing-admin@example.com"));

    mockMvc
        .perform(
            get("/admin/error-logs/{id}", Long.MAX_VALUE)
                .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
        .andExpect(status().isNotFound());
  }

  @Test
  void getErrorLog_shouldReturnForbidden_whenUserIsNotAdmin() throws Exception {
    var user = persist(TestUserFactory.createLocalUser("error-log-details-user@example.com"));
    var errorLog = persist(errorLog("2026-12-01T10:00:00Z", "controller-forbidden"));

    mockMvc
        .perform(
            get("/admin/error-logs/{id}", errorLog.getId())
                .header(HttpHeaders.AUTHORIZATION, bearer(user)))
        .andExpect(status().isForbidden());
  }

  private static ErrorLog errorLog(String occurredAt, String message) {
    return new ErrorLog(
        Instant.parse(occurredAt),
        "pl.sgorski.Test",
        message,
        "java.lang.RuntimeException: boom",
        "GET",
        "/api/networks");
  }

  private <T> T persist(T entity) {
    entityManager.persist(entity);
    entityManager.flush();
    return entity;
  }

  private String bearer(User user) {
    return "Bearer " + accessTokenService.generateAccessToken(user);
  }
}
