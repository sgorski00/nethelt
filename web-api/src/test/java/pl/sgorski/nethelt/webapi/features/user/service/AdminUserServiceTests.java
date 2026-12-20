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
import pl.sgorski.nethelt.webapi.exception.domain.auth.LocalPasswordNotAllowedException;
import pl.sgorski.nethelt.webapi.exception.domain.auth.RefreshTokenNotFoundException;
import pl.sgorski.nethelt.webapi.exception.domain.user.ActiveAccountEmailConflictException;
import pl.sgorski.nethelt.webapi.exception.domain.user.OwnAccountDeletionNotAllowedException;
import pl.sgorski.nethelt.webapi.exception.domain.user.OwnAdminRoleRemovalNotAllowedException;
import pl.sgorski.nethelt.webapi.exception.domain.user.UserNotFoundException;
import pl.sgorski.nethelt.webapi.features.auth.domain.PasswordResetToken;
import pl.sgorski.nethelt.webapi.features.auth.oauth2.userinfo.AuthProvider;
import pl.sgorski.nethelt.webapi.features.auth.service.RefreshTokenService;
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
  @Autowired private RefreshTokenService refreshTokenService;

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

  @Test
  void deleteUser_shouldSoftDeleteUserAndRevokeRefreshTokens() {
    var admin = findUser("bob");
    var alice = findUser("alice");
    var refreshToken = refreshTokenService.generateRefreshToken(alice).getToken();

    var deleted = adminUserService.deleteUser(admin.getId(), alice.getId());
    entityManager.flush();
    entityManager.clear();

    assertEquals(AccountStatus.DELETED, deleted.getStatus());
    assertNotNull(entityManager.find(User.class, alice.getId()).getDeletedAt());
    assertThrows(
        RefreshTokenNotFoundException.class,
        () -> refreshTokenService.validateAndGetUser(refreshToken));
  }

  @Test
  void deleteUser_shouldThrow_whenAdminDeletesOwnAccount() {
    var admin = findUser("bob");

    assertThrows(
        OwnAccountDeletionNotAllowedException.class,
        () -> adminUserService.deleteUser(admin.getId(), admin.getId()));
    entityManager.flush();
    entityManager.clear();

    assertNull(entityManager.find(User.class, admin.getId()).getDeletedAt());
  }

  @Test
  void deleteUser_shouldThrow_whenUserIsAlreadyDeleted() {
    var admin = findUser("bob");
    var deleted = findUser("dave");

    assertThrows(
        UserNotFoundException.class,
        () -> adminUserService.deleteUser(admin.getId(), deleted.getId()));
  }

  @Test
  void restoreUser_shouldRestoreDeletedUser() {
    var deleted = findUser("dave");

    var restored = adminUserService.restoreUser(deleted.getId());
    entityManager.flush();
    entityManager.clear();

    assertEquals(AccountStatus.ACTIVE, restored.getStatus());
    assertNull(entityManager.find(User.class, deleted.getId()).getDeletedAt());
  }

  @Test
  void restoreUser_shouldThrow_whenActiveAccountUsesSameEmail() {
    var deleted = findUser("dave");
    entityManager.persist(TestUserFactory.createLocalUser("dave" + DOMAIN));
    entityManager.flush();

    assertThrows(
        ActiveAccountEmailConflictException.class,
        () -> adminUserService.restoreUser(deleted.getId()));
    entityManager.clear();

    assertNotNull(entityManager.find(User.class, deleted.getId()).getDeletedAt());
  }

  @Test
  void restoreUser_shouldThrow_whenUserIsNotDeleted() {
    var alice = findUser("alice");

    assertThrows(UserNotFoundException.class, () -> adminUserService.restoreUser(alice.getId()));
  }

  @Test
  void resetPassword_shouldCreateResetTokenAndRevokeRefreshTokens() {
    var alice = findUser("alice");
    var passwordHash = alice.getPassword();
    var refreshToken = refreshTokenService.generateRefreshToken(alice).getToken();

    adminUserService.resetPassword(alice.getId());
    entityManager.flush();
    entityManager.clear();

    var resetTokens = findPasswordResetTokens(alice);
    assertEquals(1, resetTokens.size());
    assertTrue(resetTokens.getFirst().isValid());
    assertEquals(passwordHash, entityManager.find(User.class, alice.getId()).getPassword());
    assertThrows(
        RefreshTokenNotFoundException.class,
        () -> refreshTokenService.validateAndGetUser(refreshToken));
  }

  @Test
  void resetPassword_shouldThrow_whenUserHasNoLocalPassword() {
    var carol = findUser("carol");
    var refreshToken = refreshTokenService.generateRefreshToken(carol).getToken();

    assertThrows(
        LocalPasswordNotAllowedException.class,
        () -> adminUserService.resetPassword(carol.getId()));

    assertTrue(findPasswordResetTokens(carol).isEmpty());
    assertEquals(carol, refreshTokenService.validateAndGetUser(refreshToken));
  }

  @Test
  void resetPassword_shouldThrow_whenUserIsDeleted() {
    var deleted = findUser("dave");

    assertThrows(
        UserNotFoundException.class, () -> adminUserService.resetPassword(deleted.getId()));
    assertTrue(findPasswordResetTokens(deleted).isEmpty());
  }

  private List<PasswordResetToken> findPasswordResetTokens(User user) {
    return entityManager
        .createQuery(
            "select t from PasswordResetToken t where t.user.id = :userId",
            PasswordResetToken.class)
        .setParameter("userId", user.getId())
        .getResultList();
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
