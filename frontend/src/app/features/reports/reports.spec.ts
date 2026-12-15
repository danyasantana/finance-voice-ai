import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideIcons } from '@ng-icons/core';
import { API_BASE_URL } from '../../core/http/api-url';
import { apiBaseUrlInterceptor } from '../../core/http/api-base-url.interceptor';
import { apiErrorInterceptor } from '../../core/http/api-error.interceptor';
import { APP_ICONS } from '../../shared/ui/icons';
import { Reports } from './reports';

const MONTHLY = {
  from: '2026-07-01',
  to: '2026-12-31',
  totalIncome: 8000,
  totalExpense: 3500,
  totalBalance: 4500,
  months: [
    { month: '2026-07', income: 1000, expense: 500, balance: 500 },
    { month: '2026-08', income: 2000, expense: 1000, balance: 1000 },
    { month: '2026-09', income: 0, expense: 0, balance: 0 },
    { month: '2026-10', income: 1500, expense: 700, balance: 800 },
    { month: '2026-11', income: 1500, expense: 800, balance: 700 },
    { month: '2026-12', income: 2000, expense: 500, balance: 1500 },
  ],
};

const BY_CATEGORY = {
  from: '2026-07-01',
  to: '2026-12-31',
  type: 'EXPENSE',
  total: 3500,
  categories: [
    {
      categoryId: 'cat-food',
      categoryName: 'Alimentação',
      total: 2000,
      percentage: 57.14,
      transactionCount: 8,
    },
    {
      categoryId: 'cat-rent',
      categoryName: 'Moradia',
      total: 1500,
      percentage: 42.86,
      transactionCount: 2,
    },
  ],
};

describe('Reports', () => {
  let controller: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Reports],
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

  function flushInitial(monthly = MONTHLY, byCategory = BY_CATEGORY) {
    controller.expectOne((req) => req.url === '/api/v1/reports/monthly').flush(monthly);
    controller.expectOne((req) => req.url === '/api/v1/reports/by-category').flush(byCategory);
  }

  it('should load monthly and category reports and render totals', () => {
    const fixture = TestBed.createComponent(Reports);
    fixture.detectChanges();
    flushInitial();
    fixture.detectChanges();

    const element = fixture.nativeElement as HTMLElement;
    expect(element.textContent).toContain('R$');
    expect(element.textContent).toContain('8.000,00');
    expect(element.textContent).toContain('3.500,00');
    expect(element.textContent).toContain('4.500,00');
    expect(element.querySelectorAll('.chart__group').length).toBe(6);
    expect(element.textContent).toContain('Alimentação');
    expect(element.textContent).toContain('8 lançamentos');
    expect(element.textContent).toContain('57,1%');
  });

  it('should apply date filters to both endpoints', () => {
    const fixture = TestBed.createComponent(Reports);
    fixture.detectChanges();
    flushInitial();
    fixture.detectChanges();

    const component = fixture.componentInstance as unknown as {
      filters: {
        controls: { from: { setValue(v: string): void }; to: { setValue(v: string): void } };
      };
      applyFilters(): void;
    };

    component.filters.controls.from.setValue('2026-11-01');
    component.filters.controls.to.setValue('2026-11-30');
    component.applyFilters();

    const monthly = controller.expectOne((req) => req.url === '/api/v1/reports/monthly');
    const byCategory = controller.expectOne((req) => req.url === '/api/v1/reports/by-category');

    expect(monthly.request.params.get('from')).toBe('2026-11-01');
    expect(monthly.request.params.get('to')).toBe('2026-11-30');
    expect(byCategory.request.params.get('from')).toBe('2026-11-01');
    expect(byCategory.request.params.get('to')).toBe('2026-11-30');
    expect(byCategory.request.params.get('type')).toBe('EXPENSE');

    monthly.flush({
      ...MONTHLY,
      from: '2026-11-01',
      to: '2026-11-30',
      months: [MONTHLY.months[4]],
    });
    byCategory.flush({ ...BY_CATEGORY, from: '2026-11-01', to: '2026-11-30' });
  });

  it('should reject invalid period before calling the API', () => {
    const fixture = TestBed.createComponent(Reports);
    fixture.detectChanges();
    flushInitial();
    fixture.detectChanges();

    const component = fixture.componentInstance as unknown as {
      filters: {
        controls: { from: { setValue(v: string): void }; to: { setValue(v: string): void } };
      };
      applyFilters(): void;
    };

    component.filters.controls.from.setValue('2026-12-10');
    component.filters.controls.to.setValue('2026-12-01');
    component.applyFilters();
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).textContent).toContain(
      'A data inicial não pode ser posterior',
    );
    controller.expectNone(
      (req) => req.url === '/api/v1/reports/monthly' && req.params.get('from') === '2026-12-10',
    );
  });

  it('should render empty states when there is no data', () => {
    const fixture = TestBed.createComponent(Reports);
    fixture.detectChanges();
    flushInitial(
      {
        ...MONTHLY,
        totalIncome: 0,
        totalExpense: 0,
        totalBalance: 0,
        months: MONTHLY.months.map((m) => ({ ...m, income: 0, expense: 0, balance: 0 })),
      },
      { ...BY_CATEGORY, total: 0, categories: [] },
    );
    fixture.detectChanges();

    const element = fixture.nativeElement as HTMLElement;
    expect(element.textContent).toContain('Sem movimentações no período');
    expect(element.textContent).toContain('Sem despesas no período');
  });
});
