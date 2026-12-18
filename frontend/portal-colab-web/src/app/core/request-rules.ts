export interface VacationPeriod { startDate:string; days:number; }

function validDate(value:string):boolean {
  if(!/^\d{4}-\d{2}-\d{2}$/.test(value)) return false;
  const date=new Date(value+'T00:00:00Z');
  return Number.isFinite(date.getTime()) && date.toISOString().slice(0,10)===value;
}

export function inclusiveEnd(start:string, days:number):string {
  const date=new Date(start+'T00:00:00Z');
  date.setUTCDate(date.getUTCDate()+days-1);
  return date.toISOString().slice(0,10);
}

export function vacationError(periods:readonly VacationPeriod[], today:string):string|null {
  if(periods.length<1 || periods.length>3 || periods.some(p=>![10,15,20,30].includes(p.days))
    || periods.reduce((sum,p)=>sum+p.days,0)!==30) {
    return 'Selecione de um a três períodos que somem 30 dias.';
  }
  if(periods.some(p=>!validDate(p.startDate) || p.startDate<=today)) {
    return 'Informe datas futuras para todos os períodos.';
  }
  const sorted=[...periods].sort((a,b)=>a.startDate.localeCompare(b.startDate));
  if(sorted.some((p,index)=>index>0 && p.startDate<=inclusiveEnd(sorted[index-1].startDate,sorted[index-1].days))) {
    return 'Os períodos de férias não podem se sobrepor.';
  }
  return null;
}

export function leaveError(start:string,end:string,justification:string):string|null {
  return !validDate(start) || !validDate(end) || end<start || !justification.trim() || justification.length>500
    ? 'Informe um intervalo válido e uma justificativa de até 500 caracteres.' : null;
}
