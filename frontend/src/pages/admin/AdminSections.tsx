import { Card } from '../../components/Card'
import styles from './AdminSections.module.css'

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
