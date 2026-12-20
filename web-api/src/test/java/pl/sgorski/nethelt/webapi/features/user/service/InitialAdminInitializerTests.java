package pl.sgorski.nethelt.webapi.features.user.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import pl.sgorski.nethelt.webapi.features.user.config.InitialAdminProperties;
import pl.sgorski.nethelt.webapi.features.user.domain.Role;
import pl.sgorski.nethelt.webapi.features.user.domain.User;
import pl.sgorski.nethelt.webapi.utils.TestUserFactory;

@ExtendWith(MockitoExtension.class)
class InitialAdminInitializerTests {

  private static final String EMAIL = "admin@example.com";
  private static final String STRONG_PASSWORD = "Str0ng!Password";

  @Mock private UserService userService;
  @Mock private PasswordEncoder passwordEncoder;

  private InitialAdminInitializer initializer(String email, String password) {
    return new InitialAdminInitializer(
        new InitialAdminProperties(email, password), userService, passwordEncoder);
  }

  @Test
  void run_shouldDoNothing_whenEmailIsNotConfigured() {
    initializer("", STRONG_PASSWORD).run(null);

    verifyNoInteractions(userService, passwordEncoder);
  }

  @Test
  void run_shouldDoNothing_whenActiveAdminExists() {
    when(userService.hasActiveAdmin()).thenReturn(true);

    initializer(EMAIL, STRONG_PASSWORD).run(null);

    verify(userService, never()).isUserPresent(EMAIL);
    verify(userService, never()).register(any());
    verifyNoInteractions(passwordEncoder);
  }

  @Test
  void run_shouldPromoteExistingAccount_withoutChangingPassword() {
    var user = TestUserFactory.createLocalUser(EMAIL);
    when(userService.hasActiveAdmin()).thenReturn(false);
    when(userService.isUserPresent(EMAIL)).thenReturn(true);
    when(userService.getUser(EMAIL)).thenReturn(user);

    initializer(EMAIL, STRONG_PASSWORD).run(null);

    assertEquals(Role.ADMIN, user.getRole());
    assertEquals("hashed_password", user.getPassword());
    verify(userService, never()).register(any());
    verifyNoInteractions(passwordEncoder);
  }

  @Test
  void run_shouldCreateAdminWithEncodedPassword_whenAccountDoesNotExist() {
    when(userService.hasActiveAdmin()).thenReturn(false);
    when(userService.isUserPresent(EMAIL)).thenReturn(false);
    when(passwordEncoder.encode(STRONG_PASSWORD)).thenReturn("encoded");

    initializer(" " + EMAIL + " ", STRONG_PASSWORD).run(null);

    var captor = ArgumentCaptor.forClass(User.class);
    verify(userService).register(captor.capture());
    var admin = captor.getValue();
    assertEquals(EMAIL, admin.getEmail());
    assertEquals(Role.ADMIN, admin.getRole());
    assertEquals("encoded", admin.getPassword());
  }

  @Test
  void run_shouldFail_whenPasswordIsTooWeak() {
    when(userService.hasActiveAdmin()).thenReturn(false);
    when(userService.isUserPresent(EMAIL)).thenReturn(false);

    var initializer = initializer(EMAIL, "weak");

    assertThrows(IllegalStateException.class, () -> initializer.run(null));
    verify(userService, never()).register(any());
    verifyNoInteractions(passwordEncoder);
  }

  @Test
  void run_shouldFail_whenPasswordIsMissing() {
    when(userService.hasActiveAdmin()).thenReturn(false);
    when(userService.isUserPresent(EMAIL)).thenReturn(false);

    var initializer = initializer(EMAIL, "");

    assertThrows(IllegalStateException.class, () -> initializer.run(null));
  }
}
