import { ChangeDetectionStrategy, Component, input } from '@angular/core';

@Component({
  selector: 'app-page-header',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <header class="page-header">
      <div class="page-header__text">
        @if (eyebrow(); as eyebrowText) {
          <p class="eyebrow">{{ eyebrowText }}</p>
        }
        <h1>{{ heading() }}</h1>
        @if (description(); as descriptionText) {
          <p class="page-header__description">{{ descriptionText }}</p>
        }
      </div>
      <div class="page-header__actions">
        <ng-content />
      </div>
    </header>
  `,
  styles: `
    :host {
      display: block;
    }

    .page-header {
      display: flex;
      flex-wrap: wrap;
      align-items: flex-end;
      justify-content: space-between;
      gap: var(--space-4);
    }

    .page-header__text {
      display: grid;
      gap: var(--space-1);
      max-width: 52rem;
    }

    h1 {
      margin: 0;
      font-size: var(--text-2xl);
      letter-spacing: -0.025em;
    }

    .page-header__description {
      max-width: 60ch;
      color: var(--color-text-subtle);
      font-size: var(--text-sm);
    }

    .page-header__actions {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: var(--space-2);
    }

    .page-header__actions:empty {
      display: none;
    }
  `,
})
export class PageHeader {
  readonly eyebrow = input<string>();
  readonly heading = input.required<string>();
  readonly description = input<string>();
}
