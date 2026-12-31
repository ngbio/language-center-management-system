package com.ntt.language_center_management.repository;

import com.ntt.language_center_management.enums.AccountStatus;

import com.ntt.language_center_management.entity.Teacher;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TeacherRepository extends JpaRepository<Teacher, Integer> {
  interface ChatContact {
    Integer getId();
    Integer getUserId();
    String getFullName();
  }

  @Query("""
      select t.id as id, u.id as userId, u.fullName as fullName from Teacher t join t.userId u
      where t.id in :ids and u.status = 'ACTIVE' and u.roleId.roleCode = 'TEACHER'
      """)
  List<ChatContact> activeChatContacts(@Param("ids") java.util.Set<Integer> ids);

  Optional<Teacher> findByUserId_EmailIgnoreCase(String email);

  @Query(
      "SELECT teacher FROM Teacher teacher JOIN FETCH teacher.userId user "
          + "WHERE user.status = :status ORDER BY user.fullName ASC")
  List<Teacher> findByUserStatus(
      @Param("status") AccountStatus status);
}
