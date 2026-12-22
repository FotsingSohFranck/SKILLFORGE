package dev.skillforge.iam.adapter.out.persistence.mapper;

import dev.skillforge.iam.adapter.out.persistence.entity.UserEntity;
import dev.skillforge.iam.domain.model.Email;
import dev.skillforge.iam.domain.model.PasswordHash;
import dev.skillforge.iam.domain.model.RoleCode;
import dev.skillforge.iam.domain.model.User;
import dev.skillforge.iam.domain.model.UserId;

import java.util.Set;

/** Traduction entité de persistance ↔ modèle de domaine (hors du domaine). */
public final class IamPersistenceMapper {

    private IamPersistenceMapper() {
    }

    public static User toDomain(UserEntity e, Set<RoleCode> roles) {
        // password_hash est nullable (comptes Google sans mot de passe local).
        PasswordHash hash = e.passwordHash() == null ? null : new PasswordHash(e.passwordHash());
        return new User(
                new UserId(e.id()),
                new Email(e.email()),
                hash,
                e.displayName(),
                Boolean.TRUE.equals(e.enabled()),
                roles,
                e.googleSub());
    }

    public static UserEntity toEntity(User u) {
        return new UserEntity(
                u.id().value(),
                u.email().value(),
                u.passwordHash() == null ? null : u.passwordHash().value(),
                u.displayName(),
                u.enabled(),
                u.googleSub());
    }
}
