package dev.skillforge.app.announcement.domain;

/**
 * Bannière d'annonce de la landing (configurable en admin). {@code linkLabel}/{@code linkHref}
 * sont optionnels (bannière sans lien). Repli {@link #FALLBACK} si la ligne singleton manque.
 */
public record Announcement(boolean enabled, String message, String linkLabel, String linkHref) {

    public static final Announcement FALLBACK = new Announcement(
            true,
            "\u2726 Nouveau \u2014 les \u00e9preuves de ma\u00eetrise adaptatives sont disponibles sur tous les parcours.",
            "D\u00e9couvrir",
            "#parcours");

    public Announcement {
        message = message == null ? "" : message.trim();
        linkLabel = linkLabel == null || linkLabel.isBlank() ? null : linkLabel.trim();
        linkHref = linkHref == null || linkHref.isBlank() ? null : linkHref.trim();
    }
}
