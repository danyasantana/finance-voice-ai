import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { API_BASE_URL } from './api-url';
import { apiBaseUrlInterceptor } from './api-base-url.interceptor';
import { ApiError } from './api-error';
import { apiErrorInterceptor } from './api-error.interceptor';

describe('HTTP interceptors', () => {
  let http: HttpClient;
  let controller: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([apiBaseUrlInterceptor, apiErrorInterceptor])),
        provideHttpClientTesting(),
        { provide: API_BASE_URL, useValue: '/api/v1' },
      ],
    });

    http = TestBed.inject(HttpClient);
    controller = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    controller.verify();
    TestBed.resetTestingModule();
  });

  it('should prefix relative URLs with the API base URL', () => {
    let response: unknown;

    http.get('transactions').subscribe((value) => (response = value));

    const request = controller.expectOne('/api/v1/transactions');
    expect(request.request.method).toBe('GET');

    request.flush([{ id: 'tx-1' }]);
    expect(response).toEqual([{ id: 'tx-1' }]);
  });

  it('should leave root-relative and absolute URLs untouched', () => {
    http.get('/actuator/health').subscribe();
    controller.expectOne('/actuator/health').flush({ status: 'UP' });

    http.get('https://example.test/data').subscribe();
    controller.expectOne('https://example.test/data').flush({});
  });

  it('should normalize backend errors into ApiError', () => {
    let error: unknown;

    http.get('transactions').subscribe({ error: (value) => (error = value) });

    const request = controller.expectOne('/api/v1/transactions');
    request.flush(
      {
        message: 'Categoria não encontrada',
        details: 'id=missing',
        timestamp: '2026-12-12T20:00:00',
      },
      { status: 404, statusText: 'Not Found' },
    );

    expect(error).toBeInstanceOf(ApiError);
    expect((error as ApiError).status).toBe(404);
    expect((error as ApiError).message).toBe('Categoria não encontrada');
    expect((error as ApiError).details).toBe('id=missing');
  });

  it('should provide a friendly message when the backend is unreachable', () => {
    let error: unknown;

    http.get('transactions').subscribe({ error: (value) => (error = value) });

    controller.expectOne('/api/v1/transactions').error(new ProgressEvent('error'));

    expect(error).toBeInstanceOf(ApiError);
    expect((error as ApiError).status).toBe(0);
    expect((error as ApiError).message).toContain('Não foi possível conectar ao servidor');
  });
});
