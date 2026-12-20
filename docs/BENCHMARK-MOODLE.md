# Analyse comparative — SkillForge vs Moodle

> Benchmark réalisé le 2026-12-19. Moodle cloné en local (`benchmark-moodle/moodle`,
> `git clone --depth 1`), version **6.0dev (build 20261215)**. SkillForge = ce dépôt.
> Objectif : situer SkillForge face à la référence open source du marché (Moodle :
> ~400 M d'utilisateurs, ~150 000 sites). Lecture du code uniquement, rien exécuté.

## 1. Positionnement

| | **SkillForge** | **Moodle** |
|---|---|---|
| Nature | Plateforme d'apprentissage **sur mesure**, orientée « parcours du débutant au pro » sur des sujets techniques | **LMS généraliste** institutionnel (universités, écoles, entreprises) |
| Modèle pédagogique | **Parcours en graphe**, navigation non linéaire, reprise exacte, maîtrise adaptative | **Cours** structurés en sections/activités, progression linéaire ou par complétion |
| Public | Apprenants autodidactes, contenu curé | Enseignants qui créent leurs cours + cohortes d'étudiants |
| Philosophie | Opinionated, expérience immersive intégrée | Extensible par **plugins**, neutre, tout est configurable |

## 2. Stack technique & architecture

| | **SkillForge** | **Moodle** |
|---|---|---|
| Langage | **Java 21** | **PHP** (8.x) |
| Cadre | Spring Boot 4 / **WebFlux réactif** (non bloquant) | Framework maison (PHP procédural + POO, pas de framework externe) |
| Données | PostgreSQL 18, **R2DBC** (réactif), Flyway (24 migrations) | MySQL/MariaDB/PostgreSQL, couche DB maison (XMLDB), DML/DDL abstraits |
| Front | **React + Vite**, SPA typée (TypeScript), 106 fichiers | Rendu **serveur** (PHP + Mustache) + JS (AMD/YUI legacy), Tailwind récent |
| Archi | **Monolithe modulaire hexagonal** — 12 modules à frontières nettes (domaine pur, ports/adapters) | Monolithe à **plugins** (types : mod, block, auth, enrol, qtype, format, report, theme…) ; API core partagée |
| Taille | ~703 fichiers Java (~26 650 LOC) + front | ~45 700 fichiers PHP (557 Mo) |
| API | REST versionné `/api/v1`, enveloppe standard, JWT stateless | Web services (REST/SOAP), tokens, External API ; surtout rendu serveur |

**Lecture** : SkillForge est une base **moderne, réactive et compacte**, avec une discipline
architecturale forte (hexagonal, un contexte borné = un module). Moodle est **immense et mature**,
mais technologiquement plus ancien (PHP, rendu serveur, pas d'archi hexagonale) ; sa force est
l'écosystème de plugins et 20+ ans de robustesse.

## 3. Modèle d'apprentissage

| Dimension | **SkillForge** | **Moodle** |
|---|---|---|
| Structure | Graphe de nœuds + arêtes, phases | Cours > sections > activités/ressources |
| Navigation | **Non linéaire** avec reprise exacte/globale (serveur fait foi) | Séquentielle ou libre ; « completion tracking » + « restrict access » (`availability`) |
| Prérequis | Arêtes du graphe | `public/availability` (règles de restriction : date, note, complétion…) |
| Reprise | **Reprise exacte** persistée | Reprise d'activité par activité |

SkillForge se distingue par le **parcours en graphe + reprise exacte** ; Moodle couvre un besoin
voisin via *completion* + *availability*, mais de façon plus configurable et moins « guidée ».

## 4. Évaluation (le point le plus riche des deux côtés)

| Capacité | **SkillForge** | **Moodle** |
|---|---|---|
| Quiz | Oui, correction immédiate, réponses persistées par question | **`mod/quiz`** très complet + banque de questions (`qbank`) |
| Types de questions | MCQ, vrai/faux, multi, ordonnancement, diagnostic, code | **~18 types** (calculated, ddimageortext/ddmarker/ddwtos, essay, gapselect, match, multianswer, multichoice, numerical, ordering, shortanswer, truefalse…) |
| Examens blancs | Chronométrés, par domaine, items MCQ + **TASK** (CKA/CKAD) | Via `mod/quiz` (temps, tentatives, barème) |
| Évaluation adaptative | **Épreuve de maîtrise** par nœud (120 q, 4 comp × 3 paliers, remédiation ciblée, 108→600 q) | `mod/lesson` (branches) ; pas d'adaptatif par compétence natif aussi poussé |
| Défis de code | Oui (points clés) | Non natif (plugins tiers / LTI) |
| Labs exécutables | **Oui, conteneurs** (évaluation pratique par terminal) | Non natif (VPL plugin tiers, ou LTI vers un juge externe) |
| Simulation immersive | **Final Challenge** (scénario à parcours dynamique) | Non natif |
| Évaluation par les pairs | Non | **`mod/workshop`** (peer assessment mature) |
| Compétences | Clés de compétence dans la maîtrise | **`public/competency`** (référentiels, plans d'apprentissage) |

**Lecture** : Moodle gagne en **largeur** (banque de questions, workshop, 18 qtypes, SCORM). SkillForge
gagne en **profondeur ciblée tech** : maîtrise adaptative par compétence, défis de code, **labs
conteneurisés**, simulations immersives — des choses que Moodle ne fait pas nativement.

## 5. Gamification

| | **SkillForge** | **Moodle** |
|---|---|---|
| XP / niveaux | **Oui, paramétrable** (barème éditable en base) | Non natif (plugins : Level Up!, Stash…) |
| Badges | Oui, règles paramétrables (XP, streak, examen…) | **`public/badges`** natif (critères, Open Badges, backpack) |
| Séries (streaks) | Oui | Non natif |

SkillForge intègre nativement une gamification (XP/niveaux/badges/streaks) ; Moodle a des **badges
Open Badges** natifs mais délègue XP/niveaux à des plugins.

## 6. Analytics & supervision

| | **SkillForge** | **Moodle** |
|---|---|---|
| Tableaux de bord admin | Par parcours, examen, apprenant + **questions les plus ratées** | Rapports (`public/report`, `reportbuilder`) riches et configurables |
| Analytics prédictif | Non | **`public/analytics`** (modèles de prédiction de décrochage, ML) |
| IA | Non | **`public/ai`** (sous-système IA récent) |
| Journal d'audit | **Oui** (actions admin mutantes) | Logs d'événements complets (event system) |

Moodle est nettement plus avancé en **analytics/IA/reporting** (sous-systèmes dédiés, ML).

## 7. Administration, comptes, interopérabilité

| | **SkillForge** | **Moodle** |
|---|---|---|
| Auth | JWT (local), rôles LEARNER/INSTRUCTOR/ADMIN | **LDAP, OAuth2, SAML/Shibboleth, LTI, manual, email…** |
| Inscription | Progression par enrôlement | **Enrol** multiple (self, cohort, meta, fee/PayPal, LDAP, IMS…) |
| Import de contenu | Pipeline JSON pivot + **import UI admin** (orchestrateur) | Backup/restore, import de cours, formats (`public/course/format`) |
| Standards | — (format pivot maison) | **SCORM, LTI (consumer/provider), H5P, xAPI, IMS, Open Badges** |
| i18n | FR (UI) | **100+ langues**, système de langue complet |
| Multi-tenant | Non | Cohorts, catégories, MNet |

Moodle écrase sur l'**interopérabilité et les standards** (SCORM/LTI/H5P/xAPI) et l'auth d'entreprise.
C'est sa raison d'être institutionnelle.

## 8. Synthèse — forces & limites

**SkillForge — forces**
- Stack **moderne, réactive, typée** ; archi **hexagonale** nette, compacte, testable.
- Pédagogie **différenciante** : parcours en graphe + reprise exacte, **maîtrise adaptative**,
  **labs conteneurisés**, **défis de code**, simulations immersives, gamification native intégrée.
- Expérience utilisateur **cohérente et soignée** (design system unique, immersif).

**SkillForge — limites (vs Moodle)**
- Pas de **standards** (SCORM/LTI/H5P/xAPI) ni d'auth d'entreprise (LDAP/SAML).
- Pas d'**évaluation par les pairs**, de **référentiels de compétences** formels, d'analytics prédictif/IA.
- Pas d'**écosystème de plugins** ni de multi-langue ; périmètre volontairement resserré.
- Maturité/échelle sans commune mesure (20+ ans, 400 M d'utilisateurs côté Moodle).

**Moodle — forces** : largeur fonctionnelle, standards, plugins, i18n, communauté, maturité.
**Moodle — limites** : stack vieillissante (PHP, rendu serveur), complexité d'admin, « plugin sprawl »,
UX datée, pédagogie moins « guidée » que SkillForge.

## 9. Ce que SkillForge pourrait emprunter à Moodle (pistes backlog)

1. **Standards d'interopérabilité** : au moins **LTI** (consommer un outil externe, ex. juge de code)
   et **H5P**/**xAPI** pour le contenu interactif et le tracking — ouvre l'écosystème.
2. **Banque de questions réutilisable** (`qbank`) transverse aux quiz/examens (SkillForge duplique
   aujourd'hui par parcours).
3. **Référentiels de compétences** formels (au-delà des clés de maîtrise) → plans d'apprentissage.
4. **Évaluation par les pairs** (workshop) pour les productions ouvertes.
5. **Auth d'entreprise** (OAuth2/SAML) si cible B2B/institutionnelle.
6. **Analytics prédictif** (décrochage) — SkillForge a déjà la donnée (progression, inactivité > 30 j).

## 10. Conclusion

SkillForge **n'essaie pas d'être un Moodle** et ne devrait pas : c'est une plateforme **verticale,
moderne et opinionée** pour l'apprentissage technique, avec des capacités que Moodle n'a pas nativement
(maîtrise adaptative, labs conteneurisés, défis de code, immersion). Moodle reste **imbattable en
largeur, standards et maturité institutionnelle**. Les deux ne visent pas le même marché : SkillForge =
produit d'apprentissage ciblé ; Moodle = LMS universel extensible.

> Sources recherche : Moodle Stats (via comparatifs éditeurs), Software Advice (Moodle vs Open edX),
> WalkMe / Edly « best open source LMS 2026 ». Code Moodle : dépôt officiel `moodle/moodle` @ 6.0dev.
