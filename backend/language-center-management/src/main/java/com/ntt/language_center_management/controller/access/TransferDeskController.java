package com.ntt.language_center_management.controller.access;

import com.ntt.language_center_management.access.TransferDesk;

import com.ntt.language_center_management.dto.response.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class TransferDeskController {
  private final TransferDesk desk;

  public TransferDeskController(TransferDesk desk) {
    this.desk = desk;
  }

  public record Note(@NotNull @PositiveOrZero Long version, @NotNull @Size(max=2000) String note) {}
  public record Withdraw(@NotNull @PositiveOrZero Long version) {}
  public record Message(@NotBlank @Size(max=2000) String text) {}

  private ApiResponse<?> ok(Object data) {
    return new ApiResponse<>(200, "OK", data);
  }

  @PostMapping("/students/me/enrollments/{eid}/transfer-requests")
  public ApiResponse<?> create(@PathVariable int eid, @RequestBody Map<String, Object> input) {
    if (input.keySet().stream().anyMatch(key -> !"reason".equals(key))
        || !(input.getOrDefault("reason", "") instanceof String reason) || reason.length() > 500) {
      throw new IllegalArgumentException("Chỉ được gửi lý do tối đa 500 ký tự");
    }
    return ok(Map.of("id", desk.create(eid, reason)));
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
