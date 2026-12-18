import type { PortalRequest, RequestType } from './request-api.service';

export interface Month { year:number; month:number; }
export interface CalendarPeriod {
  key:string;
  type:RequestType;
  startDate:string;
  endDate:string;
}
export interface CalendarDay { date:string; day:number; periods:CalendarPeriod[]; }

function iso(year:number,month:number,day:number):string {
  return new Date(Date.UTC(year,month-1,day)).toISOString().slice(0,10);
}
function monthLength(month:Month):number {
  return new Date(Date.UTC(month.year,month.month,0)).getUTCDate();
}
export function shiftMonth(month:Month,offset:number):Month {
  const date=new Date(Date.UTC(month.year,month.month-1+offset,1));
  return {year:date.getUTCFullYear(),month:date.getUTCMonth()+1};
}
export function periodsForMonth(requests:readonly PortalRequest[],month:Month):CalendarPeriod[] {
  const first=iso(month.year,month.month,1), last=iso(month.year,month.month,monthLength(month));
  return requests.filter(request=>request.status==='APPROVED')
    .flatMap(request=>request.periods.map((period,index)=>({...period,type:request.type,key:request.id+':'+index})))
    .filter(period=>period.startDate<=last && period.endDate>=first)
    .sort((a,b)=>a.startDate.localeCompare(b.startDate)||a.endDate.localeCompare(b.endDate));
}
export function calendarDays(month:Month,periods:readonly CalendarPeriod[]):(CalendarDay|null)[] {
  const offset=new Date(Date.UTC(month.year,month.month-1,1)).getUTCDay();
  const days:(CalendarDay|null)[]=Array.from({length:offset},()=>null);
  for(let day=1;day<=monthLength(month);day++) {
    const date=iso(month.year,month.month,day);
    days.push({date,day,periods:periods.filter(period=>date>=period.startDate && date<=period.endDate)});
  }
  while(days.length%7!==0) days.push(null);
  return days;
}
