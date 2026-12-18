import { ActivatedRoute } from '@angular/router';
import { Component, DestroyRef, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Observable } from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { AuthService } from '../core/auth.service';
import { EmployeeApi, TeamMember } from '../core/employee-api.service';
import { PortalRequest, RequestApi, RequestStatus, ReviewDecision } from '../core/request-api.service';
import { RequestDetailsComponent } from './request-details.component';
import { apiError } from '../core/api-error';

@Component({
  imports:[ReactiveFormsModule,RequestDetailsComponent],
  template:`
    <h1>Requerimentos recebidos</h1>
    <section class="panel">
      <div class="toolbar">
        <label class="field">Situação<select [formControl]="statusControl" [attr.disabled]="busy() ? '' : null">
          <option value="SUBMITTED">Pendentes</option><option value="APPROVED">Aprovados</option><option value="REJECTED">Rejeitados</option>
        </select></label>
        <button class="secondary" (click)="load()" [disabled]="busy()">Atualizar</button>
      </div>
      @if (error()) { <p class="error" role="alert">{{error()}}</p> }
      @if (message()) { <p class="success" role="status">{{message()}}</p> }
      @if (busy()) { <p role="status">Processando…</p> }
      @if (!items().length && !busy() && !error()) { <p>Nenhum requerimento nesta situação.</p> }
      @for (item of items(); track item.id) {
        <section class="panel">
          <h2>Solicitante: {{names()[item.employeeId] || item.employeeId}}</h2>
          <app-request-details [request]="item" />
          @if (item.status === 'SUBMITTED') {
            @if (selected() === item.id) {
              <form [formGroup]="reviewForm" (ngSubmit)="decide(item.id)">
                <fieldset class="field-grid" [disabled]="busy()" style="border:0;padding:0">
                  <label class="field">Decisão<select formControlName="decision">
                    <option value="">Selecione</option><option value="APPROVED">Aprovar</option><option value="REJECTED">Rejeitar</option>
                  </select></label>
                  <label class="field">Parecer<textarea formControlName="opinion" rows="3" maxlength="500" required></textarea></label>
                </fieldset>
                <div class="actions">
                  <button type="submit" class="primary" [disabled]="busy() || reviewForm.invalid">Confirmar decisão</button>
                  <button type="button" class="secondary" (click)="cancel()" [disabled]="busy()">Cancelar</button>
                </div>
              </form>
            } @else {
              <button class="primary" (click)="select(item.id)" [disabled]="busy()">Analisar</button>
            }
          }
        </section>
      }
    </section>
  `
})
export class ReceivedRequestsComponent {
  private readonly api=inject(RequestApi);
  private readonly destroyRef=inject(DestroyRef);
  private readonly employeeApi=inject(EmployeeApi);
  private readonly auth=inject(AuthService);
  private readonly fb=inject(FormBuilder).nonNullable;
  readonly items=signal<PortalRequest[]>([]);
  readonly names=signal<Record<string,string>>({});
  readonly busy=signal(false);
  readonly selected=signal<string|null>(null);
  readonly error=signal('');
  readonly message=signal('');
  readonly statusControl=this.fb.control<RequestStatus>('SUBMITTED');
  readonly reviewForm=this.fb.group({
    decision:this.fb.control<ReviewDecision|''>('',Validators.required),
    opinion:['',[Validators.required,Validators.maxLength(500)]]
  });
  constructor() {
    const initial=inject(ActivatedRoute).snapshot.queryParamMap.get('status');
    if(initial==='APPROVED' || initial==='REJECTED') this.statusControl.setValue(initial);
    this.statusControl.valueChanges.pipe(takeUntilDestroyed()).subscribe(()=>{this.message.set('');this.load();});
    this.load();
    this.loadNames();
  }
  private loadNames():void {
    const role=this.auth.account()?.role;
    const source:Observable<readonly TeamMember[]>=role==='ADMIN' ? this.employeeApi.list() : this.employeeApi.team();
    source.subscribe({
      next: employees=>this.names.set(Object.fromEntries(employees.map(person=>[person.id,person.fullName]))),
      error: ()=>this.names.set({})
    });
  }
  load():void {
    if(this.busy()) return;
    this.items.set([]);
    this.cancel();
    this.error.set('');
    this.busy.set(true);
    this.api.received(this.statusControl.value).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: items=>{this.items.set(items);this.busy.set(false);this.refreshPending();},
      error: error=>{this.error.set(apiError(error));this.busy.set(false);}
    });
  }
  private refreshPending():void {
    this.api.receivedSummary().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({error:()=>this.api.clearPending()});
  }
  select(id:string):void {
    this.selected.set(id);
    this.reviewForm.reset();
    this.error.set('');
    this.message.set('');
  }
  cancel():void {this.selected.set(null);this.reviewForm.reset();}
  decide(id:string):void {
    if(this.busy() || this.reviewForm.invalid || this.selected()!==id) return;
    const {decision,opinion}=this.reviewForm.getRawValue();
    if(!decision || !opinion.trim()) {
      this.error.set('Informe a decisão e um parecer não vazio.');
      return;
    }
    if(!window.confirm('Confirmar a decisão? Ela não poderá ser alterada.')) return;
    this.busy.set(true);
    this.error.set('');
    this.message.set('');
    this.api.review(id,decision,opinion.trim()).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: ()=>{
        this.items.update(items=>items.filter(item=>item.id!==id));
        this.cancel();
        this.message.set('Decisão registrada.');
        this.refreshPending();
        this.busy.set(false);
      },
      error: error=>{
        this.error.set(apiError(error,'Este requerimento já pode ter sido analisado. Atualize a lista.')+' Confira a situação antes de tentar novamente.');
        this.busy.set(false);
      }
    });
  }
}
