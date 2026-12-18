import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';

export interface PortalDocument {
  id:string;
  title:string;
  sizeBytes:number;
  publishedAt:string;
  deactivatedAt:string|null;
}

@Injectable({providedIn:'root'})
export class DocumentApi {
  private readonly http=inject(HttpClient);
  private readonly adminUrl='/api/admin/documents';
  published() { return this.http.get<PortalDocument[]>('/api/documents'); }
  all() { return this.http.get<PortalDocument[]>(this.adminUrl); }
  publish(title:string,file:File) {
    const form=new FormData();
    form.append('title',title);form.append('file',file);
    return this.http.post<PortalDocument>(this.adminUrl,form);
  }
  deactivate(id:string) { return this.http.put<PortalDocument>(this.adminUrl+'/'+id+'/deactivate',null); }
  download(id:string) { return this.http.get('/api/documents/'+id+'/download',{responseType:'blob'}); }
}
