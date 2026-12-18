import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { CatalogApi, CatalogItem, CatalogKind } from '../core/catalog-api.service';
import { apiError } from '../core/api-error';

@Component({
  imports:[ReactiveFormsModule],
  template:`
    <h1>{{kind === 'departments' ? 'Setores' : 'Cargos'}}</h1>
    <section class="panel">
      <h2>{{editing() ? 'Renomear registro' : 'Novo registro'}}</h2>
      <form (submit)="$event.preventDefault(); save()">
        <div class="field-grid">
          <label class="field">Nome<input [formControl]="name" maxlength="120" required /></label>
        </div>
        <div class="actions">
          <button class="primary" type="submit" [disabled]="busy() || name.invalid">{{editing() ? 'Salvar alteração' : 'Cadastrar'}}</button>
          @if (editing()) { <button class="secondary" type="button" (click)="cancel()" [disabled]="busy()">Cancelar</button> }
        </div>
      </form>
      @if (error()) { <p class="error" role="alert">{{error()}}</p> }
      @if (message()) { <p class="success" role="status">{{message()}}</p> }
    </section>
    <section class="panel">
      <div class="toolbar"><h2>Registros</h2><button class="secondary" (click)="load()" [disabled]="busy()">Atualizar</button></div>
      @if (busy()) { <p role="status">Processando…</p> }
      @if (!items().length && !busy() && !error()) { <p>Nenhum registro cadastrado.</p> }
      @if (items().length) {
        <div class="table-scroll"><table>
          <thead><tr><th>Nome</th><th>Situação</th><th>Ações</th></tr></thead>
          <tbody>@for (item of items(); track item.id) {
            <tr><td>{{item.name}}</td><td>{{item.active ? 'Ativo' : 'Inativo'}}</td>
              <td><div class="actions">
                <button class="secondary" (click)="edit(item)" [disabled]="busy()">Renomear</button>
                @if (item.active) { <button class="danger" (click)="deactivate(item)" [disabled]="busy()">Desativar</button> }
              </div></td></tr>
          }</tbody>
        </table></div>
      }
    </section>
  `
})
export class CatalogComponent {
  private readonly api = inject(CatalogApi);
  readonly kind = inject(ActivatedRoute).snapshot.data['kind'] as CatalogKind;
  readonly items = signal<CatalogItem[]>([]);
  readonly editing = signal<string|null>(null);
  readonly name = new FormControl('', {nonNullable:true, validators:[Validators.required, Validators.maxLength(120)]});
  readonly busy = signal(false);
  readonly error = signal('');
  readonly message = signal('');

  constructor() { this.load(); }
  load(): void {
    if (this.busy()) return;
    this.busy.set(true);
    this.error.set('');
    this.api.list(this.kind).subscribe({
      next: items => {this.items.set(items); this.busy.set(false);},
      error: error => {this.error.set(apiError(error)); this.busy.set(false);}
    });
  }
  edit(item: CatalogItem): void {
    this.editing.set(item.id);
    this.name.setValue(item.name);
    this.error.set('');
    this.message.set('');
  }
  cancel(): void { this.editing.set(null); this.name.reset(); }
  save(): void {
    const name = this.name.value.trim();
    if (this.busy() || this.name.invalid || !name) return;
    this.busy.set(true);
    this.error.set('');
    this.message.set('');
    const id = this.editing();
    const operation = id ? this.api.rename(this.kind, id, name) : this.api.create(this.kind, name);
    operation.subscribe({
      next: item => {this.upsert(item); this.cancel(); this.message.set('Registro salvo.'); this.busy.set(false);},
      error: error => {this.error.set(apiError(error, 'Já existe um registro com esse nome.')); this.busy.set(false);}
    });
  }
  deactivate(item: CatalogItem): void {
    if (this.busy() || !window.confirm('Desativar ' + item.name + '?')) return;
    this.busy.set(true);
    this.error.set('');
    this.message.set('');
    this.api.deactivate(this.kind, item.id).subscribe({
      next: updated => {this.upsert(updated); this.message.set('Registro desativado.'); this.busy.set(false);},
      error: error => {this.error.set(apiError(error, 'Não é possível desativar um registro com profissionais ativos vinculados.')); this.busy.set(false);}
    });
  }
  private upsert(item: CatalogItem): void {
    this.items.update(items => [...items.filter(existing => existing.id !== item.id), item].sort((a,b) => a.name.localeCompare(b.name, 'pt-BR')));
  }
}
