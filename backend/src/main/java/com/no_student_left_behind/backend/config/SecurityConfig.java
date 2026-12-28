package com.no_student_left_behind.backend.config;

import com.no_student_left_behind.backend.security.CustomUserDetailsService;
import com.no_student_left_behind.backend.security.JwtAuthenticationEntryPoint;
import com.no_student_left_behind.backend.security.JwtAuthenticationFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;
    private final JwtAuthenticationEntryPoint unauthorizedHandler;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    /** Comma-separated origins (patterns allowed, e.g. https://*.vercel.app). Never defaults to "*". */
    @Value("${app.cors.allowed-origins}")
    private String allowedOrigins;

    private final ObjectMapper objectMapper;

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOriginPatterns(Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList());
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList("Authorization", "Content-Type", "X-Requested-With", "X-Active-Role", "Accept", "Origin"));
        configuration.setExposedHeaders(List.of("Authorization"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(AbstractHttpConfigurer::disable)
            .exceptionHandling(exception -> exception
                .authenticationEntryPoint(unauthorizedHandler)
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    response.setContentType("application/json");
                    response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    objectMapper.writeValue(response.getOutputStream(), Map.of(
                            "error", "Forbidden",
                            "message", String.valueOf(accessDeniedException.getMessage())));
                })
            )
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/v1/health").permitAll()
                .requestMatchers("/api/v1/auth/**").permitAll()
                .requestMatchers("/api/v1/public/**").permitAll()
                .requestMatchers("/error").permitAll()

                // Admin endpoints strictly restricted to ADMIN and DEPT_ADMIN
                .requestMatchers("/api/v1/admin/**").hasAnyRole("ADMIN", "DEPT_ADMIN")

                // Faculty endpoints strictly restricted to FACULTY, ADMIN, DEPT_ADMIN (students forbidden)
                .requestMatchers("/api/v1/faculty/**").hasAnyRole("FACULTY", "ADMIN", "DEPT_ADMIN")
                .requestMatchers("/api/v1/question-bank/**").hasAnyRole("FACULTY", "ADMIN", "DEPT_ADMIN")
                .requestMatchers("/api/v1/opportunities/manage/**").hasAnyRole("FACULTY", "ADMIN", "DEPT_ADMIN")

                // Department & Subject management
                .requestMatchers(HttpMethod.GET, "/api/v1/departments/**").authenticated()
                .requestMatchers("/api/v1/departments/**").hasAnyRole("ADMIN", "DEPT_ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/v1/subjects/**").authenticated()
                .requestMatchers("/api/v1/subjects/**").hasAnyRole("ADMIN", "DEPT_ADMIN")

                // Student self-service & academic endpoints
                .requestMatchers("/api/v1/students/**").hasAnyRole("STUDENT", "FACULTY", "ADMIN", "DEPT_ADMIN")
                .requestMatchers("/api/v1/attendance/**").hasAnyRole("STUDENT", "FACULTY", "ADMIN", "DEPT_ADMIN")
                .requestMatchers("/api/v1/tasks/**").hasAnyRole("STUDENT", "FACULTY", "ADMIN", "DEPT_ADMIN")
                .requestMatchers("/api/v1/dashboard/**").hasAnyRole("STUDENT", "FACULTY", "ADMIN", "DEPT_ADMIN")
                .requestMatchers("/api/v1/assessments/**").hasAnyRole("STUDENT", "FACULTY", "ADMIN", "DEPT_ADMIN")
                .requestMatchers("/api/v1/recommendations/**").hasAnyRole("STUDENT", "FACULTY", "ADMIN", "DEPT_ADMIN")
                .requestMatchers("/api/v1/ai/**").hasAnyRole("STUDENT", "FACULTY", "ADMIN", "DEPT_ADMIN")

                .anyRequest().authenticated()
            );

        http.authenticationProvider(authenticationProvider());
        http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
