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
export interface TeamMember {
  id: string;
  fullName: string;
  email: string;
  positionName: string;
}

@Injectable({providedIn:'root'})
export class EmployeeApi {
  private readonly http = inject(HttpClient);

  me() { return this.http.get<EmployeeProfile>('/api/employees/me'); }
  team() { return this.http.get<TeamMember[]>('/api/employees/team'); }
}
