package pl.sgorski.nethelt.webapi.features.user.service;

import static org.junit.jupiter.api.Assertions.*;

import jakarta.persistence.EntityManager;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import pl.sgorski.nethelt.webapi.config.PostgresIntegrationTest;
import pl.sgorski.nethelt.webapi.exception.domain.user.OwnAdminRoleRemovalNotAllowedException;
import pl.sgorski.nethelt.webapi.exception.domain.user.UserNotFoundException;
import pl.sgorski.nethelt.webapi.features.auth.oauth2.userinfo.AuthProvider;
import pl.sgorski.nethelt.webapi.features.user.domain.AccountStatus;
import pl.sgorski.nethelt.webapi.features.user.domain.Profile;
import pl.sgorski.nethelt.webapi.features.user.domain.Role;
import pl.sgorski.nethelt.webapi.features.user.domain.User;
import pl.sgorski.nethelt.webapi.features.user.dto.command.UserFilterCommand;
import pl.sgorski.nethelt.webapi.utils.TestUserFactory;

@Transactional
class AdminUserServiceTests extends PostgresIntegrationTest {

  private static final String DOMAIN = "@admin-list.example.com";

  @Autowired private AdminUserService adminUserService;
  @Autowired private EntityManager entityManager;

  @BeforeEach
  void setUp() {
    var alice = TestUserFactory.createLocalUser("alice" + DOMAIN);
    alice.addProfile(new Profile("network_wizard", null, null, null, null));
    entityManager.persist(alice);
    entityManager.persist(TestUserFactory.createAdmin("bob" + DOMAIN));
    entityManager.persist(new User("carol" + DOMAIN, AuthProvider.GITHUB, "carol-github-id"));
    var deleted = TestUserFactory.createLocalUser("dave" + DOMAIN);
    deleted.delete();
    entityManager.persist(deleted);
    entityManager.flush();
  }

  @Test
  void getUsers_shouldFindByEmailFragment() {
    assertEquals(
        List.of("alice", "bob", "carol", "dave"), findNames(filter("ADMIN-LIST", null, null)));
  }

  @Test
  void getUsers_shouldFindByUsernameFragment() {
    assertEquals(List.of("alice"), findNames(filter("wizard", null, null)));
  }

  @Test
  void getUsers_shouldFilterByRole() {
    assertEquals(List.of("bob"), findNames(filter(DOMAIN, Role.ADMIN, null)));
  }

  @Test
  void getUsers_shouldFilterByStatus() {
    assertEquals(List.of("dave"), findNames(filter(DOMAIN, null, AccountStatus.DELETED)));
    assertEquals(
        List.of("alice", "bob", "carol"), findNames(filter(DOMAIN, null, AccountStatus.ACTIVE)));
  }

  @Test
  void getUsers_shouldTreatLikeWildcardsAsText() {
    assertEquals(List.of(), findNames(filter("%", null, null)));
  }

  @Test
  void changeRole_shouldPromoteUserToAdmin() {
    var admin = findUser("bob");
    var alice = findUser("alice");

    adminUserService.changeRole(admin.getId(), alice.getId(), Role.ADMIN);
    entityManager.flush();
    entityManager.clear();

    assertEquals(Role.ADMIN, entityManager.find(User.class, alice.getId()).getRole());
  }

  @Test
  void changeRole_shouldDemoteOtherAdminToUser() {
    var admin = findUser("bob");
    var otherAdmin = TestUserFactory.createAdmin("erin" + DOMAIN);
    entityManager.persist(otherAdmin);

    var changed = adminUserService.changeRole(admin.getId(), otherAdmin.getId(), Role.USER);

    assertEquals(Role.USER, changed.getRole());
  }

  @Test
  void changeRole_shouldKeepAdminRole_whenAdminTriesToRemoveOwnRole() {
    var admin = findUser("bob");

    assertThrows(
        OwnAdminRoleRemovalNotAllowedException.class,
        () -> adminUserService.changeRole(admin.getId(), admin.getId(), Role.USER));
    entityManager.flush();
    entityManager.clear();

    assertEquals(Role.ADMIN, entityManager.find(User.class, admin.getId()).getRole());
  }

  @Test
  void changeRole_shouldThrow_whenUserIsDeleted() {
    var admin = findUser("bob");
    var deleted = findUser("dave");

    assertThrows(
        UserNotFoundException.class,
        () -> adminUserService.changeRole(admin.getId(), deleted.getId(), Role.ADMIN));
  }

  private User findUser(String name) {
    return entityManager
        .createQuery("select u from User u where u.email = :email", User.class)
        .setParameter("email", name + DOMAIN)
        .getSingleResult();
  }

  private static UserFilterCommand filter(String search, Role role, AccountStatus status) {
    return new UserFilterCommand(search, role, status);
  }

  private List<String> findNames(UserFilterCommand filter) {
    var page = PageRequest.of(0, 20, Sort.by("email"));
    return adminUserService.getUsers(filter, page).stream()
        .map(user -> user.getEmail().substring(0, user.getEmail().indexOf('@')))
        .toList();
  }
}
