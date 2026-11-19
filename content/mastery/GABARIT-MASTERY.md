# Gabarit — génération d'une épreuve de maîtrise par nœud (SF-95e)

Chaque nœud reçoit **une** banque `content/<parcours>/mastery/<slug>.json`. Un agent par nœud.

## Spec (identique pour tous les nœuds)

- **4 compétences** dérivées des leçons du nœud (clés en kebab-case, poids **entiers sommant à 100**).
- **3 paliers de difficulté** (1 facile → 3 expert), **10 questions par palier et par compétence** → **120 questions**.
- Mix de types par (compétence, palier) : **6 MCQ, 2 TRUE_FALSE, 2 MULTI** (→ 24/8/8 par compétence).
- Réglages fixes : `passTarget` 108, `masteryPerCompetency` 9, `remediationBurst` 2, `maxWrong` 130.

## Règles strictes (validées par le pipeline — `validateMasteryGraph`)

- MCQ : 4 options, **1** correcte. TRUE_FALSE : 2 options ("Vrai"/"Faux"), 1 correcte. MULTI : 4-5 options, **2-3** correctes.
- `justification` et `remediation` non vides pour **chaque** question (compréhension profonde + rappel actionnable).
- Français, exactitude technique irréprochable, pas de doublon, distracteurs plausibles.
- Chaque `competency` de question = une clé déclarée ; chaque compétence a des questions aux 3 paliers.

## Forme du fichier

```json
{
  "ref": "mastery-<slug>",
  "node": "<slug>",
  "title": "Épreuve de maîtrise — <Titre du nœud>",
  "objective": "<1-2 phrases>",
  "passTarget": 108,
  "masteryPerCompetency": 9,
  "remediationBurst": 2,
  "maxWrong": 130,
  "competencies": [
    { "key": "...", "label": "...", "weight": 25 }, ... (somme = 100)
  ],
  "questions": [
    { "competency": "<clé>", "difficulty": 1, "subtheme": "...", "type": "MCQ",
      "prompt": "...", "justification": "...", "remediation": "...",
      "options": [ {"label":"...","correct":true}, {"label":"...","correct":false}, ... ] }
  ]
}
```

## Boucle par vague

1. Lancer N agents (≈ 8), un par nœud, chacun lit `content/<parcours>/nodes/<slug>.json` et écrit sa banque.
2. `node content-pipeline/validate.mjs --only <parcours>` → corriger les banques en échec.
3. `node content-pipeline/ingest.mjs --only <parcours> --api http://localhost:8090` (idempotent).
4. Cocher les nœuds dans `content/mastery/PROGRESSION-MASTERY.md`, puis vague suivante.
