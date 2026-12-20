# Benchmark UX recentré — SkillForge vs Frappe LMS

> Même famille de produit (plateforme d'apprentissage self-serve / catalogue, pas LMS
> institutionnel type Canvas). Base : dépôt `frappe/lms` cloné (doctypes + pages Vue) +
> instance live Frappe School (school.frappe.io/lms). SkillForge = ce dépôt.
> Réalisé le 2026-12-20.

## 1. Pourquoi c'est le bon pair à comparer

SkillForge et Frappe LMS partagent le **même paradigme** : on **parcourt un catalogue**, on
**s'inscrit soi-même**, on suit sa **progression**, on obtient des **certificats/badges**. UX
grand public, moderne, en cartes, orientée **apprenant**. (Canvas, lui, est un LMS institutionnel
de gestion de classe — autre catégorie, écarté du benchmark UX.)

## 2. Grille UX — SkillForge vs Frappe LMS

| Dimension UX | **SkillForge** | **Frappe LMS** |
|---|---|---|
| Stack front | React + Vite, TS | Vue 3 SPA |
| Design | **Immersif, opinioné** (« liquid glass », cinématiques, arène) | **Clean, sobre, utilitaire** (cartes, beaucoup de surfaces) |
| Découverte / catalogue | Catalogue de **parcours** (familles, graphe) | **Catalogue de cours** en cartes + **filtres par catégorie**, recherche, Published/Upcoming |
| Navigation d'apprentissage | **Graphe non linéaire + reprise exacte** | **Linéaire** : cours > chapitres > leçons |
| Page leçon | Sections typées (texte, code, diagramme, quiz) | Leçon riche + **vidéo (transcript, suivi de visionnage)**, SCORM, exercices |
| Évaluation | Quiz, examens blancs, **maîtrise adaptative**, défis de code, labs conteneurisés, Final Challenge immersif | Quiz (+ **anti-triche**), **assignments** notés, **exercices de code à cas de test** |
| Gamification | **XP + niveaux + badges + streaks** intégrés | **Badges** seulement |
| Profil apprenant | Minimal (progression, notes, favoris) | **Profil public riche** (skills, expérience, formation, certificats publics) facon mini-LinkedIn |
| Social / preuve | — | **Avis & notes de cours**, participants certifiés affichés |
| Mobile | Responsive | Responsive + **vue mobile dédiée** (MobileYou) |
| Onboarding | Tour d'intro, cinématiques | Assistant de setup, panneau « explore » |
| Cohérence visuelle | **Très forte** (un seul design system soigné) | Bonne, plus standard/neutre |

**Lecture UX** : à surface égale (catalogue, page cours, quiz), les deux sont modernes et propres.
- **SkillForge gagne en immersion et cohérence** : design system unique, cinématiques, arène de
  maîtrise, gamification complète → expérience plus « produit » et différenciante.
- **Frappe LMS gagne en largeur de surfaces et en social** : profils publics, avis, jobs, batches,
  live, paiements → couvre plus de parcours utilisateur, UX plus « complète » mais plus neutre.

## 3. Ce que Frappe LMS propose et que SkillForge NE propose PAS

*(extrait des doctypes et pages réels du dépôt)*

### Monétisation / e-commerce
- **Cours payants** : `lms_price`, `lms_payment`, page **Billing**.
- **Coupons / remises** : `lms_coupon`, `lms_coupon_item`.
→ SkillForge n'a aucune brique commerce (plateforme gratuite).

### Apprentissage encadré (cohortes & temps réel)
- **Batches (cohortes)** avec **emplois du temps** : `lms_batch`, `lms_batch_enrollment`,
  `lms_batch_timetable`, `lms_timetable_template`.
- **Classes live** : `lms_live_class` + intégrations **Zoom** et **Google Meet**.
- **Feedback de batch** : `lms_batch_feedback`.
→ SkillForge est 100 % asynchrone/self-serve, sans cohorte ni live.

### Certification « humaine »
- **Évaluateurs + créneaux** : `course_evaluator`, `evaluator_schedule`, `lms_certificate_request`,
  `lms_certificate_evaluation`, page **ProfileEvaluationSchedule**.
