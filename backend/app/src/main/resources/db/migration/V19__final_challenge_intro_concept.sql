-- SF-93b : associe une cinématique d'entrée « concept » au Final Challenge de démo (nœud caching).
-- Purement présentationnel (front) : aucun effet sur la notation ni le déroulé serveur.
--
-- La définition du scénario est stockée telle quelle en jsonb (record ScenarioDefinition, qui porte
-- désormais le champ optionnel `introConcept`, SF-93a). On se contente d'ajouter la clé à la version
-- publiée existante — V18 n'est pas modifiée (migration déjà appliquée, immuable).

UPDATE challenge_scenario_versions
SET definition = jsonb_set(definition, '{introConcept}', '"dossier-enquete"', true)
WHERE id = '01920000-0000-7000-8000-00000000c002';
