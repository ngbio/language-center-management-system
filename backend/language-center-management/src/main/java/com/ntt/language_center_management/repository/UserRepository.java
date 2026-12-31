package com.ntt.language_center_management.repository;

import com.ntt.language_center_management.enums.AccountStatus;

import com.ntt.language_center_management.entity.User;
import java.util.Optional;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository
        extends JpaRepository<User, Integer>,
                JpaSpecificationExecutor<User> {

    Optional<User> findByEmailIgnoreCase(String email);

    interface ChatStudent {
        Integer getId();
        String getFullName();
    }

    @Query("select u.id as id, u.fullName as fullName from User u where u.id in :ids "
        + "and u.status = 'ACTIVE' and u.roleId.roleCode = 'STUDENT'")
    List<ChatStudent> activeChatStudents(@Param("ids") java.util.Set<Integer> ids);

    boolean existsByEmailIgnoreCase(String email);

    Optional<User> findByUsername(String username);

    boolean existsByUsernameIgnoreCase(String username);

    List<User> findAllByRoleId_RoleCodeIgnoreCaseAndStatusOrderByIdAsc(
        String roleCode, AccountStatus status);

    @Query("""
        select user.email
        from User user
        join user.roleId role
        where upper(role.roleCode) = 'STUDENT'
          and user.status = com.ntt.language_center_management.enums.AccountStatus.ACTIVE
          and user.email is not null
          and user.email <> ''
        order by user.id
        """)
    Page<String> findActiveStudentEmails(Pageable pageable);

    @Query("""
        select user
        from User user
        join user.roleId role
        where (:keyword is null
               or lower(user.username) like lower(concat('%', :keyword, '%'))
               or lower(user.fullName) like lower(concat('%', :keyword, '%'))
               or lower(user.email) like lower(concat('%', :keyword, '%')))
          and (:roleCode is null or upper(role.roleCode) = :roleCode)
          and (:status is null or upper(user.status) = :status)
        """)
    Page<User> searchAdminUsers(
        @Param("keyword") String keyword,
        @Param("roleCode") String roleCode,
        @Param("status") AccountStatus status,
        Pageable pageable);
}
