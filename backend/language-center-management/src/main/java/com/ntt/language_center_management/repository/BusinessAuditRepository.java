package com.ntt.language_center_management.repository;

import com.ntt.language_center_management.entity.BusinessAudit;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class BusinessAuditRepository {
  private final EntityManager em;

  @Transactional
  public void insert(int actorId, String actorName, Integer target, Long request, String action, String result, String detail) {
    em.persist(new BusinessAudit(actorId, actorName, target, request, action, result, detail));
  }

  public List<Map<String, Object>> list(Integer actor, Integer target, Long request, String action,
      String result, Instant from, Instant to, Long before) {
    var query = em.createQuery("""
        select a.id as id, a.actorId as actor_id, a.actorName as actor_name,
               a.targetUserId as target_user_id, a.requestId as request_id, a.actionCode as action_code,
               a.resultCode as result_code, a.detail as detail, a.happenedAt as happened_at
        from BusinessAudit a
        where (:actor is null or a.actorId = :actor) and (:target is null or a.targetUserId = :target)
          and (:request is null or a.requestId = :request) and (:action is null or a.actionCode = :action)
          and (:result is null or a.resultCode = :result) and (:start is null or a.happenedAt >= :start)
          and (:endTime is null or a.happenedAt <= :endTime) and (:before is null or a.id < :before)
        order by a.id desc
        """, Tuple.class);
    return JpaRows.list(query.setParameter("actor", actor).setParameter("target", target)
        .setParameter("request", request).setParameter("action", action == null || action.isBlank() ? null : action)
        .setParameter("result", result == null || result.isBlank() ? null : result)
        .setParameter("start", from).setParameter("endTime", to).setParameter("before", before)
        .setMaxResults(50));
  }
}
