import { TestBed } from '@angular/core/testing';
import { THEME_STORAGE_KEY, ThemeService } from './theme.service';

function mockMatchMedia(matches: boolean): void {
  const addEventListener = vi.fn();
  const removeEventListener = vi.fn();

  Object.defineProperty(window, 'matchMedia', {
    configurable: true,
    writable: true,
    value: vi.fn().mockImplementation((query: string) => ({
      matches,
      media: query,
      onchange: null,
      addEventListener,
      removeEventListener,
      addListener: vi.fn(),
      removeListener: vi.fn(),
      dispatchEvent: vi.fn(),
    })),
  });
}

describe('ThemeService', () => {
  beforeEach(() => {
    localStorage.clear();
    document.documentElement.removeAttribute('data-theme');
    mockMatchMedia(false);
  });

  afterEach(() => {
    TestBed.resetTestingModule();
    localStorage.clear();
    document.documentElement.removeAttribute('data-theme');
  });

  it('should start in dark mode and apply the theme', () => {
    const service = TestBed.inject(ThemeService);

    expect(service.preference()).toBe('dark');
    expect(service.resolved()).toBe('dark');
    expect(document.documentElement.dataset['theme']).toBe('dark');
  });

  it('should persist a selected preference', () => {
    const service = TestBed.inject(ThemeService);

    service.setPreference('light');

    expect(service.resolved()).toBe('light');
    expect(document.documentElement.dataset['theme']).toBe('light');
    expect(localStorage.getItem(THEME_STORAGE_KEY)).toBe('light');
  });

  it('should resolve the system preference', () => {
    mockMatchMedia(true);
    const service = TestBed.inject(ThemeService);

    service.setPreference('system');

    expect(service.resolved()).toBe('dark');
    expect(document.documentElement.dataset['theme']).toBe('dark');
  });

  it('should cycle dark, light and system preferences', () => {
    const service = TestBed.inject(ThemeService);

    service.cycle();
    expect(service.preference()).toBe('light');

    service.cycle();
    expect(service.preference()).toBe('system');

    service.cycle();
    expect(service.preference()).toBe('dark');
  });
});
