import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService, Role } from './auth.service';

export const signedIn: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return auth.passwordChangeRequired() ? router.parseUrl('/change-password')
    : auth.account() ? true : router.parseUrl('/login');
};
export const passwordRequired: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.accessToken() && auth.passwordChangeRequired()
    ? true : inject(Router).parseUrl('/login');
};
export const roleGuard: CanActivateFn = route => {
  const account = inject(AuthService).account();
  const roles = route.data['roles'] as Role[] | undefined;
  return account && (!roles || roles.includes(account.role)) ? true : inject(Router).parseUrl('/');
};
