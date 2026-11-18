# Gabarit — Final Challenge (exercice de fin de nœud)

> Un **Final Challenge** est l'exercice de fin de nœud : un **scénario de décisions déterministe**,
> scoré par compétence, précédé d'une **intro** immersive (briefing). Un par nœud.
> Source de vérité du moteur/validation : `challenge/` (backend, `ScenarioValidator`).

## Où authórer

Un fichier par nœud : `content/<parcours>/final-challenge/<node-slug>.json`.
Il est validé (`node validate.mjs --only <parcours>`) puis importé par le pipeline
(`node ingest.mjs --only <parcours> --api http://localhost:8090`), qui résout `nodeSlug` → UUID et
appelle `POST /api/v1/final-challenges/scenarios/import` (validation **dure** : 422 si invalide).

## Structure (schéma : `content-pipeline/schemas/final-challenge.schema.json`)

```jsonc
{
  "scenarioKey": "<parcours>-<theme>",   // slug stable, UNIQUE dans le parcours
  "nodeSlug": "<node-slug>",             // le nœud rattaché (par slug, pas d'UUID)
  "title": "…",                          // titre de mission (pas le titre du nœud)
  "objective": "…",                      // but mesurable
  "briefing": "…",                       // L'INTRO : mise en situation immersive (rôle, enjeu, contraintes)
  "introConcept": "dossier-enquete",     // OPTIONNEL : cinématique d'entrée ; absent => intro générique
  "competencies": ["comp-a","comp-b","comp-c"],
  "competencyWeights": { "comp-a": 35, "comp-b": 35, "comp-c": 30 },  // SOMME = 100
  "passThreshold": 80,                   // 0 < renforce < pass <= 100
  "renforceThreshold": 55,
  "initialNodeId": "choose-…",
  "mode": "FORMATIF",                    // ou CERTIFICATIF (absent => FORMATIF)
  "criticalConditions": [ { "id":"…", "description":"…", "whenState":"dataIntegrity < 0" } ],
  "nodes": [ /* voir ci-dessous */ ]
}
```

### Nœuds du scénario (DAG)
- Chaque nœud **non terminal** : `interactionType` (`SINGLE_CHOICE` | `MULTI_CHOICE` | `ORDERING`
  | `DIAGNOSIS`), **≥1 `choices`**, **≥1 `transitions`**.
- Chaque nœud **terminal** : `"terminal": true`, pas de choix ni transition.
- `choices[].competencyScores` : uniquement des compétences **déclarées** ; `effects` agissent sur
  des **variables d'état** libres (ex. `integrityRisk`, `lockContention`) lues par les `transitions`
  (`whenState`, ex. `"integrityRisk >= 3"`, `"default"`).
- `transitions[].nextNodeId` doit **exister**. Tous les nœuds doivent être **atteignables** depuis
  `initialNodeId`, et un **terminal** doit être atteignable.

## Règles de validation (reprises du backend — tout doit passer)
1. Champs requis non vides ; `nodeSlug` existant dans le parcours.
2. `competencies` ≥1, uniques ; une **pondération par compétence**, chacune > 0, **somme = 100**.
3. `0 < renforceThreshold < passThreshold <= 100`.
4. Ids de nœuds et de choix **uniques** ; `initialNodeId` existant ; **≥1 terminal** ; transitions
   vers des nœuds existants ; **graphe atteignable** (aucun nœud mort).
5. Un seul Final Challenge par nœud ; `scenarioKey` unique dans le parcours.

## Patron pédagogique (qualité)
- **Intro (briefing)** : rôle concret + incident réaliste + contraintes. 2–4 phrases.
- **3 à 5 nœuds** : 2–4 décisions, puis **2 terminaux** (réussite / mission compromise).
- Par décision, **3 choix** typés :
  - **le bon** : score ~plein sur la/les compétence(s) du nœud, effets qui réduisent le risque ;
  - **un acceptable/médiocre** : score partiel, effet neutre ou légèrement négatif ;
  - **un mauvais** : score 0, effet qui **aggrave** une variable de risque → peut mener à un nœud
    d'incident, et via une `criticalCondition` (ex. `dataIntegrity < 0`) à l'**échec éliminatoire**.
- `rationale` sur chaque choix : **pourquoi** c'est bon/mauvais (sert la révision).
- Ancre le scénario dans le **contenu réel du nœud** (ses leçons/compétences), pas un décor générique.

## Exemple de référence
`content/backend/final-challenge/transactions-acid.json` (isolation / concurrence / intégrité).
