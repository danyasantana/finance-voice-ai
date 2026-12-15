import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { NgIcon } from '@ng-icons/core';

@Component({
  selector: 'app-empty-state',
  imports: [NgIcon],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="empty-state">
      @if (icon(); as iconName) {
        <span class="empty-state__icon">
          <ng-icon [name]="iconName" size="24" aria-hidden="true" />
        </span>
      }
      <h3>{{ heading() }}</h3>
      @if (description(); as descriptionText) {
        <p>{{ descriptionText }}</p>
      }
      <div class="empty-state__actions">
        <ng-content />
      </div>
    </div>
  `,
  styles: `
    :host {
      display: block;
    }

    .empty-state {
      display: grid;
      justify-items: center;
      gap: var(--space-2);
      padding: var(--space-8) var(--space-4);
      text-align: center;
    }

    .empty-state__icon {
      display: grid;
      width: 3rem;
      height: 3rem;
      margin-bottom: var(--space-1);
      place-items: center;
      border: 1px solid var(--color-primary-soft-border);
      border-radius: var(--radius-lg);
      background: var(--color-primary-soft);
      color: var(--color-primary-strong);
    }

    h3 {
      font-size: var(--text-md);
    }

    p {
      max-width: 42ch;
      color: var(--color-text-subtle);
      font-size: var(--text-sm);
    }

    .empty-state__actions {
      display: flex;
      flex-wrap: wrap;
      justify-content: center;
      gap: var(--space-2);
      margin-top: var(--space-2);
    }

    .empty-state__actions:empty {
      display: none;
    }
  `,
})
export class EmptyState {
  readonly icon = input<string>();
  readonly heading = input.required<string>();
  readonly description = input<string>();
}
