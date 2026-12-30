export interface DynamicPalette {
  /** Primary deep ambient atmospheric color (CSS hex or rgb). */
  primary: string;
  /** Secondary harmonious ambient glow color. */
  secondary: string;
  /** Boosted accent color for active nav, borders, focus rings, and edge glow. */
  accent: string;
}

export const DEFAULT_DYNAMIC_PALETTE: DynamicPalette = {
  primary: '#3b66f5',
  secondary: '#7849f7',
  accent: '#8aa8ff',
};

const MAX_CACHE_SIZE = 120;
const paletteCache = new Map<string, DynamicPalette>();
const inflightRequests = new Map<string, Promise<DynamicPalette>>();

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
export function fallbackPaletteForKey(seed: string): DynamicPalette {
  let hash = 2166136261;
  for (let i = 0; i < seed.length; i += 1) {
    hash ^= seed.charCodeAt(i);
    hash = Math.imul(hash, 16777619);
  }
  const baseHue = Math.abs(hash) % 360;
  const secondaryHue = (baseHue + 42) % 360;
  return {
    primary: hslToHex(baseHue, 0.72, 0.52),
    secondary: hslToHex(secondaryHue, 0.68, 0.48),
    accent: hslToHex(baseHue, 0.85, 0.72),
  };
}

function extractPaletteFromImage(img: HTMLImageElement, seed: string): DynamicPalette {
  const size = 24;
  const canvas = document.createElement('canvas');
  canvas.width = size;
  canvas.height = size;
  const ctx = canvas.getContext('2d', { willReadFrequently: true });
  if (!ctx) return fallbackPaletteForKey(seed);

  ctx.drawImage(img, 0, 0, size, size);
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
    // Reject near-black, near-white, and desaturated greys
    if (l < 0.1 || l > 0.86 || s < 0.18) continue;

    const satScore = clamp(s, 0.18, 0.96);
    const lumScore = 1 - Math.abs(l - 0.46) * 1.45;
    const weight = Math.max(0.05, satScore * satScore * Math.max(0.15, lumScore));
    const bin = Math.floor(h / 20) % 18;
    const existing = buckets.get(bin);
    if (existing) {
      existing.weight += weight;
      existing.rSum += r * weight;
      existing.gSum += g * weight;
      existing.bSum += b * weight;
    } else {
      buckets.set(bin, { weight, rSum: r * weight, gSum: g * weight, bSum: b * weight, hue: bin * 20 + 10 });
    }
  }

  if (buckets.size === 0) return fallbackPaletteForKey(seed);

  const ranked = Array.from(buckets.values()).sort((a, b) => b.weight - a.weight);
  const primaryBucket = ranked[0];
  const [pH, pS] = rgbToHsl(
    primaryBucket.rSum / primaryBucket.weight,
    primaryBucket.gSum / primaryBucket.weight,
    primaryBucket.bSum / primaryBucket.weight,
  );

  // Choose a visually distinct secondary hue cluster when available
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

  return {
    primary: hslToHex(pH, clamp(pS, 0.48, 0.86), 0.52),
    secondary: hslToHex(sH, sS, 0.48),
    accent: hslToHex(pH, clamp(pS + 0.14, 0.62, 0.92), 0.72),
  };
}

/**
 * Extracts and caches a coordinated cinematic palette from movie artwork.
 * Never rejects; falls back gracefully on CORS restrictions or network failure.
 */
export function extractArtworkPalette(artworkUrl: string | undefined, seedKey: string): Promise<DynamicPalette> {
  if (!artworkUrl) {
    return Promise.resolve(fallbackPaletteForKey(seedKey));
  }
  const cacheKey = artworkUrl.trim();
  const cached = paletteCache.get(cacheKey);
  if (cached) return Promise.resolve(cached);

  const existing = inflightRequests.get(cacheKey);
  if (existing) return existing;

  const promise = new Promise<DynamicPalette>((resolve) => {
    const img = new Image();
    img.crossOrigin = 'anonymous';
    img.decoding = 'async';

    const finish = (palette: DynamicPalette) => {
      inflightRequests.delete(cacheKey);
      resolve(touchCache(cacheKey, palette));
    };

    const timeout = window.setTimeout(() => finish(fallbackPaletteForKey(seedKey)), 3500);

    img.onload = () => {
      window.clearTimeout(timeout);
      try {
        finish(extractPaletteFromImage(img, seedKey));
      } catch {
        // Canvas tainted by CORS header; fall back cleanly to deterministic cinematic palette
        finish(fallbackPaletteForKey(seedKey));
      }
    };
    img.onerror = () => {
      window.clearTimeout(timeout);
      finish(fallbackPaletteForKey(seedKey));
    };
    img.src = cacheKey;
  });

  inflightRequests.set(cacheKey, promise);
  return promise;
}
