package pl.sgorski.nethelt.webapi.utils;

import org.springframework.test.util.ReflectionTestUtils;
import pl.sgorski.nethelt.webapi.features.auth.oauth2.userinfo.AuthProvider;
import pl.sgorski.nethelt.webapi.features.user.domain.Role;
import pl.sgorski.nethelt.webapi.features.user.domain.User;

public final class TestUserFactory {

  public static User createOAuth2User(AuthProvider provider) {
    return new User("john.doe@example.com", provider, "provider-id");
  }

  public static User createOAuth2User(AuthProvider provider, String providerId) {
    return new User("john.doe@example.com", provider, providerId);
  }

  public static User createLocalUser() {
    return createLocalUser("john.doe@example.com");
  }

  public static User createLocalUser(String email) {
    return new User(email, "hashed_password");
  }

  public static User createAdmin(String email) {
    var admin = createLocalUser(email);
    ReflectionTestUtils.setField(admin, "role", Role.ADMIN);
    return admin;
  }
}
