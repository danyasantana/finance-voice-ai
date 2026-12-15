import { DOCUMENT } from '@angular/common';
import { Injectable, OnDestroy, computed, inject, signal } from '@angular/core';

export type ThemePreference = 'light' | 'dark' | 'system';
export type ResolvedTheme = 'light' | 'dark';

export const THEME_STORAGE_KEY = 'finance-voice.theme';

const THEME_CYCLE: readonly ThemePreference[] = ['dark', 'light', 'system'];

@Injectable({ providedIn: 'root' })
export class ThemeService implements OnDestroy {
  private readonly document = inject(DOCUMENT);
  private readonly mediaQuery = this.createMediaQuery();
  private readonly systemPrefersDark = signal(this.mediaQuery?.matches ?? true);
  private readonly preferenceState = signal<ThemePreference>(this.readPreference());

  readonly preference = this.preferenceState.asReadonly();
  readonly resolved = computed<ResolvedTheme>(() => {
    const preference = this.preferenceState();

    if (preference === 'system') {
      return this.systemPrefersDark() ? 'dark' : 'light';
    }

    return preference;
  });

  constructor() {
    this.applyTheme();
    this.mediaQuery?.addEventListener('change', this.handleSystemChange);
  }

  setPreference(preference: ThemePreference): void {
    this.preferenceState.set(preference);
    this.persistPreference(preference);
    this.applyTheme();
  }

  cycle(): void {
    const currentIndex = THEME_CYCLE.indexOf(this.preferenceState());
    const next = THEME_CYCLE[(currentIndex + 1) % THEME_CYCLE.length];
    this.setPreference(next);
  }

  ngOnDestroy(): void {
    this.mediaQuery?.removeEventListener('change', this.handleSystemChange);
  }

  private readonly handleSystemChange = (event: MediaQueryListEvent): void => {
    this.systemPrefersDark.set(event.matches);

    if (this.preferenceState() === 'system') {
      this.applyTheme();
    }
  };

  private createMediaQuery(): MediaQueryList | null {
    if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') {
      return null;
    }

    return window.matchMedia('(prefers-color-scheme: dark)');
  }

  private readPreference(): ThemePreference {
    try {
      const stored = localStorage.getItem(THEME_STORAGE_KEY);

      if (stored === 'light' || stored === 'dark' || stored === 'system') {
        return stored;
      }
    } catch {
      // Storage can be unavailable in private or restricted contexts.
    }

    return 'dark';
  }

  private persistPreference(preference: ThemePreference): void {
    try {
      localStorage.setItem(THEME_STORAGE_KEY, preference);
    } catch {
      // The in-memory preference still works for the current session.
    }
  }

  private applyTheme(): void {
    const theme = this.resolved();
    const root = this.document.documentElement;

    root.dataset['theme'] = theme;
    root.style.colorScheme = theme;

    const meta = this.document.querySelector('meta[name="theme-color"]');
    meta?.setAttribute('content', theme === 'dark' ? '#0b1120' : '#f6f8fb');
  }
}
