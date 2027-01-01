package com.ntt.language_center_management.config;

import com.ntt.language_center_management.service.PermissionService;

import com.ntt.language_center_management.filters.JwtFilter;
import com.ntt.language_center_management.filters.SystemLoggingFilter;
import com.ntt.language_center_management.service.SystemLogService;
import com.ntt.language_center_management.service.UserService;
import com.ntt.language_center_management.util.JwtUtils;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import tools.jackson.databind.ObjectMapper;

@Configuration
public class SecurityConfig {

  @Bean
  PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  CorsConfigurationSource corsConfigurationSource(
      @Value("${app.cors.allowed-origins}") List<String> allowedOrigins) {
    CorsConfiguration configuration = new CorsConfiguration();
    configuration.setAllowedOrigins(allowedOrigins);
    configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
    configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
    configuration.setExposedHeaders(List.of("Authorization", "X-Request-ID"));
    configuration.setAllowCredentials(true);

    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/api/**", configuration);
    return source;
  }

  @Bean
  SecurityFilterChain securityFilterChain(
      HttpSecurity http,
      CorsConfigurationSource corsConfigurationSource,
      JwtUtils jwtUtils,
      UserService userService,
      Optional<SystemLogService> systemLogService,
      Optional<PermissionService> accountAccess,
      ObjectMapper objectMapper)
      throws Exception {
    JwtFilter jwtFilter = new JwtFilter(jwtUtils, userService, objectMapper);

    http.securityMatcher("/api/**")
        .cors(cors -> cors.configurationSource(corsConfigurationSource))
        .csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"))
        .sessionManagement(
            session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .exceptionHandling(
            exception ->
                exception
                    .authenticationEntryPoint(
                        (request, response, authException) -> {
                          response.setStatus(401);
                          response.setContentType("application/json;charset=UTF-8");
                          objectMapper.writeValue(
                              response.getWriter(),
                              Map.of(
                                  "status",
                                  401,
                                  "message",
                                  "Chưa xác thực hoặc thiếu Bearer token"));
                        })
                    .accessDeniedHandler(
                        (request, response, accessDeniedException) -> {
                          accountAccess.ifPresent(access -> access.deniedRoute(
                              request.getMethod(), request.getRequestURI()));
                          response.setStatus(403);
                          response.setContentType("application/json;charset=UTF-8");
                          objectMapper.writeValue(
                              response.getWriter(),
                              Map.of("status", 403, "message", "Không có quyền truy cập"));
                        }))
        .authorizeHttpRequests(
            auth ->
                auth.requestMatchers(HttpMethod.OPTIONS, "/**")
                    .permitAll()
                    .requestMatchers("/", "/error", "/css/**", "/js/**", "/images/**")
                    .permitAll()
                    .requestMatchers("/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**")
                    .permitAll()
                    .requestMatchers("/actuator/health", "/actuator/health/**")
                    .permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/admin/auth/login")
                    .permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/staff/auth/login")
                    .permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/enrollments")
                    .hasRole("STUDENT")
                    .requestMatchers(HttpMethod.POST, "/api/payments/momo/ipn", "/api/payments/zalopay/callback")
                    .permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/payments")
                    .hasRole("STUDENT")
                    .requestMatchers(HttpMethod.POST, "/api/uploads/images")
                    .hasAnyRole("ADMIN", "STUDENT")
                    .requestMatchers(HttpMethod.POST, "/api/enrollments/*/payments")
                    .hasRole("STUDENT")
                    .requestMatchers("/api/students/me/**")
                    .hasRole("STUDENT")
                    .requestMatchers(HttpMethod.GET, "/api/public/learning/**")
                    .permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/public/learning/quizzes/*/evaluate")
                    .permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/enrollments/*/cancel-request")
                    .hasRole("STUDENT")
                    .requestMatchers("/api/staff/requests", "/api/staff/requests/**")
                    .hasAnyRole("ADMIN", "CONSULTANT")
                    .requestMatchers("/api/staff/enrollments/**")
                    .hasAnyRole("ADMIN", "CONSULTANT")
                    .requestMatchers("/api/staff/refunds/**")
                    .hasAnyRole("ADMIN", "CONSULTANT")
                    .requestMatchers(HttpMethod.GET, "/api/classes/*/enrollments")
                    .hasAnyRole("ADMIN", "TEACHER")
                    .requestMatchers(
                        HttpMethod.POST,
                        "/api/classes/*/schedules")
                    .hasRole("ADMIN")
                    .requestMatchers(HttpMethod.POST, "/api/classes/*/lessons/generate")
                    .hasAnyRole("ADMIN", "TEACHER")
                    .requestMatchers(HttpMethod.PUT, "/api/schedules/**")
                    .hasRole("ADMIN")
                    .requestMatchers(HttpMethod.DELETE, "/api/schedules/**")
                    .hasRole("ADMIN")
                    .requestMatchers(HttpMethod.GET, "/api/classes/*/lessons")
                    .authenticated()
                    .requestMatchers(
                        "/api/lessons/*/attendance",
                        "/api/attendance/*",
                        "/api/classes/*/attendance-summary")
                    .hasRole("TEACHER")
                    .requestMatchers(HttpMethod.PUT, "/api/lessons/*")
                    .hasAnyRole("ADMIN", "TEACHER")
                    .requestMatchers(HttpMethod.PATCH, "/api/lessons/*/reschedule")
                    .hasRole("ADMIN")
                    .requestMatchers(HttpMethod.PATCH, "/api/lessons/*/cancel")
                    .hasRole("ADMIN")
                    .requestMatchers(HttpMethod.PATCH, "/api/admin/classes/*/status")
                    .hasRole("ADMIN")
                    .requestMatchers(HttpMethod.DELETE, "/api/admin/classes/*")
                    .hasRole("ADMIN")
                    .requestMatchers(HttpMethod.GET, "/api/admin/reports/upcoming-classes")
                    .hasRole("ADMIN")
                    .requestMatchers(HttpMethod.GET, "/api/admin/classes/**")
                    .hasAnyRole("ADMIN", "CONSULTANT")
                    .requestMatchers("/api/admin/classes/**")
                    .hasRole("ADMIN")
                    .requestMatchers("/api/admin/**")
                    .hasRole("ADMIN")
                    .requestMatchers(HttpMethod.GET, "/api/auth/me")
                    .authenticated()
                    .requestMatchers(HttpMethod.PUT, "/api/auth/change-password")
                    .authenticated()
                    .requestMatchers("/api/chat/courses/**")
                    .hasAnyRole("STUDENT", "TEACHER")
                    .requestMatchers("/api/chat/**")
                    .hasAnyRole("STUDENT", "CONSULTANT")
                    .requestMatchers("/api/auth/**")
                    .permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/teachers")
                    .permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/classes/**")
                    .permitAll()
                    .requestMatchers("/api/teachers/me/**")
                    .hasRole("TEACHER")
                    .requestMatchers(
                        HttpMethod.GET,
                        "/api/courses/**",
                        "/api/sections/**",
                        "/api/languages/**",
                        "/api/levels/**",
                        "/api/rooms/**")
                    .permitAll()
                    .requestMatchers(
                        "/api/courses/**", "/api/languages/**", "/api/levels/**")
                    .hasRole("ADMIN")
                    .requestMatchers(
                        "/api/secure", "/api/secure/**",
                        "/api/users/secure", "/api/users/secure/**")
                    .authenticated()
                    .anyRequest()
                    .authenticated())
        .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

    systemLogService.ifPresent(
        service -> http.addFilterBefore(new SystemLoggingFilter(service), JwtFilter.class));

    return http.build();
  }
}
