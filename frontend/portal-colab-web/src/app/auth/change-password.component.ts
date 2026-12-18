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
  imports:[ReactiveFormsModule,MatCardModule,MatFormFieldModule,MatInputModule,MatButtonModule],
  template:`
    <main class="auth-page"><mat-card class="auth-card">
      <p class="brand">PORTAL COLAB</p><h1>Defina sua senha</h1><p>Por segurança, altere a senha temporária antes de continuar.</p>
      <form [formGroup]="form" (ngSubmit)="submit()">
        <mat-form-field appearance="outline"><mat-label>Senha atual</mat-label><input matInput type="password" autocomplete="current-password" formControlName="currentPassword"></mat-form-field>
        <mat-form-field appearance="outline"><mat-label>Nova senha (mínimo 12 caracteres)</mat-label><input matInput type="password" autocomplete="new-password" formControlName="newPassword"></mat-form-field>
        <mat-form-field appearance="outline"><mat-label>Confirme a nova senha</mat-label><input matInput type="password" autocomplete="new-password" formControlName="confirmation"></mat-form-field>
        @if(error()) { <p role="alert" class="error">{{error()}}</p> }
        <button mat-flat-button type="submit" [disabled]="form.invalid || busy()">Alterar senha</button>
        <button mat-button type="button" (click)="cancel()">Voltar ao login</button>
      </form>
    </mat-card></main>`
})
export class ChangePasswordComponent {
  private readonly auth=inject(AuthService);
  private readonly router=inject(Router);
  readonly form=inject(FormBuilder).nonNullable.group({
    currentPassword:['',[Validators.required,Validators.maxLength(72)]],
    newPassword:['',[Validators.required,Validators.minLength(12),Validators.maxLength(72)]],
    confirmation:['',Validators.required]
  });
  readonly busy=signal(false);
  readonly error=signal('');
  submit():void {
    if(this.form.invalid || this.busy()) return;
    const {currentPassword,newPassword,confirmation}=this.form.getRawValue();
    if(newPassword!==confirmation) {this.error.set('As senhas não coincidem.');return;}
    this.busy.set(true);this.error.set('');
    this.auth.changePassword(currentPassword,newPassword).pipe(finalize(()=>this.busy.set(false))).subscribe({
      next:()=>void this.router.navigateByUrl('/'),
      error:()=>this.error.set('Não foi possível alterar a senha. Confira os dados.')
    });
  }
  cancel():void {this.auth.clear();void this.router.navigateByUrl('/login');}
}
