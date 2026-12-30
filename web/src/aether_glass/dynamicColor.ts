export interface DynamicPalette {
  /** Primary rich cinematic color (CSS hex). */
  primary: string;
  /** Secondary harmonious ambient color (CSS hex). */
  secondary: string;
  /** Boosted accent color for active nav, borders, focus rings, and edge glow. */
  accent: string;
  /** Comma-separated RGB triplets for universal rgba() support without color-mix(). */
  primaryRgb: string;
  secondaryRgb: string;
  accentRgb: string;
  /** Optional artwork URL that produced this palette (for subtle backdrop wash). */
  sourceUrl?: string;
}

function hexToRgbTriplet(hex: string): string {
  const clean = hex.replace('#', '');
  const n = parseInt(clean.length === 3 ? clean.replace(/(.)/g, '$1$1') : clean, 16);
  const r = (n >> 16) & 255;
  const g = (n >> 8) & 255;
  const b = n & 255;
  return `${r}, ${g}, ${b}`;
}

function makePalette(primary: string, secondary: string, accent: string, sourceUrl?: string): DynamicPalette {
  return {
    primary,
    secondary,
    accent,
    primaryRgb: hexToRgbTriplet(primary),
    secondaryRgb: hexToRgbTriplet(secondary),
    accentRgb: hexToRgbTriplet(accent),
    sourceUrl,
  };
}

export const DEFAULT_DYNAMIC_PALETTE: DynamicPalette = makePalette('#3b66f5', '#7849f7', '#8aa8ff');

const MAX_CACHE_SIZE = 160;
const paletteCache = new Map<string, DynamicPalette>();

function clamp(value: number, min: number, max: number): number {
  return Math.max(min, Math.min(max, value));
}

function rgbToHsl(r: number, g: number, b: number): [number, number, number] {
  const rn = r / 255;
  const gn = g / 255;
  const bn = b / 255;
  const max = Math.max(rn, gn, bn);
  const min = Math.min(rn, gn, bn);
  const l = (max + min) / 2;
  if (max === min) return [0, 0, l];
  const d = max - min;
  const s = l > 0.5 ? d / (2 - max - min) : d / (max + min);
  let h = 0;
  switch (max) {
    case rn:
      h = (gn - bn) / d + (gn < bn ? 6 : 0);
      break;
    case gn:
      h = (bn - rn) / d + 2;
      break;
    default:
      h = (rn - gn) / d + 4;
      break;
  }
  return [h * 60, s, l];
}

function hslToHex(h: number, s: number, l: number): string {
  const hue = ((h % 360) + 360) % 360;
  const sat = clamp(s, 0, 1);
  const lig = clamp(l, 0, 1);
  const c = (1 - Math.abs(2 * lig - 1)) * sat;
  const x = c * (1 - Math.abs(((hue / 60) % 2) - 1));
  const m = lig - c / 2;
  let r = 0;
  let g = 0;
  let b = 0;
  if (hue < 60) [r, g, b] = [c, x, 0];
  else if (hue < 120) [r, g, b] = [x, c, 0];
  else if (hue < 180) [r, g, b] = [0, c, x];
  else if (hue < 240) [r, g, b] = [0, x, c];
  else if (hue < 300) [r, g, b] = [x, 0, c];
  else [r, g, b] = [c, 0, x];
  const toHex = (v: number) =>
    Math.round((v + m) * 255)
      .toString(16)
      .padStart(2, '0');
  return `#${toHex(r)}${toHex(g)}${toHex(b)}`;
}

function hueDistance(a: number, b: number): number {
  const diff = Math.abs(a - b) % 360;
  return diff > 180 ? 360 - diff : diff;
}

function touchCache(key: string, value: DynamicPalette): DynamicPalette {
  if (paletteCache.has(key)) paletteCache.delete(key);
  paletteCache.set(key, value);
  if (paletteCache.size > MAX_CACHE_SIZE) {
    const oldest = paletteCache.keys().next().value;
    if (oldest !== undefined) paletteCache.delete(oldest);
  }
  return value;
}

