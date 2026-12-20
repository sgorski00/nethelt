package pl.sgorski.nethelt.webapi.features.user.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import pl.sgorski.nethelt.webapi.config.PostgresIntegrationTest;
import pl.sgorski.nethelt.webapi.features.auth.oauth2.userinfo.AuthProvider;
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

  @Test
  void changeRole_shouldReturnForbidden_whenUserIsNotAdmin() throws Exception {
    var user = persist(TestUserFactory.createLocalUser("role-change-user@example.com"));

    mockMvc
        .perform(roleChange(user.getId(), "ADMIN").header(HttpHeaders.AUTHORIZATION, bearer(user)))
        .andExpect(status().isForbidden());
  }

  @Test
  void changeRole_shouldReturnChangedUser_whenUserIsAdmin() throws Exception {
    var admin = persist(TestUserFactory.createAdmin("role-change-admin@example.com"));
    var user = persist(TestUserFactory.createLocalUser("role-change-target@example.com"));

    mockMvc
        .perform(roleChange(user.getId(), "ADMIN").header(HttpHeaders.AUTHORIZATION, bearer(admin)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(user.getId()))
        .andExpect(jsonPath("$.role").value("ADMIN"));
  }

  @Test
  void changeRole_shouldReturnConflict_whenAdminRemovesOwnAdminRole() throws Exception {
    var admin = persist(TestUserFactory.createAdmin("role-change-self@example.com"));

    mockMvc
        .perform(roleChange(admin.getId(), "USER").header(HttpHeaders.AUTHORIZATION, bearer(admin)))
        .andExpect(status().isConflict());
  }

  @Test
  void changeRole_shouldReturnUnprocessable_whenRoleIsMissing() throws Exception {
    var admin = persist(TestUserFactory.createAdmin("role-change-missing@example.com"));

    mockMvc
        .perform(
            patch("/admin/users/{id}/role", admin.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}")
                .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
        .andExpect(status().isUnprocessableContent());
  }

  @Test
  void deleteUser_shouldReturnForbidden_whenUserIsNotAdmin() throws Exception {
    var user = persist(TestUserFactory.createLocalUser("delete-user@example.com"));
    var target = persist(TestUserFactory.createLocalUser("delete-user-target@example.com"));

    mockMvc
        .perform(
            delete("/admin/users/{id}", target.getId())
                .header(HttpHeaders.AUTHORIZATION, bearer(user)))
        .andExpect(status().isForbidden());
  }

  @Test
  void deleteUser_shouldReturnDeletedUser_whenUserIsAdmin() throws Exception {
    var admin = persist(TestUserFactory.createAdmin("delete-admin@example.com"));
    var target = persist(TestUserFactory.createLocalUser("delete-target@example.com"));

    mockMvc
        .perform(
            delete("/admin/users/{id}", target.getId())
                .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(target.getId()))
        .andExpect(jsonPath("$.status").value("DELETED"));
  }

  @Test
  void deleteUser_shouldReturnConflict_whenAdminDeletesOwnAccount() throws Exception {
    var admin = persist(TestUserFactory.createAdmin("delete-self@example.com"));

    mockMvc
        .perform(
            delete("/admin/users/{id}", admin.getId())
                .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
        .andExpect(status().isConflict());
  }

  @Test
  void restoreUser_shouldReturnRestoredUser_whenUserIsAdmin() throws Exception {
    var admin = persist(TestUserFactory.createAdmin("restore-admin@example.com"));
    var target = TestUserFactory.createLocalUser("restore-target@example.com");
    target.delete();
    persist(target);

    mockMvc
        .perform(
            post("/admin/users/{id}/restore", target.getId())
                .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(target.getId()))
        .andExpect(jsonPath("$.status").value("ACTIVE"));
  }

  @Test
  void restoreUser_shouldReturnConflict_whenActiveAccountUsesSameEmail() throws Exception {
    var admin = persist(TestUserFactory.createAdmin("restore-conflict-admin@example.com"));
    var target = TestUserFactory.createLocalUser("restore-conflict@example.com");
    target.delete();
    persist(target);
    persist(TestUserFactory.createLocalUser("restore-conflict@example.com"));

    mockMvc
        .perform(
            post("/admin/users/{id}/restore", target.getId())
                .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
        .andExpect(status().isConflict());
  }

  @Test
  void resetPassword_shouldReturnForbidden_whenUserIsNotAdmin() throws Exception {
    var user = persist(TestUserFactory.createLocalUser("reset-user@example.com"));
    var target = persist(TestUserFactory.createLocalUser("reset-user-target@example.com"));

    mockMvc
        .perform(
            post("/admin/users/{id}/password-reset", target.getId())
                .header(HttpHeaders.AUTHORIZATION, bearer(user)))
        .andExpect(status().isForbidden());
  }

  @Test
  void resetPassword_shouldReturnNoContent_whenUserIsAdmin() throws Exception {
    var admin = persist(TestUserFactory.createAdmin("reset-admin@example.com"));
    var target = persist(TestUserFactory.createLocalUser("reset-target@example.com"));

    mockMvc
        .perform(
            post("/admin/users/{id}/password-reset", target.getId())
                .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
        .andExpect(status().isNoContent());
  }

  @Test
  void resetPassword_shouldReturnConflict_whenUserHasNoLocalPassword() throws Exception {
    var admin = persist(TestUserFactory.createAdmin("reset-oauth-admin@example.com"));
    var target =
        persist(new User("reset-oauth@example.com", AuthProvider.GITHUB, "reset-oauth-github-id"));

    mockMvc
        .perform(
            post("/admin/users/{id}/password-reset", target.getId())
                .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
        .andExpect(status().isConflict());
  }

  @Test
  void resetPassword_shouldReturnNotFound_whenUserDoesNotExist() throws Exception {
    var admin = persist(TestUserFactory.createAdmin("reset-missing-admin@example.com"));

    mockMvc
        .perform(
            post("/admin/users/{id}/password-reset", Long.MAX_VALUE)
                .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
        .andExpect(status().isNotFound());
  }

  private static MockHttpServletRequestBuilder roleChange(Long userId, String role) {
    return patch("/admin/users/{id}/role", userId)
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"role\":\"" + role + "\"}");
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
