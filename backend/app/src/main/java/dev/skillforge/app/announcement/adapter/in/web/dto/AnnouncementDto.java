package dev.skillforge.app.announcement.adapter.in.web.dto;

import dev.skillforge.app.announcement.domain.Announcement;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** DTO web de la bannière d'annonce (lecture publique + écriture admin). Validation au bord. */
public record AnnouncementDto(
        boolean enabled,
        @NotBlank @Size(max = 300) String message,
        @Size(max = 80) String linkLabel,
        @Size(max = 300) String linkHref) {

    public static AnnouncementDto from(Announcement a) {
        return new AnnouncementDto(a.enabled(), a.message(), a.linkLabel(), a.linkHref());
    }

    public Announcement toDomain() {
        return new Announcement(enabled, message, linkLabel, linkHref);
    }
}
