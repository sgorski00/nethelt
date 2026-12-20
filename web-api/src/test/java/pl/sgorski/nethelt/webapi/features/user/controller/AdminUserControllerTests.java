package pl.sgorski.nethelt.webapi.features.user.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
class AdminUserControllerTests extends PostgresIntegrationTest {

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
  void getUsers_shouldReturnUnauthorized_whenNotAuthenticated() throws Exception {
    mockMvc.perform(get("/admin/users")).andExpect(status().isUnauthorized());
  }

  @Test
  void getUsers_shouldReturnForbidden_whenUserIsNotAdmin() throws Exception {
    var user = persist(TestUserFactory.createLocalUser("admin-access-user@example.com"));

    mockMvc
        .perform(get("/admin/users").header(HttpHeaders.AUTHORIZATION, bearer(user)))
        .andExpect(status().isForbidden());
  }

  @Test
  void getUsers_shouldReturnUsersPage_whenUserIsAdmin() throws Exception {
    var admin = persist(TestUserFactory.createAdmin("admin-access-admin@example.com"));

    mockMvc
        .perform(
            get("/admin/users")
                .param("search", "admin-access-admin")
                .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].email").value("admin-access-admin@example.com"))
        .andExpect(jsonPath("$.content[0].role").value("ADMIN"))
        .andExpect(jsonPath("$.content[0].status").value("ACTIVE"))
        .andExpect(jsonPath("$.content[0].isLocal").value(true));
  }

  private User persist(User user) {
    entityManager.persist(user);
    entityManager.flush();
    return user;
  }

  private String bearer(User user) {
    return "Bearer " + accessTokenService.generateAccessToken(user);
  }
}
