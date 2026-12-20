const assert = require('node:assert/strict');
const {forward, inverse} = require('../docs/converter.js');
const near = (a,b) => assert.ok(Math.abs(a-b) < 1e-8, `${a} != ${b}`);
let legacy = forward({p:[.8,-.92,.8],yaw:0,ax:Math.PI,ay:0,az:0});
legacy.p.forEach((v,i) => near(v,[.425,1.081,.675][i]));
for (const ay of [-Math.PI/2,-1.1,0,1.1,Math.PI/2]) for(const yaw of [0,Math.PI/2,Math.PI]) {
  for (const hand of ['right','left']) {
    const pose={p:[2,-3,4],yaw,ax:1.1,ay,az:.7};
    const d=forward(pose,hand), result=forward(inverse(d,yaw,hand),hand);
    d.p.forEach((v,i)=>near(v,result.p[i]));
    near(Math.abs(d.q.reduce((sum,v,i)=>sum+v*result.q[i],0)),1);
  }
}
let left = forward({p:[.8,-.92,.8],yaw:0,ax:Math.PI,ay:0,az:0},'left');
left.p.forEach((v,i) => near(v,[1.175,1.081,.675][i]));
assert.throws(()=>inverse({p:[0,0,0],q:[0,0,0,0]},0));
console.log('Converter checks passed');
