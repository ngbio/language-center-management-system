package com.ntt.language_center_management.repository;

import com.ntt.language_center_management.entity.ServiceRequest;
import com.ntt.language_center_management.repository.projection.OpenTransferRequest;
import com.ntt.language_center_management.repository.projection.TransferTicket;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.Tuple;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class ServiceRequestRepository {
  private final EntityManager em;

  @Transactional
  public Optional<TransferTicket> findById(long id, boolean write) {
    var mode = write ? LockModeType.PESSIMISTIC_WRITE : LockModeType.NONE;
    return Optional.ofNullable(em.find(ServiceRequest.class, id, mode))
        .map(r -> new TransferTicket(r.getId(), r.getStudentUserId(), r.getStatus(), r.getRevision(),
            r.getInternalNote(), r.getEnrollmentId(), r.getSourceClassId(), r.getTargetClassId()));
  }

  public Optional<OpenTransferRequest> findOpen(int eid) {
    return em.createQuery("""
        select r.id, r.targetClassId from ServiceRequest r where r.openEnrollmentId = :eid
        """, OpenTransferRequest.class).setParameter("eid", eid).getResultList().stream().findFirst();
  }

  public boolean hasPendingTransaction(int eid) {
    return em.createQuery("""
        select 1 from Payment p where p.enrollmentId.id = :eid and p.status = PENDING
        union all
        select 1 from Refund r where r.enrollment.id = :eid and r.status = PENDING
        """, Integer.class).setParameter("eid", eid).setMaxResults(1).getResultList().size() > 0;
  }

  public List<Map<String, Object>> findSchedule(int classId) {
    return JpaRows.list(em.createQuery("""
        select s.dayOfWeek as day_of_week, s.startTime as start_time, s.endTime as end_time
        from Classschedule s where s.courseClassId.id = :id order by s.dayOfWeek, s.startTime
        """, Tuple.class).setParameter("id", classId));
  }

  @Transactional
  public long insert(int owner, int eid, int sourceId, int targetId, String reason) {
    var request = new ServiceRequest(owner, eid, sourceId, targetId, reason);
    em.persist(request);
    return request.getId();
  }

  @Transactional
  public void close(long id, String status, Integer actorId, String reason) {
    em.getReference(ServiceRequest.class, id).close(status, actorId, reason);
  }

  @Transactional
  public void withdraw(long id) {
    em.getReference(ServiceRequest.class, id).withdraw();
  }

  @Transactional
  public void updateNote(long id, String note) {
    em.getReference(ServiceRequest.class, id).updateNote(note);
  }

  public List<Map<String, Object>> findPage(Integer owner, Long id, Long before) {
    var query = em.createQuery("""
        select r.id as id, r.enrollmentId as enrollment_id, r.status as status, r.revision as revision,
               r.reason as reason, r.createdAt as created_at, u.fullName as full_name, c.className as class_name,
               r.targetClassId as target_class_id, d.className as target_class_name,
               d.classCode as target_class_code, d.startDate as target_start_date,
               r.decidedAt as decided_at, r.decisionReason as decision_reason, reviewer.fullName as decided_by_name
        from ServiceRequest r join User u on u.id = r.studentUserId
        join Courseclass c on c.id = r.sourceClassId left join Courseclass d on d.id = r.targetClassId
        left join User reviewer on reviewer.id = r.decidedBy
        where (:owner is null or r.studentUserId = :owner) and (:id is null or r.id = :id)
          and (:before is null or r.id < :before)
        order by r.id desc
        """, Tuple.class);
    return JpaRows.list(query.setParameter("owner", owner).setParameter("id", id)
        .setParameter("before", before).setMaxResults(30));
  }

  public List<Long> findExpiryCandidates(LocalDate today) {
    return em.createQuery("""
        select r.id from ServiceRequest r
        left join Enrollment e on e.id = r.enrollmentId
        left join Courseclass s on s.id = r.sourceClassId
        left join Courseclass t on t.id = r.targetClassId
        where r.status = 'PENDING' and r.targetClassId is not null and
          (e.id is null or e.courseClassId.id <> r.sourceClassId or e.enrollmentStatus <> CONFIRMED
          or e.paymentStatus <> PAID or s.id is null or t.id is null
          or s.status not in (OPEN, FULL) or t.status not in (OPEN, FULL)
          or s.startDate <= :today or t.startDate <= :today)
        """, Long.class).setParameter("today", java.sql.Date.valueOf(today)).getResultList();
  }
}
