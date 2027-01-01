package com.ntt.language_center_management.service;

import com.ntt.language_center_management.dto.response.TransferOption;
import java.util.List;
import java.util.Map;

public interface TransferRequestService {
  List<TransferOption> options(int eid);

  long create(int eid, int targetId, String reason);

  void decide(long id, long version, String decision, String reason);

  void expireIfInvalid(long id);

  List<Map<String, Object>> list(Long id, Long before);

  void change(long id, long version, String note);

  List<Map<String, Object>> messages(long id, Long before, Long after);

  long send(long id, String body);
}
