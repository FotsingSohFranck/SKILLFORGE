# Progression — Final Challenges par nœud (SF-94)

> ✅ **TERMINÉ — 311 Final Challenges sur 17 parcours** (un par nœud). Tous validés
> (`validate.mjs` : 17/17 parcours valides) et ingérés (`:8090`). Disponibilité vérifiée via l'API.

> Objectif : **un Final Challenge (exercice de fin de nœud) par nœud, pour tous les parcours**.
> Infra & gabarit : voir `GABARIT.md`. Boucle : author (agents) → `validate.mjs` → `ingest.mjs`
> (`--api http://localhost:8090`) → commit par parcours.
> Statuts : ⬜ à faire · 🔄 en cours (agent) · ✅ authoré+validé+ingéré+commité.

| Parcours | Nœuds | Statut | Notes |
|---|---:|:--:|---|
| backend | 26 | ✅ | 26 défis (dont transactions-acid), ingéré + commité |
| docker | 16 | ✅ | 16 défis, ingéré + commité |
| kubernetes | 20 | ✅ | 20 défis, ingéré + commité |
| terraform | 19 | ✅ | 19 défis, ingéré + commité |
| java-17-21 | 26 | ✅ | 26 défis, ingéré + commité |
| rust | 20 | ✅ | 20 défis, ingéré + commité |
| software-design | 22 | ✅ | 22 défis, ingéré + commité |
| software-architect | 23 | ✅ | 23 défis, ingéré + commité |
| api-security | 18 | ✅ | 18 défis, ingéré + commité |
| backend-performance | 18 | ✅ | 18 défis, ingéré + commité |
| aws | 18 | ✅ | 18 défis, ingéré + commité |
| prompt-engineering | 18 | ✅ | 18 défis, ingéré + commité |
| dapr | 20 | ✅ | 20 défis, ingéré + commité |
| kcna | 15 | ✅ | 15 défis, ingéré + commité |
| cka | 15 | ✅ | 15 défis, ingéré + commité |
| ckad | 15 | ✅ | 15 défis, ingéré + commité |
| demo | 2 | ✅ | 2 défis, ingéré + commité |

**Total ≈ 311 nœuds.** Le nœud *caching* du seed (`…d4`) a déjà un défi (V18) — distinct du nœud
`caching` du parcours backend.

**Décision en attente (utilisateur)** : faut-il basculer `requires_challenge = true` (gating
obligatoire de complétion) sur les nœuds, ou laisser le défi **disponible mais non bloquant** ?
Choix actuel : disponible, non bloquant (pas de régression de progression).
