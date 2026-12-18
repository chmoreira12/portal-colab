import { Component, inject, signal } from '@angular/core';
import { EmployeeApi, TeamMember } from '../core/employee-api.service';
import { apiError } from '../core/api-error';

@Component({
  template:`
    <h1>Minha equipe</h1>
    <section class="panel">
      <div class="toolbar">
        <h2>Colaboradores do setor</h2>
        <button class="secondary" (click)="load()" [disabled]="loading()">Atualizar</button>
      </div>
      @if (loading()) { <p role="status">Carregando equipe…</p> }
      @else if (error()) { <p class="error" role="alert">{{error()}}</p> }
      @else if (!members().length) { <p>Nenhum colaborador ativo no seu setor.</p> }
      @else {
        <div class="table-scroll"><table>
          <thead><tr><th>Nome</th><th>E-mail</th><th>Cargo</th></tr></thead>
          <tbody>@for (member of members(); track member.id) {
            <tr><td>{{member.fullName}}</td><td>{{member.email}}</td><td>{{member.positionName}}</td></tr>
          }</tbody>
        </table></div>
      }
    </section>
  `
})
export class TeamComponent {
  private readonly api = inject(EmployeeApi);
  readonly members = signal<TeamMember[]>([]);
  readonly loading = signal(false);
  readonly error = signal('');
  constructor() { this.load(); }
  load(): void {
    if (this.loading()) return;
    this.loading.set(true);
    this.error.set('');
    this.api.team().subscribe({
      next: members => { this.members.set(members); this.loading.set(false); },
      error: error => { this.members.set([]); this.error.set(apiError(error)); this.loading.set(false); }
    });
  }
}
