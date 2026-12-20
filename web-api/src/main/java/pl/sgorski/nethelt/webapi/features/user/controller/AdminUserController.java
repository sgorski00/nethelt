package pl.sgorski.nethelt.webapi.features.user.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pl.sgorski.nethelt.webapi.features.user.domain.AccountStatus;
import pl.sgorski.nethelt.webapi.features.user.domain.Role;
import pl.sgorski.nethelt.webapi.features.user.dto.command.UserFilterCommand;
import pl.sgorski.nethelt.webapi.features.user.dto.request.UserRoleChangeRequest;
import pl.sgorski.nethelt.webapi.features.user.dto.response.AdminUserResponse;
import pl.sgorski.nethelt.webapi.features.user.mapper.UserMapper;
import pl.sgorski.nethelt.webapi.features.user.service.AdminUserService;
import pl.sgorski.nethelt.webapi.security.authenticated.AuthenticatedUserResolver;

@RestController
@RequestMapping(value = "/admin/users", version = "1")
@RequiredArgsConstructor
public class AdminUserController {

  private final AdminUserService adminUserService;
  private final UserMapper userMapper;
  private final AuthenticatedUserResolver authenticatedUserResolver;

  @GetMapping
  public ResponseEntity<Page<AdminUserResponse>> getUsers(
      @RequestParam(name = "search", required = false) String search,
      @RequestParam(name = "role", required = false) Role role,
      @RequestParam(name = "status", required = false) AccountStatus status,
      @PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
    var filter = new UserFilterCommand(search, role, status);
    var users = adminUserService.getUsers(filter, pageable).map(userMapper::toAdminResponse);
    return ResponseEntity.ok(users);
  }

  @PatchMapping("/{userId}/role")
  public ResponseEntity<AdminUserResponse> changeRole(
      @PathVariable("userId") Long userId,
      @RequestBody @Valid UserRoleChangeRequest request,
      Authentication authentication) {
    var adminId = authenticatedUserResolver.requireUserId(authentication);
    var user = adminUserService.changeRole(adminId, userId, request.role());
    return ResponseEntity.ok(userMapper.toAdminResponse(user));
  }

  @DeleteMapping("/{userId}")
  public ResponseEntity<AdminUserResponse> deleteUser(
      @PathVariable("userId") Long userId, Authentication authentication) {
    var adminId = authenticatedUserResolver.requireUserId(authentication);
    var user = adminUserService.deleteUser(adminId, userId);
    return ResponseEntity.ok(userMapper.toAdminResponse(user));
  }

  @PostMapping("/{userId}/restore")
  public ResponseEntity<AdminUserResponse> restoreUser(@PathVariable("userId") Long userId) {
    var user = adminUserService.restoreUser(userId);
    return ResponseEntity.ok(userMapper.toAdminResponse(user));
  }

  @PostMapping("/{userId}/password-reset")
  public ResponseEntity<Void> resetPassword(@PathVariable("userId") Long userId) {
    adminUserService.resetPassword(userId);
    return ResponseEntity.noContent().build();
  }
}
