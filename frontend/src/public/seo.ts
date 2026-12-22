import { useEffect } from 'react'

/**
 * SEO minimal côté client (SPA) : titre, meta description, Open Graph, canonical et
 * données structurées JSON-LD. Suffisant pour une vitrine publique ; pour un vrai
 * référencement il faudrait du SSR/prerender (noté dans BACKLOG.md).
 */
interface SeoInput {
  title: string
  description?: string
  /** Chemin canonique (ex. "/parcours/backend") — l'origine est préfixée. */
  canonicalPath?: string
  /** Objet JSON-LD (schema.org) injecté dans un <script type="application/ld+json">. */
  jsonLd?: object | null
}

function upsertMeta(attr: 'name' | 'property', key: string, content: string) {
  const sel = `meta[${attr}="${key}"]`
  let el = document.head.querySelector<HTMLMetaElement>(sel)
  if (!el) {
    el = document.createElement('meta')
    el.setAttribute(attr, key)
    document.head.appendChild(el)
  }
  el.setAttribute('content', content)
}

function upsertCanonical(href: string) {
  let el = document.head.querySelector<HTMLLinkElement>('link[rel="canonical"]')
  if (!el) {
    el = document.createElement('link')
    el.setAttribute('rel', 'canonical')
    document.head.appendChild(el)
  }
  el.setAttribute('href', href)
}

const JSONLD_ID = 'sf-jsonld'

export function useSeo({ title, description, canonicalPath, jsonLd }: SeoInput): void {
  useEffect(() => {
    const previousTitle = document.title
    document.title = title
    upsertMeta('property', 'og:title', title)
    upsertMeta('property', 'og:type', 'website')
    if (description) {
      upsertMeta('name', 'description', description)
      upsertMeta('property', 'og:description', description)
    }
    if (canonicalPath) {
      const url = window.location.origin + canonicalPath
      upsertCanonical(url)
      upsertMeta('property', 'og:url', url)
    }

    if (jsonLd) {
      let script = document.getElementById(JSONLD_ID) as HTMLScriptElement | null
      if (!script) {
        script = document.createElement('script')
        script.id = JSONLD_ID
        script.type = 'application/ld+json'
        document.head.appendChild(script)
      }
      script.textContent = JSON.stringify(jsonLd)
    }

    return () => {
      document.title = previousTitle
      // Les données structurées sont propres à une page : on les retire en quittant.
      document.getElementById(JSONLD_ID)?.remove()
    }
  }, [title, description, canonicalPath, jsonLd])
}
