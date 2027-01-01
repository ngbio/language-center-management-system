package com.ntt.language_center_management.access;

import com.ntt.language_center_management.service.AuditService;
import com.ntt.language_center_management.service.PermissionService;
import com.ntt.language_center_management.service.TransferRequestService;

import com.ntt.language_center_management.config.SecurityConfig;
import com.ntt.language_center_management.controller.access.PermissionsController;
import com.ntt.language_center_management.controller.access.TransferDeskController;
import com.ntt.language_center_management.controller.management.StaffEnrollmentApiController;
import com.ntt.language_center_management.entity.Role;
import com.ntt.language_center_management.entity.User;
import com.ntt.language_center_management.exception.ForbiddenException;
import com.ntt.language_center_management.service.EnrollmentService;
import com.ntt.language_center_management.service.UserService;
import com.ntt.language_center_management.util.JwtUtils;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({PermissionsController.class, TransferDeskController.class, StaffEnrollmentApiController.class})
@Import({SecurityConfig.class, LegacyPermissions.class})
class PermissionHttpTest {
  @Autowired MockMvc mvc;
  @MockitoBean PermissionService access;
  @MockitoBean AuditService audit;
  @MockitoBean TransferRequestService desk;
  @MockitoBean EnrollmentService enrollments;
  @MockitoBean UserService users;
  @MockitoBean JwtUtils jwt;

  @Test @WithMockUser(roles="CONSULTANT")
  void consultantCannotManagePermissionsOrViewAudit() throws Exception {
    mvc.perform(put("/api/admin/users/2/permissions").contentType(MediaType.APPLICATION_JSON)
        .content("{\"version\":0,\"permissions\":[],\"reason\":\"test\"}")).andExpect(status().isForbidden());
    mvc.perform(get("/api/admin/audit-logs")).andExpect(status().isForbidden());
    verify(access).deniedRoute("PUT", "/api/admin/users/2/permissions");
    verifyNoInteractions(audit);
  }

  @Test @WithMockUser(roles="ADMIN")
  void adminMustProvideVersionAndReason() throws Exception {
    mvc.perform(put("/api/admin/users/2/permissions").contentType(MediaType.APPLICATION_JSON)
        .content("{\"permissions\":[],\"reason\":\" \"}")).andExpect(status().isBadRequest());
    mvc.perform(put("/api/admin/users/2/permissions").contentType(MediaType.APPLICATION_JSON)
        .content("{\"version\":0,\"permissions\":[],\"reason\":\"test\"}")).andExpect(status().isOk());
    verify(access).update(2, 0, Set.of(), "test");
  }

  @Test @WithMockUser(roles="STUDENT")
  void studentMustChooseClassAndCannotWriteInternalNote() throws Exception {
    mvc.perform(post("/api/students/me/enrollments/1/transfer-requests").contentType(MediaType.APPLICATION_JSON)
        .content("{}")).andExpect(status().isBadRequest());
    mvc.perform(patch("/api/staff/requests/5/note").contentType(MediaType.APPLICATION_JSON)
        .content("{\"version\":0,\"note\":\"abc\"}")).andExpect(status().isForbidden());
    verifyNoInteractions(desk);
    when(desk.create(1, 9, "")).thenReturn(7L);
    mvc.perform(post("/api/students/me/enrollments/1/transfer-requests").contentType(MediaType.APPLICATION_JSON)
        .content("{\"targetCourseClassId\":9}")).andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(7));
  }

  @Test @WithMockUser(roles="CONSULTANT")
  void revokedLegacyTransferIsDeniedBeforeController() throws Exception {
    var actor = new User();
    var role = new Role();
    role.setRoleCode("CONSULTANT");
    actor.setRoleId(role);
    when(access.actor()).thenReturn(actor);
    doThrow(new ForbiddenException("Đã thu hồi")).when(access).require(actor, "ENROLLMENT_TRANSFER", null);
    mvc.perform(post("/api/staff/enrollments/7/transfer").contentType(MediaType.APPLICATION_JSON)
        .content("{\"targetCourseClassId\":9}")).andExpect(status().isForbidden());
    verifyNoInteractions(enrollments);
  }

  @Test @WithMockUser(roles="TEACHER")
  void teacherCannotReadTransferMessages() throws Exception {
    mvc.perform(get("/api/staff/requests/9/messages")).andExpect(status().isForbidden());
    mvc.perform(get("/api/students/me/requests/9/messages")).andExpect(status().isForbidden());
    verifyNoInteractions(desk);
  }
}