→ Chez nous la certification est 100 % automatique ; pas d'évaluation par un humain planifiée.

### Devoirs & soumissions
- **Assignments** notés : `lms_assignment`, `lms_assignment_submission` (+ pages dédiées).
→ SkillForge n'a pas de devoir ouvert corrigé par un formateur.

### Pont vers l'emploi (jobs board)
- **Offres d'emploi + candidatures** : `function`, `industry`, `work_experience`, pages **Jobs**,
  **JobDetail**, **JobApplications**.
→ Fonctionnalité carrière absente chez nous (relier apprenants et recruteurs).

### Profil / réseau
- **Compétences & CV** : `skills`, `user_skill`, `education_detail`, `work_experience`.
- **Profil public** : **ProfileAbout**, **ProfileCertificates**, **ProfileRoles**.
→ SkillForge n'a pas de profil public « vitrine » ni de CV/compétences exposés.

### Contenu & média
- **Vidéo** : `lms_video_transcript`, `lms_video_watch_duration`, embeds de confiance.
- **SCORM** : page **SCORMChapter** (standard e-learning).
- **Programmes** multi-cours : `lms_program`, `lms_program_course`, `lms_program_member`.
→ SkillForge est texte/code/diagramme (pas de vidéo), pas de SCORM, et un « parcours » ≠ un programme multi-cours.

### Social & confiance
- **Avis & notes de cours** : `lms_course_review`.
- **Anti-triche quiz** : `lms_quiz_violation_log` (log des violations/perte de focus).
- **Mentorat** : `lms_course_mentor_mapping`.
→ Pas d'avis publics, pas de proctoring, pas de mentorat chez nous.

### Divers
- **Vue mobile dédiée** (MobileYou), **import de données** en UI (DataImport), **content authors**.

## 4. Ce que SkillForge propose et que Frappe LMS N'A PAS (ou en moins poussé)

- **Navigation en graphe non linéaire + reprise exacte** (Frappe = chapitres linéaires).
- **Maîtrise adaptative par compétence** (120 q, remédiation ciblée, 108→600 q) — Frappe a des quiz
  simples, pas de moteur adaptatif.
- **Final Challenge immersif** (simulation à parcours dynamique) — inexistant chez Frappe.
- **Labs conteneurisés** (terminal réel) — Frappe a des exercices de code à cas de test, plus légers.
- **Gamification complète** XP/niveaux/**streaks** (Frappe : badges seuls).
- **Cinématiques d'intro** + design system immersif unique.
- Stack **réactive Java 21 / WebFlux** (choix d'ingénierie, pas une feature UX).

## 5. Pistes prioritaires à emprunter à Frappe LMS

Classées par rapport valeur / effort pour SkillForge :

1. **Profil public + certificats partageables** (vitrine apprenant) — fort effet « preuve sociale »,
   effort modéré (la donnée certificat/progression existe déjà).
2. **Avis & notes de cours/parcours** — social proof, faible effort.
3. **Programmes multi-parcours** (bundles) — regrouper des parcours en cursus.
4. **Devoirs ouverts** (soumission corrigée) pour les productions non auto-corrigeables.
5. **Batches / cohortes** si une cible « formation encadrée » est visée (gros morceau).
6. **Monétisation** (prix + paiement) si un modèle payant est envisagé un jour.

Les classes live, le job board et la certification par évaluateur humain sont de **gros chantiers
à deux côtés** — à n'ouvrir que si la stratégie produit les justifie.

## 6. Conclusion

Frappe LMS est le **bon miroir** de SkillForge : même famille, UX moderne comparable. Il est **plus
large** (commerce, cohortes, live, jobs, profils publics, vidéo/SCORM, avis) et plus **orienté
communauté/carrière**. SkillForge est **plus profond et plus immersif** sur l'apprentissage
technique (maîtrise adaptative, labs, Final Challenge, gamification intégrée) avec une **cohérence
visuelle supérieure**. En clair : Frappe ratisse large, SkillForge creuse l'expérience.

> Sources : dépôt `frappe/lms` (doctypes `lms/lms/doctype/*`, pages `frontend/src/pages/*`),
> instance live https://school.frappe.io/lms, https://frappe.io/learning.
