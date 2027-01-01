package com.ntt.language_center_management.controller.access;

import com.ntt.language_center_management.dto.response.ApiResponse;
import com.ntt.language_center_management.service.TransferRequestService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class TransferDeskController {
  private final TransferRequestService desk;

  public record Note(@NotNull @PositiveOrZero Long version, @NotNull @Size(max=2000) String note) {}
  public record Withdraw(@NotNull @PositiveOrZero Long version) {}
  public record Message(@NotBlank @Size(max=2000) String text) {}

  private ApiResponse<?> ok(Object data) {
    return new ApiResponse<>(200, "OK", data);
  }

  @GetMapping("/students/me/enrollments/{eid}/transfer-options")
  public ApiResponse<?> options(@PathVariable int eid) {
    return ok(desk.options(eid));
  }

  @PostMapping("/students/me/enrollments/{eid}/transfer-requests")
  public ApiResponse<?> create(@PathVariable int eid, @RequestBody Map<String, Object> input) {
    if (!(input.get("targetCourseClassId") instanceof Integer target) || target <= 0
        || !(input.getOrDefault("reason", "") instanceof String reason) || reason.length() > 500
        || input.keySet().stream().anyMatch(key -> !key.equals("targetCourseClassId") && !key.equals("reason"))) {
      throw new IllegalArgumentException("Chọn lớp muốn chuyển và nhập lý do tối đa 500 ký tự");
    }
    return ok(Map.of("id", desk.create(eid, target, reason)));
  }

  public record Decision(@NotNull @PositiveOrZero Long version,
      @NotNull @Pattern(regexp="APPROVE|REJECT") String decision, @Size(max=500) String reason) {}

  @PostMapping("/staff/requests/{id}/decision")
  public ApiResponse<?> decide(@PathVariable long id, @Valid @RequestBody Decision input) {
    desk.decide(id, input.version(), input.decision(), input.reason());
    return ok(null);
  }

  @GetMapping({"/staff/requests","/students/me/requests"})
  public ApiResponse<?> list(@RequestParam(required=false) Long before) {
    return ok(desk.list(null, before));
  }

  @GetMapping({"/staff/requests/{id}","/students/me/requests/{id}"})
  public ApiResponse<?> detail(@PathVariable long id) {
    return ok(desk.list(id, null).get(0));
  }

  @PatchMapping("/staff/requests/{id}/note")
  public ApiResponse<?> note(@PathVariable long id, @Valid @RequestBody Note input) {
    desk.change(id, input.version(), input.note());
    return ok(null);
  }

  @PostMapping("/students/me/requests/{id}/withdraw")
  public ApiResponse<?> withdraw(@PathVariable long id, @Valid @RequestBody Withdraw input) {
    desk.change(id, input.version(), null);
    return ok(null);
  }

  @GetMapping({"/staff/requests/{id}/messages","/students/me/requests/{id}/messages"})
  public ApiResponse<?> messages(@PathVariable long id, @RequestParam(required=false) Long before,
      @RequestParam(required=false) Long after) {
    return ok(desk.messages(id, before, after));
  }

  @PostMapping({"/staff/requests/{id}/messages","/students/me/requests/{id}/messages"})
  public ApiResponse<?> send(@PathVariable long id, @Valid @RequestBody Message message) {
    return ok(Map.of("id", desk.send(id, message.text())));
  }
}
