package pl.sgorski.nethelt.webapi.features.user.service;

import static pl.sgorski.nethelt.webapi.features.user.repository.UserSpecifications.*;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.sgorski.nethelt.webapi.exception.domain.auth.LocalPasswordNotAllowedException;
import pl.sgorski.nethelt.webapi.exception.domain.user.ActiveAccountEmailConflictException;
import pl.sgorski.nethelt.webapi.exception.domain.user.OwnAccountDeletionNotAllowedException;
import pl.sgorski.nethelt.webapi.exception.domain.user.OwnAdminRoleRemovalNotAllowedException;
import pl.sgorski.nethelt.webapi.features.auth.service.PasswordResetTokenService;
import pl.sgorski.nethelt.webapi.features.auth.service.RefreshTokenService;
import pl.sgorski.nethelt.webapi.features.user.domain.Role;
import pl.sgorski.nethelt.webapi.features.user.domain.User;
import pl.sgorski.nethelt.webapi.features.user.dto.command.UserFilterCommand;
import pl.sgorski.nethelt.webapi.features.user.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class AdminUserService {

  private final UserRepository userRepository;
  private final UserService userService;
  private final RefreshTokenService refreshTokenService;
  private final PasswordResetTokenService passwordResetTokenService;

  @Transactional(readOnly = true)
  public Page<User> getUsers(UserFilterCommand filter, Pageable pageable) {
    Specification<User> specification = Specification.unrestricted();
    if (filter.search() != null && !filter.search().isBlank()) {
      specification = specification.and(emailOrUsernameContains(filter.search()));
    }
    if (filter.role() != null) {
      specification = specification.and(hasRole(filter.role()));
    }
    if (filter.status() != null) {
      specification = specification.and(hasStatus(filter.status()));
    }
    return userRepository.findAll(specification, pageable);
  }

  @Transactional
  public User changeRole(Long adminId, Long userId, Role role) {
    if (adminId.equals(userId) && role != Role.ADMIN) {
      throw new OwnAdminRoleRemovalNotAllowedException();
    }
    var user = userService.getUserWithProfileAndIdentities(userId);
    user.changeRole(role);
    return user;
  }

  @Transactional
  public User deleteUser(Long adminId, Long userId) {
    if (adminId.equals(userId)) {
      throw new OwnAccountDeletionNotAllowedException();
    }
    var user = userService.getUserWithProfileAndIdentities(userId);
    user.delete();
    refreshTokenService.revokeAllUserTokens(userId);
    return user;
  }

  @Transactional
  public User restoreUser(Long userId) {
    var user = userService.getDeletedUserWithProfileAndIdentities(userId);
    if (userService.isUserPresent(user.getEmail())) {
      throw new ActiveAccountEmailConflictException();
    }
    user.restore();
    return user;
  }

  @Transactional
  public void resetPassword(Long userId) {
    var user = userService.getUser(userId);
    if (!user.isLocal()) {
      throw new LocalPasswordNotAllowedException(
          "User doesn't have a local password, they sign in with an external provider.");
    }
    passwordResetTokenService.generateRequestedByAdmin(user);
    refreshTokenService.revokeAllUserTokens(userId);
  }
}
