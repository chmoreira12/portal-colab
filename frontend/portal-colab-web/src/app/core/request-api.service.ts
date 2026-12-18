import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';

export type RequestType = 'VACATION' | 'PATERNITY_LEAVE' | 'MATERNITY_LEAVE' | 'HEALTH_LEAVE';
export type RequestStatus = 'SUBMITTED' | 'APPROVED' | 'REJECTED';
export type ReviewDecision = 'APPROVED' | 'REJECTED';
export interface VacationSelection { startDate: string; days: number; }
export type CreateRequest =
  | { type:'VACATION'; vacationPeriods:VacationSelection[] }
  | { type:Exclude<RequestType,'VACATION'>; startDate:string; endDate:string; justification:string };
export interface PortalRequest {
  id:string;
  employeeId:string;
  departmentId:string;
  type:RequestType;
  status:RequestStatus;
  periods:{startDate:string;endDate:string}[];
  justification:string|null;
  submittedAt:string;
  reviewerId:string|null;
  reviewedAt:string|null;
  opinion:string|null;
}
export const requestTypes: Record<RequestType,string> = {
  VACATION:'Férias', PATERNITY_LEAVE:'Licença-paternidade',
  MATERNITY_LEAVE:'Licença-maternidade', HEALTH_LEAVE:'Licença de saúde'
};
export const requestStatuses: Record<RequestStatus,string> = {
  SUBMITTED:'Pendente', APPROVED:'Aprovado', REJECTED:'Rejeitado'
};

@Injectable({providedIn:'root'})
export class RequestApi {
  private readonly http=inject(HttpClient);
  private readonly url='/api/requests';
  mine() { return this.http.get<PortalRequest[]>(this.url+'/mine'); }
  submit(input:CreateRequest) { return this.http.post<PortalRequest>(this.url,input); }
  received(status:RequestStatus) { return this.http.get<PortalRequest[]>(this.url+'/received',{params:{status}}); }
  review(id:string, decision:ReviewDecision, opinion:string) { return this.http.put<PortalRequest>(this.url+'/'+id+'/review',{decision,opinion}); }
}
