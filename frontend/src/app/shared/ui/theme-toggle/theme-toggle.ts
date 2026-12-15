import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { NgIcon } from '@ng-icons/core';
import { ThemeService } from '../../../core/theme/theme.service';

const ICONS = {
  light: 'lucideSun',
  dark: 'lucideMoon',
  system: 'lucideMonitor',
} as const;

const NEXT_LABELS = {
  light: 'Alternar para o tema do sistema',
  dark: 'Alternar para o tema claro',
  system: 'Alternar para o tema escuro',
} as const;

@Component({
  selector: 'app-theme-toggle',
  imports: [NgIcon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <button
      type="button"
      class="theme-toggle"
      [attr.aria-label]="label()"
      [title]="label()"
      (click)="theme.cycle()"
    >
      <ng-icon [name]="icon()" size="18" aria-hidden="true" />
    </button>
  `,
  styles: `
    .theme-toggle {
      display: inline-grid;
      width: 2.5rem;
      height: 2.5rem;
      place-items: center;
      border: 1px solid var(--color-border);
      border-radius: var(--radius-md);
      background: var(--color-elevated);
      color: var(--color-text-muted);
      transition:
        background var(--transition-fast),
        border-color var(--transition-fast),
        color var(--transition-fast);
    }

    .theme-toggle:hover {
      border-color: var(--color-border-strong);
      background: var(--color-card);
      color: var(--color-text);
    }
  `,
})
export class ThemeToggle {
  protected readonly theme = inject(ThemeService);
  protected readonly icon = computed(() => ICONS[this.theme.preference()]);
  protected readonly label = computed(() => NEXT_LABELS[this.theme.preference()]);
}
