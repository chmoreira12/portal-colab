import { Component, DestroyRef, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { apiError } from '../core/api-error';

interface Entry {
  id:number;
  occurredAt:string;
  actorId:string|null;
  targetId:string;
  action:string;
}

@Component({
  imports:[DatePipe],
  template:`
    <h1>Auditoria</h1>
    <section class="panel">
      <div class="toolbar">
        <h2>Operações administrativas</h2>
        <button class="secondary" [disabled]="busy()" (click)="load()">Atualizar</button>
      </div>
      @if(error()) { <p role="alert" class="error">{{error()}}</p> }
      @if(entries().length) {
        <div class="table-scroll"><table>
          <thead><tr><th>Data e hora</th><th>Operação</th><th>ID do responsável</th><th>ID do registro</th></tr></thead>
          <tbody>@for(entry of entries(); track entry.id) {
            <tr>
              <td>{{entry.occurredAt | date:'dd/MM/yyyy HH:mm:ss'}}</td>
              <td>{{labels[entry.action] ?? entry.action}}</td>
              <td>{{entry.actorId ?? 'Sistema'}}</td><td>{{entry.targetId}}</td>
            </tr>
          }</tbody>
        </table></div>
        @if(more()) { <button class="secondary" (click)="load(true)" [disabled]="busy()">Carregar anteriores</button> }
      } @else if(!busy() && !error()) { <p>Nenhuma operação registrada.</p> }
      @if(busy()) { <p role="status">Carregando histórico…</p> }
    </section>
  `
})
export class AuditComponent {
  private readonly http=inject(HttpClient);
  private readonly destroyRef=inject(DestroyRef);
  readonly entries=signal<Entry[]>([]);
  readonly more=signal(false);
  readonly busy=signal(false);
  readonly error=signal('');
  readonly labels:Record<string,string>={
    EMPLOYEE_RESERVED:'Cadastro reservado', EMPLOYEE_REGISTERED:'Cadastro concluído',
    EMPLOYEE_REASSIGNED:'Vínculo alterado', EMPLOYEE_DEACTIVATED:'Profissional desativado',
    DEPARTMENT_CREATED:'Setor criado', DEPARTMENT_RENAMED:'Setor renomeado', DEPARTMENT_DEACTIVATED:'Setor desativado',
    POSITION_CREATED:'Cargo criado', POSITION_RENAMED:'Cargo renomeado', POSITION_DEACTIVATED:'Cargo desativado',
    DOCUMENT_PUBLISHED:'Documento publicado', DOCUMENT_DEACTIVATED:'Documento desativado',
    ANNOUNCEMENT_PUBLISHED:'Comunicado publicado', ANNOUNCEMENT_DEACTIVATED:'Comunicado desativado'
  };

  constructor() { this.load(); }

  load(append=false):void {
    if(this.busy()) return;
    const before=append ? this.entries().at(-1)?.id : undefined;
    this.busy.set(true);
    this.error.set('');
    this.http.get<Entry[]>('/api/admin/audit',{params:before ? {before} : {}})
      .pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
        next: rows=>{
          this.entries.update(previous=>append ? [...previous,...rows] : rows);
          this.more.set(rows.length===50);
          this.busy.set(false);
        },
        error: error=>{this.error.set(apiError(error));this.busy.set(false);}
      });
  }
}
