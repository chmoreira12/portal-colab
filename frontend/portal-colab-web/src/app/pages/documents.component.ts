import { Component, DestroyRef, inject, signal } from '@angular/core';
import { ReactiveFormsModule, FormControl, Validators } from '@angular/forms';
import { DatePipe, DecimalPipe } from '@angular/common';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { AuthService } from '../core/auth.service';
import { DocumentApi, PortalDocument } from '../core/document-api.service';
import { apiError } from '../core/api-error';

const MAX_BYTES=5*1024*1024;

@Component({
  imports:[ReactiveFormsModule,DatePipe,DecimalPipe],
  template:`
    <h1>Documentos</h1>
    @if(isAdmin) {
      <section class="panel">
        <h2>Publicar documento</h2>
        <form (submit)="$event.preventDefault(); publish()">
          <div class="field-grid">
            <label class="field">Título<input [formControl]="title" maxlength="150" [readOnly]="busy()" required /></label>
            <label class="field">Arquivo PDF (até 5 MB)<input type="file" accept=".pdf,application/pdf" (change)="selectFile($event)" [disabled]="busy()" /></label>
          </div>
          @if(file(); as selected) { <p class="muted">{{selected.name}} · {{selected.size/1024 | number:'1.0-0'}} KB</p> }
          <div class="actions">
            <button class="primary" type="submit" [disabled]="busy() || title.invalid || !file()">Publicar</button>
            @if(file()) { <button class="secondary" type="button" (click)="clearFile()" [disabled]="busy()">Remover seleção</button> }
          </div>
        </form>
      </section>
    }
    <section class="panel">
      <div class="toolbar"><h2>{{isAdmin ? 'Documentos cadastrados' : 'Documentos disponíveis'}}</h2><button class="secondary" (click)="load()" [disabled]="busy()">Atualizar</button></div>
      @if(error()) { <p class="error" role="alert">{{error()}}</p> }
      @if(message()) { <p class="success" role="status">{{message()}}</p> }
      @if(busy()) { <p role="status">Processando…</p> }
      @else if(!items().length && !error()) { <p>Nenhum documento disponível.</p> }
      @if(items().length) {
        <div class="table-scroll"><table>
          <thead><tr><th>Título</th><th>Tamanho</th><th>Publicado em</th>@if(isAdmin) { <th>Situação</th> }<th>Ações</th></tr></thead>
          <tbody>@for(item of items();track item.id) {
            <tr>
              <td>{{item.title}}</td><td>{{item.sizeBytes/1024 | number:'1.0-0'}} KB</td>
              <td>{{item.publishedAt | date:'dd/MM/yyyy HH:mm'}}</td>
              @if(isAdmin) {<td>{{item.deactivatedAt ? 'Desativado' : 'Publicado'}}</td>}
              <td><div class="actions">
                <button class="secondary" (click)="download(item)" [disabled]="busy()">Baixar PDF</button>
                @if(isAdmin && !item.deactivatedAt) {
                  <button class="danger" (click)="deactivate(item)" [disabled]="busy()">Desativar</button>
                }
              </div></td>
            </tr>
          }</tbody>
        </table></div>
      }
    </section>
  `
})
export class DocumentsComponent {
  private readonly api=inject(DocumentApi);
  private readonly destroyRef=inject(DestroyRef);
  readonly isAdmin=inject(AuthService).account()?.role==='ADMIN';
  readonly title=new FormControl('',{nonNullable:true,validators:[Validators.required,Validators.maxLength(150)]});
  readonly file=signal<File|null>(null);
  readonly items=signal<PortalDocument[]>([]);
  readonly busy=signal(false);
  readonly error=signal('');
  readonly message=signal('');
  constructor() { this.load(); }

  selectFile(event:Event):void {
    const input=event.target as HTMLInputElement;
    const file=input.files?.[0] ?? null;
    input.value='';
    this.file.set(null);this.error.set('');this.message.set('');
    if(!file) return;
    if(!file.name.toLowerCase().endsWith('.pdf') || file.size===0 || file.size>MAX_BYTES) {
      this.error.set('Selecione um arquivo PDF de até 5 MB.');return;
    }
    this.file.set(file);
  }
  clearFile():void { this.file.set(null); }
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
    const file=this.file(), title=this.title.value.trim();
    if(!this.isAdmin || this.busy() || this.title.invalid || !file || !title) {
      if(!title) this.error.set('Informe um título.');return;
    }
    this.busy.set(true);this.error.set('');this.message.set('');
    this.api.publish(title,file).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: item=>{
        this.items.update(items=>[item,...items]);this.title.reset();this.clearFile();
        this.message.set('Documento publicado.');this.busy.set(false);
      },
      error: error=>{this.error.set(apiError(error)+' Confira a lista antes de publicar novamente.');this.busy.set(false);}
    });
  }
  deactivate(item:PortalDocument):void {
    if(!this.isAdmin || this.busy() || item.deactivatedAt || !window.confirm('Desativar este documento?')) return;
    this.busy.set(true);this.error.set('');this.message.set('');
    this.api.deactivate(item.id).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: updated=>{
        this.items.update(items=>items.map(existing=>existing.id===updated.id ? updated : existing));
        this.message.set('Documento desativado.');this.busy.set(false);
      },
      error: error=>{this.error.set(apiError(error));this.busy.set(false);}
    });
  }
  download(item:PortalDocument):void {
    if(this.busy()) return;
    this.busy.set(true);this.error.set('');this.message.set('');
    this.api.download(item.id).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: content=>{
        const url=URL.createObjectURL(content);
        const link=document.createElement('a');
        link.href=url;link.download='document-'+item.id+'.pdf';
        document.body.appendChild(link);link.click();link.remove();
        setTimeout(()=>URL.revokeObjectURL(url),1000);
        this.busy.set(false);
      },
      error: error=>{this.error.set(apiError(error));this.busy.set(false);}
    });
  }
}
