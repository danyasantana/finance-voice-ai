import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { NgIcon } from '@ng-icons/core';
import { finalize } from 'rxjs';
import { apiErrorMessage } from '../../core/http/api-error';
import { AiSettings, ModerationResult, SemanticSearchResult } from '../../core/models/ai.model';
import { AiToolsService } from '../../core/services/ai-tools.service';
import { type ThemePreference, ThemeService } from '../../core/theme/theme.service';
import { Card } from '../../shared/ui/card/card';
import { PageHeader } from '../../shared/ui/page-header/page-header';
import { Spinner } from '../../shared/ui/spinner/spinner';
import { formatCurrency, formatDate } from '../../shared/utils/format';

interface ThemeOption {
  readonly value: ThemePreference;
  readonly label: string;
  readonly description: string;
  readonly icon: string;
}

@Component({
  selector: 'app-settings',
  imports: [PageHeader, Card, Spinner, NgIcon, ReactiveFormsModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './settings.html',
  styleUrl: './settings.scss',
})
export class Settings implements OnInit {
  protected readonly theme = inject(ThemeService);
  private readonly aiTools = inject(AiToolsService);
  private readonly fb = inject(FormBuilder);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly aiSettings = signal<AiSettings | null>(null);
  protected readonly aiLoading = signal(false);
  protected readonly aiError = signal<string | null>(null);

  protected readonly moderationLoading = signal(false);
  protected readonly moderationError = signal<string | null>(null);
  protected readonly moderationResult = signal<ModerationResult | null>(null);

  protected readonly searchLoading = signal(false);
  protected readonly searchError = signal<string | null>(null);
  protected readonly searchResults = signal<readonly SemanticSearchResult[]>([]);
  protected readonly searchDone = signal(false);

  protected readonly moderationForm = this.fb.nonNullable.group({
    text: ['', [Validators.required]],
  });

  protected readonly searchForm = this.fb.nonNullable.group({
    query: ['', [Validators.required]],
    topK: [5, [Validators.required, Validators.min(1), Validators.max(50)]],
  });

  protected readonly themeOptions: readonly ThemeOption[] = [
    {
      value: 'dark',
      label: 'Escuro',
      description: 'Identidade Dark Fintech, padrão do projeto.',
      icon: 'lucideMoon',
    },
    {
      value: 'light',
      label: 'Claro',
      description: 'Superfícies claras com o mesmo contraste.',
      icon: 'lucideSun',
    },
    {
      value: 'system',
      label: 'Sistema',
      description: 'Acompanha a preferência do sistema operacional.',
      icon: 'lucideMonitor',
    },
  ];

  ngOnInit(): void {
    this.loadAiSettings();
  }

  protected selectTheme(value: ThemePreference): void {
    this.theme.setPreference(value);
  }

  protected loadAiSettings(): void {
    this.aiLoading.set(true);
    this.aiError.set(null);

    this.aiTools
      .getSettings()
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.aiLoading.set(false)),
      )
      .subscribe({
        next: (settings) => this.aiSettings.set(settings),
        error: (error: unknown) => this.aiError.set(apiErrorMessage(error)),
      });
  }

  protected runModeration(): void {
    const text = this.moderationForm.controls.text.value.trim();
    if (!text) {
      this.moderationForm.controls.text.markAsTouched();
      return;
    }

    this.moderationLoading.set(true);
    this.moderationError.set(null);
    this.moderationResult.set(null);

    this.aiTools
      .checkModeration(text)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.moderationLoading.set(false)),
      )
      .subscribe({
        next: (result) => this.moderationResult.set(result),
        error: (error: unknown) => this.moderationError.set(apiErrorMessage(error)),
      });
  }

  protected runSemanticSearch(): void {
    const query = this.searchForm.controls.query.value.trim();
    if (!query) {
      this.searchForm.controls.query.markAsTouched();
      return;
    }
    const topK = Number(this.searchForm.controls.topK.value) || 5;

    this.searchLoading.set(true);
    this.searchError.set(null);
    this.searchDone.set(false);

    this.aiTools
      .semanticSearch(query, topK)
      .pipe(
        takeUntilDestroyed(this.destroyRef),
        finalize(() => this.searchLoading.set(false)),
      )
      .subscribe({
        next: (results) => {
          this.searchResults.set(results);
          this.searchDone.set(true);
        },
        error: (error: unknown) => this.searchError.set(apiErrorMessage(error)),
      });
  }

  protected formatMoney(amount: number, currency: string): string {
    return formatCurrency(amount, currency);
  }

  protected formatTxDate(value: string): string {
    return formatDate(value);
  }

  protected scoreLabel(score: number): string {
    return `${(score * 100).toLocaleString('pt-BR', { maximumFractionDigits: 1 })}%`;
  }
}
