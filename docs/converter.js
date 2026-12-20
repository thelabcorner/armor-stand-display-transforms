// Minecraft 26.3 static normal-size right-hand renderer. Radians internally.
const PI=Math.PI;
const mul=(a,b)=>[a[3]*b[0]+a[0]*b[3]+a[1]*b[2]-a[2]*b[1],a[3]*b[1]-a[0]*b[2]+a[1]*b[3]+a[2]*b[0],a[3]*b[2]+a[0]*b[1]-a[1]*b[0]+a[2]*b[3],a[3]*b[3]-a[0]*b[0]-a[1]*b[1]-a[2]*b[2]];
const axis=(x,y,z,a)=>[x*Math.sin(a/2),y*Math.sin(a/2),z*Math.sin(a/2),Math.cos(a/2)];
const norm=q=>{let n=Math.hypot(...q);if(!Number.isFinite(n)||n<1e-10)throw Error('Quaternion must be finite and nonzero');return q.map(x=>x/n)};
const rotate=(q,v)=>{let t=mul(mul(q,[...v,0]),[-q[0],-q[1],-q[2],q[3]]);return t.slice(0,3)};
const add=(a,b)=>a.map((v,i)=>v+b[i]);
const rx=a=>axis(1,0,0,a),ry=a=>axis(0,1,0,a),rz=a=>axis(0,0,1,a);
function forward(s,hand='right'){
 if(hand!=='right'&&hand!=='left')throw Error('Hand must be right or left');
 const base=mul(ry(PI-s.yaw),rz(PI)), arm=mul(mul(rz(s.az),ry(s.ay)),rx(s.ax));
 const layer=mul(mul(arm,rx(-PI/2)),ry(PI));
 const sign=hand==='right'?-1:1, handX=hand==='right'?1:-1;
 const p=add(s.p,rotate(base,add([0,-1.501,0],add([sign*5/16,2/16,0],rotate(layer,[handX/16,2/16,-10/16])))));
 return {p,q:norm(mul(mul(base,arm),rx(-PI/2)))};
}
function inverse(d,yaw,hand='right'){
 let q=norm(d.q),a=norm(mul(mul(mul(rz(-PI),ry(yaw-PI)),q),rx(PI/2)));
 let [x,y,z,w]=a;
 let ax=Math.atan2(2*(w*x+y*z),1-2*(x*x+y*y));
 let ay=Math.asin(Math.max(-1,Math.min(1,2*(w*y-z*x))));
 let az=Math.atan2(2*(w*z+x*y),1-2*(y*y+z*z));
 // At gimbal lock choose z=0 and reconstruct the remaining X rotation.
 if(Math.abs(Math.cos(ay))<1e-7){az=0;ax=2*Math.atan2(x,w);}
 let offset=forward({p:[0,0,0],yaw,ax,ay,az},hand).p;
 return {p:d.p.map((v,i)=>v-offset[i]),yaw,ax,ay,az,hand};
}
if(typeof module!=='undefined')module.exports={forward,inverse};
