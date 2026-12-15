import { ChangeDetectionStrategy, Component, input } from '@angular/core';

export type SpinnerSize = 'sm' | 'md' | 'lg';

@Component({
  selector: 'app-spinner',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <span [class]="'spinner spinner--' + size()" role="status" [attr.aria-label]="label()">
      <span class="visually-hidden">{{ label() }}</span>
    </span>
  `,
  styles: `
    :host {
      display: inline-flex;
    }

    .spinner {
      display: inline-block;
      border: 2px solid var(--color-border);
      border-top-color: var(--color-primary);
      border-radius: 50%;
      animation: spin 800ms linear infinite;
    }

    .spinner--sm {
      width: 1rem;
      height: 1rem;
    }

    .spinner--md {
      width: 1.5rem;
      height: 1.5rem;
    }

    .spinner--lg {
      width: 2rem;
      height: 2rem;
    }

    @keyframes spin {
      to {
        transform: rotate(360deg);
      }
    }
  `,
})
export class Spinner {
  readonly size = input<SpinnerSize>('md');
  readonly label = input('Carregando');
}
