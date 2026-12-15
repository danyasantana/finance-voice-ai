import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { API_BASE_URL, isAbsoluteUrl, isRootRelativeUrl, joinApiUrl } from './api-url';

/**
 * Turns relative HttpClient URLs into API URLs. Services can call
 * `http.get('transactions')` and the request becomes `/api/v1/transactions`.
 * Absolute and root-relative URLs are left untouched.
 */
export const apiBaseUrlInterceptor: HttpInterceptorFn = (request, next) => {
  if (!request.url || isAbsoluteUrl(request.url) || isRootRelativeUrl(request.url)) {
    return next(request);
  }

  return next(
    request.clone({
      url: joinApiUrl(inject(API_BASE_URL), request.url),
    }),
  );
};
