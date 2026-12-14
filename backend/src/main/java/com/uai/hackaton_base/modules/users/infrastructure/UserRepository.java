package com.uai.hackaton_base.modules.users.infrastructure;

import com.uai.hackaton_base.modules.users.domain.Role;
import com.uai.hackaton_base.modules.users.domain.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    Optional<User> findByPhone(String phone);

    boolean existsByPhone(String phone);

    boolean existsByPhoneAndIdNot(String phone, Long id);

    long countByRoleAndActiveTrue(Role role);

    /**
     * Búsqueda para la pantalla de usuarios: texto libre (nombre, email o número) y roles.
     * Los parámetros nunca llegan vacíos (null): PostgreSQL no sabe de qué tipo es un parámetro vacío
     * y rechaza la consulta. Por eso "sin filtro" se expresa como "%" y como la lista de todos los roles.
     */
    @Query("""
            select u from User u
            where (lower(u.name) like :pattern or lower(u.email) like :pattern or u.phone like :pattern)
              and u.role in :roles
            """)
    Page<User> search(@Param("pattern") String pattern, @Param("roles") Collection<Role> roles, Pageable pageable);
}
