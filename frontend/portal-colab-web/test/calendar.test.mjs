import { test } from 'node:test';
import assert from 'node:assert/strict';
import { shiftMonth, periodsForMonth, calendarDays } from '../src/app/core/calendar.ts';

const request=(id,status,startDate,endDate)=>({id,type:'VACATION',status,periods:[{startDate,endDate}]});
test('month navigation handles year boundaries',()=>{
  assert.deepEqual(shiftMonth({year:2026,month:12},1),{year:2027,month:1});
  assert.deepEqual(shiftMonth({year:2027,month:1},-1),{year:2026,month:12});
});
test('calendar includes only overlapping approved periods',()=>{
  const month={year:2027,month:1};
  const periods=periodsForMonth([
    request('a','APPROVED','2026-12-28','2027-01-03'),
    request('b','APPROVED','2027-01-31','2027-02-02'),
    request('c','SUBMITTED','2027-01-03','2027-01-10'),
    request('d','REJECTED','2027-01-03','2027-01-10'),
    request('e','APPROVED','2026-12-01','2026-12-31')
  ],month);
  assert.deepEqual(periods.map(period=>period.key),['a:0','b:0']);
  const days=calendarDays(month,periods).filter(Boolean);
  assert.equal(days.length,31);
  assert.deepEqual(days.filter(day=>day.periods.length).map(day=>day.day),[1,2,3,31]);
});
test('leap month uses valid dates and aligns to calendar weeks',()=>{
  const month={year:2028,month:2};
  const days=calendarDays(month,[]);
  assert.equal(days.length%7,0);
  assert.equal(days.filter(Boolean).length,29);
  assert.equal(days.filter(Boolean).at(-1).date,'2028-02-29');
  assert.equal(days.findIndex(Boolean),2);
});
test('multiple periods are visible on the same inclusive day',()=>{
  const month={year:2027,month:1};
  const periods=periodsForMonth([
    request('a','APPROVED','2027-01-02','2027-01-05'),
    request('b','APPROVED','2027-01-05','2027-01-08')
  ],month);
  const day=calendarDays(month,periods).find(day=>day?.day===5);
  assert.equal(day.periods.length,2);
});
