import { Injectable, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, of, switchMap, tap, catchError, throwError } from 'rxjs';

export type Role = 'ADMIN' | 'MANAGER' | 'COLLABORATOR';
export interface Account { id: string; email: string; role: Role; }
interface TokenResponse { accessToken: string; tokenType: string; passwordChangeRequired: boolean; }

@Injectable({providedIn: 'root'})
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly token = signal<string | null>(null);
  private readonly current = signal<Account | null>(null);
  private readonly pending = signal(false);
  readonly account = this.current.asReadonly();
  readonly passwordChangeRequired = this.pending.asReadonly();
  accessToken(): string | null { return this.token(); }

  login(email: string, password: string): Observable<Account | null> {
    this.clear();
    return this.http.post<TokenResponse>('/api/auth/login', {email, password}).pipe(
      switchMap(response => this.accept(response))
    );
  }

  changePassword(currentPassword: string, newPassword: string): Observable<Account | null> {
    return this.http.post<TokenResponse>('/api/auth/change-password', {currentPassword, newPassword}).pipe(
      switchMap(response => this.accept(response))
    );
  }

  private accept(response: TokenResponse): Observable<Account | null> {
    this.token.set(response.accessToken);
    this.pending.set(response.passwordChangeRequired);
    if (response.passwordChangeRequired) return of(null);
    return this.http.get<Account>('/api/auth/me').pipe(
      tap(account => this.current.set(account)),
      catchError(error => { this.clear(); return throwError(() => error); })
    );
  }

  clear(): void {
    this.token.set(null);
    this.current.set(null);
    this.pending.set(false);
  }
}
