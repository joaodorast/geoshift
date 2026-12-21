import React,{useState,useEffect,useRef} from "react"
import QRCode from "qrcode"
const clean=s=>s.normalize('NFD').replace(/[\u0300-\u036f]/g,'').toLowerCase().trim()
const pin=()=>location.hash.match(/^#local=([-\d.]+),([-\d.]+)$/)?.slice(1).join(',')
function parse(q){
 const a=q.trim().split(/[,;\s]+/)
 if(a.length!==2||a.some(v=>!/^[-+]?\d+(\.\d+)?$/.test(v)))return null
 const [x,y]=a.map(Number)
 if(Math.abs(x)>90||Math.abs(y)>180)return null
 return ["gps",+x.toFixed(6),+y.toFixed(6),"Ponto personalizado",[]]
}
export default function Places(){
 const section=useRef(null),qr=useRef(null)
 const [data,load]=useState([]),[term,type]=useState(""),[error,failed]=useState(false)
 const [point,choose]=useState(()=>parse(pin()||"")||["3304557",-22.9129,-43.2003,"Rio de Janeiro · RJ",[]])
 const [selected,mark]=useState([0]),[copied,copy]=useState(false)
 const [showQR,toggle]=useState(false)
 function select(p){choose(p);type("");mark([0]);copy(false)}
 useEffect(()=>{
  function jump(){const x=parse(pin()||"");if(x){select(x);section.current.scrollIntoView({behavior:"instant"})}}
  jump()
  window.addEventListener('hashchange',jump)
  const watcher=new IntersectionObserver(([v])=>{
   if(!v.isIntersecting)return
   watcher.disconnect()
   import("/locais.js").then(({default:rows})=>load(rows.map(p=>[...p,clean(p[3])]))).catch(()=>failed(true))
  },{rootMargin:"500px"})
  watcher.observe(section.current)
  return ()=>{watcher.disconnect();window.removeEventListener("hashchange",jump)}
 },[])
 const city=point[0]==="gps"?point:data.find(x=>x[0]===point[0])||point
 const rows=[city,...city[4].map(i=>data[i])]
 const [id,x,y,name]=city
 const link=location.origin+"/#local="+x+","+y
 const app="intent://point/"+x+"/"+y+"#Intent;scheme=geoshift;package=br.geoshift;S.browser_fallback_url="+encodeURIComponent(location.origin+"/#instalar")+";end"
 useEffect(()=>{if(showQR&&qr.current)QRCode.toCanvas(qr.current,link,{width:156,margin:2,color:{dark:"#091210",light:"#ffffff"}})},[link,showQR])
 const q=clean(term),custom=parse(q)
 const results=custom?[custom]:q?data.filter(p=>p[5].includes(q)||p[0]===q).sort((a,b)=>a[5].indexOf(q)-b[5].indexOf(q)).slice(0,6):[]
 function save(){
  const blob=new Blob([JSON.stringify(selected.map(i=>rows[i].slice(1,4)))],{type:"application/json"})
  const a=document.createElement("a")
  a.href=URL.createObjectURL(blob);a.download="GeoShift-"+id+".json";a.click()
  setTimeout(()=>URL.revokeObjectURL(a.href),30000)
 }
 return <section id="locais" ref={section}>
 <div className="tag">EXPLORAR / 5.571 MUNICÍPIOS</div>
 <h2>Escolha onde começar.</h2>
 <div className="picker"><div className="lookup">
 <p>Busque uma cidade brasileira ou cole coordenadas de qualquer lugar do mundo.</p>
 <input type="search" aria-label="Buscar cidade ou coordenadas" placeholder="Ex. Niterói ou -22.97, -43.18" value={term} maxLength={100} onChange={e=>type(e.target.value)} onKeyDown={e=>{if(e.key==='Enter'&&results[0])select(results[0]);if(e.key==='Escape')type('')}}/>
 {q?<div className="matches">{results.map(p=><button key={p[0]} onClick={()=>select(p)}>{p[3]} ↗</button>)}
 {!results.length&&<p role="status">{error?"Catálogo indisponível. Use coordenadas.":data.length?"Nenhum ponto encontrado. Confira nome ou coordenadas.":"Carregando cidades…"}</p>}</div>:<>
 <h3>Favoritos para o celular</h3>
 <p>Marque os pontos e baixe o arquivo. No app, abra Favoritos → Importar.</p>
 {rows.map((p,i)=><label key={p[0]}><input type="checkbox" checked={selected.includes(i)} onChange={()=>mark(selected.includes(i)?selected.filter(k=>k!==i):[...selected,i])}/>{p[3]}</label>)}
 <button disabled={!selected.length} onClick={save}>Baixar favoritos ({selected.length}) ↓</button></>}
 </div>
 <div className="destination"><div className="locator" aria-hidden="true">◎</div><div className="tag">PONTO ESCOLHIDO</div>
 <h3 aria-live="polite">{name}</h3><code>{x}, {y}</code>
 <a className="cta" href={app}>Abrir no GeoShift ↗</a>
 <p>Este atalho é opcional. Você também pode escolher o ponto direto no app. Se usar o atalho, confirme o local no GeoShift 1.0.3 ou mais recente.</p>
 <button onClick={()=>toggle(!showQR)} aria-expanded={showQR}>{showQR?"Fechar QR":"Mostrar QR"}</button>
 <button onClick={async()=>{try{await navigator.clipboard.writeText(link);copy(true)}catch{toggle(true)}}}>{copied?"Link copiado ✓":"Copiar link"}</button>
 {showQR&&<div><canvas ref={qr} aria-label="Código QR do ponto"/><p>Escaneie no celular para abrir este ponto no site.</p></div>}
 </div></div>
 <p className="source">Referências municipais aproximadas e cinco pontos próximos em linha reta. <a href="https://github.com/kelvins/municipios-brasileiros">Base de municípios ↗</a></p>
 </section>
}
