package com.ntt.language_center_management.repository;

import com.ntt.language_center_management.entity.RequestMessage;
import com.ntt.language_center_management.entity.ServiceRequest;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class RequestMessageRepository {
  private final EntityManager em;

  public List<Map<String, Object>> findPage(long id, Long before, Long after) {
    var query = em.createQuery("""
        select m.id as id, m.senderName as sender_name, m.senderRole as sender_role,
               m.body as body, m.createdAt as created_at
        from RequestMessage m where m.request.id = :id and m.id < :before and m.id > :after
        order by m.id
        """ + (after == null ? " desc" : " asc"), Tuple.class);
    return JpaRows.list(query.setParameter("id", id)
        .setParameter("before", before == null ? Long.MAX_VALUE : before)
        .setParameter("after", after == null ? 0L : after).setMaxResults(40));
  }

  @Transactional
  public long insert(long id, int sender, String name, String role, String body) {
    var message = new RequestMessage(em.getReference(ServiceRequest.class, id), sender, name, role, body);
    em.persist(message);
    return message.getId();
  }
}
