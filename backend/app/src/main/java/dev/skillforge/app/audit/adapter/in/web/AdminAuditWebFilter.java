package dev.skillforge.app.audit.adapter.in.web;

import dev.skillforge.app.audit.domain.AdminAuditUseCase;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Journalisation d'audit (SF-101) : enregistre toute requête <b>mutante</b> (POST/PUT/PATCH/DELETE)
 * sur {@code /api/v1/admin/**}, une fois la réponse émise (méthode, chemin, statut, acteur).
 *
 * <p>Ordonné en dernier (LOWEST_PRECEDENCE) afin de s'exécuter après la chaîne de sécurité : le
 * principal authentifié est alors disponible via {@link ReactiveSecurityContextHolder}. L'écriture
 * du journal est best-effort — toute erreur est absorbée et ne remonte jamais au client.
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class AdminAuditWebFilter implements WebFilter {

    private static final String ADMIN_PREFIX = "/api/v1/admin/";
    private static final Set<HttpMethod> MUTATING =
            Set.of(HttpMethod.POST, HttpMethod.PUT, HttpMethod.PATCH, HttpMethod.DELETE);

    private final AdminAuditUseCase audit;

    public AdminAuditWebFilter(AdminAuditUseCase audit) {
        this.audit = audit;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        if (!isAuditable(exchange.getRequest())) {
            return chain.filter(exchange);
        }
        return chain.filter(exchange).then(Mono.defer(() -> record(exchange)));
    }

    private boolean isAuditable(ServerHttpRequest request) {
        return request.getPath().value().startsWith(ADMIN_PREFIX)
                && MUTATING.contains(request.getMethod());
    }

    private Mono<Void> record(ServerWebExchange exchange) {
        String method = exchange.getRequest().getMethod().name();
        String path = exchange.getRequest().getPath().value();
        HttpStatusCode code = exchange.getResponse().getStatusCode();
        int status = code != null ? code.value() : 0;
        return ReactiveSecurityContextHolder.getContext()
                .map(ctx -> Optional.ofNullable(actorId(ctx.getAuthentication())))
                .defaultIfEmpty(Optional.empty())
                .flatMap(actor -> audit.record(actor.orElse(null), method, path, status))
                .onErrorResume(e -> Mono.empty());
    }

    private static UUID actorId(Authentication auth) {
        if (auth == null || auth.getName() == null) {
            return null;
        }
        try {
            return UUID.fromString(auth.getName());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
