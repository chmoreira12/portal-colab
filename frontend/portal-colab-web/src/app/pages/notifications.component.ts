import { Component, DestroyRef, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NotificationApi, PortalNotification } from '../core/notification-api.service';
import { apiError } from '../core/api-error';

@Component({
  imports:[DatePipe,RouterLink],
  template:`
    <h1>Notificações</h1>
    <section class="panel">
      <div class="toolbar">
        <h2>{{api.unread() === null ? 'Mensagens' : api.unread() + ' não lida(s)'}}</h2>
        <button class="secondary" (click)="load()" [disabled]="busy()">Atualizar</button>
      </div>
      @if (busy()) { <p role="status">Processando…</p> }
      @if (error()) { <p class="error" role="alert">{{error()}}</p> }
      @if (!items().length && !busy() && !error()) { <p>Nenhuma notificação recebida.</p> }
      @for (item of items(); track item.eventId) {
        <section class="panel">
          <div class="toolbar">
            <h2>{{title(item.eventType)}}</h2>
            <span class="muted">{{item.readAt ? 'Lida' : 'Não lida'}}</span>
          </div>
          <p class="muted">{{item.occurredAt | date:'dd/MM/yyyy HH:mm'}}</p>
          <div class="actions">
            @if (item.eventType === 'REQUEST_CREATED') {
              <a routerLink="/received">Ver recebidos</a>
            } @else if (item.eventType === 'REQUEST_APPROVED' || item.eventType === 'REQUEST_REJECTED') {
              <a routerLink="/requests">Ver meu histórico</a>
            }
            @if (!item.readAt) {
              <button class="secondary" (click)="markRead(item)" [disabled]="busy()">Marcar como lida</button>
            }
          </div>
        </section>
      }
    </section>
  `
})
export class NotificationsComponent {
  readonly api=inject(NotificationApi);
  private readonly destroyRef=inject(DestroyRef);
  readonly items=signal<PortalNotification[]>([]);
  readonly busy=signal(false);
  readonly error=signal('');
  constructor() {this.load();}

  title(type:string):string {
    switch(type) {
      case 'REQUEST_CREATED':return 'Novo requerimento recebido';
      case 'REQUEST_APPROVED':return 'Seu requerimento foi aprovado';
      case 'REQUEST_REJECTED':return 'Seu requerimento foi rejeitado';
      default:return 'Nova notificação';
    }
  }
  load():void {
    if(this.busy()) return;
    this.busy.set(true);
    this.error.set('');
    this.api.list().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: items=>{this.items.set(items);this.busy.set(false);this.refreshCount();},
      error: error=>{this.error.set(apiError(error));this.busy.set(false);}
    });
  }
  markRead(item:PortalNotification):void {
    if(this.busy() || item.readAt) return;
    this.error.set('');
    this.busy.set(true);
    this.api.markRead(item.eventId).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: ()=>{this.busy.set(false);this.load();},
      error: error=>{this.error.set(apiError(error));this.busy.set(false);}
    });
  }
  private refreshCount():void {
    this.api.refreshCount().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      error:()=>this.api.clearCount()
    });
  }
}
