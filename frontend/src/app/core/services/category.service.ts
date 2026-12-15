import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { CategoryRequest, CategoryResponse, CategoryUpdateRequest } from '../api/types.gen';
import { Category, CategoryType, CreateCategoryRequest } from '../models/category.model';

@Injectable({ providedIn: 'root' })
export class CategoryService {
  private readonly http = inject(HttpClient);

  list(type?: CategoryType): Observable<Category[]> {
    const params = type ? new HttpParams().set('type', type) : undefined;

    return this.http
      .get<CategoryResponse[]>('categories', { params })
      .pipe(
        map((categories) =>
          categories
            .map(toCategory)
            .sort((first, second) => first.name.localeCompare(second.name, 'pt-BR')),
        ),
      );
  }

  create(request: CreateCategoryRequest): Observable<Category> {
    const body: CategoryRequest = {
      name: request.name,
      type: request.type,
    };

    return this.http.post<CategoryResponse>('categories', body).pipe(map(toCategory));
  }

  rename(id: string, name: string): Observable<Category> {
    const body: CategoryUpdateRequest = { name };

    return this.http
      .put<CategoryResponse>(`categories/${encodeURIComponent(id)}`, body)
      .pipe(map(toCategory));
  }

  delete(id: string): Observable<void> {
    return this.http.delete<void>(`categories/${encodeURIComponent(id)}`);
  }
}

function toCategory(response: CategoryResponse): Category {
  return {
    id: response.id ?? '',
    name: response.name ?? '',
    type: response.type === 'INCOME' ? 'INCOME' : 'EXPENSE',
  };
}
