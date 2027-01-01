package com.ntt.language_center_management.service.impl;

import com.ntt.language_center_management.repository.ServiceRequestRepository;
import com.ntt.language_center_management.repository.TransferNotificationRepository;
import com.ntt.language_center_management.service.TransferRequestService;
import java.time.Clock;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class TransferMaintenanceScheduler {
  private final ServiceRequestRepository requests;
  private final TransferNotificationRepository notifications;
  private final TransferRequestService desk;
  private final Clock clock;

  @Scheduled(fixedDelayString = "${app.transfer.expiry-ms:60000}")
  public void expireRequests() {
    var ids = requests.findExpiryCandidates(LocalDate.now(clock));
    for (long id : ids) {
      try {
        desk.expireIfInvalid(id);
      } catch (RuntimeException ex) {
        log.warn("Cannot check transfer request {}", id, ex);
      }
    }
  }

  // Committed decisions are the durable delivery queue. A failed insert leaves the
  // decision eligible for the next pass, including after a process restart.
  @Scheduled(fixedDelayString = "${app.transfer.notifications-ms:15000}")
  public void deliverNotifications() {
    long cursor = 0;
    while (true) {
      var rows = notifications.findUndelivered(cursor);
      for (var row : rows) {
        cursor = row.id();
        String content = switch (row.status()) {
          case "COMPLETED" -> "Đã chuyển sang lớp " + row.target();
          case "REJECTED" -> "Yêu cầu bị từ chối. " + row.reason();
          default -> "Yêu cầu hết hiệu lực. " + row.reason();
        };
        try {
          notifications.insert(row.id(), row.owner(), "Chuyển lớp #" + row.id(), content);
        } catch (DuplicateKeyException concurrentDelivery) {
          log.debug("Transfer notice {} already delivered", row.id());
        } catch (DataAccessException failure) {
          log.warn("Retrying transfer notice {} on the next pass", row.id(), failure);
        }
      }
      if (rows.size() < 100) return;
    }
  }
}
