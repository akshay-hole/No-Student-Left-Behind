package com.no_student_left_behind.backend.config;

import com.zaxxer.hikari.HikariDataSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
public class DataSourceSanitizerConfig implements BeanPostProcessor {

    // No credential defaults: the datasource must come from SPRING_DATASOURCE_* env vars
    // (or backend/.env locally). This class only strips stray quotes from injected values.
    private static final String DEFAULT_URL = null;
    private static final String DEFAULT_USER = null;
    private static final String DEFAULT_PASS = null;

    @Override
    public Object postProcessBeforeInitialization(Object bean, String beanName) throws BeansException {
        if (bean instanceof DataSourceProperties props) {
            String originalPass = props.getPassword();
            String sanitizedUrl = sanitize(props.getUrl(), DEFAULT_URL);
            String sanitizedUser = sanitize(props.getUsername(), DEFAULT_USER);
            String sanitizedPass = sanitize(originalPass, DEFAULT_PASS);

            requireConfigured(sanitizedUrl, "SPRING_DATASOURCE_URL");
            requireConfigured(sanitizedUser, "SPRING_DATASOURCE_USERNAME");
            requireConfigured(sanitizedPass, "SPRING_DATASOURCE_PASSWORD");
            log.info("Sanitizing DataSourceProperties: rawPassLen={}, sanitizedPassLen={}, user='{}'",
                    originalPass != null ? originalPass.length() : 0,
                    sanitizedPass.length(),
                    sanitizedUser);

            props.setUrl(sanitizedUrl);
            props.setUsername(sanitizedUser);
            props.setPassword(sanitizedPass);
        }

        if (bean instanceof HikariDataSource hikari) {
            String originalPass = hikari.getPassword();
            String sanitizedPass = sanitize(originalPass, DEFAULT_PASS);
            hikari.setJdbcUrl(sanitize(hikari.getJdbcUrl(), DEFAULT_URL));
            hikari.setUsername(sanitize(hikari.getUsername(), DEFAULT_USER));
            hikari.setPassword(sanitizedPass);

            log.info("Sanitizing HikariDataSource: jdbcUrl='{}', username='{}', passLen={}",
                    hikari.getJdbcUrl(),
                    hikari.getUsername(),
                    sanitizedPass != null ? sanitizedPass.length() : 0);
        }

        return bean;
    }

    private static void requireConfigured(String value, String envVar) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(envVar + " is not set. Configure it as an environment variable "
                    + "or in backend/.env (see backend/.env.example).");
        }
    }

    private String sanitize(String value, String defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        String trimmed = value.trim();
        // Strip accidental double quotes or single quotes from environment variable injection
        if (trimmed.startsWith("\"") && trimmed.endsWith("\"") && trimmed.length() >= 2) {
            trimmed = trimmed.substring(1, trimmed.length() - 1).trim();
        } else if (trimmed.startsWith("'") && trimmed.endsWith("'") && trimmed.length() >= 2) {
            trimmed = trimmed.substring(1, trimmed.length() - 1).trim();
        }
        return trimmed.isEmpty() ? defaultValue : trimmed;
    }
}
