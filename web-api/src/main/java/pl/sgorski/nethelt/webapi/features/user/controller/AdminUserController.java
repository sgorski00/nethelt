package pl.sgorski.nethelt.webapi.features.user.controller;

import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pl.sgorski.nethelt.webapi.features.user.domain.AccountStatus;
import pl.sgorski.nethelt.webapi.features.user.domain.Role;
import pl.sgorski.nethelt.webapi.features.user.dto.command.UserFilterCommand;
import pl.sgorski.nethelt.webapi.features.user.dto.response.AdminUserResponse;
import pl.sgorski.nethelt.webapi.features.user.mapper.UserMapper;
import pl.sgorski.nethelt.webapi.features.user.service.AdminUserService;

@RestController
@RequestMapping(value = "/admin/users", version = "1")
@RequiredArgsConstructor
public class AdminUserController {

  private final AdminUserService adminUserService;
  private final UserMapper userMapper;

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
}
