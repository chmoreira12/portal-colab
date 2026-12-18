import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';

export type CatalogKind = 'departments' | 'positions';
export interface CatalogItem { id: string; name: string; active: boolean; }

@Injectable({providedIn:'root'})
export class CatalogApi {
  private readonly http = inject(HttpClient);
  private url(kind: CatalogKind): string { return '/api/admin/' + kind; }
  list(kind: CatalogKind) { return this.http.get<CatalogItem[]>(this.url(kind)); }
  create(kind: CatalogKind, name: string) { return this.http.post<CatalogItem>(this.url(kind), {name}); }
  rename(kind: CatalogKind, id: string, name: string) { return this.http.put<CatalogItem>(this.url(kind) + '/' + id, {name}); }
  deactivate(kind: CatalogKind, id: string) { return this.http.put<CatalogItem>(this.url(kind) + '/' + id + '/deactivate', null); }
}
