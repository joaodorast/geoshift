import React from "react"
import {createRoot} from "react-dom/client"
const repo="https://github.com/joaodorast/geoshift"
const apk=repo+"/releases/download/v1.0.0/GeoShift-v1.0.0.apk"
const hash="184efd398f0a7fa17940db40f232b80f054e80593c605c8055af11551e463a7f"
function App(){
 const [message,set]=React.useState("Copiar SHA-256")
 const [fileStatus,status]=React.useState("")
 async function verify(e){
  const f=e.target.files[0]
  if(!f)return
  status("Conferindo…")
  try{
   if(f.size!==14354295)return status("O tamanho não confere. Não instale esse arquivo.")
   const bytes=await crypto.subtle.digest("SHA-256",await f.arrayBuffer())
   const digest=Array.from(new Uint8Array(bytes),b=>b.toString(16).padStart(2,"0")).join("")
   status(digest===hash?"Arquivo idêntico ao APK publicado.":"O SHA-256 não confere. Não instale esse arquivo.")
  }catch{status("Não foi possível verificar o arquivo neste navegador.")}
 }
 return <>
 <header><a className="brand" href="/"><svg width="34" height="40" viewBox="0 0 34 40" aria-hidden="true"><path fill="#65f3ac" d="M17 39Q1 24 1 16a16 16 0 1 1 32 0Q33 24 17 39"/><path fill="#081b17" d="M7 26l7-13 13-7-7 13z"/><path fill="white" d="M14 13l13-7-7 13z"/></svg>GeoShift</a><nav><a href="#instalar">Como instalar</a><a href={repo}>GitHub ↗</a></nav></header>
 <main><article><div className="badge"><i/> ANDROID 10+　/　V1.0.0</div>
 <h1>Seu GPS,<br/><em>onde quiser.</em></h1>
 <p>Escolha um endereço ou toque no mapa para simular sua localização em apps compatíveis. Sem root, anúncios ou cadastro.</p>
 <a className="cta" href={apk}><svg width="24" height="24" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 2v13m-6-6 6 6 6-6M3 15v6h18v-6"/></svg>Baixar APK <small>14,35 MB</small></a>
 <div className="meta">Direto do GitHub · Assinatura de desenvolvimento</div>
 <a className="check" href="#conferir">Verificar integridade do APK ↓</a></article>
 <figure><svg className="waves" viewBox="-300 -300 600 600" aria-hidden="true">{Array.from({length:24},(_,n)=><ellipse key={n} rx={117+n*11} ry={151+n*9} transform={'rotate('+ (n*3-42)+')'} />)}</svg><img src="/mapa.png" alt="Tela real do GeoShift com Copacabana selecionada no mapa"/></figure></main>
 <section id="instalar"><div className="tag">01 / PRIMEIROS PASSOS</div><h2>Como instalar</h2>
 <div className="steps">{[["Abra o APK","Baixe no Android e permita a instalação por essa fonte apenas se confiar nela. Revogue a permissão depois."],["Ative o modo desenvolvedor","Em Sobre o telefone, toque sete vezes no número da versão ou da compilação."],["Escolha o GeoShift","Nas opções do desenvolvedor, selecione o GeoShift como app de localização simulada. Abra o mapa e toque em Ativar GPS virtual."]].map(([title,body],i)=><div key={title}><b>0{i+1}</b><h3>{title}</h3><p>{body}</p></div>)}</div>
 <p>Alguns apps rejeitam localizações simuladas. Para mudar o IP, importe seu próprio perfil WireGuard. A VPN é opcional.</p></section>
 <section id="conferir"><div className="tag">02 / INTEGRIDADE</div><h2>Confira o arquivo</h2><p>Compare o APK com a versão publicada. A verificação acontece no seu navegador, sem enviar o arquivo.</p>
 <code>{hash}</code><button onClick={async()=>{try{await navigator.clipboard.writeText(hash);set("Copiado ✓")}catch{set("Selecione o código acima")}}}>{message}</button>
 <label>Selecionar APK<input type="file" accept=".apk" onChange={verify}/></label><p role="status">{fileStatus}</p></section>
 <footer>GeoShift © 2026 <a href={repo+"/releases/tag/v1.0.0"}>Versão e testes ↗</a><a href="https://www.openstreetmap.org/copyright">© OpenStreetMap</a></footer></>
}
createRoot(document.getElementById("root")).render(<App/>)
