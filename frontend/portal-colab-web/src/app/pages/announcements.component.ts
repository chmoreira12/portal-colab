import { Component, DestroyRef, inject, signal } from '@angular/core';
import { ReactiveFormsModule, FormBuilder, Validators } from '@angular/forms';
import { DatePipe } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { AuthService } from '../core/auth.service';
import { AnnouncementApi, Announcement } from '../core/announcement-api.service';
import { apiError } from '../core/api-error';

@Component({
  imports:[ReactiveFormsModule,DatePipe],
  template:`
    <h1>Comunicados</h1>
    @if(isAdmin) {
      <section class="panel">
        <h2>Novo comunicado</h2>
        <form [formGroup]="form" (ngSubmit)="publish()">
          <div class="field-grid">
            <label class="field">Título<input formControlName="title" maxlength="150" [readOnly]="busy()" required /></label>
          </div>
          <label class="field">Mensagem<textarea formControlName="body" maxlength="4000" rows="5" [readOnly]="busy()" required></textarea></label>
          <p class="muted">Texto simples, visível a todos os profissionais ativos após a publicação.</p>
          <button class="primary" type="submit" [disabled]="busy() || form.invalid">Publicar</button>
        </form>
      </section>
    }
    <section class="panel">
      <div class="toolbar"><h2>{{isAdmin ? 'Comunicados cadastrados' : 'Comunicados publicados'}}</h2><button class="secondary" (click)="load()" [disabled]="busy()">Atualizar</button></div>
      @if(error()) { <p class="error" role="alert">{{error()}}</p> }
      @if(message()) { <p class="success" role="status">{{message()}}</p> }
      @if(busy()) { <p role="status">Processando…</p> }
      @else if(!items().length && !error()) { <p>Nenhum comunicado disponível.</p> }
      @for(item of items();track item.id) {
        <article class="panel">
          <div class="toolbar">
            <h2>{{item.title}}</h2>
            @if(isAdmin) { <span class="muted">{{item.active ? 'Publicado' : 'Desativado'}}</span> }
          </div>
          <p class="muted">{{item.publishedAt | date:'dd/MM/yyyy HH:mm'}}</p>
          <p class="body">{{item.body}}</p>
          @if(isAdmin && item.active) {
            <button class="danger" (click)="deactivate(item)" [disabled]="busy()">Desativar</button>
          }
        </article>
      }
    </section>
  `,
  styles:[`.body { white-space:pre-wrap;overflow-wrap:anywhere; }`]
})
export class AnnouncementsComponent {
  private readonly api=inject(AnnouncementApi);
  private readonly destroyRef=inject(DestroyRef);
  readonly isAdmin=inject(AuthService).account()?.role==='ADMIN';
  readonly items=signal<Announcement[]>([]);
  readonly busy=signal(false);
  readonly error=signal('');
  readonly message=signal('');
  readonly form=inject(FormBuilder).nonNullable.group({
    title:['',[Validators.required,Validators.maxLength(150)]],
    body:['',[Validators.required,Validators.maxLength(4000)]]
  });
  constructor() { this.load(); }

  load():void {
    if(this.busy()) return;
    this.busy.set(true);this.error.set('');
    const source=this.isAdmin ? this.api.all() : this.api.published();
    source.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: items=>{this.items.set(items);this.busy.set(false);},
      error: error=>{this.items.set([]);this.error.set(apiError(error));this.busy.set(false);}
    });
  }
  publish():void {
    if(!this.isAdmin || this.busy() || this.form.invalid) return;
    const {title,body}=this.form.getRawValue();
    this.error.set('');this.message.set('');
    if(!title.trim() || !body.trim()) { this.error.set('Preencha o título e a mensagem.');return; }
    this.busy.set(true);
    this.api.publish(title.trim(),body.trim()).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: item=>{
        this.items.update(items=>[item,...items]);this.form.reset();
        this.message.set('Comunicado publicado.');this.busy.set(false);
      },
      error: error=>{this.error.set(apiError(error)+' Confira a lista antes de publicar novamente.');this.busy.set(false);}
    });
  }
  deactivate(item:Announcement):void {
    if(!this.isAdmin || this.busy() || !item.active || !window.confirm('Desativar este comunicado?')) return;
    this.busy.set(true);this.error.set('');this.message.set('');
    this.api.deactivate(item.id).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: updated=>{
        this.items.update(items=>items.map(existing=>existing.id===updated.id ? updated : existing));
        this.message.set('Comunicado desativado.');this.busy.set(false);
      },
      error: error=>{this.error.set(apiError(error));this.busy.set(false);}
    });
  }
}
