package in.vrindarajsi.store.modules.authentication;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AppUserRepository extends JpaRepository<AppUser, UUID> {
    Optional<AppUser> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    List<AppUser> findAllByRoleOrderByCreatedAtDesc(UserRole role);
    long countByRoleAndActiveTrue(UserRole role);
    Page<AppUser> findAllByRoleOrderByCreatedAtDesc(UserRole role, Pageable pageable);
    long countByRoleAndCreatedAtAfter(UserRole role, java.time.Instant after);
    long countByRole(UserRole role);

    @Query("select user from AppUser user where user.role = :role and (:query is null or lower(user.email) like concat('%', :query, '%') or lower(user.displayName) like concat('%', :query, '%'))")
    Page<AppUser> searchByRole(@Param("role") UserRole role, @Param("query") String query, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select user from AppUser user where user.role = :role and user.active = true order by user.id")
    List<AppUser> lockActiveByRole(@Param("role") UserRole role);
}