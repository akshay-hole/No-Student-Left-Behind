package com.no_student_left_behind.backend.repository;

import com.no_student_left_behind.backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    Optional<User> findByEmail(String email);
    Boolean existsByUsername(String username);
    Boolean existsByEmail(String email);

    @Query("SELECT DISTINCT u FROM User u LEFT JOIN FETCH u.roles")
    List<User> findAllWithRoles();

    @Query("SELECT DISTINCT u FROM User u LEFT JOIN FETCH u.roles WHERE u.username = :username")
    Optional<User> findByUsernameWithRoles(@org.springframework.data.repository.query.Param("username") String username);

    long countByIsActiveFalse();

    /** Lower-cased usernames among {@code names} (already lower-cased) that are taken. */
    @Query("SELECT LOWER(u.username) FROM User u WHERE LOWER(u.username) IN :names")
    List<String> findTakenUsernames(@org.springframework.data.repository.query.Param("names") java.util.Collection<String> names);

    /** Lower-cased emails among {@code emails} (already lower-cased) that are taken. */
    @Query("SELECT LOWER(u.email) FROM User u WHERE LOWER(u.email) IN :emails")
    List<String> findTakenEmails(@org.springframework.data.repository.query.Param("emails") java.util.Collection<String> emails);

    long countByRolesName(com.no_student_left_behind.backend.entity.RoleName roleName);

    @Query("SELECT COUNT(u) FROM User u WHERE u.id IN :ids AND u.isActive = false")
    long countByIdInAndIsActiveFalse(@org.springframework.data.repository.query.Param("ids") java.util.Collection<Long> ids);
}
