import Places from "./Places.jsx"
import React from "react"
import {createRoot} from "react-dom/client"
const repo="https://github.com/joaodorast/geoshift"
const apk=repo+"/releases/download/v1.0.4/GeoShift-v1.0.4.apk"
const hash="647edfc7e22461bb97cf0c8ccb88978c8fd62ddd79120b2b4423fb0fa9bad31b"
import {motion, useReducedMotion, MotionConfig} from "framer-motion"
const screens=[
 ["mapa","Escolha o ponto","Ative o GPS virtual uma vez. Depois, basta tocar no mapa ou buscar outro endereço. A posição muda automaticamente em apps compatíveis."],
 ["busca","Encontre seu destino","Pesquise endereços online e consulte 5.571 municípios brasileiros mesmo sem internet. Guarde os locais que você usa sempre."],
 ["vpn","Conecte sua VPN","Importe um perfil WireGuard de confiança para alterar o IP. A localização do servidor independe do ponto no mapa."]
]
function Gallery(){
 const [current,select]=React.useState(0)
 return <section className="gallery" id="app">
 <div><div className="tag">DENTRO DO GEOSHIFT</div><h2>Do mapa ao celular.</h2>
 {screens.map(([id,title,copy],i)=><button className="option" key={id} aria-pressed={current===i} onClick={()=>select(i)}>
 <span>0{i+1}</span>{title}<span aria-hidden="true">{current===i?"−":"+"}</span>
 {current===i&&<motion.span className="copy" initial={{opacity:0}} animate={{opacity:1}}>{copy}</motion.span>}
 </button>)}</div>
 <figure onPointerMove={e=>{const el=e.currentTarget,b=el.getBoundingClientRect();el.style.setProperty("--ry",((e.clientX-b.left)/b.width-.5)*18+"deg");el.style.setProperty("--rx",(.5-(e.clientY-b.top)/b.height)*12+"deg")}} onPointerLeave={e=>{e.currentTarget.style.cssText=""}}><motion.img key={current} initial={{y:8}} animate={{y:0}} src={"/"+screens[current][0]+".webp"} alt={"Captura do app • "+screens[current][1]} width="660" height="1467" loading="lazy"/></figure>
 </section>
}
function Shield({result}){
 const ref=React.useRef(null)
 const reduce=useReducedMotion()
 React.useEffect(()=>{
  const canvas=ref.current
  if(reduce||!canvas)return
  let dispose,closed=false
  const watcher=new IntersectionObserver(([entry])=>{
   if(!entry.isIntersecting)return
   watcher.disconnect()
   import('/scene.js').then(({mount})=>{if(!closed)dispose=mount(canvas)}).catch(()=>{})
  },{rootMargin:"360px"})
  watcher.observe(canvas)
  return ()=>{closed=true;watcher.disconnect();dispose?.()}
 },[reduce])
 return <div aria-hidden="true" className="model">
 {!reduce&&<canvas ref={ref} data-result={result} onWebGLContextLost={()=>{if(ref.current)ref.current.dataset.ready="false"}}/>}
 <img className="shield" loading="lazy" src="/escudo.webp" width="640" height="640" alt=""/>
 </div>
}
function Coast(){
 const path="M 795 342 C 1005 378 1170 430 1315 505 S 1451 669 1440 746 Q 1420 850 1310 965"
 return <svg viewBox="0 0 1672 941" preserveAspectRatio="xMidYMid slice" className="trail">
 <path d={path} pathLength="1" fill="none" stroke="#50E39C" strokeWidth="3" strokeDasharray=".12 .88"/>
 <circle r="5" fill="white"><animateMotion dur="6s" repeatCount="indefinite" path={path}/></circle>
 {[[800,342],[1110,405],[1315,505],[1440,746]].map(([x,y],i)=><circle key={x} cx={x} cy={y} r="5" fill="none" stroke="#5effbc" strokeWidth="2"><animate attributeName="r" values="4;31" dur="2.6s" begin={i*.45+'s'} repeatCount="indefinite"/><animate attributeName="opacity" values=".95;0" dur="2.6s" begin={i*.45+'s'} repeatCount="indefinite"/></circle>)}
 </svg>
}
function App(){
 const reduce=useReducedMotion()
 const checkId=React.useRef(0)
 const [message,set]=React.useState("Copiar SHA-256")
 const [fileStatus,status]=React.useState("")
 async function verify(e){
  const f=e.target.files[0]
  if(!f)return
  const id=++checkId.current
  status("Conferindo…")
  try{
   if(f.size!==17307383)return status("O tamanho não confere. Não instale esse arquivo.")
   const bytes=await crypto.subtle.digest("SHA-256",await f.arrayBuffer())
   const digest=Array.from(new Uint8Array(bytes),b=>b.toString(16).padStart(2,"0")).join("")
   if(id!==checkId.current)return
   status(digest===hash?"Arquivo idêntico ao APK publicado.":"O SHA-256 não confere. Não instale esse arquivo.")
  }catch{if(id===checkId.current)status("Não foi possível verificar o arquivo neste navegador.")}
 }
 return <MotionConfig reducedMotion="user">
 <div className="cover"><motion.div aria-hidden="true" className="coast" initial={reduce?false:{scale:1.04}} animate={{scale:1}} transition={{duration:1.4,ease:"easeOut"}}>{!reduce&&<Coast/>}</motion.div><header><a className="brand" href="/"><svg width="34" height="40" viewBox="0 0 34 40" aria-hidden="true"><path fill="#50E39C" d="M17 39Q1 24 1 16a16 16 0 1 1 32 0Q33 24 17 39"/><path fill="#081b17" d="M7 26l7-13 13-7-7 13z"/><path fill="white" d="M14 13l13-7-7 13z"/></svg>GeoShift</a><nav><a href="#app">O app</a><a href="#locais">Escolher local</a><a href="#instalar">Como instalar</a><a href={repo}>GitHub ↗</a></nav></header>
 <main><motion.article initial={reduce?false:{y:16}} animate={{y:0}} transition={{duration:.55}}><div className="badge"><i/> ANDROID 10+　/　V1.0.4</div>
 <h1>Seu GPS,<br/><em>onde quiser.</em></h1>
 <p>Escolha um endereço ou toque no mapa para simular sua localização em apps compatíveis. Sem root, anúncios ou cadastro.</p>
 <a className="cta" href={apk}><svg width="24" height="24" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 2v13m-6-6 6 6 6-6M3 15v6h18v-6"/></svg>Baixar APK <small>17,31 MB</small></a>
 <div className="meta">Direto do GitHub · Assinatura do GeoShift</div>
 <a className="check" href="#conferir">Verificar integridade do APK ↓</a></motion.article>
 <div className="position"><span>◎</span> Copacabana, RJ <small>22°58′ S　43°11′ W</small></div></main></div>
 <Gallery/>
 <Places/>
 <section id="instalar"><div className="tag">01 / PRIMEIROS PASSOS</div><h2>Como instalar</h2>
 <p className="upgrade"><strong>Já usava o app antes da versão 1.0.3?</strong> Exporte seus favoritos e guarde os perfis VPN antes de desinstalar a versão antiga. Já tem a 1.0.3? Abra o app com internet e toque no aviso de atualização. Se necessário, use Ajustes → Verificar atualização.</p>
 <div className="steps">{[["Abra o APK","Baixe no Android e permita a instalação por essa fonte apenas se confiar nela. Revogue a permissão depois."],["Escolha um lugar","No app, toque no mapa, procure um endereço ou digite coordenadas. A busca de municípios brasileiros funciona offline. Você não precisa voltar ao site."],["Ative o GPS virtual","Toque em Ativar GPS virtual. Na primeira vez, use Abrir configurações, selecione o GeoShift como app de localização simulada e volte. Se o menu estiver desativado, o app explica como habilitá-lo."]].map(([title,body],i)=><motion.div key={title} initial={reduce?false:{y:24}} whileInView={{y:0}} viewport={{once:true}} transition={{duration:.48,delay:i*.1}}><b>0{i+1}</b><h3>{title}</h3><p>{body}</p></motion.div>)}</div>
 <p>Alguns apps rejeitam localizações simuladas. Para mudar o IP, importe seu próprio perfil WireGuard. A VPN é opcional.</p></section>
 <section id="conferir"><Shield result={fileStatus.startsWith("Arquivo idêntico")?"ok":fileStatus.includes("Não instale")?"bad":""}/><div className="verify"><div className="tag">02 / INTEGRIDADE</div><h2>Confira o arquivo</h2><p>Compare o APK com a versão publicada. A verificação acontece no seu navegador, sem enviar o arquivo.</p>
 <code>{hash}</code><button onClick={async()=>{try{await navigator.clipboard.writeText(hash);set("Copiado ✓")}catch{set("Selecione o código acima")}}}>{message}</button>
 <label>Selecionar APK<input type="file" accept=".apk" onChange={verify}/></label><p role="status">{fileStatus}</p></div></section>
 <section className="faq"><div className="tag">03 / DÚVIDAS</div><h2>Antes de começar</h2>
 {[
 ["Como sei se há uma nova versão?", "A versão instalada aparece ao lado de GeoShift. Ao abrir o app, você recebe um aviso quando há uma versão mais recente no GitHub. Para consultar agora, abra Ajustes e toque em Verificar atualização."],
 ["O que acontece ao parar o GPS?", "O GeoShift remove os provedores de teste. O aparelho pode levar alguns instantes para receber uma nova posição real."],
 ["Funciona em todos os aplicativos?", "Depende do aplicativo. Alguns rejeitam posições simuladas ou usam outras fontes. No Android 15, um leitor externo recebeu a posição e compartilhou as coordenadas localmente. O WhatsApp não foi testado."],
 ["Quais dados saem do aparelho?", "A consulta de atualização acessa o GitHub sem enviar coordenadas. O mapa solicita imagens ao OpenStreetMap. Buscas e pontos podem passar pelo geocodificador do Android. A consulta manual de IP usa o ipify. O verificador desta página lê o APK localmente."],
 ["Como atualizo sem perder os favoritos?", "Na versão 1.0.3 ou mais recente, toque no aviso de atualização. O GeoShift baixa e verifica o APK. Se o Android pedir, permita a instalação por essa fonte e confirme. Não é preciso remover a versão com a mesma assinatura."]
 ].map(([question,answer])=><details key={question}><summary>{question}</summary><p>{answer}</p></details>)}
 </section>
 <footer>GeoShift © 2026 <a href={repo+"/releases/tag/v1.0.4"}>Ver publicação ↗</a><a href="https://www.openstreetmap.org/copyright">© OpenStreetMap</a></footer></MotionConfig>
}
createRoot(document.getElementById("root")).render(<App/>)
