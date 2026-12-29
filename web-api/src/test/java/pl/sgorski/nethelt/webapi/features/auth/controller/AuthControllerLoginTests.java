package pl.sgorski.nethelt.webapi.features.auth.controller;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import pl.sgorski.nethelt.webapi.config.PostgresIntegrationTest;
import pl.sgorski.nethelt.webapi.features.auth.config.LoginAttemptsProperties;
import pl.sgorski.nethelt.webapi.features.user.domain.User;

@Transactional
class AuthControllerLoginTests extends PostgresIntegrationTest {

  private static final String PASSWORD = "Password123!";
  private static final String WRONG_PASSWORD = "wrong-password";
  private static final String ADDRESS = "203.0.113.10";

  @Autowired private WebApplicationContext context;

  @Autowired
  @Qualifier("springSecurityFilterChain")
  private Filter springSecurityFilterChain;

  @Autowired private EntityManager entityManager;
  @Autowired private PasswordEncoder passwordEncoder;
  @Autowired private LoginAttemptsProperties properties;

  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    mockMvc =
        MockMvcBuilders.webAppContextSetup(context).addFilters(springSecurityFilterChain).build();
  }

  @Test
  void login_shouldReturnTooManyRequests_whenLimitIsReached() throws Exception {
    var email = persistUser("login-limit@example.com");
    failLogins(email, properties.maxFailed());

    login(email, PASSWORD, ADDRESS)
        .andExpect(status().isTooManyRequests())
        .andExpect(
            result ->
                assertThat(
                    Long.parseLong(result.getResponse().getHeader(HttpHeaders.RETRY_AFTER)),
                    allOf(greaterThan(0L), lessThanOrEqualTo(properties.window().toSeconds()))))
        .andExpect(jsonPath("$.detail").value(startsWith("Too many failed login attempts.")));
  }

  @Test
  void login_shouldSucceedFromOtherAddress_whenLimitIsReached() throws Exception {
    var email = persistUser("login-other-address@example.com");
    failLogins(email, properties.maxFailed());

    login(email, PASSWORD, "203.0.113.11").andExpect(status().isOk());
  }

  @Test
  void login_shouldResetCounter_whenLoginSucceeds() throws Exception {
    var email = persistUser("login-reset@example.com");
    failLogins(email, properties.maxFailed() - 1);

    login(email, PASSWORD, ADDRESS).andExpect(status().isOk());

    failLogins(email, properties.maxFailed());
  }

  @Test
  void login_shouldReturnSameResponses_forExistingAndUnknownEmail() throws Exception {
    var existing = persistUser("login-existing@example.com");
    var unknown = "login-unknown@example.com";

    for (var i = 0; i <= properties.maxFailed(); i++) {
      var existingResponse = login(existing, WRONG_PASSWORD, ADDRESS).andReturn().getResponse();
      var unknownResponse = login(unknown, WRONG_PASSWORD, ADDRESS).andReturn().getResponse();

      assertEquals(existingResponse.getStatus(), unknownResponse.getStatus());
      assertEquals(existingResponse.getContentAsString(), unknownResponse.getContentAsString());
    }
  }

  private void failLogins(String email, int count) throws Exception {
    for (var i = 0; i < count; i++) {
      login(email, WRONG_PASSWORD, ADDRESS).andExpect(status().isUnauthorized());
    }
  }

  private ResultActions login(String email, String password, String address) throws Exception {
    return mockMvc.perform(
        post("/auth/login")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password))
            .with(
                request -> {
                  request.setRemoteAddr(address);
                  return request;
                }));
  }

  private String persistUser(String email) {
    entityManager.persist(new User(email, passwordEncoder.encode(PASSWORD)));
    entityManager.flush();
    return email;
  }
}
