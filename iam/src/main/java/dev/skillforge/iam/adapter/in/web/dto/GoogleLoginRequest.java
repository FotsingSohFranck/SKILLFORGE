package dev.skillforge.iam.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;

/** Corps de la connexion Google : l'ID token (JWT) renvoyé par Google Identity Services. */
public record GoogleLoginRequest(@NotBlank String idToken) {
}
