import { useCallback, useEffect, useState } from 'react';

export type InterfaceModeId = 'aether_glass' | 'default';

export interface InterfaceModeOption {
  id: InterfaceModeId;
  displayName: string;
  description: string;
}

export const INTERFACE_MODES: readonly InterfaceModeOption[] = [
  {
    id: 'aether_glass',
    displayName: 'Aether Glass',
    description: 'Experience AuraMovies through a premium cinematic glass interface.',
  },
  {
    id: 'default',
    displayName: 'Default',
    description: 'Return to the original AuraMovies interface.',
  },
] as const;

export const INTERFACE_MODE_STORAGE_KEY = 'auramovies-interface-mode';
export const DEFAULT_FRESH_INSTALL_MODE: InterfaceModeId = 'aether_glass';

const EVENT_NAME = 'auramovies-interface-mode-change';

export function resolveStoredInterfaceMode(raw: string | null | undefined): InterfaceModeId {
  const normalized = raw?.trim().toLowerCase();
  if (!normalized) return DEFAULT_FRESH_INSTALL_MODE;
  if (normalized === 'aether_glass' || normalized === 'default') return normalized;
  return 'default';
}

export function getInterfaceMode(): InterfaceModeId {
  try {
    return resolveStoredInterfaceMode(window.localStorage.getItem(INTERFACE_MODE_STORAGE_KEY));
  } catch {
    return DEFAULT_FRESH_INSTALL_MODE;
  }
}

export function setInterfaceMode(mode: InterfaceModeId): void {
  try {
    window.localStorage.setItem(INTERFACE_MODE_STORAGE_KEY, mode);
  } catch {
    // ignore quota/private-mode storage errors
  }
  window.dispatchEvent(new CustomEvent<InterfaceModeId>(EVENT_NAME, { detail: mode }));
}

export function useInterfaceMode(): [InterfaceModeId, (mode: InterfaceModeId) => void] {
  const [mode, setModeState] = useState<InterfaceModeId>(() => getInterfaceMode());

  useEffect(() => {
    const onCustomChange = (event: Event) => {
      const next = (event as CustomEvent<InterfaceModeId>).detail;
      setModeState(resolveStoredInterfaceMode(next));
    };
    const onStorage = (event: StorageEvent) => {
      if (event.key === INTERFACE_MODE_STORAGE_KEY) {
        setModeState(resolveStoredInterfaceMode(event.newValue));
      }
    };
    window.addEventListener(EVENT_NAME, onCustomChange);
    window.addEventListener('storage', onStorage);
    return () => {
      window.removeEventListener(EVENT_NAME, onCustomChange);
      window.removeEventListener('storage', onStorage);
    };
  }, []);

  const updateMode = useCallback((next: InterfaceModeId) => {
    setInterfaceMode(next);
    setModeState(next);
  }, []);

  return [mode, updateMode];
}
