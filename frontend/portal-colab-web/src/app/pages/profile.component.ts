import { Component, inject, signal } from '@angular/core';
import { AuthService } from '../core/auth.service';
import { EmployeeApi, EmployeeProfile } from '../core/employee-api.service';
import { apiError } from '../core/api-error';

@Component({
  template:`
    <h1>Meu perfil</h1>
    @if (auth.account(); as account) {
      <section class="panel">
        <h2>Conta</h2>
        <dl class="details">
          <dt>E-mail</dt><dd>{{account.email}}</dd>
          <dt>Papel</dt><dd>{{account.role === 'ADMIN' ? 'Administrador' : account.role === 'MANAGER' ? 'Gerente' : 'Colaborador'}}</dd>
        </dl>
      </section>
      @if (account.role !== 'ADMIN') {
        <section class="panel">
          <h2>Dados profissionais</h2>
          @if (loading()) { <p role="status">Carregando perfil…</p> }
          @if (error()) { <p class="error" role="alert">{{error()}}</p><button class="secondary" (click)="load()">Tentar novamente</button> }
          @if (profile(); as person) {
            <dl class="details">
              <dt>Nome</dt><dd>{{person.fullName}}</dd>
              <dt>CPF</dt><dd>{{person.cpf}}</dd>
              <dt>Matrícula</dt><dd>{{person.registration}}</dd>
              <dt>Setor</dt><dd>{{person.departmentName}}</dd>
              <dt>Cargo</dt><dd>{{person.positionName}}</dd>
            </dl>
          }
        </section>
      }
    }
  `
})
export class ProfileComponent {
  readonly auth = inject(AuthService);
  private readonly api = inject(EmployeeApi);
  readonly profile = signal<EmployeeProfile|null>(null);
  readonly loading = signal(false);
  readonly error = signal('');

  constructor() {
    if (this.auth.account()?.role !== 'ADMIN') this.load();
  }

  load(): void {
    if (this.loading()) return;
    this.loading.set(true);
    this.error.set('');
    this.api.me().subscribe({
      next: profile => { this.profile.set(profile); this.loading.set(false); },
      error: error => { this.profile.set(null); this.error.set(apiError(error)); this.loading.set(false); }
    });
  }
}
