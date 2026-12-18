import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { finalize } from 'rxjs';
import { AuthService } from '../core/auth.service';

@Component({
  imports:[ReactiveFormsModule,MatCardModule,MatFormFieldModule,MatInputModule,MatButtonModule],
  template:`
    <section [class.auth-page]="!voluntary"><mat-card [class.auth-card]="!voluntary" [class.panel]="voluntary">
      @if (!voluntary) { <p class="brand">PORTAL COLAB</p> }
      <h1>{{voluntary ? 'Configurações' : 'Defina sua senha'}}</h1>
      <p>{{voluntary ? 'Altere a senha da sua conta.' : 'Por segurança, altere a senha temporária antes de continuar.'}}</p>
      <form style="display:grid;gap:8px;max-width:440px" [formGroup]="form" (ngSubmit)="submit()">
        <mat-form-field appearance="outline"><mat-label>Senha atual</mat-label><input matInput type="password" autocomplete="current-password" formControlName="currentPassword"></mat-form-field>
        <mat-form-field appearance="outline"><mat-label>Nova senha (mínimo 12 caracteres)</mat-label><input matInput type="password" autocomplete="new-password" formControlName="newPassword"></mat-form-field>
        <mat-form-field appearance="outline"><mat-label>Confirme a nova senha</mat-label><input matInput type="password" autocomplete="new-password" formControlName="confirmation"></mat-form-field>
        @if(error()) { <p role="alert" class="error">{{error()}}</p> }
        @if(message()) { <p role="status" class="success">{{message()}}</p> }
        <button mat-flat-button type="submit" [disabled]="form.invalid || busy()">Alterar senha</button>
        @if(!voluntary) { <button mat-button type="button" (click)="cancel()" [disabled]="busy()">Voltar ao login</button> }
      </form>
    </mat-card></section>`
})
export class ChangePasswordComponent {
  readonly voluntary=inject(ActivatedRoute).snapshot.data['voluntary']===true;
  private readonly auth=inject(AuthService);
  private readonly router=inject(Router);
  readonly form=inject(FormBuilder).nonNullable.group({
    currentPassword:['',[Validators.required,Validators.maxLength(72)]],
    newPassword:['',[Validators.required,Validators.minLength(12),Validators.maxLength(72)]],
    confirmation:['',Validators.required]
  });
  readonly busy=signal(false);
  readonly error=signal('');
  readonly message=signal('');
  submit():void {
    if(this.form.invalid || this.busy()) return;
    const {currentPassword,newPassword,confirmation}=this.form.getRawValue();
    if(newPassword!==confirmation) {this.error.set('As senhas não coincidem.');return;}
    if(new TextEncoder().encode(newPassword).length>72 || newPassword===currentPassword) {
      this.error.set('Escolha uma senha diferente, de até 72 bytes.');return;
    }
    this.busy.set(true);this.error.set('');this.message.set('');
    this.auth.changePassword(currentPassword,newPassword).pipe(finalize(()=>this.busy.set(false))).subscribe({
      next:()=>{
        this.form.reset();
        if(this.voluntary) this.message.set('Senha alterada.');
        else void this.router.navigateByUrl('/');
      },
      error:()=>this.error.set('Não foi possível alterar a senha. Confira os dados.')
    });
  }
  cancel():void {this.auth.clear();void this.router.navigateByUrl('/login');}
}
