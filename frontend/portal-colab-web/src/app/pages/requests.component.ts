import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { CreateRequest, PortalRequest, RequestApi, RequestType } from '../core/request-api.service';
import { RequestDetailsComponent } from './request-details.component';
import { apiError } from '../core/api-error';

const splits = {'30':[30], '20+10':[20,10], '15+15':[15,15], '10+10+10':[10,10,10]} as const;
type Split = keyof typeof splits;

function inclusiveEnd(start:string, days:number):string {
  const date = new Date(start+'T00:00:00Z');
  date.setUTCDate(date.getUTCDate()+days-1);
  return date.toISOString().slice(0,10);
}

@Component({
  imports:[ReactiveFormsModule,RequestDetailsComponent],
  template:`
    <h1>Requerimentos</h1>
    <section class="panel">
      <h2>Novo requerimento</h2>
      <form [formGroup]="form" (ngSubmit)="submit()">
        <fieldset [disabled]="busy()" style="border:0;padding:0;margin:0">
          <label class="field">Tipo<select formControlName="type">
            <option value="VACATION">Férias</option>
            <option value="PATERNITY_LEAVE">Licença-paternidade</option>
            <option value="MATERNITY_LEAVE">Licença-maternidade</option>
            <option value="HEALTH_LEAVE">Licença de saúde</option>
          </select></label>
          @if (form.controls.type.value === 'VACATION') {
            <div class="field-grid">
              <label class="field">Divisão dos 30 dias<select formControlName="split">
                <option value="30">30 dias</option><option value="20+10">20 + 10 dias</option>
                <option value="15+15">15 + 15 dias</option><option value="10+10+10">10 + 10 + 10 dias</option>
              </select></label>
            </div>
            <div class="field-grid">
              @for (days of lengths; track $index) {
                <label class="field">Início do período {{$index+1}} ({{days}} dias)<input type="date" [formControl]="form.controls.starts.at($index)" required /></label>
              }
            </div>
            <p class="muted">Os períodos devem começar em datas futuras e não podem se sobrepor.</p>
          } @else {
            <div class="field-grid">
              <label class="field">Início<input type="date" formControlName="startDate" required /></label>
              <label class="field">Término<input type="date" formControlName="endDate" required /></label>
            </div>
            <label class="field">Justificativa<textarea formControlName="justification" maxlength="500" rows="3" required></textarea></label>
            <p class="muted">Use uma justificativa simples, sem diagnósticos ou documentos de saúde.</p>
          }
        </fieldset>
        <button class="primary" type="submit" [disabled]="busy()">Enviar requerimento</button>
      </form>
      @if (error()) { <p class="error" role="alert">{{error()}}</p> }
      @if (message()) { <p class="success" role="status">{{message()}}</p> }
    </section>
    <section class="panel">
      <div class="toolbar"><h2>Meu histórico</h2><button class="secondary" (click)="load()" [disabled]="busy()">Atualizar</button></div>
      @if (busy()) { <p role="status">Processando…</p> }
      @else if (!requests().length && !error()) { <p>Nenhum requerimento enviado.</p> }
      @for (item of requests(); track item.id) {
        <section class="panel"><app-request-details [request]="item" /></section>
      }
    </section>
  `
})
export class RequestsComponent {
  private readonly api=inject(RequestApi);
  private readonly fb=inject(FormBuilder).nonNullable;
  readonly requests=signal<PortalRequest[]>([]);
  readonly busy=signal(false);
  readonly error=signal('');
  readonly message=signal('');
  readonly form=this.fb.group({
    type:this.fb.control<RequestType>('VACATION'),
    split:this.fb.control<Split>('30'),
    starts:this.fb.array([this.fb.control(''),this.fb.control(''),this.fb.control('')]),
    startDate:'', endDate:'', justification:''
  });
  get lengths():readonly number[] { return splits[this.form.controls.split.value]; }

  constructor() { this.load(); }

  load():void {
    if (this.busy()) return;
    this.busy.set(true);
    this.error.set('');
    this.api.mine().subscribe({
      next: requests => {this.requests.set(requests);this.busy.set(false);},
      error: error => {this.error.set(apiError(error));this.busy.set(false);}
    });
  }

  submit():void {
    if (this.busy()) return;
    this.error.set('');
    this.message.set('');
    const value=this.form.getRawValue();
    let input:CreateRequest;
    if (value.type==='VACATION') {
      const periods=this.lengths.map((days,index)=>({startDate:value.starts[index],days}));
      const today=new Intl.DateTimeFormat('sv-SE',{timeZone:'America/Sao_Paulo',year:'numeric',month:'2-digit',day:'2-digit'}).format(new Date());
      if (periods.some(period=>!period.startDate || period.startDate<=today)) {
        this.error.set('Informe datas futuras para todos os períodos.');return;
      }
      const sorted=[...periods].sort((a,b)=>a.startDate.localeCompare(b.startDate));
      if (sorted.some((period,index)=>index>0 && period.startDate<=inclusiveEnd(sorted[index-1].startDate,sorted[index-1].days))) {
        this.error.set('Os períodos de férias não podem se sobrepor.');return;
      }
      input={type:'VACATION',vacationPeriods:periods};
    } else {
      if (!value.startDate || !value.endDate || value.endDate<value.startDate || !value.justification.trim() || value.justification.length>500) {
        this.error.set('Informe um intervalo válido e uma justificativa de até 500 caracteres.');return;
      }
      input={type:value.type,startDate:value.startDate,endDate:value.endDate,justification:value.justification.trim()};
    }
    this.busy.set(true);
    this.api.submit(input).subscribe({
      next: item => {
        this.requests.update(items=>[item,...items]);
        this.form.reset();this.message.set('Requerimento enviado.');this.busy.set(false);
      },
      error: error => {
        this.error.set(apiError(error,'Não foi possível enviar: confira se existe um gerente ativo no seu setor.')+
          ' Confira o histórico antes de reenviar.');
        this.busy.set(false);
      }
    });
  }
}
