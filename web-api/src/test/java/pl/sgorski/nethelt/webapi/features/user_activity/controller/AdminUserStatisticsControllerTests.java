package pl.sgorski.nethelt.webapi.features.user_activity.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import jakarta.servlet.Filter;
import java.time.LocalDate;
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
import pl.sgorski.nethelt.webapi.features.user_activity.domain.UserActivityDay;
import pl.sgorski.nethelt.webapi.utils.TestUserFactory;

@Transactional
class AdminUserStatisticsControllerTests extends PostgresIntegrationTest {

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
  void getStatistics_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
    mockMvc.perform(get("/admin/user-statistics")).andExpect(status().isUnauthorized());
  }

  @Test
  void getStatistics_shouldReturnForbidden_whenUserIsNotAdmin() throws Exception {
    var user = persist(TestUserFactory.createLocalUser("user-statistics-user@example.com"));

    mockMvc
        .perform(get("/admin/user-statistics").header(HttpHeaders.AUTHORIZATION, bearer(user)))
        .andExpect(status().isForbidden());
  }

  @Test
  void getStatistics_shouldReturnEveryDayOfTheRange_whenUserIsAdmin() throws Exception {
    var admin = persist(TestUserFactory.createAdmin("user-statistics-admin@example.com"));
    persist(new UserActivityDay(admin, LocalDate.parse("2020-05-02")));

    mockMvc
        .perform(
            get("/admin/user-statistics")
                .param("from", "2020-05-01")
                .param("to", "2020-05-03")
                .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.from").value("2020-05-01"))
        .andExpect(jsonPath("$.to").value("2020-05-03"))
        .andExpect(jsonPath("$.activeUsers").value(1))
        .andExpect(jsonPath("$.newUsers").value(0))
        .andExpect(jsonPath("$.days", hasSize(3)))
        .andExpect(jsonPath("$.days[1].date").value("2020-05-02"))
        .andExpect(jsonPath("$.days[1].activeUsers").value(1))
        .andExpect(jsonPath("$.days[1].newUsers").value(0));
  }

  @Test
  void getStatistics_shouldReturnLast30Days_whenRangeIsNotGiven() throws Exception {
    var admin = persist(TestUserFactory.createAdmin("user-statistics-default@example.com"));

    mockMvc
        .perform(get("/admin/user-statistics").header(HttpHeaders.AUTHORIZATION, bearer(admin)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.days", hasSize(30)));
  }

  @Test
  void getStatistics_shouldReturnUnprocessableContent_whenFromIsAfterTo() throws Exception {
    var admin = persist(TestUserFactory.createAdmin("user-statistics-order@example.com"));

    mockMvc
        .perform(
            get("/admin/user-statistics")
                .param("from", "2020-05-03")
                .param("to", "2020-05-01")
                .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
        .andExpect(status().isUnprocessableContent());
  }

  @Test
  void getStatistics_shouldReturnUnprocessableContent_whenRangeIsTooLong() throws Exception {
    var admin = persist(TestUserFactory.createAdmin("user-statistics-long@example.com"));

    mockMvc
        .perform(
            get("/admin/user-statistics")
                .param("from", "2019-01-01")
                .param("to", "2020-05-01")
                .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
        .andExpect(status().isUnprocessableContent());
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
