import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { CatalogApi, CatalogItem } from '../core/catalog-api.service';
import { EmployeeApi, EmployeeProfile, ProfessionalRole, RegistrationData } from '../core/employee-api.service';
import { apiError } from '../core/api-error';

@Component({
  imports:[ReactiveFormsModule],
  template:`
    <h1>Usuários</h1>
    <section class="panel">
      @if(editing(); as person) {
        <h2>Editar vínculo de {{person.fullName}}</h2>
        <form [formGroup]="assignment" (ngSubmit)="saveAssignment()">
          <fieldset class="field-grid" [disabled]="busy()">
            <label class="field">Setor<select formControlName="departmentId">
              @for(item of departments(); track item.id) { <option [value]="item.id">{{item.name}}</option> }
            </select></label>
            <label class="field">Cargo<select formControlName="positionId">
              @for(item of positions(); track item.id) { <option [value]="item.id">{{item.name}}</option> }
            </select></label>
          </fieldset>
          <p>Ao mudar de setor, o acesso aos requerimentos passa a seguir a equipe atual.</p>
          <div class="actions">
            <button class="primary" [disabled]="busy() || assignment.invalid">Salvar vínculo</button>
            <button class="secondary" type="button" [disabled]="busy()" (click)="cancelEdit()">Cancelar</button>
          </div>
        </form>
      } @else {
      <h2>{{attempt() ? 'Concluir cadastro' : 'Novo profissional'}}</h2>
      @if (attempt()) {
        <p class="muted">Os dados do cadastro foram fixados para repetir a operação com o mesmo identificador. Informe a senha temporária novamente se necessário.</p>
      }
      @if (!attempt() && (!departments().length || !positions().length) && !busy()) {
        <p>Cadastre um setor e um cargo ativos antes de cadastrar um profissional.</p>
      }
      <form [formGroup]="form" (ngSubmit)="save()">
        <fieldset class="field-grid" style="border:0;padding:0" [disabled]="busy() || !!attempt()">
          <label class="field">Nome completo<input formControlName="fullName" maxlength="150" required /></label>
          <label class="field">E-mail<input formControlName="email" type="email" maxlength="254" required /></label>
          <label class="field">CPF (11 dígitos)<input formControlName="cpf" inputmode="numeric" maxlength="11" required /></label>
          <label class="field">Matrícula<input formControlName="registration" maxlength="40" required /></label>
          <label class="field">Papel<select formControlName="role"><option value="COLLABORATOR">Colaborador</option><option value="MANAGER">Gerente</option></select></label>
          <label class="field">Setor<select formControlName="departmentId" required>
            <option value="">Selecione</option>
            @for (item of departmentItems(); track item.id) { <option [value]="item.id" [disabled]="!item.active">{{item.name}}</option> }
          </select></label>
          <label class="field">Cargo<select formControlName="positionId" required>
            <option value="">Selecione</option>
            @for (item of positionItems(); track item.id) { <option [value]="item.id" [disabled]="!item.active">{{item.name}}</option> }
          </select></label>
        </fieldset>
        <div class="field-grid">
          <label class="field">Senha temporária (mínimo 12 caracteres)<input type="password" autocomplete="new-password" formControlName="password" [readOnly]="busy()" minlength="12" maxlength="72" required /></label>
        </div>
        <div class="actions">
          <button class="primary" type="submit" [disabled]="busy() || form.invalid || (!attempt() && (!departments().length || !positions().length))">{{attempt() ? 'Repetir cadastro' : 'Cadastrar'}}</button>
          <button class="secondary" type="button" (click)="cancel()" [disabled]="busy()">Limpar</button>
        </div>
      </form>
      }
      @if (error()) { <p class="error" role="alert">{{error()}}</p> }
      @if (message()) { <p class="success" role="status">{{message()}}</p> }
    </section>
    <section class="panel">
      <div class="toolbar"><h2>Profissionais cadastrados</h2><button class="secondary" (click)="load()" [disabled]="busy() || !!editing()">Atualizar</button></div>
      @if (busy()) { <p role="status">Processando…</p> }
      @if (!employees().length && !busy() && !error()) { <p>Nenhum profissional cadastrado.</p> }
      @if (employees().length) {
        <div class="table-scroll"><table>
          <thead><tr><th>Profissional</th><th>Setor / Cargo</th><th>Papel</th><th>Situação</th><th>Ações</th></tr></thead>
          <tbody>@for (employee of employees(); track employee.id) {
            <tr>
              <td>{{employee.fullName}}<br><span class="muted">{{employee.email}} · {{employee.registration}}</span></td>
              <td>{{employee.departmentName}} / {{employee.positionName}}</td>
              <td>{{employee.role === 'MANAGER' ? 'Gerente' : 'Colaborador'}}</td>
              <td>{{!employee.active ? 'Inativo' : employee.provisioned ? 'Ativo' : 'Cadastro pendente'}}</td>
              <td>
                @if (employee.active && !employee.provisioned) {
                  <button class="secondary" (click)="resume(employee)" [disabled]="busy() || !!attempt() || !!editing()">Concluir cadastro</button>
                } @else if (employee.active) {
                  <button class="secondary" (click)="edit(employee)" [disabled]="busy() || !!editing() || !!attempt()">Editar vínculo</button>
                  <button class="danger" (click)="deactivate(employee)" [disabled]="busy() || !!editing()">Desativar</button>
                }
              </td>
            </tr>
          }</tbody>
        </table></div>
      }
    </section>
  `
})
export class EmployeesComponent {
  private readonly api = inject(EmployeeApi);
  private readonly catalogs = inject(CatalogApi);
  private readonly fb = inject(FormBuilder).nonNullable;
  readonly employees = signal<EmployeeProfile[]>([]);
  readonly departmentItems = signal<CatalogItem[]>([]);
  readonly positionItems = signal<CatalogItem[]>([]);
  readonly departments = computed(() => this.departmentItems().filter(item => item.active));
  readonly positions = computed(() => this.positionItems().filter(item => item.active));
  readonly attempt = signal<RegistrationData|null>(null);
  readonly busy = signal(false);
  readonly error = signal('');
  readonly message = signal('');
  readonly editing=signal<EmployeeProfile|null>(null);
  readonly assignment=this.fb.group({
    departmentId:['',Validators.required],
    positionId:['',Validators.required]
  });

