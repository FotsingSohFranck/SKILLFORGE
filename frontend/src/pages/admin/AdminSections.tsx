import { Card } from '../../components/Card'
import styles from './AdminSections.module.css'

/** Récapitulatif des sections admin et de leur avancement (SF-97a : shell uniquement). */
const ROADMAP: { title: string; status: 'bientot' | 'planifie'; detail: string; ref: string }[] = [
  { title: 'Tableau de bord', status: 'bientot', detail: 'Compteurs globaux et santé système.', ref: 'SF-97b' },
  { title: 'Utilisateurs', status: 'bientot', detail: 'Lister, rechercher et gérer les rôles.', ref: 'SF-97c' },
  { title: 'Contenu', status: 'planifie', detail: 'Import de JSON pivot via l’interface.', ref: 'SF-98' },
  { title: 'Évaluations', status: 'planifie', detail: 'Inventaire quiz, examens, maîtrise, défis.', ref: 'SF-99' },
  { title: 'Analytics', status: 'planifie', detail: 'Progression, réussite et questions ratées.', ref: 'SF-100' },
]

/** Page d'accueil de la console admin (SF-97a). Le vrai tableau de bord chiffré arrive en SF-97b. */
export function AdminHome() {
  return (
    <div>
      <Card title="Bienvenue dans la console d'administration">
        <p className={styles.lead}>
          Cette zone est réservée aux administrateurs. La navigation ci-dessus donne accès aux
          différentes sections ; celles qui ne sont pas encore livrées affichent un état « à venir ».
        </p>
      </Card>

      <ul className={styles.grid}>
        {ROADMAP.map((item) => (
          <li key={item.title}>
            <Card title={item.title}>
              <p className={styles.detail}>{item.detail}</p>
              <span className={styles.badge} data-status={item.status}>
                {item.status === 'bientot' ? 'Bientôt' : 'Planifié'} · {item.ref}
              </span>
            </Card>
          </li>
        ))}
      </ul>
    </div>
  )
}

/** Section non encore implémentée : affiche un état « à venir » cohérent (SF-97a). */
export function AdminComingSoon({ title, storyRef }: { title: string; storyRef: string }) {
  return (
    <Card title={title}>
      <p className={styles.detail}>
        Cette section n'est pas encore disponible. Elle sera livrée prochainement.
      </p>
      <span className={styles.badge} data-status="planifie">
        À venir · {storyRef}
      </span>
    </Card>
  )
}
