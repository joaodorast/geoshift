import React from "react"
import {createRoot} from "react-dom/client"
const repo="https://github.com/joaodorast/geoshift"
const apk=repo+"/releases/download/v1.0.1/GeoShift-v1.0.1.apk"
const hash="30f2d67e85b40622e4ba3bb0fabdffca3121437418800cbe319da99fdf8dadf4"
import {motion, useReducedMotion, MotionConfig} from "framer-motion"
const screens=[
 ["mapa","Escolha o ponto","Toque no mapa ou digite coordenadas precisas. Ao parar a simulação, o Android volta a usar a localização do aparelho."],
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
 <figure><motion.img key={current} initial={{y:8}} animate={{y:0}} src={"/"+screens[current][0]+".webp"} alt={"Captura do app • "+screens[current][1]} width="660" height="1467" loading="lazy"/></figure>
 </section>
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
   if(f.size!==14354295)return status("O tamanho não confere. Não instale esse arquivo.")
   const bytes=await crypto.subtle.digest("SHA-256",await f.arrayBuffer())
   const digest=Array.from(new Uint8Array(bytes),b=>b.toString(16).padStart(2,"0")).join("")
   if(id!==checkId.current)return
   status(digest===hash?"Arquivo idêntico ao APK publicado.":"O SHA-256 não confere. Não instale esse arquivo.")
  }catch{if(id===checkId.current)status("Não foi possível verificar o arquivo neste navegador.")}
 }
 return <MotionConfig reducedMotion="user">
 <div className="cover"><motion.div aria-hidden="true" className="coast" initial={reduce?false:{scale:1.04}} animate={{scale:1}} transition={{duration:1.4,ease:"easeOut"}}/><header><a className="brand" href="/"><svg width="34" height="40" viewBox="0 0 34 40" aria-hidden="true"><path fill="#50E39C" d="M17 39Q1 24 1 16a16 16 0 1 1 32 0Q33 24 17 39"/><path fill="#081b17" d="M7 26l7-13 13-7-7 13z"/><path fill="white" d="M14 13l13-7-7 13z"/></svg>GeoShift</a><nav><a href="#app">O app</a><a href="#instalar">Como instalar</a><a href={repo}>GitHub ↗</a></nav></header>
 <main><motion.article initial={reduce?false:{y:16}} animate={{y:0}} transition={{duration:.55}}><div className="badge"><i/> ANDROID 10+　/　V1.0.1</div>
 <h1>Seu GPS,<br/><em>onde quiser.</em></h1>
 <p>Escolha um endereço ou toque no mapa para simular sua localização em apps compatíveis. Sem root, anúncios ou cadastro.</p>
 <a className="cta" href={apk}><svg width="24" height="24" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 2v13m-6-6 6 6 6-6M3 15v6h18v-6"/></svg>Baixar APK <small>14,35 MB</small></a>
 <div className="meta">Direto do GitHub · Assinatura de desenvolvimento</div>
 <a className="check" href="#conferir">Verificar integridade do APK ↓</a></motion.article>
 <div className="position"><span>◎</span> Copacabana, RJ <small>22°58′ S　43°11′ W</small></div></main></div>
 <Gallery/>
 <section id="instalar"><div className="tag">01 / PRIMEIROS PASSOS</div><h2>Como instalar</h2>
 <p className="upgrade"><strong>Já usa a versão 1.0.0?</strong> Exporte os favoritos e guarde os perfis WireGuard antes de desinstalar. A versão 1.0.1 usa outra assinatura de desenvolvimento.</p>
 <div className="steps">{[["Abra o APK","Baixe no Android e permita a instalação por essa fonte apenas se confiar nela. Revogue a permissão depois."],["Ative o modo desenvolvedor","Em Sobre o telefone, toque sete vezes no número da versão ou da compilação."],["Escolha o GeoShift","Nas opções do desenvolvedor, selecione o GeoShift como app de localização simulada. Abra o mapa e toque em Ativar GPS virtual."]].map(([title,body],i)=><div key={title}><b>0{i+1}</b><h3>{title}</h3><p>{body}</p></div>)}</div>
 <p>Alguns apps rejeitam localizações simuladas. Para mudar o IP, importe seu próprio perfil WireGuard. A VPN é opcional.</p></section>
 <section id="conferir"><img className="shield" loading="lazy" src="/escudo.webp" width="640" height="640" alt=""/><div className="verify"><div className="tag">02 / INTEGRIDADE</div><h2>Confira o arquivo</h2><p>Compare o APK com a versão publicada. A verificação acontece no seu navegador, sem enviar o arquivo.</p>
 <code>{hash}</code><button onClick={async()=>{try{await navigator.clipboard.writeText(hash);set("Copiado ✓")}catch{set("Selecione o código acima")}}}>{message}</button>
 <label>Selecionar APK<input type="file" accept=".apk" onChange={verify}/></label><p role="status">{fileStatus}</p></div></section>
 <section className="faq"><div className="tag">03 / DÚVIDAS</div><h2>Antes de começar</h2>
 {[
 ["O que acontece ao parar o GPS?", "O GeoShift remove os provedores de teste. O aparelho pode levar alguns instantes para receber uma nova posição real."],
 ["Funciona em todos os aplicativos?", "Depende do aplicativo. Alguns rejeitam posições simuladas ou usam outras fontes. No Android 15, um leitor externo recebeu a posição e compartilhou as coordenadas localmente. O WhatsApp não foi testado."],
 ["Quais dados saem do aparelho?", "O mapa solicita imagens ao OpenStreetMap. Buscas e pontos podem passar pelo geocodificador do Android. A consulta manual de IP usa o ipify. O verificador desta página lê o APK localmente."],
 ["Como atualizo sem perder os favoritos?", "As versões usam certificados de desenvolvimento que podem mudar. Exporte os favoritos e guarde os arquivos WireGuard originais antes de desinstalar uma versão antiga. Importe os dados após instalar a nova versão."]
 ].map(([question,answer])=><details key={question}><summary>{question}</summary><p>{answer}</p></details>)}
 </section>
 <footer>GeoShift © 2026 <a href={repo+"/releases/tag/v1.0.1"}>Ver publicação ↗</a><a href="https://www.openstreetmap.org/copyright">© OpenStreetMap</a></footer></MotionConfig>
}
createRoot(document.getElementById("root")).render(<App/>)
