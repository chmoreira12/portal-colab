import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { PortalRequest, RequestApi, requestTypes } from '../core/request-api.service';
import { Month, calendarDays, periodsForMonth, shiftMonth } from '../core/calendar';
import { apiError } from '../core/api-error';

function currentMonth():Month {
  const parts=new Intl.DateTimeFormat('en',{timeZone:'America/Sao_Paulo',year:'numeric',month:'numeric'}).formatToParts(new Date());
  return {year:Number(parts.find(part=>part.type==='year')?.value),month:Number(parts.find(part=>part.type==='month')?.value)};
}

@Component({
  imports:[DatePipe,RouterLink],
  template:`
    <h1>Calendário</h1>
    <section class="panel">
      <div class="toolbar">
        <div><h2>{{monthLabel()}}</h2><p class="muted">Meus períodos aprovados de férias e licenças</p></div>
        <div class="actions">
          <button class="secondary" (click)="navigate(-1)" aria-label="Mês anterior">Anterior</button>
          <button class="secondary" (click)="today()">Hoje</button>
          <button class="secondary" (click)="navigate(1)" aria-label="Próximo mês">Próximo</button>
          <button class="secondary" (click)="load()" [disabled]="loading()">Atualizar</button>
        </div>
      </div>
      @if(loading()) { <p role="status">Carregando períodos…</p> }
      @else if(error()) { <p class="error" role="alert">{{error()}}</p> }
      @else {
        <div class="table-scroll">
          <div class="calendar" role="group" [attr.aria-label]="monthLabel()">
            @for(weekday of weekdays; track $index) { <div class="weekday">{{weekday}}</div> }
            @for(day of days(); track $index) {
              @if(day) {
                <div class="day" [class.has-period]="day.periods.length>0">
                  <strong>{{day.day}}</strong>
                  @for(period of day.periods; track period.key) {
                    <span class="period">{{types[period.type]}}</span>
                  }
                </div>
              } @else { <div class="day empty" aria-hidden="true"></div> }
            }
          </div>
        </div>
        <h2 class="period-heading">Períodos do mês</h2>
        @if(!periods().length) { <p>Nenhum período aprovado neste mês.</p> }
        @else {
          <ul>@for(period of periods();track period.key) {
            <li>{{types[period.type]}} — {{period.startDate | date:'dd/MM/yyyy'}} a {{period.endDate | date:'dd/MM/yyyy'}}</li>
          }</ul>
        }
        <a routerLink="/requests">Ver histórico de requerimentos</a>
      }
    </section>
  `,
  styles:[`
    .calendar { display:grid;grid-template-columns:repeat(7,minmax(86px,1fr));min-width:602px;border:1px solid #dde4eb;border-radius:8px;overflow:hidden; }
    .weekday { padding:10px;text-align:center;background:#eaf1f7;font-weight:600; }
    .day { min-height:90px;padding:8px;border-right:1px solid #dde4eb;border-top:1px solid #dde4eb;overflow-wrap:anywhere; }
    .day.empty { background:#f4f6fa; } .day.has-period { background:#edf7f3; }
    .period { display:block;font-size:12px;color:#17673c;margin-top:4px; }
    @media(max-width:760px) {
      .calendar { min-width:0;grid-template-columns:repeat(7,minmax(0,1fr)); }
      .weekday,.day { padding:6px 0;text-align:center;font-size:12px; }
      .day { min-height:44px; }
      .day.has-period { background:#cbefdf;color:#135636; }
      .period { font-size:0;margin:0; }
      .period::before { content:'';display:inline-block;background:#17673c;width:6px;height:6px;border-radius:50%; }
    }
    .period-heading { margin-top:24px; }
  `]
})
export class CalendarComponent {
  private readonly api=inject(RequestApi);
  private readonly destroyRef=inject(DestroyRef);
  readonly types=requestTypes;
  readonly weekdays=['Dom','Seg','Ter','Qua','Qui','Sex','Sáb'];
  readonly month=signal(currentMonth());
  readonly requests=signal<PortalRequest[]>([]);
  readonly periods=computed(()=>periodsForMonth(this.requests(),this.month()));
  readonly days=computed(()=>calendarDays(this.month(),this.periods()));
  readonly monthLabel=computed(()=>new Intl.DateTimeFormat('pt-BR',{timeZone:'UTC',month:'long',year:'numeric'})
    .format(new Date(Date.UTC(this.month().year,this.month().month-1,1))));
  readonly loading=signal(false);
  readonly error=signal('');
  constructor() { this.load(); }
  navigate(offset:number):void { this.month.update(month=>shiftMonth(month,offset)); }
  today():void { this.month.set(currentMonth()); }
  load():void {
    if(this.loading()) return;
    this.loading.set(true);this.error.set('');
    this.api.mine().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: requests=>{this.requests.set(requests);this.loading.set(false);},
      error: error=>{this.requests.set([]);this.error.set(apiError(error));this.loading.set(false);}
    });
  }
}
