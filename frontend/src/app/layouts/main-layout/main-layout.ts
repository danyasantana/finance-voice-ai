import { ChangeDetectionStrategy, Component, HostListener, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { NgIcon } from '@ng-icons/core';
import { filter } from 'rxjs';
import { AppStatusService } from '../../core/status/app-status.service';
import { ThemeToggle } from '../../shared/ui/theme-toggle/theme-toggle';

interface NavItem {
  readonly label: string;
  readonly path: string;
  readonly icon: string;
}

interface NavGroup {
  readonly label: string;
  readonly items: readonly NavItem[];
}

const NAV_GROUPS: readonly NavGroup[] = [
  {
    label: 'Visão geral',
    items: [
      { label: 'Dashboard', path: '/dashboard', icon: 'lucideLayoutDashboard' },
      { label: 'Assistente', path: '/assistant', icon: 'lucideSparkles' },
    ],
  },
  {
    label: 'Gestão',
    items: [
      { label: 'Transações', path: '/transactions', icon: 'lucideArrowLeftRight' },
      { label: 'Categorias', path: '/categories', icon: 'lucideTags' },
    ],
  },
  {
    label: 'Análise',
    items: [{ label: 'Relatórios', path: '/reports', icon: 'lucideChartColumnIncreasing' }],
  },
  {
    label: 'Sistema',
    items: [{ label: 'Configurações', path: '/settings', icon: 'lucideSettings' }],
  },
];

@Component({
  selector: 'app-main-layout',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, NgIcon, ThemeToggle],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './main-layout.html',
  styleUrl: './main-layout.scss',
})
export class MainLayout {
  private readonly statusService = inject(AppStatusService);
  private readonly router = inject(Router);

  protected readonly navGroups = NAV_GROUPS;
  protected readonly status = this.statusService.status;
  protected readonly sessionId = this.statusService.sessionId;
  protected readonly sidebarOpen = signal(false);

  constructor() {
    this.router.events
      .pipe(
        filter((event) => event instanceof NavigationEnd),
        takeUntilDestroyed(),
      )
      .subscribe(() => this.sidebarOpen.set(false));
  }

  @HostListener('document:keydown.escape')
  protected closeSidebar(): void {
    this.sidebarOpen.set(false);
  }

  protected toggleSidebar(): void {
    this.sidebarOpen.update((open) => !open);
  }
}
