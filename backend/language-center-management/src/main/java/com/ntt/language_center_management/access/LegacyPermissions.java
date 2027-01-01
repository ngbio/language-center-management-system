package com.ntt.language_center_management.access;

import com.ntt.language_center_management.entity.User;
import com.ntt.language_center_management.service.AuditService;
import com.ntt.language_center_management.service.PermissionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class LegacyPermissions {
  @Bean
  WebMvcConfigurer permissionChecks(PermissionService access, AuditService audit) {
    return new WebMvcConfigurer() {
      @Override
      public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
          @Override
          public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
            String path = String.valueOf(req.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE));
            String code = permission(path, req.getMethod(), req.isUserInRole("CONSULTANT"));
            if (code == null || req.getUserPrincipal() == null) return true;
            User actor = access.actor();
            access.require(actor, code, null);
            req.setAttribute("pqActor", actor);
            req.setAttribute("pqCode", code);
            return true;
          }

          @Override
          public void afterCompletion(HttpServletRequest req, HttpServletResponse res, Object handler, Exception ex) {
            if (!(req.getAttribute("pqActor") instanceof User actor)) return;
            String result = res.getStatus() == 403 ? "DENIED" : res.getStatus() >= 400 || ex != null ? "ERROR" : "OK";
            String path = String.valueOf(req.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE));
            String detail = req.getMethod() + " " + path;
            if (!path.contains("transactionCode") && !path.startsWith("/api/chat/")) {
              detail += " " + req.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
            }
            audit.record(actor, null, null, (String) req.getAttribute("pqCode"), result, detail);
          }
        }).addPathPatterns("/api/**");
      }
    };
  }

  static String permission(String path, String method, boolean staff) {
    boolean read = method.equals("GET") || method.equals("HEAD");
    if (path.startsWith("/api/chat/courses")) return "COURSE_CHAT";
    if (path.equals("/api/chat/firebase-token")) return "CONSULT_CHAT";
    if (path.startsWith("/api/attendance/") || (path.startsWith("/api/lessons/") && path.endsWith("/attendance"))
        || path.endsWith("/attendance-summary"))
      return read ? "ATTENDANCE_VIEW" : "ATTENDANCE_EDIT";
    if (path.startsWith("/api/staff/refunds")) return read ? "REFUND_VIEW" : "REFUND_REFRESH";
    if (path.startsWith("/api/staff/enrollments")) {
      if (read) return "ENROLLMENT_VIEW";
      if (path.endsWith("/refunds")) return "REFUND_CREATE";
      if (path.endsWith("/transfer")) return "ENROLLMENT_TRANSFER";
      return path.endsWith("/status") ? "ENROLLMENT_STATUS" : "ENROLLMENT_CREATE";
    }
    if (staff && read && (path.startsWith("/api/admin/classes") || path.startsWith("/api/enrollments/")
        || path.startsWith("/api/payments/") || path.matches("/api/classes/[^/]+/lessons"))) {
      return path.endsWith("/refunds") ? "REFUND_VIEW" : "ENROLLMENT_VIEW";
    }
    return null;
  }
}
