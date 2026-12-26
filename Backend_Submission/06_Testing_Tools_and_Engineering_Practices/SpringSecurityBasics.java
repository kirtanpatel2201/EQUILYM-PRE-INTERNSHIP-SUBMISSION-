package com.caretrack.security;

import java.util.Map;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Topic: Spring Security 6 Basics
 * Sub-topics: Lambda DSL SecurityFilterChain, stateless REST configuration,
 *             BCryptPasswordEncoder, role-based access control (RBAC),
 *             @EnableMethodSecurity + @PreAuthorize, JSON 401/403 handlers
 * Reference: https://docs.spring.io/spring-security/reference/
 */
public class SpringSecurityBasics {

    // 1. SECURITY CONFIGURATION (Spring Security 6 Lambda DSL)
    @Configuration
    @EnableWebSecurity
    @EnableMethodSecurity
    public static class SecurityConfig {

        @Bean
        public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
            return http
                    // Stateless token/basic REST APIs do not rely on browser session cookies
                    .csrf(csrf -> csrf.disable())
                    .sessionManagement(session ->
                            session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                    .authorizeHttpRequests(auth -> auth
                            .requestMatchers("/actuator/health", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html")
                                    .permitAll()
                            .requestMatchers(HttpMethod.DELETE, "/api/v1/secure/patients/**")
                                    .hasRole("ADMIN")
                            .requestMatchers(HttpMethod.GET, "/api/v1/secure/patients/**")
                                    .hasAnyRole("DOCTOR", "NURSE", "ADMIN")
                            .anyRequest()
                                    .authenticated())
                    .httpBasic(Customizer.withDefaults())
                    .exceptionHandling(ex -> ex
                            .authenticationEntryPoint((request, response, authException) -> {
                                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                                response.getWriter().write(
                                        "{\"status\":401,\"error\":\"Unauthorized\",\"message\":\"Authentication required\"}");
                            })
                            .accessDeniedHandler((request, response, accessDeniedException) -> {
                                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                                response.getWriter().write(
                                        "{\"status\":403,\"error\":\"Forbidden\",\"message\":\"Insufficient permissions\"}");
                            }))
                    .build();
        }

        @Bean
        public PasswordEncoder passwordEncoder() {
            return new BCryptPasswordEncoder(12);
        }

        // Demo users only; load hashed credentials from a DB or IdP (OAuth2/OIDC/JWT) in production
        @Bean
        public UserDetailsService userDetailsService(PasswordEncoder passwordEncoder) {
            UserDetails nurse = User.builder()
                    .username("nurse")
                    .password(passwordEncoder.encode("NursePass#2026"))
                    .roles("NURSE")
                    .build();

            UserDetails doctor = User.builder()
                    .username("doctor")
                    .password(passwordEncoder.encode("DoctorPass#2026"))
                    .roles("DOCTOR")
                    .build();

            UserDetails admin = User.builder()
                    .username("admin")
                    .password(passwordEncoder.encode("AdminPass#2026"))
                    .roles("ADMIN")
                    .build();

            return new InMemoryUserDetailsManager(nurse, doctor, admin);
        }
    }

    // 2. SECURED REST CONTROLLER USING METHOD-LEVEL AUTHORIZATION
    @RestController
    @RequestMapping("/api/v1/secure/patients")
    public static class SecuredPatientController {

        @GetMapping("/me")
        public ResponseEntity<Map<String, Object>> currentUser(Authentication authentication) {
            return ResponseEntity.ok(Map.of(
                    "username", authentication.getName(),
                    "authorities", authentication.getAuthorities()));
        }

        @GetMapping("/{mrn}")
        @PreAuthorize("hasAnyRole('DOCTOR', 'NURSE', 'ADMIN')")
        public ResponseEntity<Map<String, String>> viewPatient(@PathVariable String mrn) {
            return ResponseEntity.ok(Map.of("mrn", mrn, "status", "ACCESS_GRANTED"));
        }

        @DeleteMapping("/{mrn}")
        @PreAuthorize("hasRole('ADMIN')")
        public ResponseEntity<Void> deletePatient(@PathVariable String mrn) {
            // Only ADMIN callers reach this method
            return ResponseEntity.noContent().build();
        }
    }
}
