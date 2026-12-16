-- Schéma minimal (sous-ensembles autonomes de plusieurs contextes) + jeu de données aux
-- compteurs connus, pour le test d'intégration du tableau de bord admin (SF-97b).
-- Exécuté par Testcontainers via JDBC au démarrage du conteneur PostgreSQL 18.
-- Seules les colonnes utiles à l'agrégation COUNT(*) sont reproduites.

CREATE TABLE users (
    id uuid PRIMARY KEY DEFAULT uuidv7()
);

CREATE TABLE roles (
    id   uuid PRIMARY KEY,
    code varchar(32) NOT NULL UNIQUE
);

CREATE TABLE user_roles (
    user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id uuid NOT NULL REFERENCES roles(id) ON DELETE RESTRICT,
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE roadmaps            (id uuid PRIMARY KEY DEFAULT uuidv7());
CREATE TABLE nodes               (id uuid PRIMARY KEY DEFAULT uuidv7());
CREATE TABLE lessons             (id uuid PRIMARY KEY DEFAULT uuidv7());
CREATE TABLE questions           (id uuid PRIMARY KEY DEFAULT uuidv7());
CREATE TABLE exam_questions      (id uuid PRIMARY KEY DEFAULT uuidv7());
CREATE TABLE mastery_tests       (id uuid PRIMARY KEY DEFAULT uuidv7());
CREATE TABLE challenge_scenarios (id uuid PRIMARY KEY DEFAULT uuidv7());

-- Rôles de référence (ids fixes pour la jointure).
INSERT INTO roles (id, code) VALUES
    ('00000000-0000-0000-0000-000000000001', 'LEARNER'),
    ('00000000-0000-0000-0000-000000000002', 'INSTRUCTOR'),
    ('00000000-0000-0000-0000-000000000003', 'ADMIN');

-- 3 utilisateurs : 1 apprenant, 1 instructeur, 1 admin.
INSERT INTO users (id) VALUES
    ('a0000000-0000-0000-0000-0000000000a1'),
    ('a0000000-0000-0000-0000-0000000000a2'),
    ('a0000000-0000-0000-0000-0000000000a3');
INSERT INTO user_roles (user_id, role_id) VALUES
    ('a0000000-0000-0000-0000-0000000000a1', '00000000-0000-0000-0000-000000000001'),
    ('a0000000-0000-0000-0000-0000000000a2', '00000000-0000-0000-0000-000000000002'),
    ('a0000000-0000-0000-0000-0000000000a3', '00000000-0000-0000-0000-000000000003');

-- Compteurs connus par entité.
INSERT INTO roadmaps            (id) SELECT uuidv7() FROM generate_series(1, 2);
INSERT INTO nodes               (id) SELECT uuidv7() FROM generate_series(1, 5);
INSERT INTO lessons             (id) SELECT uuidv7() FROM generate_series(1, 7);
INSERT INTO questions           (id) SELECT uuidv7() FROM generate_series(1, 4);
INSERT INTO exam_questions      (id) SELECT uuidv7() FROM generate_series(1, 6);
INSERT INTO mastery_tests       (id) SELECT uuidv7() FROM generate_series(1, 3);
INSERT INTO challenge_scenarios (id) SELECT uuidv7() FROM generate_series(1, 2);
