import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideIcons } from '@ng-icons/core';
import { API_BASE_URL } from '../../core/http/api-url';
import { apiBaseUrlInterceptor } from '../../core/http/api-base-url.interceptor';
import { apiErrorInterceptor } from '../../core/http/api-error.interceptor';
import { APP_ICONS } from '../../shared/ui/icons';
import { Categories } from './categories';

const CATEGORIES = [
  { id: 'cat-food', name: 'Alimentação', type: 'EXPENSE' },
  { id: 'cat-freelance', name: 'Freelance', type: 'INCOME' },
  { id: 'cat-salary', name: 'Salário', type: 'INCOME' },
  { id: 'cat-transport', name: 'Transporte', type: 'EXPENSE' },
];

describe('Categories', () => {
  let controller: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Categories],
      providers: [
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
    const fixture = TestBed.createComponent(Categories);
    fixture.detectChanges();

    controller.expectOne('/api/v1/categories').flush(CATEGORIES);
    fixture.detectChanges();

    return fixture;
  }

  function rowNames(fixture: ReturnType<typeof createFixture>): string[] {
    const element = fixture.nativeElement as HTMLElement;

    return Array.from(element.querySelectorAll('.category__name')).map(
      (name) => name.textContent?.trim() ?? '',
    );
  }

  it('should render categories, counts and type badges', () => {
    const fixture = createFixture();
    const element = fixture.nativeElement as HTMLElement;

    expect(element.querySelectorAll('.category').length).toBe(4);
    expect(rowNames(fixture)).toEqual(['Alimentação', 'Freelance', 'Salário', 'Transporte']);
    expect(element.querySelector('.card__actions .badge')?.textContent).toContain(
      '4 categorias · 2 receitas · 2 despesas',
    );
    expect(element.querySelectorAll('.category .badge--income').length).toBe(2);
    expect(element.querySelectorAll('.category .badge--expense').length).toBe(2);
  });

  it('should filter categories by type without another request', () => {
    const fixture = createFixture();
    const element = fixture.nativeElement as HTMLElement;

    const income = Array.from(element.querySelectorAll('.category-filter')).find((button) =>
      button.textContent?.includes('Receitas'),
    ) as HTMLButtonElement;

    income.click();
    fixture.detectChanges();

    expect(rowNames(fixture)).toEqual(['Freelance', 'Salário']);
    expect(income.getAttribute('aria-pressed')).toBe('true');

    const expenses = Array.from(element.querySelectorAll('.category-filter')).find((button) =>
      button.textContent?.includes('Despesas'),
    ) as HTMLButtonElement;

    expenses.click();
    fixture.detectChanges();

    expect(rowNames(fixture)).toEqual(['Alimentação', 'Transporte']);
  });

  it('should create a category and reload the list', () => {
    const fixture = createFixture();
    const element = fixture.nativeElement as HTMLElement;

    const name = element.querySelector(
      '.create-form input[formcontrolname="name"]',
    ) as HTMLInputElement;
    name.value = 'Saúde';
    name.dispatchEvent(new Event('input'));

    const income = element.querySelector('.create-form input[value="INCOME"]') as HTMLInputElement;
    income.click();

    fixture.detectChanges();
    element.querySelector('.create-form')?.dispatchEvent(new Event('submit'));

    const createRequest = controller.expectOne('/api/v1/categories');
    expect(createRequest.request.method).toBe('POST');
    expect(createRequest.request.body).toEqual({ name: 'Saúde', type: 'INCOME' });

    createRequest.flush(
      { id: 'cat-health', name: 'Saúde', type: 'INCOME' },
      { status: 201, statusText: 'Created' },
    );
    fixture.detectChanges();

    expect(element.querySelector('.callout--success')?.textContent).toContain(
      'Categoria "Saúde" criada',
    );

    controller
      .expectOne((request) => request.url === '/api/v1/categories' && request.method === 'GET')
      .flush([...CATEGORIES, { id: 'cat-health', name: 'Saúde', type: 'INCOME' }]);
    fixture.detectChanges();

    expect(rowNames(fixture)).toContain('Saúde');
    expect(name.value).toBe('');
  });

  it('should show the backend error when the category name already exists', () => {
    const fixture = createFixture();
    const element = fixture.nativeElement as HTMLElement;

    const name = element.querySelector(
      '.create-form input[formcontrolname="name"]',
    ) as HTMLInputElement;
    name.value = 'alimentação';
    name.dispatchEvent(new Event('input'));

    element.querySelector('.create-form')?.dispatchEvent(new Event('submit'));

    controller.expectOne('/api/v1/categories').flush(
      {
        message: 'Conflito',
        details: "Já existe uma categoria do tipo EXPENSE com o nome 'alimentação'",
        timestamp: '2026-12-14T12:00:00',
      },
      { status: 409, statusText: 'Conflict' },
    );
    fixture.detectChanges();

    expect(element.querySelector('.create-form .callout--warning')?.textContent).toContain(
      "Conflito: Já existe uma categoria do tipo EXPENSE com o nome 'alimentação'",
    );
  });

  it('should rename a category inline', () => {
    const fixture = createFixture();
    const element = fixture.nativeElement as HTMLElement;

    const edit = element.querySelector(
      'button[aria-label="Renomear categoria Alimentação"]',
    ) as HTMLButtonElement;
    edit.click();
    fixture.detectChanges();

    const input = element.querySelector('.rename-form input') as HTMLInputElement;
    expect(input.value).toBe('Alimentação');

    input.value = 'Mercado';
    input.dispatchEvent(new Event('input'));
    element.querySelector('.rename-form')?.dispatchEvent(new Event('submit'));

    const renameRequest = controller.expectOne('/api/v1/categories/cat-food');
    expect(renameRequest.request.method).toBe('PUT');
    expect(renameRequest.request.body).toEqual({ name: 'Mercado' });

    renameRequest.flush({ id: 'cat-food', name: 'Mercado', type: 'EXPENSE' });
    fixture.detectChanges();

    expect(element.querySelector('.callout--success')?.textContent).toContain(
      'Categoria renomeada para "Mercado"',
    );

    controller
      .expectOne((request) => request.url === '/api/v1/categories' && request.method === 'GET')
      .flush(
        CATEGORIES.map((category) =>
          category.id === 'cat-food' ? { ...category, name: 'Mercado' } : category,
        ),
      );
    fixture.detectChanges();

    expect(rowNames(fixture)).toContain('Mercado');
  });

  it('should explain why an in-use category cannot be deleted', () => {
    const fixture = createFixture();
    const element = fixture.nativeElement as HTMLElement;

    const remove = element.querySelector(
      'button[aria-label="Excluir categoria Alimentação"]',
    ) as HTMLButtonElement;
    remove.click();
    fixture.detectChanges();

    const confirm = element.querySelector('.category__confirm .btn--danger') as HTMLButtonElement;
    confirm.click();
    fixture.detectChanges();

    const deleteRequest = controller.expectOne('/api/v1/categories/cat-food');
    expect(deleteRequest.request.method).toBe('DELETE');
    deleteRequest.flush(
      {
        message: 'Conflito',
        details: 'Categoria em uso por 3 transações e não pode ser excluída',
        timestamp: '2026-12-14T12:00:00',
      },
      { status: 409, statusText: 'Conflict' },
    );
    fixture.detectChanges();

    const warning = element.querySelector('.page > .callout--warning');
    expect(warning?.textContent).toContain('Conflito: Categoria em uso por 3 transações');
    expect(element.querySelector('.category__confirm')).toBeNull();
    expect(element.querySelectorAll('.category').length).toBe(4);
  });

  it('should delete a category after confirmation', () => {
    const fixture = createFixture();
    const element = fixture.nativeElement as HTMLElement;

    const remove = element.querySelector(
      'button[aria-label="Excluir categoria Freelance"]',
    ) as HTMLButtonElement;
    remove.click();
    fixture.detectChanges();

    expect(element.querySelector('.category__confirm')?.textContent).toContain('Excluir?');

    const confirm = element.querySelector('.category__confirm .btn--danger') as HTMLButtonElement;
    confirm.click();
    fixture.detectChanges();

    const deleteRequest = controller.expectOne('/api/v1/categories/cat-freelance');
    expect(deleteRequest.request.method).toBe('DELETE');
    deleteRequest.flush(null, { status: 204, statusText: 'No Content' });

    controller
      .expectOne((request) => request.url === '/api/v1/categories' && request.method === 'GET')
      .flush(CATEGORIES.filter((category) => category.id !== 'cat-freelance'));
    fixture.detectChanges();

    expect(element.querySelector('.callout--success')?.textContent).toContain('Categoria excluída');
    expect(rowNames(fixture)).not.toContain('Freelance');
    expect(rowNames(fixture).length).toBe(3);
  });
});
