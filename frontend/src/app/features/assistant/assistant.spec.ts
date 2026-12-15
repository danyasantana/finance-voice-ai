import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideIcons } from '@ng-icons/core';
import { API_BASE_URL } from '../../core/http/api-url';
import { vi } from 'vitest';
import { apiBaseUrlInterceptor } from '../../core/http/api-base-url.interceptor';
import { apiErrorInterceptor } from '../../core/http/api-error.interceptor';
import { APP_ICONS } from '../../shared/ui/icons';
import { Assistant } from './assistant';

describe('Assistant', () => {
  let controller: HttpTestingController;

  beforeEach(async () => {
    localStorage.setItem('finance-voice.sessionId', 'default');

    await TestBed.configureTestingModule({
      imports: [Assistant],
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

  function flushHistory(messages: unknown[] = []) {
    const req = controller.expectOne((r) => r.url === '/api/v1/chat/history');
    expect(req.request.method).toBe('GET');
    expect(req.request.params.get('sessionId')).toBe('default');
    req.flush(messages);
  }

  it('should load history on init', () => {
    const fixture = TestBed.createComponent(Assistant);
    fixture.detectChanges();
    flushHistory([
      { id: 'm1', role: 'USER', content: 'Oi', createdAt: '2026-12-10T10:00:00' },
      { id: 'm2', role: 'ASSISTANT', content: 'Olá!', createdAt: '2026-12-10T10:00:01' },
    ]);
    fixture.detectChanges();

    const el = fixture.nativeElement as HTMLElement;
    expect(el.textContent).toContain('Oi');
    expect(el.textContent).toContain('Olá!');
  });

  it('should send a message and render pending action', () => {
    const fixture = TestBed.createComponent(Assistant);
    fixture.detectChanges();
    flushHistory([]);
    fixture.detectChanges();

    const component = fixture.componentInstance as unknown as {
      messageControl: { setValue(v: string): void };
      sendMessage(): void;
    };
    component.messageControl.setValue('Registre uma despesa de 85 reais com alimentação');
    component.sendMessage();

    const req = controller.expectOne((r) => r.url === '/api/v1/chat');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({
      sessionId: 'default',
      message: 'Registre uma despesa de 85 reais com alimentação',
    });
    req.flush({
      reply: 'Confirma o registro?',
      sessionId: 'default',
      pendingAction: {
        id: '11111111-1111-1111-1111-111111111111',
        type: 'CREATE_TRANSACTION',
        status: 'PENDING',
        expiresAt: '2026-12-10T10:15:00',
        preview: {
          type: 'EXPENSE',
          amount: 85,
          currency: 'BRL',
          description: 'Mercado',
          categoryName: 'Alimentação',
          transactionDate: '2026-12-10',
        },
      },
    });
    fixture.detectChanges();

    const el = fixture.nativeElement as HTMLElement;
    expect(el.textContent).toContain('Confirma o registro?');
    expect(el.textContent).toContain('Prévia da transação');
    expect(el.textContent).toContain('Alimentação');
    expect(el.textContent).toContain('Confirmar');
  });

  it('should confirm pending action', () => {
    const fixture = TestBed.createComponent(Assistant);
    fixture.detectChanges();
    flushHistory([]);
    fixture.detectChanges();

    const component = fixture.componentInstance as unknown as {
      messageControl: { setValue(v: string): void };
      sendMessage(): void;
      confirmPendingAction(): void;
    };
    component.messageControl.setValue('gastei 10');
    component.sendMessage();
    controller
      .expectOne((r) => r.url === '/api/v1/chat')
      .flush({
        reply: 'Confirma?',
        sessionId: 'default',
        pendingAction: {
          id: '11111111-1111-1111-1111-111111111111',
          type: 'CREATE_TRANSACTION',
          status: 'PENDING',
          expiresAt: '2026-12-10T10:15:00',
          preview: {
            type: 'EXPENSE',
            amount: 10,
            currency: 'BRL',
            description: null,
            categoryName: 'Outros',
            transactionDate: '2026-12-10',
          },
        },
      });
    fixture.detectChanges();

    component.confirmPendingAction();
    const req = controller.expectOne(
      (r) => r.url === '/api/v1/chat/actions/11111111-1111-1111-1111-111111111111/confirm',
    );
    expect(req.request.method).toBe('POST');
    req.flush({
      message: 'Transação registrada com sucesso.',
      executed: {
        id: 'tx-1',
        type: 'EXPENSE',
        money: { amount: 10, currency: 'BRL' },
        categoryName: 'Outros',
        transactionDate: '2026-12-10',
      },
    });
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain(
      'Transação registrada com sucesso.',
    );
  });

  it('should clear session', () => {
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    const fixture = TestBed.createComponent(Assistant);
    fixture.detectChanges();
    flushHistory([{ id: 'm1', role: 'USER', content: 'Oi', createdAt: null }]);
    fixture.detectChanges();

    const component = fixture.componentInstance as unknown as { clearSession(): void };
    component.clearSession();

    const req = controller.expectOne((r) => r.url === '/api/v1/chat/default');
    expect(req.request.method).toBe('DELETE');
    req.flush(null);
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Comece uma conversa');
  });
});
