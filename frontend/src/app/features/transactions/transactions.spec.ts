import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideIcons } from '@ng-icons/core';
import { API_BASE_URL } from '../../core/http/api-url';
import { apiBaseUrlInterceptor } from '../../core/http/api-base-url.interceptor';
import { apiErrorInterceptor } from '../../core/http/api-error.interceptor';
import { APP_ICONS } from '../../shared/ui/icons';
import { Transactions } from './transactions';

const CATEGORIES = [
  { id: 'cat-food', name: 'Alimentação', type: 'EXPENSE' },
  { id: 'cat-salary', name: 'Salário', type: 'INCOME' },
];

const EXPENSE = {
  id: 'tx-1',
  categoryId: 'cat-food',
  categoryName: 'Alimentação',
  type: 'EXPENSE',
  money: { amount: 1234.56, currency: 'BRL' },
  description: 'Mercado',
  transactionDate: '2026-12-10',
  createdAt: '2026-12-10T12:00:00',
  updatedAt: '2026-12-10T12:00:00',
};

const INCOME = {
  id: 'tx-2',
  categoryId: 'cat-salary',
  categoryName: 'Salário',
  type: 'INCOME',
  money: { amount: 5000, currency: 'BRL' },
  description: 'Pagamento',
  transactionDate: '2026-12-05',
  createdAt: '2026-12-05T09:00:00',
  updatedAt: '2026-12-05T09:00:00',
};

function page(content: readonly unknown[], pageNumber = 0, totalPages = 1, totalElements = 2) {
  return {
    content,
    page: pageNumber,
    size: 10,
    totalElements,
    totalPages,
  };
}

describe('Transactions', () => {
  let controller: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Transactions],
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

  function createFixture() {
    const fixture = TestBed.createComponent(Transactions);
    fixture.detectChanges();

    controller.expectOne('/api/v1/categories').flush(CATEGORIES);
    controller
      .expectOne((request) => request.url === '/api/v1/transactions')
      .flush(page([EXPENSE, INCOME]));

    fixture.detectChanges();
    return fixture;
  }

  function transactionRequests() {
    return controller.match((request) => request.url === '/api/v1/transactions');
  }

  it('should render the transaction list loaded from the API', () => {
    const fixture = createFixture();
    const element = fixture.nativeElement as HTMLElement;

    const rows = element.querySelectorAll('.txn');
    expect(rows.length).toBe(2);
    expect(rows[0].textContent).toContain('Mercado');
    expect(rows[0].textContent).toContain('Alimentação');
    expect(rows[0].textContent).toContain('1.234,56');
    expect(rows[1].textContent).toContain('5.000,00');
    expect(element.querySelector('.txn__amount.is-income')).not.toBeNull();
    expect(element.querySelector('.txn__amount.is-expense')).not.toBeNull();
  });

  it('should filter transactions with the form values', () => {
    const fixture = createFixture();
    const element = fixture.nativeElement as HTMLElement;

    const search = element.querySelector('.filters input[type="search"]') as HTMLInputElement;
    search.value = 'mercado';
    search.dispatchEvent(new Event('input'));

    const type = element.querySelector(
      '.filters select[formcontrolname="type"]',
    ) as HTMLSelectElement;
    type.value = 'EXPENSE';
    type.dispatchEvent(new Event('change'));

    fixture.detectChanges();
    element.querySelector('.filters')?.dispatchEvent(new Event('submit'));

    const request = controller.expectOne((candidate) => candidate.url === '/api/v1/transactions');
    expect(request.request.method).toBe('GET');
    expect(request.request.params.get('q')).toBe('mercado');
    expect(request.request.params.get('type')).toBe('EXPENSE');
    expect(request.request.params.get('page')).toBe('0');
    expect(request.request.params.get('size')).toBe('10');

    request.flush(page([EXPENSE], 0, 1, 1));
    fixture.detectChanges();

    expect(element.querySelectorAll('.txn').length).toBe(1);
  });

  it('should create an expense and reload the first page', () => {
    const fixture = createFixture();
    const element = fixture.nativeElement as HTMLElement;

    const amount = element.querySelector(
      '.create-form input[formcontrolname="amount"]',
    ) as HTMLInputElement;
    amount.value = '85.5';
    amount.dispatchEvent(new Event('input'));

    const description = element.querySelector(
      '.create-form input[formcontrolname="description"]',
    ) as HTMLInputElement;
    description.value = 'Feira';
    description.dispatchEvent(new Event('input'));

    fixture.detectChanges();
    element.querySelector('.create-form')?.dispatchEvent(new Event('submit'));

    const createRequest = controller.expectOne('/api/v1/transactions');
    expect(createRequest.request.method).toBe('POST');
    expect(createRequest.request.body).toEqual({
      type: 'EXPENSE',
      amount: 85.5,
      description: 'Feira',
      categoryId: 'cat-food',
      transactionDate: expect.any(String),
    });

    createRequest.flush({ ...EXPENSE, id: 'tx-3' }, { status: 201, statusText: 'Created' });
    fixture.detectChanges();

    expect(element.querySelector('.callout--success')?.textContent).toContain(
      'Transação registrada com sucesso',
    );

    controller
      .expectOne((request) => request.url === '/api/v1/transactions' && request.method === 'GET')
      .flush(page([EXPENSE], 0, 1, 1));
  });

  it('should require confirmation before deleting a transaction', () => {
    const fixture = createFixture();
    const element = fixture.nativeElement as HTMLElement;

    const deleteButton = element.querySelector('.txn__actions button') as HTMLButtonElement;
    deleteButton.click();
    fixture.detectChanges();

    expect(transactionRequests().length).toBe(0);
    expect(element.querySelector('.txn__confirm')).not.toBeNull();

    const confirm = element.querySelector('.txn__confirm .btn--danger') as HTMLButtonElement;
    confirm.click();
    fixture.detectChanges();

    const deleteRequest = controller.expectOne('/api/v1/transactions/tx-1');
    expect(deleteRequest.request.method).toBe('DELETE');
    deleteRequest.flush(null, { status: 204, statusText: 'No Content' });

    controller
      .expectOne((request) => request.url === '/api/v1/transactions' && request.method === 'GET')
      .flush(page([INCOME], 0, 1, 1));
    fixture.detectChanges();

    expect(element.querySelector('.callout--success')?.textContent).toContain('Transação excluída');
    expect(element.querySelectorAll('.txn').length).toBe(1);
  });

  it('should request the next page', () => {
    const fixture = TestBed.createComponent(Transactions);
    fixture.detectChanges();

    controller.expectOne('/api/v1/categories').flush(CATEGORIES);
    controller
      .expectOne((request) => request.url === '/api/v1/transactions')
      .flush(page([EXPENSE, INCOME], 0, 3, 25));
    fixture.detectChanges();

    const element = fixture.nativeElement as HTMLElement;
    expect(element.querySelector('.pagination__label')?.textContent).toContain('Página 1 de 3');

    const next = Array.from(element.querySelectorAll('.pagination button')).find((button) =>
      button.textContent?.includes('Próxima'),
    ) as HTMLButtonElement;
    next.click();

    const request = controller.expectOne((candidate) => candidate.url === '/api/v1/transactions');
    expect(request.request.params.get('page')).toBe('1');

    request.flush(page([EXPENSE, INCOME], 1, 3, 25));
    fixture.detectChanges();

    expect(element.querySelector('.pagination__label')?.textContent).toContain('Página 2 de 3');
    expect(element.querySelector('app-card .card__header')?.textContent).toContain('11–20 de 25');
  });
});
