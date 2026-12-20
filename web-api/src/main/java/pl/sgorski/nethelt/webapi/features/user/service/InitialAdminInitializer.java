package pl.sgorski.nethelt.webapi.features.user.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pl.sgorski.nethelt.webapi.features.user.config.InitialAdminProperties;
import pl.sgorski.nethelt.webapi.features.user.domain.Role;
import pl.sgorski.nethelt.webapi.features.user.domain.User;
import pl.sgorski.nethelt.webapi.validator.password.PasswordValidator;

@Slf4j
@Component
@RequiredArgsConstructor
public class InitialAdminInitializer implements ApplicationRunner {

  private final InitialAdminProperties properties;
  private final UserService userService;
  private final PasswordEncoder passwordEncoder;

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    if (!properties.isConfigured()) {
      log.debug("Initial admin is not configured, skipping");
      return;
    }
    if (userService.hasActiveAdmin()) {
      log.debug("An active admin already exists, skipping initial admin");
      return;
    }

    var email = properties.email().strip();
    if (userService.isUserPresent(email)) {
      promoteToAdmin(userService.getUser(email));
    } else {
      createAdmin(email);
    }
  }

  private void promoteToAdmin(User user) {
    user.changeRole(Role.ADMIN);
    log.warn(
        "Account {} already existed and got the admin role, password unchanged", user.getEmail());
  }

  private void createAdmin(String email) {
    var password = properties.password();
    if (password == null || !PasswordValidator.isStrongPassword(password)) {
      throw new IllegalStateException(
          "ADMIN_PASSWORD must be at least 8 chars, contain uppercase and lowercase letter, digit"
              + " and special char, without whitespace");
    }
    var admin = new User(email, passwordEncoder.encode(password));
    admin.changeRole(Role.ADMIN);
    userService.register(admin);
    log.info("Created initial admin account {}", email);
  }
}