  edit(person:EmployeeProfile):void {
    this.error.set('');
    this.message.set('');
    this.editing.set(person);
    this.assignment.reset({departmentId:person.departmentId,positionId:person.positionId});
    window.scrollTo({top:0});
  }

  cancelEdit():void {
    this.editing.set(null);
    this.error.set('');
  }

  saveAssignment():void {
    const person=this.editing();
    if(!person || this.busy() || this.assignment.invalid) return;
    const {departmentId,positionId}=this.assignment.getRawValue();
    this.busy.set(true);
    this.error.set('');
    this.api.reassign(person,departmentId,positionId).subscribe({
      next: updated=>{
        this.upsert(updated);
        this.cancelEdit();
        this.message.set('Vínculo salvo.');
        this.busy.set(false);
      },
      error: error=>{
        this.error.set(apiError(error,'Confira se o cadastro mudou ou se o setor já tem gerente. Cancele a edição e atualize a lista.'));
        this.busy.set(false);
      }
    });
  }

  readonly form = this.fb.group({
    fullName:['', [Validators.required, Validators.maxLength(150)]],
    email:['', [Validators.required, Validators.email, Validators.maxLength(254)]],
    cpf:['', [Validators.required, Validators.pattern(/^[0-9]{11}$/)]],
    registration:['', [Validators.required, Validators.maxLength(40)]],
    role:this.fb.control<ProfessionalRole>('COLLABORATOR'),
    departmentId:['', Validators.required],
    positionId:['', Validators.required],
    password:['', [Validators.required, Validators.minLength(12), Validators.maxLength(72)]]
  });

  constructor() { this.load(); }

  load(): void {
    if (this.busy()) return;
    this.busy.set(true);
    this.error.set('');
    forkJoin({
      employees:this.api.list(),
      departments:this.catalogs.list('departments'),
      positions:this.catalogs.list('positions')
    }).subscribe({
      next: result => {
        this.employees.set(result.employees);
        this.departmentItems.set(result.departments);
        this.positionItems.set(result.positions);
        this.busy.set(false);
      },
      error: error => {this.error.set(apiError(error)); this.busy.set(false);}
    });
  }

  save(): void {
    if (this.busy() || this.form.invalid) return;
    const value = this.form.getRawValue();
    if (!value.fullName.trim() || !value.registration.trim() || new TextEncoder().encode(value.password).length > 72) {
      this.error.set('Confira o nome, a matrícula e o limite de 72 bytes da senha.');
      return;
    }
    let data = this.attempt();
    if (!data) {
      if (!globalThis.crypto?.randomUUID) {
        this.error.set('Abra o portal por HTTPS ou localhost para realizar o cadastro.');
        return;
      }
      data = {
        id:crypto.randomUUID(), fullName:value.fullName.trim(), email:value.email.trim().toLowerCase(),
        cpf:value.cpf, registration:value.registration.trim(), role:value.role,
        departmentId:value.departmentId, positionId:value.positionId
      };
      this.attempt.set(data);
    }
    this.busy.set(true);
    this.error.set('');
    this.message.set('');
    this.api.register({...data, password:value.password}).subscribe({
      next: profile => {
        this.upsert(profile);
        this.attempt.set(null);
        this.form.reset();
        this.message.set('Cadastro confirmado.');
        this.busy.set(false);
      },
      error: error => {
        this.form.controls.password.reset();
        this.error.set(apiError(error, 'Conflito de e-mail, CPF, matrícula ou gerente já reservado. Confira a lista antes de tentar um novo cadastro.') +
          ' Para repetir esta operação, informe a senha temporária e preserve o identificador.');
        this.busy.set(false);
      }
    });
  }

  resume(employee: EmployeeProfile): void {
    if (this.busy() || this.attempt()) return;
    const {id, fullName, email, cpf, registration, role, departmentId, positionId} = employee;
    const data = {id, fullName, email, cpf, registration, role, departmentId, positionId};
    this.attempt.set(data);
    this.form.patchValue({...data, password:''});
    this.error.set('');
    this.message.set('');
  }

  cancel(): void {
    if (this.attempt() && !window.confirm('O cadastro pode estar reservado no servidor. Limpar o formulário e consultar a lista?')) return;
    this.attempt.set(null);
    this.form.reset();
    this.message.set('');
    this.load();
  }

  deactivate(employee: EmployeeProfile): void {
    if (this.busy() || !window.confirm('Desativar a conta de ' + employee.fullName + '?')) return;
    this.busy.set(true);
    this.error.set('');
    this.message.set('');
    this.api.deactivate(employee.id).subscribe({
      next: profile => {this.upsert(profile); this.message.set('Conta desativada.'); this.busy.set(false);},
      error: error => {this.error.set(apiError(error)); this.busy.set(false);}
    });
  }
  private upsert(profile: EmployeeProfile): void {
    this.employees.update(items => [...items.filter(item => item.id !== profile.id), profile].sort((a,b) => a.fullName.localeCompare(b.fullName,'pt-BR')));
  }
}
