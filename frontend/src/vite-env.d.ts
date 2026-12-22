/// <reference types="vite/client" />

interface ImportMetaEnv {
  /** ID client OAuth 2.0 Google (console Google Cloud). Vide = connexion Google désactivée. */
  readonly VITE_GOOGLE_CLIENT_ID?: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}
