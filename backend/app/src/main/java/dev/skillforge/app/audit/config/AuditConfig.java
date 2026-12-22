package dev.skillforge.app.audit.config;

import dev.skillforge.app.audit.application.AdminAuditService;
import dev.skillforge.app.audit.domain.AdminAuditPort;
import dev.skillforge.app.audit.domain.AdminAuditUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Câblage du journal d'audit admin (SF-101). */
@Configuration
public class AuditConfig {

    @Bean
    AdminAuditUseCase adminAuditUseCase(AdminAuditPort port) {
        return new AdminAuditService(port);
    }
}
