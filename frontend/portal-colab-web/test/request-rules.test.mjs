import { test } from 'node:test';
import assert from 'node:assert/strict';
import { inclusiveEnd, vacationError, leaveError } from '../src/app/core/request-rules.ts';

const today='2026-12-18';
const period=(startDate,days)=>({startDate,days});

test('accepts all supported vacation divisions, including unordered periods',()=>{
  assert.equal(vacationError([period('2027-01-01',30)],today),null);
  assert.equal(vacationError([period('2027-02-01',10),period('2027-01-01',20)],today),null);
  assert.equal(vacationError([period('2027-01-01',15),period('2027-01-16',15)],today),null);
  assert.equal(vacationError([period('2027-01-01',10),period('2027-01-11',10),period('2027-01-21',10)],today),null);
});

test('rejects invalid total, count or duration',()=>{
  assert.ok(vacationError([],today));
  assert.ok(vacationError([period('2027-01-01',20)],today));
  assert.ok(vacationError([period('2027-01-01',25),period('2027-02-01',5)],today));
  assert.ok(vacationError(Array.from({length:4},()=>period('2027-01-01',10)),today));
});

test('rejects current, past, missing or invalid dates',()=>{
  for(const start of [today,'2026-12-17','','2027-02-30']) {
    assert.ok(vacationError([period(start,30)],today));
  }
});

test('rejects inclusive overlap but allows consecutive periods',()=>{
  assert.ok(vacationError([period('2027-01-01',20),period('2027-01-20',10)],today));
  assert.equal(vacationError([period('2027-01-01',20),period('2027-01-21',10)],today),null);
});

test('calculates inclusive end across months and leap years',()=>{
  assert.equal(inclusiveEnd('2028-02-22',10),'2028-03-02');
  assert.equal(inclusiveEnd('2027-12-22',10),'2027-12-31');
});

test('validates leave dates and justification without a future-date restriction',()=>{
  assert.equal(leaveError('2026-12-01','2026-12-01','Justificativa fictícia'),null);
  assert.ok(leaveError('2027-01-02','2027-01-01','Justificativa'));
  assert.ok(leaveError('2027-02-30','2027-03-01','Justificativa'));
  assert.ok(leaveError('2027-01-01','2027-01-01','  '));
  assert.ok(leaveError('2027-01-01','2027-01-01','a'.repeat(501)));
});