/**
 * Deterministic rich cinematic fallback palette derived from a stable key (e.g. movie ID)
 * when CORS prevents canvas pixel reads or artwork fails to load.
 */
export function fallbackPaletteForKey(seed: string, sourceUrl?: string): DynamicPalette {
  let hash = 2166136261;
  for (let i = 0; i < seed.length; i += 1) {
    hash ^= seed.charCodeAt(i);
    hash = Math.imul(hash, 16777619);
  }
  const baseHue = Math.abs(hash) % 360;
  const secondaryHue = (baseHue + 44) % 360;
  return makePalette(
    hslToHex(baseHue, 0.72, 0.5),
    hslToHex(secondaryHue, 0.68, 0.46),
    hslToHex(baseHue, 0.86, 0.72),
    sourceUrl,
  );
}

/**
 * Resolves the best CORS-friendly artwork URL for color extraction.
 * Note: images.metahub.space/poster/* omits Access-Control-Allow-Origin, whereas
 * images.metahub.space/background/medium/{imdbId}/img returns Access-Control-Allow-Origin: *.
 */
export function resolveCorsArtworkUrl(
  id: string,
  background?: string,
  poster?: string,
): string | undefined {
  if (/^tt\d+/i.test(id)) {
    return `https://images.metahub.space/background/medium/${encodeURIComponent(id)}/img`;
  }
  if (background && background.trim()) {
    return background.trim().replace(/^http:\/\//i, 'https://');
  }
  if (poster && poster.trim()) {
    return poster.trim().replace(/^http:\/\//i, 'https://');
  }
  return undefined;
}

function sampleImageData(
  source: CanvasImageSource,
  seed: string,
  sourceUrl: string,
): DynamicPalette {
  const size = 32;
  const canvas = document.createElement('canvas');
  canvas.width = size;
  canvas.height = size;
  const ctx = canvas.getContext('2d', { willReadFrequently: true });
  if (!ctx) return fallbackPaletteForKey(seed, sourceUrl);

  ctx.drawImage(source, 0, 0, size, size);
  const { data } = ctx.getImageData(0, 0, size, size);

  interface Bucket {
    weight: number;
    rSum: number;
    gSum: number;
    bSum: number;
    hue: number;
  }

  // 18 hue bins (20° each) weighted toward rich, cinematic saturation & mid luminance
  const buckets = new Map<number, Bucket>();
  for (let i = 0; i < data.length; i += 4) {
    const a = data[i + 3];
    if (a < 180) continue;
    const r = data[i];
    const g = data[i + 1];
    const b = data[i + 2];
    const [h, s, l] = rgbToHsl(r, g, b);
    // Reject near-black, near-white, and dull greys
    if (l < 0.08 || l > 0.88 || s < 0.14) continue;

    const satScore = clamp(s, 0.14, 0.96);
    const lumScore = 1 - Math.abs(l - 0.45) * 1.4;
    const weight = Math.max(0.05, satScore * satScore * Math.max(0.15, lumScore));
    const bin = Math.floor(h / 20) % 18;
    const existing = buckets.get(bin);
    if (existing) {
      existing.weight += weight;
      existing.rSum += r * weight;
      existing.gSum += g * weight;
      existing.bSum += b * weight;
    } else {
      buckets.set(bin, {
        weight,
        rSum: r * weight,
        gSum: g * weight,
        bSum: b * weight,
        hue: bin * 20 + 10,
      });
    }
  }

  if (buckets.size === 0) return fallbackPaletteForKey(seed, sourceUrl);

  const ranked = Array.from(buckets.values()).sort((a, b) => b.weight - a.weight);
  const primaryBucket = ranked[0];
  const [pH, pS] = rgbToHsl(
    primaryBucket.rSum / primaryBucket.weight,
    primaryBucket.gSum / primaryBucket.weight,
    primaryBucket.bSum / primaryBucket.weight,
  );

  // Pick a distinct secondary hue cluster (>= 32° away) when present
  const secondaryBucket =
    ranked.find((b) => hueDistance(b.hue, pH) >= 32) ??
    ranked[1] ??
    null;

  let sH = (pH + 38) % 360;
  let sS = clamp(pS * 0.9, 0.42, 0.82);
  if (secondaryBucket) {
    const [bh, bs] = rgbToHsl(
      secondaryBucket.rSum / secondaryBucket.weight,
      secondaryBucket.gSum / secondaryBucket.weight,
      secondaryBucket.bSum / secondaryBucket.weight,
    );
    sH = bh;
    sS = clamp(bs, 0.42, 0.86);
  }

  return makePalette(
    hslToHex(pH, clamp(pS, 0.46, 0.88), 0.50),
    hslToHex(sH, sS, 0.46),
    hslToHex(pH, clamp(pS + 0.14, 0.62, 0.92), 0.72),
    sourceUrl,
  );
}

/**
 * Extracts and caches a coordinated cinematic palette from movie artwork using a
 * clean CORS fetch() -> createImageBitmap() pipeline so non-CORS <img> caches
 * never taint the canvas. Honors AbortSignal for rapid navigation cancellation.
 */
export async function extractArtworkPalette(
  artworkUrl: string | undefined,
  seedKey: string,
  signal?: AbortSignal,
): Promise<DynamicPalette> {
  if (!artworkUrl) {
    return fallbackPaletteForKey(seedKey);
  }
  const cacheKey = artworkUrl.trim();
  const cached = paletteCache.get(cacheKey);
  if (cached) return cached;

  try {
    const response = await fetch(cacheKey, {
      mode: 'cors',
      credentials: 'omit',
      signal,
    });
    if (!response.ok) {
      return touchCache(cacheKey, fallbackPaletteForKey(seedKey, cacheKey));
    }
    const blob = await response.blob();
    if (signal?.aborted) {
      return fallbackPaletteForKey(seedKey, cacheKey);
    }

    if (typeof createImageBitmap === 'function') {
      const bitmap = await createImageBitmap(blob);
      try {
        return touchCache(cacheKey, sampleImageData(bitmap, seedKey, cacheKey));
      } finally {
        bitmap.close?.();
      }
    }

    // Fallback for older browsers / TV WebViews without createImageBitmap
    const objectUrl = URL.createObjectURL(blob);
    try {
      const img = await new Promise<HTMLImageElement>((resolve, reject) => {
        const el = new Image();
        el.onload = () => resolve(el);
        el.onerror = reject;
        el.src = objectUrl;
      });
      return touchCache(cacheKey, sampleImageData(img, seedKey, cacheKey));
    } finally {
      URL.revokeObjectURL(objectUrl);
    }
  } catch (err) {
    if ((err as { name?: string })?.name === 'AbortError') {
      throw err;
    }
    return fallbackPaletteForKey(seedKey, cacheKey);
  }
}

/** Applies the active palette to document root CSS variables for global consistency. */
export function applyGlobalPaletteVars(palette: DynamicPalette): void {
  const root = document.documentElement.style;
  root.setProperty('--ag-dyn-1', palette.primary);
  root.setProperty('--ag-dyn-2', palette.secondary);
  root.setProperty('--ag-dyn-accent', palette.accent);
  root.setProperty('--ag-dyn-1-rgb', palette.primaryRgb);
  root.setProperty('--ag-dyn-2-rgb', palette.secondaryRgb);
  root.setProperty('--ag-dyn-accent-rgb', palette.accentRgb);
}

export function clearGlobalPaletteVars(): void {
  const root = document.documentElement.style;
  root.removeProperty('--ag-dyn-1');
  root.removeProperty('--ag-dyn-2');
  root.removeProperty('--ag-dyn-accent');
  root.removeProperty('--ag-dyn-1-rgb');
  root.removeProperty('--ag-dyn-2-rgb');
  root.removeProperty('--ag-dyn-accent-rgb');
}
