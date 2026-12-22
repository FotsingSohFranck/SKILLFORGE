import { useState, type ImgHTMLAttributes, type SyntheticEvent } from 'react'
import { mediaKeyFromSrc, useMediaOverrides } from '../media/mediaOverrides'

/**
 * Largeurs des variantes WebP générées par `scripts/optimize-images.mjs`.
 * DOIT rester synchronisé avec `WIDTHS` dans ce script.
 */
const IMAGE_WIDTHS = [320, 640, 960, 1280]

type Props = ImgHTMLAttributes<HTMLImageElement> & {
  /** Chemin de l'image JPG sous /images (ex. `/images/tracks/docker.jpg`). */
  src: string
  /** Attribut `sizes` : largeur rendue selon le viewport (perf mobile). */
  sizes?: string
}

/** Vrai si l'image a des variantes WebP générées au build (local /images/*.jpg). */
function hasWebpVariants(src: string): boolean {
  return src.startsWith('/images/') && /\.jpe?g$/i.test(src)
}

/**
 * Image responsive à trois niveaux :
 *  1. si sa clé a été **remplacée en admin** (Lot C), sert les variantes WebP du serveur
 *     (`/api/v1/media/{w}/{key}`) ;
 *  2. sinon, en build de production, sert les variantes **WebP figées** via `<picture>` ;
 *  3. sinon (dev ou source externe), rend un simple `<img>`.
 *
 * Robustesse : si une variante WebP figée manque, l'erreur bascule sur l'original JPG ;
 * l'`onError` du consommateur n'est propagé que si l'original échoue aussi.
 */
export function ResponsiveImage({ src, sizes, loading = 'lazy', onError, ...rest }: Props) {
  const overrideKeys = useMediaOverrides((s) => s.keys)
  const [noWebp, setNoWebp] = useState(false)

  const key = mediaKeyFromSrc(src)
  const overridden = key != null && overrideKeys.has(key)

  // 1. Image remplacée en admin : variantes servies par le backend (toutes en WebP).
  if (overridden) {
    const serverSrcset = IMAGE_WIDTHS.map((w) => `/api/v1/media/${w}/${key} ${w}w`).join(', ')
    return (
      <img
        src={`/api/v1/media/${IMAGE_WIDTHS[IMAGE_WIDTHS.length - 1]}/${key}`}
        srcSet={serverSrcset}
        sizes={sizes}
        loading={loading}
        decoding="async"
        onError={onError}
        {...rest}
      />
    )
  }

  // 2 & 3. Images figées : WebP en prod, repli JPG.
  const useWebp = import.meta.env.PROD && hasWebpVariants(src) && !noWebp
  if (!useWebp) {
    return <img src={src} loading={loading} decoding="async" onError={onError} {...rest} />
  }

  const base = src.replace(/\.jpe?g$/i, '')
  const webpSrcset = IMAGE_WIDTHS.map((w) => `${base}-${w}.webp ${w}w`).join(', ')
  const handleWebpError = (_e: SyntheticEvent<HTMLImageElement>) => setNoWebp(true)

  return (
    <picture>
      <source type="image/webp" srcSet={webpSrcset} sizes={sizes} />
      <img src={src} loading={loading} decoding="async" onError={handleWebpError} {...rest} />
    </picture>
  )
}
