import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RequestApi, RequestCount, requestTypes } from '../core/request-api.service';
import { byType, totals } from '../core/request-summary';
import { apiError } from '../core/api-error';

@Component({
  template:`
    <h1>Relatórios gerenciais</h1>
    <section class="panel">
      <div class="toolbar"><h2>Requerimentos da equipe atual</h2><button class="secondary" (click)="load()" [disabled]="loading()">Atualizar</button></div>
      <p class="muted">Histórico completo dos colaboradores atualmente vinculados ao seu setor, agregado por tipo e situação.</p>
      @if(loading()) { <p role="status">Carregando relatório…</p> }
      @else if(error()) { <p class="error" role="alert">{{error()}}</p> }
      @else {
        <div class="table-scroll"><table>
          <thead><tr><th>Tipo</th><th>Pendentes</th><th>Aprovados</th><th>Rejeitados</th><th>Total</th></tr></thead>
          <tbody>
            @for(row of rows(); track row.type) {
              <tr><td>{{types[row.type]}}</td><td>{{row.counts.submitted}}</td><td>{{row.counts.approved}}</td><td>{{row.counts.rejected}}</td><td>{{row.counts.total}}</td></tr>
            }
          </tbody>
          <tfoot><tr><th>Total</th><th>{{total().submitted}}</th><th>{{total().approved}}</th><th>{{total().rejected}}</th><th>{{total().total}}</th></tr></tfoot>
        </table></div>
      }
    </section>
  `
})
export class ReportsComponent {
  private readonly api=inject(RequestApi);
  private readonly destroyRef=inject(DestroyRef);
  readonly types=requestTypes;
  readonly counts=signal<RequestCount[]>([]);
  readonly rows=computed(()=>byType(this.counts()));
  readonly total=computed(()=>totals(this.counts()));
  readonly loading=signal(false);
  readonly error=signal('');
  constructor() {this.load();}

  load():void {
    if(this.loading()) return;
    this.loading.set(true);this.error.set('');
    this.api.receivedSummary().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: counts=>{this.counts.set(counts);this.loading.set(false);},
      error: error=>{this.counts.set([]);this.error.set(apiError(error));this.loading.set(false);this.api.clearPending();}
    });
  }
}
