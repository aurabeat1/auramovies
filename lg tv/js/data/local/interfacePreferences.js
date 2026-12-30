import { LocalStore } from "../../core/storage/localStore.js";

const STORAGE_KEY = "auramoviesInterfaceMode";

export const INTERFACE_MODES = Object.freeze([
  Object.freeze({
    id: "aether_glass",
    displayName: "Aether Glass",
    description: "Experience AuraMovies through a premium cinematic glass interface."
  }),
  Object.freeze({
    id: "default",
    displayName: "Default",
    description: "Return to the original AuraMovies interface."
  })
]);

export const DEFAULT_FRESH_INSTALL_INTERFACE = "aether_glass";

export function resolveInterfaceMode(raw) {
  const normalized = String(raw || "")
    .trim()
    .toLowerCase();
  if (!normalized) return DEFAULT_FRESH_INSTALL_INTERFACE;
  if (normalized === "aether_glass" || normalized === "default") return normalized;
  return "default";
}

export const InterfacePreferences = {
  get() {
    try {
      return resolveInterfaceMode(LocalStore.get(STORAGE_KEY));
    } catch {
      return DEFAULT_FRESH_INSTALL_INTERFACE;
    }
  },

  set(mode) {
    const resolved = resolveInterfaceMode(mode);
    try {
      LocalStore.set(STORAGE_KEY, resolved);
    } catch {
      // ignore storage errors on restricted TV environments
    }
    this.applyToDocument(resolved);
    return resolved;
  },

  applyToDocument(mode = this.get()) {
    if (typeof document === "undefined" || !document.body?.classList) return;
    document.body.classList.toggle("ui-aether-glass", mode === "aether_glass");
    document.body.classList.toggle("ui-default", mode === "default");
  }
};
