import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideIcons } from '@ng-icons/core';
import { API_BASE_URL } from '../../core/http/api-url';
import { apiBaseUrlInterceptor } from '../../core/http/api-base-url.interceptor';
import { apiErrorInterceptor } from '../../core/http/api-error.interceptor';
import { APP_ICONS } from '../../shared/ui/icons';
import { Dashboard } from './dashboard';

const SUMMARY = {
  month: '2026-12',
  totalIncome: 5000,
  totalExpense: 2320.5,
  balance: 2679.5,
  expensesByCategory: [
    { categoryId: 'cat-food', categoryName: 'Alimentação', total: 1200.5, percentage: 51.73 },
    { categoryId: 'cat-rent', categoryName: 'Moradia', total: 1120, percentage: 48.27 },
  ],
  monthlyEvolution: [
    { month: '2026-07', income: 3000, expense: 2500, balance: 500 },
    { month: '2026-08', income: 3200, expense: 2800, balance: 400 },
    { month: '2026-09', income: 3500, expense: 2600, balance: 900 },
    { month: '2026-10', income: 4000, expense: 3000, balance: 1000 },
    { month: '2026-11', income: 4500, expense: 2900, balance: 1600 },
    { month: '2026-12', income: 5000, expense: 2320.5, balance: 2679.5 },
  ],
  recentTransactions: [
    {
      id: 'tx-1',
      categoryId: 'cat-salary',
      categoryName: 'Salário',
      type: 'INCOME',
      money: { amount: 5000, currency: 'BRL' },
      description: 'Pagamento mensal',
      transactionDate: '2026-12-05',
      createdAt: '2026-12-05T10:00:00',
      updatedAt: '2026-12-05T10:00:00',
    },
    {
      id: 'tx-2',
      categoryId: 'cat-food',
      categoryName: 'Alimentação',
      type: 'EXPENSE',
      money: { amount: 120.5, currency: 'BRL' },
      description: 'Mercado',
      transactionDate: '2026-12-10',
      createdAt: '2026-12-10T10:00:00',
      updatedAt: '2026-12-10T10:00:00',
    },
  ],
};

describe('Dashboard', () => {
  let controller: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Dashboard],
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

  function createFixture(summary = SUMMARY) {
    const fixture = TestBed.createComponent(Dashboard);
    fixture.detectChanges();

    const request = controller.expectOne(
      (candidate) => candidate.url === '/api/v1/dashboard/summary',
    );
    request.flush(summary);
    fixture.detectChanges();

    return { fixture, request };
  }

  it('should load the current month summary and render the dashboard data', () => {
    const { fixture, request } = createFixture();
    const element = fixture.nativeElement as HTMLElement;
    const now = new Date();
    const currentMonth = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`;

    expect(request.request.method).toBe('GET');
    expect(request.request.params.get('month')).toBe(currentMonth);

    const values = Array.from(element.querySelectorAll('.kpi__value')).map((node) =>
      node.textContent?.replace(/\s+/g, ' ').trim(),
    );

    expect(values[0]).toContain('2.679,50');
    expect(values[1]).toContain('5.000,00');
    expect(values[2]).toContain('2.320,50');
    expect(values[3]).toContain('2.679,50');

    expect(element.querySelectorAll('.chart__group').length).toBe(6);
    expect(element.textContent).toContain('Alimentação');
    expect(element.textContent).toContain('51,7%');
    expect(element.querySelectorAll('.recent-item').length).toBe(2);
    expect(element.textContent).toContain('Pagamento mensal');
  });

  it('should request a selected month using the MM-AAAA format', () => {
    const { fixture } = createFixture();
    const element = fixture.nativeElement as HTMLElement;
    const component = fixture.componentInstance as unknown as {
      monthControl: { setValue(value: string): void };
      applyMonth(): void;
    };

    component.monthControl.setValue('11-2026');
    component.applyMonth();

    const request = controller.expectOne(
      (candidate) =>
        candidate.url === '/api/v1/dashboard/summary' &&
        candidate.params.get('month') === '2026-11',
    );
    request.flush({ ...SUMMARY, month: '2026-11' });
    fixture.detectChanges();

    expect(element.textContent).toContain('novembro de 2026');
  });

  it('should validate invalid month input before calling the API', () => {
    const { fixture } = createFixture();
    const element = fixture.nativeElement as HTMLElement;
    const component = fixture.componentInstance as unknown as {
      monthControl: { setValue(value: string): void };
      applyMonth(): void;
    };

    component.monthControl.setValue('13-2026');
    component.applyMonth();
    fixture.detectChanges();

    expect(element.textContent).toContain('Use o formato MM-AAAA');
    controller.expectNone(
      (candidate) =>
        candidate.url === '/api/v1/dashboard/summary' &&
        candidate.params.get('month') === '2026-13',
    );
  });

  it('should render empty states when there is no data', () => {
    const empty = {
      ...SUMMARY,
      totalIncome: 0,
      totalExpense: 0,
      balance: 0,
      expensesByCategory: [],
      monthlyEvolution: SUMMARY.monthlyEvolution.map((point) => ({
        ...point,
        income: 0,
        expense: 0,
        balance: 0,
      })),
      recentTransactions: [],
    };

    const { fixture } = createFixture(empty);
    const element = fixture.nativeElement as HTMLElement;

    expect(element.textContent).toContain('Sem movimentações no período');
    expect(element.textContent).toContain('Sem despesas neste mês');
    expect(element.textContent).toContain('Nenhuma transação encontrada');
  });
});
