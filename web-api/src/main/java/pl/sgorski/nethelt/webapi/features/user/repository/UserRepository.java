package pl.sgorski.nethelt.webapi.features.user.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.sgorski.nethelt.webapi.features.user.domain.Role;
import pl.sgorski.nethelt.webapi.features.user.domain.User;

public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {
  boolean existsByEmailAndDeletedAtIsNull(String email);

  boolean existsByRoleAndDeletedAtIsNull(Role role);

  Optional<User> findByEmailAndDeletedAtIsNull(String email);

  @EntityGraph(attributePaths = {"identities", "profile"})
  Optional<User> findWithIdentitiesAndProfileByIdAndDeletedAtIsNull(Long id);

  @EntityGraph(attributePaths = {"identities", "profile"})
  Optional<User> findWithIdentitiesAndProfileByIdAndDeletedAtIsNotNull(Long id);

  Optional<User> findByIdAndDeletedAtIsNull(Long id);

  @EntityGraph(attributePaths = {"notificationPreferences"})
  Optional<User> findWithNotificationPreferencesByIdAndDeletedAtIsNull(Long id);

  @Override
  @EntityGraph(attributePaths = {"profile"})
  Page<User> findAll(Specification<User> specification, Pageable pageable);

  @Query("SELECT u.createdAt FROM User u WHERE u.createdAt >= :from AND u.createdAt < :to")
  List<Instant> findCreationTimesBetween(@Param("from") Instant from, @Param("to") Instant to);
}
