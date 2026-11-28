package com.klef.ms.sdp.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import feign.RequestInterceptor;

import jakarta.servlet.http.HttpServletResponse;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtFilter jwtFilter) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .formLogin(form -> form.disable())
            .httpBasic(basic -> basic.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((req, res, e) -> write(res, HttpServletResponse.SC_UNAUTHORIZED,
                        "{\"error\":\"Unauthorized\",\"message\":\"Full authentication is required to access this resource\"}"))
                .accessDeniedHandler((req, res, e) -> write(res, HttpServletResponse.SC_FORBIDDEN,
                        "{\"error\":\"Forbidden\",\"message\":\"Access is denied: insufficient permissions\"}")))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**", "/actuator/**", "/error").permitAll()
                .anyRequest().authenticated())
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    // Forward the caller's JWT on Feign calls so the other service's role checks pass
    @Bean
    public RequestInterceptor forwardJwt(@org.springframework.beans.factory.annotation.Value("${jwt.secret}") String secret) {
        javax.crypto.SecretKey key = io.jsonwebtoken.security.Keys.hmacShaKeyFor(secret.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return template -> {
            // ExamService only hands the answer key to instructors or to this service, so call it as the service
            if ("exam-service".equals(template.feignTarget().name())) {
                String serviceToken = io.jsonwebtoken.Jwts.builder()
                        .subject("evaluation-service")
                        .claim("role", "ROLE_Service")
                        .expiration(new java.util.Date(System.currentTimeMillis() + 60_000))
                        .signWith(key)
                        .compact();
                template.header("Authorization", "Bearer " + serviceToken);
                return;
            }
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
                String header = attrs.getRequest().getHeader("Authorization");
                if (header != null) {
                    template.header("Authorization", header);
                }
            }
        };
    }

    private static void write(HttpServletResponse res, int status, String body) throws java.io.IOException {
        res.setStatus(status);
        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");
        res.getWriter().write(body);
    }
}
