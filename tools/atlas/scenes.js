// Isometric projection of Frames.Cell. North is -Z on the floor plan.
// Pixel textures are reused by SVG reference, with one definition per material.
function starAt(x,y,r,fill){
 return `<path transform="translate(${x} ${y}) scale(${r})" fill="${fill}" d="M0-1 .19-.2 1 0 .19.2 0 1-.19.2-1 0-.19-.2Z"/>`;
}
function radial(i,n,r){
 const theta=i*Math.PI*2/n;
 return [Math.sin(theta)*r,-Math.cos(theta)*r].map(v=>Math.round(v*100)/100);
}
function halo(size=144){
 let out=`<g fill="none" stroke="#b3ddd7" stroke-opacity=".22"><circle r="${size}"/><circle r="${size+8}"/><circle r="${size-25}" stroke-dasharray="2 7"/><path d="M-${size+22} 0H${size+22}M0 -${size+22}V${size+22}"/></g>`;
 for(let i=0;i<96;i++){
   const [x,y]=radial(i,96,size), [xx,yy]=radial(i,96,size-(i%8===0?11:i%4===0?7:3));
   out+=`<path d="M${x} ${y}L${xx} ${yy}" stroke="#d6b171" opacity="${i%8===0?'.87':'.36'}"/>`;
   if(i%24===0)out+=starAt(...radial(i,96,size+8),7,'#eac886');
   else if(i%8===0)out+=starAt(...radial(i,96,size+8),3,'#7abfbe');
 }
 return out;
}
function ornament(){
 return `<svg viewBox="-220 -185 440 370" aria-hidden="true" class="ornament">${halo(146)}
 <g transform="rotate(-24)" fill="none" stroke="#f6c882" stroke-opacity=".3">
 <ellipse rx="201" ry="75" stroke-dasharray="60 6 11 4"/><circle cx="-201" r="6" fill="#142531" stroke-opacity=".78"/><circle cx="201" r="3" fill="#ecbb68"/></g>
 ${starAt(-158,-66,9,'#76d9d2')}${starAt(167,54,6,'#76d9d2')}${starAt(138,-123,4,'#ffd995')}
 </svg>`;
}
function emblem(){
 return `<svg width="46" height="46" viewBox="-26 -26 52 52" aria-hidden="true">
 <circle r="20" fill="#142635" stroke="#b49055"/><path d="M0-25 25 0 0 25-25 0Z" fill="none" stroke="#dcba73"/>
 <g fill="#1b3540" stroke="#e0bf79" stroke-width="1.8"><path d="M-10-14C-10-6-5-2 0 0 5-2 10-6 10-14ZM-10 14C-10 6-5 2 0 0 5 2 10 6 10 14Z"/></g>
 <path d="M-6-9H6L0-3ZM-6 11H6L0 6Z" fill="#69d6c1"/>${starAt(0,0,4,'#fff2c4')}
 </svg>`;
}
function turn(x,z,rot){
 for(let i=0;i<rot;i++)[x,z]=[-z,x];
 return [x,z];
}
function scene(k,{rot=0,yOnly=null,separate=false,small=false,built=[],hero=false}={}){
 const cells=F[k].cells.map(([x,y,z,key],index)=>{
   const [a,b]=turn(x,z,rot);
   return {a,b,y,key,index};
 }).filter(c=>yOnly===null||c.y===yOnly).sort((p,q)=>p.y-q.y||p.a+p.b-q.a-q.b);
 const uid='p'+k+rot+(small?'s':'')+(hero?'h':'');
 const tex=new Set(cells.flatMap(c=>[c.key,...(c.key===k?[k+'_top',k+'_side']:[])]));
 const mark=t=>uid+'-'+t.split(':').pop();
 const defs=[...tex].map(t=>ART[t]?`<image id="${mark(t)}" width="16" height="16" href="${ART[t]}"/>`:
 `<g id="${mark(t)}"><path fill="#342b50" d="M0 0H16V16H0Z"/><path fill="#554584" d="M0 0H6V3H2V5H0ZM7 10H13V14H7ZM9 3H16V6H9Z"/><path fill="#c085f7" d="M2 6H5V9H3V13H2ZM10 1H13V4H11V8H10Z"/></g>`).join('');
 const w=32,h=16,dy=36,step=separate&&yOnly===null?dy+44:dy;
 let x0=1e4,x1=-1e4,y0=1e4,y1=-1e4, polys='';
 function face(t,transform,dark){
   return `<g transform="matrix(${transform})"><use href="#${mark(t)}"/>${dark?'<path fill="#030916" opacity="'+dark+'" d="M0 0H16V16H0Z"/>':''}</g>`;
 }
 for (const {a,b,y,key,index} of cells){
   const x=(a-b)*w, v=(a+b)*h-y*step;
   x0=Math.min(x0,x-w);x1=Math.max(x1,x+w);y0=Math.min(y0,v);y1=Math.max(y1,v+2*h+dy);
   if(key===k&&DB.models3d?.[k]){
     const texture=DB.models3d[k][rot];
     polys+=`<g transform="translate(${x} ${v})"><title>${nm(k)} · 控制器</title><image href="${texture}" x="-36.77" y="-.5" width="73.54" height="69.1" preserveAspectRatio="none"/>${built.includes(index)?'<path d="M0 0 32 16 32 52 0 68-32 52-32 16Z" fill="#83dfff" fill-opacity=".25" stroke="#deeaff"/>':''}</g>`;
     continue;
   }
   const [fx,fz]=turn(0,1,rot);
   const top=key===k?k+'_top':key,left=key===k&&fz!==1?k+'_side':key,right=key===k&&fx!==1?k+'_side':key;
   const outline=`M0 0 32 16 32 52 0 68-32 52-32 16Z`;
   polys+=`<g transform="translate(${x} ${v})"><title>${nm(key)} · Y ${sign(y)}</title>
   ${face(left,'2 1 0 2.25 -32 16',.09)}${face(right,'2 -1 0 2.25 0 32',.34)}
   ${face(top,'2 1 -2 1 0 0',0)}
   <path d="${outline}" fill="none" stroke="#132434" stroke-opacity=".49" stroke-width=".8"/>
   ${built.includes(index)?'<path d="'+outline+'" fill="#69e8c0" fill-opacity=".22" stroke="#94efc7" stroke-width="1.1"/>':''}
   </g>`;
 }
 const pad=4;
 return `<svg class="model" viewBox="${x0-pad} ${y0-pad} ${x1-x0+pad*2} ${y1-y0+pad*2}" role="img" aria-label="${nm(k)} · ${yOnly===null?'整体':'Y '+sign(yOnly)}立体示意"><defs>${defs}</defs>${polys}</svg>`;
}
function skyDial(index){
 const target=TARGET[index];
 let drawing=halo(145);
 for(let tick=0;tick<12;tick++){
   const [x,y]=radial(tick,12,168);
   drawing+=`<text x="${x}" y="${y+5}" text-anchor="middle" font-size="15" fill="#f2d39a">${tick}</text>`;
 }
 for(let i=2;i>=0;i--){
   const r=48+i*37;
   const at=radial(memo.dials[i],12,r), goal=radial(target[i],12,r);
   drawing+=`<circle r="${r}" fill="none" stroke="#788c95" stroke-dasharray="2 3"/>`;
   for(let tick=0;tick<12;tick++){
     const [x,y]=radial(tick,12,r);
     drawing+=`<circle cx="${x}" cy="${y}" r="2" fill="#66888c"/>`;
   }
   drawing+=`<path d="M0 0L${at.join(' ')}" stroke="#6fcbc4" stroke-width="1.4" opacity=".6"/>
   <circle cx="${goal[0]}" cy="${goal[1]}" r="12" fill="#f5c479" fill-opacity=".18" stroke="#ffdd9a"/>
   ${starAt(...goal,9,'#ffda98')}
   <circle cx="${at[0]}" cy="${at[1]}" r="6" fill="#69e4cf" stroke="#e0fff2" stroke-width="1.3"/>`;
 }
 return `<svg viewBox="-184 -184 368 368" class="dial" role="img" aria-label="${names[index]}目标 ${target.join(' ')}，当前 ${memo.dials.join(' ')}">${drawing}
 <circle r="21" fill="#0e2430" stroke="#ddb672"/><text text-anchor="middle" y="6" font-size="17" fill="#f5d399">${names[index][0]}</text></svg>`;
}
