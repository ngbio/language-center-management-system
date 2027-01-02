package com.ntt.language_center_management.repository;

import com.ntt.language_center_management.entity.Notification;
import com.ntt.language_center_management.entity.User;
import com.ntt.language_center_management.enums.NotificationType;
import com.ntt.language_center_management.repository.projection.TransferNotice;
import jakarta.persistence.EntityManager;
import java.util.Date;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class TransferNotificationRepository {
  private final EntityManager em;

  public List<TransferNotice> findUndelivered(long cursor) {
    return em.createQuery("""
        select r.id, r.studentUserId, r.status, r.decisionReason, c.className
        from ServiceRequest r left join Courseclass c on c.id = r.targetClassId
        where r.id > :cursor and r.status in ('COMPLETED', 'REJECTED', 'EXPIRED')
          and not exists (select 1 from Notification n
            where n.dedupKey = concat('transfer-decision-', str(r.id)))
        order by r.id
        """, TransferNotice.class).setParameter("cursor", cursor).setMaxResults(100).getResultList();
  }

  @Transactional
  public void insert(long id, int owner, String title, String content) {
    var notice = new Notification(null, title, content, NotificationType.ENROLLMENT, false, new Date());
    notice.setUserId(em.getReference(User.class, owner));
    notice.setDedupKey("transfer-decision-" + id);
    em.persist(notice);
  }
}
