import type { RequestCount, RequestType } from './request-api.service';

export interface Counts { total:number; submitted:number; approved:number; rejected:number; }
export function totals(counts:readonly RequestCount[]):Counts {
  const result:Counts={total:0,submitted:0,approved:0,rejected:0};
  for(const count of counts) {
    result.total+=count.total;
    switch(count.status) {
      case 'SUBMITTED':result.submitted+=count.total;break;
      case 'APPROVED':result.approved+=count.total;break;
      case 'REJECTED':result.rejected+=count.total;break;
    }
  }
  return result;
}
export function byType(counts:readonly RequestCount[]):{type:RequestType; counts:Counts}[] {
  const types:RequestType[]=['VACATION','PATERNITY_LEAVE','MATERNITY_LEAVE','HEALTH_LEAVE'];
  return types.map(type=>({type,counts:totals(counts.filter(item=>item.type===type))}));
}
