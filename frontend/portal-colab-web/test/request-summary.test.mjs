import { test } from 'node:test';
import assert from 'node:assert/strict';
import { totals, byType } from '../src/app/core/request-summary.ts';

test(' aggregates counts by request status and across types',()=>{
  const counts=[
    {type:'VACATION',status:'SUBMITTED',total:2},
    {type:'VACATION',status:'APPROVED',total:3},
    {type:'PATERNITY_LEAVE',status:'REJECTED',total:1}
  ];
  assert.deepEqual(totals(counts),{total:6,submitted:2,approved:3,rejected:1});
  const rows=byType(counts);
  assert.deepEqual(rows[0],{type:'VACATION',counts:{total:5,submitted:2,approved:3,rejected:0}});
  assert.deepEqual(rows[3].counts,{total:0,submitted:0,approved:0,rejected:0});
  assert.equal(rows.reduce((total,row)=>total+row.counts.total,0),6);
});
test('empty report represents zero results for all request types',()=>{
  assert.equal(totals([]).total,0);
  assert.equal(byType([]).length,4);
  assert.ok(byType([]).every(row=>row.counts.total===0));
});
