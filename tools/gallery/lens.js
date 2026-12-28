/* Orthographic viewer for the pack's unaltered block-element geometry.
   A single model decoder feeds both the hardware and software paths. */
const Lens = (() => {
  'use strict';
  // Local top-left, top-right and bottom-left corners in Minecraft face space.
  const PLANES = [
    [[1,1,0],[0,1,0],[1,0,0],[0,0,-1]], [[1,1,1],[1,1,0],[1,0,1],[1,0,0]],
    [[0,1,1],[1,1,1],[0,0,1],[0,0,1]], [[0,1,0],[0,1,1],[0,0,0],[-1,0,0]],
    [[0,1,0],[1,1,0],[0,1,1],[0,1,0]], [[0,0,1],[1,0,1],[0,0,0],[0,-1,0]]
  ];
  const rad = Math.PI / 180, sourceCache = new Map();
  const dot = (a,b) => a[0]*b[0]+a[1]*b[1]+a[2]*b[2];
  const sub = (a,b) => [a[0]-b[0],a[1]-b[1],a[2]-b[2]];
  const project = (v,axes) => [dot(v,axes[0]),dot(v,axes[1]),dot(v,axes[2])];
  const clamp = (v,min,max) => Math.max(min,Math.min(max,v));
  function axis(az,el) {
    const h=az*rad,v=el*rad, x=Math.sin(h),z=Math.cos(h),u=Math.sin(v),w=Math.cos(v);
    return [[-z,0,x],[x*u,w,z*u],[-x*w,u,-z*w]];
  }
  function rotate(p,rot,normal=false) {
    if(!rot||!rot[4])return p;
    const t=rot[4]*rad,s=Math.sin(t),c=Math.cos(t);
    const a=(rot[3]+1)%3,b=(rot[3]+2)%3;
    const x=normal?0:rot[a],y=normal?0:rot[b],u=p[a]-x,v=p[b]-y;
    const vtx=p.slice();
    vtx[a]=x+u*c-v*s; vtx[b]=y+u*s+v*c;
    return vtx;
  }
  function unpack(key) {
    const material=new Map(),lo=[Infinity,Infinity,Infinity],hi=[-Infinity,-Infinity,-Infinity];
    let animated=false,area=0;
    for(const el of ARCHIVE.meshes[key]){
      for(const face of el[8]){
        const [side,tex,u1,v1,u2,v2,turn,emission]=face;
        const template=PLANES[side],normal=rotate(template[3],el[6],true);
        const V=template.slice(0,3).map(c=>rotate(c.map((v,i)=>el[i+3*v]),el[6]));
        V.push(V[2].map((v,n)=>v+V[1][n]-V[0][n]));
        for(const v of V)for(let k=0;k<3;k++){
          lo[k]=Math.min(lo[k],v[k]);hi[k]=Math.max(hi[k],v[k]);
        }
        const U=[[0,0],[1,0],[0,1],[1,1]].map(([x,y])=>{
          for(let t=0;t<turn;t++)[x,y]=[y,1-x];
          return [(u1+(u2-u1)*x)/16,(v1+(v2-v1)*y)/16];
        });
        if(!material.has(tex))material.set(tex,[]);
        material.get(tex).push({V,U,normal,bright:el[7]?emission/15:1});
        animated ||= ARCHIVE.images[tex].n>1;
      }
    }
    const center=lo.map((v,i)=>(v+hi[i])/2);
    for(const group of material.values())for(const q of group){
      q.V=q.V.map(v=>sub(v,center));
      for(const v of q.V)area=Math.max(area,dot(v,v));
    }
    return {material,animated,diameter:Math.sqrt(area)*2};
  }
  function acquire(id) {
    if(!sourceCache.has(id)){
      const src=ARCHIVE.images[id],img=new Image();
      sourceCache.set(id,new Promise((resolve,reject)=>{
        img.onload=()=>{
          if(img.naturalWidth!==src.w||img.naturalHeight!==src.n*src.w)return reject(Error(src.id));
          resolve({...src,img});
        };
        img.onerror=()=>reject(Error('纹理无法解码 '+src.id));img.src=src.url;
      }));
    }
    return sourceCache.get(id);
  }
  function frame(src,time){
    if(src.n===1)return [0,0,0];
    const position=time*20/src.t,idx=Math.floor(position);
    return [idx%src.n,(idx+1)%src.n,src.blend?position-idx:0];
  }
  function raw(src) {
    if(src.bytes)return src.bytes;
    const c=document.createElement('canvas');c.width=src.w;c.height=src.w*src.n;
    const g=c.getContext('2d',{willReadFrequently:true});
    g.drawImage(src.img,0,0);
    src.bytes=g.getImageData(0,0,c.width,c.height).data;
    return src.bytes;
  }
  function imageData(src,t){
    const [a,b,f]=frame(src,t),stride=4*src.w*src.w,base=raw(src);
    const start=base.subarray(a*stride,(a+1)*stride);
    if(f<.001)return start;
    const dest=src.mix||(src.mix=new Uint8ClampedArray(stride)),off=b*stride;
    for(let p=0;p<stride;p++)dest[p]=start[p]*(1-f)+base[off+p]*f;
    return dest;
  }
  function camera(mesh,w,h,scene) {
    return {
      axes:axis(scene.yaw,scene.pitch),scale:scene.aperture*scene.zoom/mesh.diameter,
      eye:[w/2,h*scene.center,0],
      light:scene.light, time:scene.t
    };
  }

  const VERTEX=[
    'attribute vec3 pos, norm;',
    'attribute vec2 coord;',
    'attribute float bright;',
    'uniform mat3 view;',
    'uniform vec3 mul;',
    'uniform float baseline;',
    'uniform float light;',
    'varying vec2 uv;',
    'varying float gain, sheen;',
    'void main(){',
    '  vec3 p=view*pos;',
    '  vec3 n=view*norm;',
    '  gl_Position=vec4(p*mul+vec3(0.,baseline,0.),1.);',
    '  float diff=max(0.,dot(n,vec3(-.44,.695,.57)));',
    '  float sh=max(.56+.55*diff+.04*n.y,.56+.44*bright);',
    '  float spec=pow(max(.0,dot(n,vec3(-.36,.43,.825))),14.);',
    '  float fresnel=pow(max(1.-n.z,.0),3.);',
    '  gain=mix(1.,sh*(.97-p.y*mul.z*.105),light);',
    '  sheen=light*(.19*spec+.1*fresnel);',
    '  uv=coord;',
    '}'
  ].join('\n');
  const FRAGMENT=[
    '#ifdef GL_FRAGMENT_PRECISION_HIGH','precision highp float;','#else','precision mediump float;','#endif',
    'uniform sampler2D paint;',
    'uniform vec4 frame;',
    'varying vec2 uv;',
    'varying float gain, sheen;',
    'void main(){',
    '  vec2 st=clamp(uv,0.,.9999);',
    '  vec4 px=texture2D(paint,vec2(st.x,(st.y+frame.x)*frame.w));',
    '  if(frame.z>.001) px=mix(px,texture2D(paint,vec2(st.x,(st.y+frame.y)*frame.w)),frame.z);',
    '  if(px.a<.25)discard;',
    '  gl_FragColor=vec4(px.rgb*gain+vec3(.75,.87,1.)*sheen,1.);',
    '}'
  ].join('\n');
  function engine(canvas,onLoss) {
    const g=canvas.getContext('webgl',{antialias:true,alpha:true,depth:true,preserveDrawingBuffer:true,powerPreference:'low-power'});
    if(!g)throw Error('webgl');
    canvas.addEventListener('webglcontextlost',e=>{e.preventDefault();onLoss(canvas)});
    const program=g.createProgram();
    function shader(type,source) {
      const s=g.createShader(type);
      g.shaderSource(s,source);g.compileShader(s);
      if(!g.getShaderParameter(s,g.COMPILE_STATUS))throw Error(g.getShaderInfoLog(s));
      g.attachShader(program,s);g.deleteShader(s);
    }
    shader(g.VERTEX_SHADER,VERTEX);shader(g.FRAGMENT_SHADER,FRAGMENT);
    g.linkProgram(program);
    if(!g.getProgramParameter(program,g.LINK_STATUS))throw Error(g.getProgramInfoLog(program));
    g.useProgram(program);
    const uniform=n=>g.getUniformLocation(program,n);
    const view=uniform('view'),mul=uniform('mul'),base=uniform('baseline'),slice=uniform('frame'),light=uniform('light');
    const fields=[['pos',3,0],['norm',3,12],['coord',2,24],['bright',1,32]].map(([s,n,o])=>[g.getAttribLocation(program,s),n,o]);
    g.pixelStorei(g.UNPACK_FLIP_Y_WEBGL,false);
    g.pixelStorei(g.UNPACK_COLORSPACE_CONVERSION_WEBGL,g.NONE);
    g.activeTexture(g.TEXTURE0);g.uniform1i(uniform('paint'),0);
    g.enable(g.DEPTH_TEST);g.depthFunc(g.LEQUAL);g.enable(g.CULL_FACE);g.cullFace(g.BACK);g.frontFace(g.CW);
    g.clearColor(0,0,0,0);
    let groups=[];
    function release(){
      for(const entry of groups){g.deleteBuffer(entry.vertices);g.deleteTexture(entry.map)}
      groups=[];
    }
    function install(mesh){
      release();
      for(const [id,quads] of mesh.material){
        const tex=mesh.sheets.get(id),data=[];
        if(tex.w*tex.n>g.getParameter(g.MAX_TEXTURE_SIZE))throw Error('sheet size');
        for(const q of quads)for(const k of [0,1,2,2,1,3])data.push(...q.V[k],...q.normal,...q.U[k],q.bright);
        const vertices=g.createBuffer();
        g.bindBuffer(g.ARRAY_BUFFER,vertices);
        g.bufferData(g.ARRAY_BUFFER,new Float32Array(data),g.STATIC_DRAW);
        const map=g.createTexture();g.bindTexture(g.TEXTURE_2D,map);
        g.texParameteri(g.TEXTURE_2D,g.TEXTURE_MIN_FILTER,g.NEAREST);
        g.texParameteri(g.TEXTURE_2D,g.TEXTURE_MAG_FILTER,g.NEAREST);
        for(const p of [g.TEXTURE_WRAP_S,g.TEXTURE_WRAP_T])g.texParameteri(g.TEXTURE_2D,p,g.CLAMP_TO_EDGE);
        g.texImage2D(g.TEXTURE_2D,0,g.RGBA,g.RGBA,g.UNSIGNED_BYTE,tex.img);
        groups.push({vertices,map,tex,n:data.length/9});
      }
    }
    function draw(mesh,scene){
      const w=canvas.width,h=canvas.height,c=camera(mesh,w,h,scene);
      g.viewport(0,0,w,h);g.clear(g.COLOR_BUFFER_BIT|g.DEPTH_BUFFER_BIT);
      const [x,y,z]=c.axes;
      g.uniformMatrix3fv(view,false,[x[0],y[0],z[0],x[1],y[1],z[1],x[2],y[2],z[2]]);
      g.uniform3f(mul,2*c.scale/w,2*c.scale/h,-1.8/mesh.diameter);
      g.uniform1f(base,1-2*c.eye[1]/h);g.uniform1f(light,c.light?1:0);
      for(const group of groups){
        const src=group.tex;
        g.bindBuffer(g.ARRAY_BUFFER,group.vertices);
        for(const [attr,len,offset] of fields){
          g.enableVertexAttribArray(attr);g.vertexAttribPointer(attr,len,g.FLOAT,false,36,offset);
        }
        g.bindTexture(g.TEXTURE_2D,group.map);
        const [i,j,t]=frame(src,c.time);
        g.uniform4f(slice,i,j,t,1/src.n);
        g.drawArrays(g.TRIANGLES,0,group.n);
      }
    }
    return {install,draw,release,kind:'webgl'};
  }


  /* Small-device fallback. Rasterize the same quads with a depth buffer,
     sampling the real strip, including reversed and rotated UVs. */
  function software(canvas) {
    const g=canvas.getContext('2d',{alpha:true});
    let frameImage,zbuf;
    function draw(mesh,scene){
      const w=canvas.width,h=canvas.height,c=camera(mesh,w,h,scene);
      if(!frameImage||frameImage.width!==w||frameImage.height!==h){
        frameImage=g.createImageData(w,h);zbuf=new Float32Array(w*h);
      }
      const pixels=frameImage.data;
      pixels.fill(0);zbuf.fill(-Infinity);
      const transform=v=>{
        const p=project(v,c.axes);
        return [c.eye[0]+p[0]*c.scale,c.eye[1]-p[1]*c.scale,p[2]];
      };
      for(const [key,quads] of mesh.material){
        const tex=mesh.sheets.get(key),src=imageData(tex,c.time),step=tex.w;
        for(const q of quads){
          const n=project(q.normal,c.axes);
          if(n[2]<.000001)continue;
          const p=transform(q.V[0]),r=transform(q.V[1]),b=transform(q.V[2]),corner=transform(q.V[3]);
          const dx=sub(r,p),dy=sub(b,p),det=dx[0]*dy[1]-dx[1]*dy[0];
          if(Math.abs(det)<1e-7)continue;
          const minX=Math.max(0,Math.floor(Math.min(p[0],r[0],b[0],corner[0]))),maxX=Math.min(w,Math.ceil(Math.max(p[0],r[0],b[0],corner[0])));
          const minY=Math.max(0,Math.floor(Math.min(p[1],r[1],b[1],corner[1]))),maxY=Math.min(h,Math.ceil(Math.max(p[1],r[1],b[1],corner[1])));
          const light=c.light?Math.max(.56+.55*Math.max(0,-.44*n[0]+.695*n[1]+.57*n[2])+.04*n[1],.56+.44*q.bright):1;
          const spec=c.light?Math.pow(Math.max(0,-.36*n[0]+.43*n[1]+.825*n[2]),14):0;
          const sheen=c.light?255*(.19*spec+.1*Math.pow(Math.max(0,1-n[2]),3)):0;
          const U=q.U[0],d1=q.U[1],d2=q.U[2];
          const ux=d1[0]-U[0],uy=d2[0]-U[0],vx=d1[1]-U[1],vy=d2[1]-U[1];
          for(let v=minY;v<maxY;v++){
            const y=v+.5-p[1],row=v*w;
            const gain=c.light?light*(.97+(c.eye[1]-v-.5)*.189/(mesh.diameter*c.scale)):1;
            for(let i=minX;i<maxX;i++){
              const x=i+.5-p[0],u=(x*dy[1]-y*dy[0])/det,t=(y*dx[0]-x*dx[1])/det;
              if(u<0||t<0||u>1||t>1)continue;
              const d=p[2]+dx[2]*u+dy[2]*t,idx=row+i;
              if(d<zbuf[idx]-1e-6)continue;
              const sx=clamp(Math.floor((U[0]+u*ux+t*uy)*step),0,step-1);
              const sy=clamp(Math.floor((U[1]+u*vx+t*vy)*step),0,step-1);
              const source=4*(sy*step+sx),dest=4*idx;
              if(src[source+3]<64)continue;
              pixels[dest]=src[source]*gain+.75*sheen;
              pixels[dest+1]=src[source+1]*gain+.87*sheen;
              pixels[dest+2]=src[source+2]*gain+sheen;
              pixels[dest+3]=255;
              zbuf[idx]=d;
            }
          }
        }
      }
      g.putImageData(frameImage,0,0);
    }
    return {draw,kind:'canvas',install(){},release(){frameImage=null;zbuf=null}};
  }

  function open(host,report,forceSoftware=false){
    let engineCanvas,spriteCanvas,renderer,mesh,paper,version=0,spriteFrame=-1;
    function layer(name){
      const element=document.createElement('canvas');
      element.className=name;element.setAttribute('aria-hidden','true');host.append(element);return element;
    }
    function safeRender(c){
      if(c!==engineCanvas)return;
      c.remove();engineCanvas=layer('glass');
      renderer=software(engineCanvas);
      engineCanvas.hidden=!!paper;
      if(mesh)renderer.install(mesh);
      report(renderer.kind);
    }
    engineCanvas=layer('glass');
    if(!forceSoftware){
      try{renderer=engine(engineCanvas,safeRender)}
      catch{safeRender(engineCanvas)}
    }else renderer=software(engineCanvas);
    spriteCanvas=layer('pixel');spriteCanvas.hidden=true;
    const pen=spriteCanvas.getContext('2d');
    const request=async (file,tile)=>{
      const id=++version;
      if(file){
        const next=unpack(file),keys=Array.from(next.material.keys());
        const textures=await Promise.all(keys.map(acquire));
        if(id!==version)return false;
        next.sheets=new Map(keys.map((k,i)=>[k,textures[i]]));
        paper=null;mesh=next;
        try{renderer.install(mesh)}catch{safeRender(engineCanvas)}
      }else{
        const src=await acquire(tile);
        if(id!==version)return false;
        mesh=null;paper=src;renderer.release();
        spriteCanvas.width=spriteCanvas.height=src.w;
        spriteFrame=-1;
      }
      spriteCanvas.hidden=!paper;
      engineCanvas.hidden=!!paper;
      report(renderer.kind);
      return true;
    };
    const draw=scene=>{
      if(paper){
        const size=Math.max(1,Math.floor(scene.aperture*.82*scene.zoom));
        spriteCanvas.style.width=spriteCanvas.style.height=size+'px';
        spriteCanvas.style.top=(scene.center*100)+'%';
        const stamp=paper.n>1?scene.t:0;
        if(stamp!==spriteFrame){
          const buf=pen.createImageData(paper.w,paper.w);
          buf.data.set(imageData(paper,scene.t));
          pen.putImageData(buf,0,0);spriteFrame=stamp;
        }
        return;
      }
      if(!mesh)return;
      const hw=renderer.kind==='webgl';
      const max=hw?1856:790,ss=hw?Math.min(Math.max(1.3,window.devicePixelRatio||1),2):1;
      const dpr=Math.min(ss,max/Math.max(1,scene.width,scene.height));
      const w=Math.max(1,Math.round(scene.width*dpr)),h=Math.max(1,Math.round(scene.height*dpr));
      if(w!==engineCanvas.width||h!==engineCanvas.height){engineCanvas.width=w;engineCanvas.height=h}
      renderer.draw(mesh,{...scene,aperture:scene.aperture*dpr});
    };
    return {
      open:request,draw,
      get dynamic(){return !!(paper?paper.n>1:mesh?.animated)},
      get kind(){return renderer.kind},
      get ready(){return Boolean(mesh||paper)}
    };
  }
  return {open};
})();

