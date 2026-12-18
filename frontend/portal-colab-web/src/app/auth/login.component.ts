import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { finalize } from 'rxjs';
import { AuthService } from '../core/auth.service';

@Component({
  imports: [ReactiveFormsModule, MatCardModule, MatFormFieldModule, MatInputModule, MatButtonModule],
  template: `
    <main class="auth-page"><mat-card class="auth-card">
      <p class="brand">PORTAL COLAB</p><h1>Bem-vindo</h1><p>Acesse sua conta corporativa.</p>
      <form [formGroup]="form" (ngSubmit)="submit()">
        <mat-form-field appearance="outline"><mat-label>E-mail</mat-label><input matInput type="email" autocomplete="username" formControlName="email"></mat-form-field>
        <mat-form-field appearance="outline"><mat-label>Senha</mat-label><input matInput type="password" autocomplete="current-password" formControlName="password"></mat-form-field>
        @if(error()) { <p role="alert" class="error">{{error()}}</p> }
        <button mat-flat-button type="submit" [disabled]="form.invalid || busy()">{{busy() ? 'Entrando...' : 'Entrar'}}</button>
      </form>
    </mat-card></main>`
})
export class LoginComponent {
  private readonly auth=inject(AuthService);
  private readonly router=inject(Router);
  readonly form=inject(FormBuilder).nonNullable.group({email:['',[Validators.required,Validators.email]],password:['',Validators.required]});
  readonly busy=signal(false);
  readonly error=signal('');
  submit(): void {
    if(this.form.invalid || this.busy()) return;
    this.busy.set(true); this.error.set('');
    const {email,password}=this.form.getRawValue();
    this.auth.login(email,password).pipe(finalize(()=>this.busy.set(false))).subscribe({
      next:()=>void this.router.navigateByUrl(this.auth.passwordChangeRequired()?'/change-password':'/'),
      error:err=>this.error.set(err.status===429?'Muitas tentativas. Aguarde um minuto e tente novamente.':err.status===401?'E-mail ou senha inválidos.':'Não foi possível entrar. Tente novamente.')
    });
  }
}
