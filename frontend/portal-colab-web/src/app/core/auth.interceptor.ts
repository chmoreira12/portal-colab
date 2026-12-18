import { HttpInterceptorFn, HttpErrorResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { AuthService } from './auth.service';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  if (!request.url.startsWith('/api/')) return next(request);
  const auth = inject(AuthService);
  const router = inject(Router);
  const token = auth.accessToken();
  const secured = token && request.url !== '/api/auth/login'
    ? request.clone({setHeaders: {Authorization: 'Bearer ' + token}}) : request;
  return next(secured).pipe(catchError((error: HttpErrorResponse) => {
    if (error.status === 401 && token && auth.accessToken() === token) {
      auth.clear();
      void router.navigateByUrl('/login');
    }
    return throwError(() => error);
  }));
};
