import { Component, DestroyRef, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { forkJoin, of } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { AdminSummary, EmployeeApi } from '../core/employee-api.service';
import { RequestApi } from '../core/request-api.service';
import { NotificationApi } from '../core/notification-api.service';
import { Counts, totals } from '../core/request-summary';
import { apiError } from '../core/api-error';

@Component({
  imports:[RouterLink],
  template:`
    <div class="toolbar">
      <h1>Início</h1>
      <button class="secondary" (click)="load()" [disabled]="loading()">Atualizar</button>
    </div>
    @if (loading()) { <p role="status">Carregando indicadores…</p> }
    @if (error()) { <p class="error" role="alert">{{error()}}</p> }
    @if (admin(); as data) {
      <section class="panel">
        <h2>Visão administrativa</h2>
        <div class="metrics">
          <a routerLink="/users"><span>Profissionais ativos</span><strong>{{data.activeEmployees}}</strong></a>
          <a routerLink="/users"><span>Cadastros pendentes</span><strong>{{data.pendingEmployees}}</strong></a>
          <a routerLink="/users"><span>Profissionais inativos</span><strong>{{data.inactiveEmployees}}</strong></a>
          <a routerLink="/departments"><span>Setores ativos</span><strong>{{data.activeDepartments}}</strong></a>
          <a routerLink="/positions"><span>Cargos ativos</span><strong>{{data.activePositions}}</strong></a>
        </div>
      </section>
    }
    @if (personal(); as data) {
      <section class="panel">
        <div class="toolbar"><h2>Meus requerimentos</h2><a routerLink="/requests">Ver histórico</a></div>
        <div class="metrics">
          <a class="pending" routerLink="/requests"><span>Pendentes</span><strong>{{data.submitted}}</strong></a>
          <a class="approved" routerLink="/requests"><span>Aprovados</span><strong>{{data.approved}}</strong></a>
          <a class="rejected" routerLink="/requests"><span>Rejeitados</span><strong>{{data.rejected}}</strong></a>
        </div>
      </section>
    }
    @if (received(); as data) {
      <section class="panel">
        <div class="toolbar"><h2>{{auth.account()?.role==='ADMIN' ? 'Requerimentos de gerentes' : 'Requerimentos da equipe'}}</h2><a routerLink="/received">Ver recebidos</a></div>
        <div class="metrics">
          <a class="pending" routerLink="/received" [queryParams]="{status:'SUBMITTED'}"><span>Pendentes</span><strong>{{data.submitted}}</strong></a>
          <a class="approved" routerLink="/received" [queryParams]="{status:'APPROVED'}"><span>Aprovados</span><strong>{{data.approved}}</strong></a>
          <a class="rejected" routerLink="/received" [queryParams]="{status:'REJECTED'}"><span>Rejeitados</span><strong>{{data.rejected}}</strong></a>
        </div>
      </section>
    }
    <section class="panel">
      <h2>Notificações</h2>
      <a routerLink="/notifications">Ver notificações não lidas ({{notifications.unread() ?? '—'}})</a>
    </section>
  `,
  styles:[`
    .metrics { display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,160px),1fr));gap:12px; }
    .metrics a { display:grid;gap:8px;border:1px solid #dde4eb;border-radius:8px;padding:16px;text-decoration:none;color:inherit; }
    .metrics a { background:#f6f9fc;border-top:3px solid #6896b7; }
    .metrics a.pending { border-top-color:#c78c2e; }
    .metrics a.approved { border-top-color:#25826b; }
    .metrics a.rejected { border-top-color:#bd5961; }
    @media(max-width:600px) {
      .metrics { grid-template-columns:1fr;gap:8px; }
      .metrics a { display:flex;align-items:center;justify-content:space-between;padding:10px 14px; }
      .metrics a strong { font-size:22px; }
    }
    .metrics a:hover { border-color:#245c88; }
    .metrics span { color:#4c6077;font-size:14px; }
    .metrics strong { font-size:28px;color:#102b48; }
  `]
})
export class HomeComponent {
  readonly auth=inject(AuthService);
  readonly notifications=inject(NotificationApi);
  private readonly requests=inject(RequestApi);
  private readonly employees=inject(EmployeeApi);
  private readonly destroyRef=inject(DestroyRef);
  readonly admin=signal<AdminSummary|null>(null);
  readonly personal=signal<Counts|null>(null);
  readonly received=signal<Counts|null>(null);
  readonly loading=signal(false);
  readonly error=signal('');
  constructor() { this.load(); }

  load():void {
    if(this.loading()) return;
    const role=this.auth.account()?.role;
    this.loading.set(true);
    this.error.set('');
    this.admin.set(null);this.personal.set(null);this.received.set(null);
    forkJoin({
      admin:role==='ADMIN' ? this.employees.summary() : of(null),
      personal:role==='MANAGER' || role==='COLLABORATOR' ? this.requests.mineSummary() : of(null),
      received:role==='MANAGER' || role==='ADMIN' ? this.requests.receivedSummary() : of(null)
    }).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: result=>{
        this.admin.set(result.admin);
        this.personal.set(result.personal===null ? null : totals(result.personal));
        this.received.set(result.received===null ? null : totals(result.received));
        this.loading.set(false);
      },
      error: error=>{this.error.set(apiError(error));this.loading.set(false);}
    });
    this.notifications.refreshCount().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({error:()=>this.notifications.clearCount()});
  }
}
