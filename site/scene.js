import * as T from 'three'

export function mount(canvas) {
 const gl=canvas.getContext('webgl2',{alpha:true,antialias:true,powerPreference:'low-power'})
 if(!gl) return
 const renderer=new T.WebGLRenderer({canvas,context:gl,alpha:true,antialias:true})
 const scene=new T.Scene(), camera=new T.PerspectiveCamera(31,1,.1,30)
 camera.position.set(0,1.65,9.5)
 camera.lookAt(0,0,0)
 const group=new T.Group(), shield=new T.Group(), platform=new T.Group()
 group.scale.setScalar(.945)
 group.position.y=.18
 scene.add(group)
 group.add(shield,platform)
 const resources=new Set()
 function add(parent,geometry,material,x=0,y=0,z=0) {
  const obj=new T.Mesh(geometry,material)
  obj.position.set(x,y,z)
  parent.add(obj)
  resources.add(geometry);resources.add(material)
  return obj
 }
 const metal=(color,shine=80)=>new T.MeshPhongMaterial({color,specular:0xc1ffeb,shininess:shine})
 const glow=(color,opacity=1)=>new T.MeshBasicMaterial({color,transparent:opacity<1,opacity})
 const edge=metal(0x19bc78,42), enamel=metal(0x046142,90), white=metal(0xeafff1,30)
 const rim=glow(0x76ffbf), base=metal(0x064633,46)
 const profile=new T.Shape()
 profile.moveTo(0,1.15)
 profile.bezierCurveTo(.31,.93,.75,.80,1.05,.74)
 profile.bezierCurveTo(1.07,-.16,.98,-.85,0,-1.36)
 profile.bezierCurveTo(-.98,-.85,-1.07,-.16,-1.05,.74)
 profile.bezierCurveTo(-.75,.80,-.31,.93,0,1.15)
 const extrude=(s,depth,bevel)=>new T.ExtrudeGeometry(s,{depth,bevelSize:bevel,bevelThickness:bevel,bevelSegments:5,curveSegments:28})
 const body=add(shield,extrude(profile,.19,.075),edge,0,0,-.1)
 const glass=new T.ShaderMaterial({
  uniforms:{time:{value:0},state:{value:0}},
  vertexShader:`varying vec3 n; varying vec3 p;
  void main(){p=position; n=normalize(normalMatrix*normal);gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.);}`,
  fragmentShader:`varying vec3 n; varying vec3 p;uniform float time;uniform float state;
  void main(){
   float s=p.x*.76-p.y*.44+n.x*.85;
   float flash=exp(-pow(abs(s-sin(time*1.3)*1.9)*6.,2.));
   float sheen=smoothstep(.5,.53,p.y-.4*p.x+n.x*.32)*.15;
   float f=pow(1.-abs(n.z),2.);
   vec3 a=vec3(.001,.009,.006), b=vec3(.0,.30,.115);
   if(state<0.){a=vec3(.12,.012,.012);b=vec3(.74,.075,.02);}
   float k=clamp(.26-.28*p.y+.16*sin(p.x*2.+time)+.26*state,.0,1.);
   float border=pow(min(1.,length(p.xy*vec2(.97,.81))),5.);
   vec3 c=mix(a,b,k*k)+vec3(.0,.24,.10)*border+vec3(.39,1.,.85)*(flash*.45+sheen+f);
   gl_FragColor=vec4(c,1.);
   #include <colorspace_fragment>
  }`
 })
 add(shield,extrude(profile,.05,.03),glass,0,0,.16).scale.set(.95,.95,1)
 const check=new T.Shape()
 check.moveTo(-.55,.01);check.lineTo(-.19,-.35);check.lineTo(.59,.44)
 check.lineTo(.49,.54);check.lineTo(-.19,-.14);check.lineTo(-.45,.12);check.closePath()
 const tick=add(shield,extrude(check,.07,.035),white,0,-.06,.25)
 const cross=new T.Group();shield.add(cross)
 for(const sign of [-1,1])add(cross,new T.BoxGeometry(1.2,.16,.09),white,0,0,.32).rotation.z=sign*Math.PI/4
 function tube(parent,points,radius,mat,closed=true){
  return add(parent,new T.TubeGeometry(new T.CatmullRomCurve3(points,closed),120,radius,6,closed),mat)
 }
 tube(shield,profile.getSpacedPoints(80).slice(0,-1).map(p=>new T.Vector3(p.x*.99,p.y*.99,.186)),.012,rim)
 const plates=[]
 platform.position.y=-1.23
 const square=new T.Shape(), h=1.15,r=.2
 square.moveTo(-h+r,h);square.lineTo(h-r,h);square.quadraticCurveTo(h,h,h,h-r)
 square.lineTo(h,-h+r);square.quadraticCurveTo(h,-h,h-r,-h)
 square.lineTo(-h+r,-h);square.quadraticCurveTo(-h,-h,-h,-h+r)
 square.lineTo(-h,h-r);square.quadraticCurveTo(-h,h,-h+r,h)
 const slab=extrude(square,.085,.032)
 for(let i=0;i<3;i++){
  const plate=new T.Group();platform.add(plate);plates.push(plate)
  plate.rotation.x=-Math.PI/2
  add(plate,slab,i===0?enamel:base)
  tube(plate,square.getSpacedPoints(84).slice(0,-1).map(p=>new T.Vector3(p.x,p.y,.102)),.009,glow(0x6bffca,.8-i*.18))
  if(!i)for(let j=1;j<8;j++){
   const path=Array.from({length:60},(_,k)=>{
    const a=k*Math.PI/30,rad=j*.134*(1+.095*Math.sin(5*a)+.055*Math.cos(3*a+j*.4))
    return new T.Vector3(Math.cos(a)*rad,Math.sin(a)*rad,.12)
   })
   tube(plate,path,.005,glow(0x65f8ba,.5))
  }
 }
 const orbit=new T.Group();group.add(orbit);orbit.position.y=-.97
 const dots=[]
 for(let i=0;i<2;i++){
  const radius=1.68+i*.27
  const ring=add(orbit,new T.TorusGeometry(radius,.006,5,128),glow(0x60ffc6,.37))
  ring.rotation.x=Math.PI/2
  const dot=add(orbit,new T.SphereGeometry(.042,12,10),rim)
  dots.push({dot,radius})
 }
 scene.add(new T.HemisphereLight(0xe1ffff,0x0d563a,1.7))
 for(const [x,y,z,c,intensity] of [[3,5,4,0xf3fffa,2.4],[-3,2,-2,0x52ffc2,3],[1,-3,1,0x00ff92,1.3]]){
  const l=new T.DirectionalLight(c,intensity);l.position.set(x,y,z);scene.add(l)
 }
 let frame=0,visible=false,time=0,last=0,tx=0,ty=0,drag=0,prevX=null,successAt=-20,old=''
 const size=()=>{const w=canvas.clientWidth;if(w){renderer.setPixelRatio(Math.min(devicePixelRatio,1.6));renderer.setSize(w,w,false)}}
 function draw(now){
  frame=requestAnimationFrame(draw)
  if(now-last<24)return
  time+=Math.min(.06,(now-last)/1000);last=now
  const state=canvas.dataset.result
  if(state!==old){if(state==='ok')successAt=time;old=state}
  const progress=Math.min(1,(time-successAt)/1.15)
  const spin=2*Math.PI*progress*progress*(3-2*progress)
  glass.uniforms.time.value=time
  glass.uniforms.state.value=state==='bad'?-1:state==='ok'?1:0
  tick.visible=state!=='bad';cross.visible=!tick.visible
  shield.position.y=.62+.115*Math.sin(time*1.85)
  if(prevX===null)drag+=(Math.round(drag/(Math.PI*2))*Math.PI*2-drag)*.13
  shield.rotation.y=.46*Math.sin(time*.96)+spin+drag
  shield.rotation.x=-.1+.08*Math.sin(time*1.2)
  group.rotation.y+=(tx*.5-group.rotation.y)*.09
  group.rotation.x+=(ty*.22-group.rotation.x)*.09
  platform.rotation.y=Math.PI/4+.29*Math.sin(time*.62)
  plates.forEach((p,i)=>{p.position.y=-i*(.315+.083*Math.cos(time*1.85));p.rotation.z=i*.065*Math.sin(time)})
  dots.forEach(({dot,radius},i)=>{const a=time*(i?-1.05:1.4)+i*2;dot.position.set(radius*Math.cos(a),0,radius*Math.sin(a))})
  renderer.render(scene,camera)
  if(canvas.dataset.ready!=='true')canvas.dataset.ready='true'
 }
 const play=()=>{cancelAnimationFrame(frame);if(visible&&!document.hidden)frame=requestAnimationFrame(draw)}
 const watch=new IntersectionObserver(([e])=>{visible=e.isIntersecting;play()})
 const resize=new ResizeObserver(size);resize.observe(canvas);size();watch.observe(canvas)
 const reset=()=>{tx=ty=0;prevX=null}
 canvas.onpointerdown=e=>{prevX=e.clientX;canvas.setPointerCapture(e.pointerId)}
 canvas.onpointermove=e=>{
  const rect=canvas.getBoundingClientRect()
  tx=(e.clientX-rect.left)/rect.width-.5;ty=(e.clientY-rect.top)/rect.height-.5
  if(prevX!==null){drag+=(e.clientX-prevX)*.014;prevX=e.clientX}
 }
 canvas.onpointerup=canvas.onpointercancel=()=>{prevX=null}
 canvas.onpointerleave=reset
 document.addEventListener('visibilitychange',play)
 return ()=>{watch.disconnect();resize.disconnect();cancelAnimationFrame(frame);document.removeEventListener('visibilitychange',play);resources.forEach(o=>o.dispose());renderer.dispose()}
}
