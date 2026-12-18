import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { tap } from 'rxjs';

export interface PortalNotification {
  eventId:string;
  requestId:string;
  eventType:string;
  occurredAt:string;
  readAt:string|null;
}

@Injectable({providedIn:'root'})
export class NotificationApi {
  private readonly http=inject(HttpClient);
  private readonly url='/api/notifications';
  private readonly count=signal<number|null>(null);
  readonly unread=this.count.asReadonly();

  list() { return this.http.get<PortalNotification[]>(this.url); }
  refreshCount() {
    return this.http.get<{count:number}>(this.url+'/unread-count').pipe(tap(result=>this.count.set(result.count)));
  }
  markRead(eventId:string) { return this.http.put<void>(this.url+'/'+eventId+'/read',null); }
  clearCount():void { this.count.set(null); }
}
