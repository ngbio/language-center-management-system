package com.ntt.language_center_management.controller.access;

import com.ntt.language_center_management.access.PermissionCatalog;
import com.ntt.language_center_management.dto.response.ApiResponse;
import com.ntt.language_center_management.service.AuditService;
import com.ntt.language_center_management.service.PermissionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PermissionsController {
  private final PermissionService access;
  private final AuditService audit;

  public record Change(@NotNull @PositiveOrZero Long version, @NotNull Set<@NotBlank String> permissions,
      @NotBlank @Size(max = 500) String reason) {}

  @GetMapping("/me/permissions")
  public ApiResponse<?> mine() {
    return new ApiResponse<>(200, "OK", access.snapshot(access.actor()));
  }

  @GetMapping("/admin/permissions")
  public ApiResponse<?> catalog(@RequestParam String role) {
    access.admin(null);
    return new ApiResponse<>(200, "OK", PermissionCatalog.items(role));
  }

  @GetMapping("/admin/users/{id}/permissions")
  public ApiResponse<?> read(@PathVariable int id) {
    return new ApiResponse<>(200, "OK", access.read(id));
  }

  @PutMapping("/admin/users/{id}/permissions")
  public ApiResponse<?> save(@PathVariable int id, @Valid @RequestBody Change change) {
    return new ApiResponse<>(200, "Đã lưu quyền",
        access.update(id, change.version(), change.permissions(), change.reason()));
  }

  @GetMapping("/admin/audit-logs")
  public ApiResponse<?> logs(@RequestParam(required = false) Integer actorId,
      @RequestParam(required = false) Integer targetUserId, @RequestParam(required = false) Long requestId,
      @RequestParam(required = false) String action, @RequestParam(required = false) String result,
      @RequestParam(required = false) Instant from, @RequestParam(required = false) Instant to,
      @RequestParam(required = false) Long before) {
    access.admin(null);
    return new ApiResponse<>(200, "OK", audit.list(actorId, targetUserId, requestId, action, result, from, to, before));
  }
}
