import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';

export type ProfessionalRole = 'MANAGER' | 'COLLABORATOR';
export interface EmployeeProfile {
  id: string;
  email: string;
  fullName: string;
  cpf: string;
  registration: string;
  role: ProfessionalRole;
  departmentId: string;
  departmentName: string;
  positionId: string;
  positionName: string;
  provisioned: boolean;
  active: boolean;
}
export interface AdminSummary {
  activeEmployees:number;
  pendingEmployees:number;
  inactiveEmployees:number;
  activeDepartments:number;
  activePositions:number;
}
export interface TeamMember {
  id: string;
  fullName: string;
  email: string;
  positionName: string;
}

export interface RegistrationData {
  id: string;
  email: string;
  fullName: string;
  cpf: string;
  registration: string;
  role: ProfessionalRole;
  departmentId: string;
  positionId: string;
}
export interface CreateEmployee extends RegistrationData { password: string; }

@Injectable({providedIn:'root'})
export class EmployeeApi {
  private readonly http = inject(HttpClient);

  summary() { return this.http.get<AdminSummary>('/api/admin/employees/summary'); }
  list() { return this.http.get<EmployeeProfile[]>('/api/admin/employees'); }
  register(input: CreateEmployee) { return this.http.post<EmployeeProfile>('/api/admin/employees', input); }
  reassign(employee:EmployeeProfile, departmentId:string, positionId:string) {
    return this.http.put<EmployeeProfile>('/api/admin/employees/'+employee.id+'/assignment',{
      departmentId,positionId,previousDepartmentId:employee.departmentId,previousPositionId:employee.positionId
    });
  }
  deactivate(id: string) { return this.http.put<EmployeeProfile>('/api/admin/employees/' + id + '/deactivate', null); }

  me() { return this.http.get<EmployeeProfile>('/api/employees/me'); }
  team() { return this.http.get<TeamMember[]>('/api/employees/team'); }
}
