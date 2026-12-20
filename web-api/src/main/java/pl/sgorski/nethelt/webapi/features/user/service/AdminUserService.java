package pl.sgorski.nethelt.webapi.features.user.service;

import static pl.sgorski.nethelt.webapi.features.user.repository.UserSpecifications.*;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.sgorski.nethelt.webapi.features.user.domain.User;
import pl.sgorski.nethelt.webapi.features.user.dto.command.UserFilterCommand;
import pl.sgorski.nethelt.webapi.features.user.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class AdminUserService {

  private final UserRepository userRepository;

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
}
