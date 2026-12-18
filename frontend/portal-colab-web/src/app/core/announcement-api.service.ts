import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';

export interface Announcement {
  id:string;
  title:string;
  body:string;
  publishedAt:string;
  active:boolean;
}

@Injectable({providedIn:'root'})
export class AnnouncementApi {
  private readonly http=inject(HttpClient);
  private readonly adminUrl='/api/admin/announcements';
  published() { return this.http.get<Announcement[]>('/api/announcements'); }
  all() { return this.http.get<Announcement[]>(this.adminUrl); }
  publish(title:string,body:string) { return this.http.post<Announcement>(this.adminUrl,{title,body}); }
  deactivate(id:string) { return this.http.put<Announcement>(this.adminUrl+'/'+id+'/deactivate',null); }
}
