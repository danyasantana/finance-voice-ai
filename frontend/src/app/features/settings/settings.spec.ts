import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideIcons } from '@ng-icons/core';
import { API_BASE_URL } from '../../core/http/api-url';
import { apiBaseUrlInterceptor } from '../../core/http/api-base-url.interceptor';
import { apiErrorInterceptor } from '../../core/http/api-error.interceptor';
import { APP_ICONS } from '../../shared/ui/icons';
import { Settings } from './settings';

describe('Settings', () => {
  let controller: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Settings],
      providers: [
        provideRouter([]),
        provideIcons(APP_ICONS),
        provideHttpClient(withInterceptors([apiBaseUrlInterceptor, apiErrorInterceptor])),
        provideHttpClientTesting(),
        { provide: API_BASE_URL, useValue: '/api/v1' },
      ],
    }).compileComponents();

    controller = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    controller.verify();
    TestBed.resetTestingModule();
  });

  it('should load AI settings', () => {
    const fixture = TestBed.createComponent(Settings);
    fixture.detectChanges();

    const req = controller.expectOne('/api/v1/settings/ai');
    expect(req.request.method).toBe('GET');
    req.flush({ provider: 'ollama', chatModel: 'llama3.2', embeddingModel: 'nomic-embed-text' });
    fixture.detectChanges();

    const el = fixture.nativeElement as HTMLElement;
    expect(el.textContent).toContain('ollama');
    expect(el.textContent).toContain('llama3.2');
    expect(el.textContent).toContain('nomic-embed-text');
  });

  it('should run moderation check', () => {
    const fixture = TestBed.createComponent(Settings);
    fixture.detectChanges();
    controller
      .expectOne('/api/v1/settings/ai')
      .flush({ provider: 'ollama', chatModel: 'llama3.2', embeddingModel: 'nomic-embed-text' });
    fixture.detectChanges();

    const component = fixture.componentInstance as unknown as {
      moderationForm: { controls: { text: { setValue(v: string): void } } };
      runModeration(): void;
    };
    component.moderationForm.controls.text.setValue('texto ok');
    component.runModeration();

    const req = controller.expectOne('/api/v1/moderation/check');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ text: 'texto ok' });
    req.flush({ approved: true, reason: null, categories: [] });
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Conteúdo aprovado');
  });

  it('should run semantic search', () => {
    const fixture = TestBed.createComponent(Settings);
    fixture.detectChanges();
    controller
      .expectOne('/api/v1/settings/ai')
      .flush({ provider: 'ollama', chatModel: 'llama3.2', embeddingModel: 'nomic-embed-text' });
    fixture.detectChanges();

    const component = fixture.componentInstance as unknown as {
      searchForm: {
        controls: { query: { setValue(v: string): void }; topK: { setValue(v: number): void } };
      };
      runSemanticSearch(): void;
    };
    component.searchForm.controls.query.setValue('mercado');
    component.searchForm.controls.topK.setValue(3);
    component.runSemanticSearch();

    const req = controller.expectOne('/api/v1/embedding/search');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ query: 'mercado', topK: 3 });
    req.flush([
      {
        score: 0.91,
        transaction: {
          id: 'tx-1',
          categoryId: 'c1',
          categoryName: 'Alimentação',
          type: 'EXPENSE',
          money: { amount: 85.5, currency: 'BRL' },
          description: 'Mercado',
          transactionDate: '2026-12-10',
          createdAt: null,
          updatedAt: null,
        },
      },
    ]);
    fixture.detectChanges();

    const el = fixture.nativeElement as HTMLElement;
    expect(el.textContent).toContain('Mercado');
    expect(el.textContent).toContain('Alimentação');
    expect(el.textContent).toContain('similaridade');
  });
});
