package dev.skillforge.iam.domain.model;

/**
 * Identité issue d'un jeton Google (ID token OpenID Connect) <b>déjà vérifié</b>.
 * Value object du domaine : ne porte que les informations utiles à l'authentification.
 *
 * @param sub           identifiant stable du compte Google (claim {@code sub})
 * @param email         adresse e-mail du compte
 * @param emailVerified e-mail vérifié par Google (claim {@code email_verified})
 * @param name          nom affiché (claim {@code name}), éventuellement {@code null}
 */
public record GoogleIdentity(String sub, String email, boolean emailVerified, String name) {
}
