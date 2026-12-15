import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideIcons } from '@ng-icons/core';
import { APP_ICONS } from '../../shared/ui/icons';
import { MainLayout } from './main-layout';

describe('MainLayout', () => {
  beforeEach(async () => {
    localStorage.clear();
    document.documentElement.dataset['theme'] = 'dark';

    await TestBed.configureTestingModule({
      imports: [MainLayout],
      providers: [provideRouter([{ path: '**', children: [] }]), provideIcons(APP_ICONS)],
    }).compileComponents();
  });

  afterEach(() => {
    TestBed.resetTestingModule();
    localStorage.clear();
  });

  it('should render all navigation areas', () => {
    const fixture = TestBed.createComponent(MainLayout);
    fixture.detectChanges();

    const links = Array.from(
      fixture.nativeElement.querySelectorAll('a.nav-link'),
    ) as HTMLAnchorElement[];
    const labels = links.map((link) => link.textContent?.trim());

    expect(labels).toEqual([
      'Dashboard',
      'Assistente',
      'Transações',
      'Categorias',
      'Relatórios',
      'Configurações',
    ]);
  });

  it('should show the initial status and session', () => {
    const fixture = TestBed.createComponent(MainLayout);
    fixture.detectChanges();

    const footer = fixture.nativeElement.querySelector('.footer') as HTMLElement;
    expect(footer.textContent).toContain('Pronto');
    expect(footer.textContent).toContain('Sessão: default');
  });

  it('should open and close the mobile sidebar', () => {
    const fixture = TestBed.createComponent(MainLayout);
    fixture.detectChanges();

    const sidebar = fixture.nativeElement.querySelector('.sidebar') as HTMLElement;
    const menuButton = fixture.nativeElement.querySelector('.menu-button') as HTMLButtonElement;
    const backdrop = fixture.nativeElement.querySelector('.sidebar-backdrop') as HTMLButtonElement;

    expect(sidebar.classList).not.toContain('is-open');

    menuButton.click();
    fixture.detectChanges();
    expect(sidebar.classList).toContain('is-open');
    expect(menuButton.getAttribute('aria-expanded')).toBe('true');

    backdrop.click();
    fixture.detectChanges();
    expect(sidebar.classList).not.toContain('is-open');
    expect(menuButton.getAttribute('aria-expanded')).toBe('false');
  });

  it('should switch the theme from the header toggle', () => {
    const fixture = TestBed.createComponent(MainLayout);
    fixture.detectChanges();

    const toggle = fixture.nativeElement.querySelector('.theme-toggle') as HTMLButtonElement;
    expect(document.documentElement.dataset['theme']).toBe('dark');

    toggle.click();
    fixture.detectChanges();

    expect(document.documentElement.dataset['theme']).toBe('light');
    expect(localStorage.getItem('finance-voice.theme')).toBe('light');
  });
});
