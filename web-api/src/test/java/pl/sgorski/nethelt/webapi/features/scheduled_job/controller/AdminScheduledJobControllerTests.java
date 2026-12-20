package pl.sgorski.nethelt.webapi.features.scheduled_job.controller;

import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import jakarta.servlet.Filter;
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
import pl.sgorski.nethelt.webapi.features.user.domain.User;
import pl.sgorski.nethelt.webapi.utils.TestUserFactory;

@Transactional
class AdminScheduledJobControllerTests extends PostgresIntegrationTest {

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
  void getJobs_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
    mockMvc.perform(get("/admin/scheduled-jobs")).andExpect(status().isUnauthorized());
  }

  @Test
  void getJobs_shouldReturnForbidden_whenUserIsNotAdmin() throws Exception {
    var user = persist(TestUserFactory.createLocalUser("scheduled-jobs-user@example.com"));

    mockMvc
        .perform(get("/admin/scheduled-jobs").header(HttpHeaders.AUTHORIZATION, bearer(user)))
        .andExpect(status().isForbidden());
  }

  @Test
  void getJobs_shouldListAllJobsWithSchedule_whenUserIsAdmin() throws Exception {
    var admin = persist(TestUserFactory.createAdmin("scheduled-jobs-admin@example.com"));

    mockMvc
        .perform(get("/admin/scheduled-jobs").header(HttpHeaders.AUTHORIZATION, bearer(admin)))
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$[*].id")
                .value(
                    hasItems(
                        "notification-delivery-retry",
                        "notification-delivery-cleanup",
                        "refresh-token-cleanup",
                        "agent-availability-check",
                        "discovery-scan-timeout")))
        .andExpect(jsonPath("$[?(@.id == 'refresh-token-cleanup')].scheduleType").value("CRON"))
        .andExpect(
            jsonPath("$[?(@.id == 'refresh-token-cleanup')].schedule").value("0 0 */2 * * *"))
        .andExpect(
            jsonPath("$[?(@.id == 'agent-availability-check')].scheduleType").value("FIXED_DELAY"));
  }

  @Test
  void runJob_shouldReturnAccepted_whenUserIsAdmin() throws Exception {
    var admin = persist(TestUserFactory.createAdmin("scheduled-job-run-admin@example.com"));

    mockMvc
        .perform(
            post("/admin/scheduled-jobs/{jobId}/run", "notification-delivery-cleanup")
                .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
        .andExpect(status().isAccepted());
  }

  @Test
  void runJob_shouldReturnNotFound_whenJobDoesNotExist() throws Exception {
    var admin = persist(TestUserFactory.createAdmin("scheduled-job-missing-admin@example.com"));

    mockMvc
        .perform(
            post("/admin/scheduled-jobs/{jobId}/run", "missing")
                .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
        .andExpect(status().isNotFound());
  }

  @Test
  void runJob_shouldReturnForbidden_whenUserIsNotAdmin() throws Exception {
    var user = persist(TestUserFactory.createLocalUser("scheduled-job-run-user@example.com"));

    mockMvc
        .perform(
            post("/admin/scheduled-jobs/{jobId}/run", "refresh-token-cleanup")
                .header(HttpHeaders.AUTHORIZATION, bearer(user)))
        .andExpect(status().isForbidden());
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
