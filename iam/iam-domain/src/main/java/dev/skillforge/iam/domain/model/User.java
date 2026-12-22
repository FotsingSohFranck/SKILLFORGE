package dev.skillforge.iam.domain.model;

import dev.skillforge.common.id.UuidV7;

import java.util.EnumSet;
import java.util.Set;

/**
 * Agrégat racine <b>User</b>. {@code id} est généré en Java (UUID v7) à l'inscription car
 * il est nécessaire pour insérer les rôles associés dans la même opération.
 *
 * <p>{@code passwordHash} peut être {@code null} pour un compte créé via un fournisseur
 * d'identité externe (Google) : cet utilisateur se connecte alors uniquement par OpenID
 * Connect. {@code googleSub} porte l'identifiant stable du compte Google quand il est lié.</p>
 */
public record User(
        UserId id,
        Email email,
        PasswordHash passwordHash,
        String displayName,
        boolean enabled,
        Set<RoleCode> roles,
        String googleSub) {

    public User {
        roles = roles == null ? EnumSet.noneOf(RoleCode.class) : EnumSet.copyOf(roles);
    }

    /** Variante sans lien Google (compte e-mail/mot de passe classique). */
    public User(UserId id, Email email, PasswordHash passwordHash, String displayName,
                boolean enabled, Set<RoleCode> roles) {
        this(id, email, passwordHash, displayName, enabled, roles, null);
    }

    /** Crée un nouvel utilisateur inscrit (rôle LEARNER, actif), avec un identifiant UUID v7. */
    public static User register(Email email, PasswordHash passwordHash, String displayName) {
        return new User(
                new UserId(UuidV7.generate()),
                email,
                passwordHash,
                displayName,
                true,
                EnumSet.of(RoleCode.LEARNER));
    }

    /**
     * Crée un utilisateur à partir d'une identité Google vérifiée (rôle LEARNER, actif,
     * sans mot de passe local). {@code googleSub} = claim {@code sub} du jeton Google.
     */
    public static User registerFromGoogle(Email email, String displayName, String googleSub) {
        return new User(
                new UserId(UuidV7.generate()),
                email,
                null,
                displayName,
                true,
                EnumSet.of(RoleCode.LEARNER),
                googleSub);
    }

    public boolean hasRole(RoleCode role) {
        return roles.contains(role);
    }
}
