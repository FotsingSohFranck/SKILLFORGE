package dev.skillforge.iam.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Paramètres de la connexion Google (OpenID Connect). Fournis via
 * {@code skillforge.security.google.*}. {@code clientId} = l'ID client OAuth 2.0
 * (console Google Cloud) ; il sert d'audience attendue de l'ID token. Vide = fonction
 * désactivée de fait (aucun jeton n'est accepté).
 */
@ConfigurationProperties(prefix = "skillforge.security.google")
public record GoogleAuthProperties(String clientId) {
}
