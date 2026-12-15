import { ChangeDetectionStrategy, Component, input } from '@angular/core';

@Component({
  selector: 'app-card',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="card" [class.card--flush]="!padded()">
      @if (heading() || subtitle()) {
        <header class="card__header">
          <div class="card__heading">
            @if (heading(); as headingText) {
              <h2>{{ headingText }}</h2>
            }
            @if (subtitle(); as subtitleText) {
              <p>{{ subtitleText }}</p>
            }
          </div>
          <div class="card__actions">
            <ng-content select="[card-actions]" />
          </div>
        </header>
      }
      <div class="card__body">
        <ng-content />
      </div>
    </section>
  `,
  styles: `
    :host {
      display: block;
      min-width: 0;
    }

    .card {
      display: flex;
      height: 100%;
      flex-direction: column;
      background: var(--color-card);
      border: 1px solid var(--color-border);
      border-radius: var(--radius-lg);
      box-shadow: var(--shadow-sm);
    }

    .card__header {
      display: flex;
      align-items: flex-start;
      justify-content: space-between;
      gap: var(--space-3);
      padding: var(--space-4) var(--space-5);
      border-bottom: 1px solid var(--color-border);
    }

    .card__heading {
      display: grid;
      gap: var(--space-1);
      min-width: 0;
    }

    .card__heading h2 {
      margin: 0;
      font-size: var(--text-md);
      letter-spacing: -0.01em;
    }

    .card__heading p {
      color: var(--color-text-subtle);
      font-size: var(--text-xs);
    }

    .card__actions {
      display: flex;
      flex: 0 0 auto;
      align-items: center;
      gap: var(--space-2);
    }

    .card__actions:empty {
      display: none;
    }

    .card__body {
      flex: 1;
      padding: var(--space-5);
    }

    .card--flush .card__body {
      padding: 0;
    }
  `,
})
export class Card {
  readonly heading = input<string>();
  readonly subtitle = input<string>();
  readonly padded = input(true);
}
