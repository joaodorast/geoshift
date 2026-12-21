const fs=require('node:fs')
const assert=require('node:assert/strict')
const script=fs.readFileSync('main.jsx','utf8')
const apkPath=script.match(/const apk=repo\+"([^"]+)"/)[1]
const tag=apkPath.split('/')[3]
assert.match(tag,/^v\d+\.\d+\.\d+$/)
const hash=script.match(/const hash="([a-f0-9]{64})"/)[1]
const size=Number(script.match(/f.size!==(\d+)/)[1])
const base='https://github.com/joaodorast/geoshift'
assert.ok(script.includes('const repo="'+base+'"'))
const bundle=fs.readFileSync('dist/app.js','utf8')
assert.ok(bundle.includes(hash) && bundle.includes(apkPath))
for(const file of ['locais.js','scene.js','index.html','style.css','manrope.woff2','mapa.webp','busca.webp','vpn.webp','rio.webp','escudo.webp','icon.svg']){
 assert.ok(fs.statSync('dist/'+file).size>0,file)
}
async function run(){
 const res=await fetch('https://api.github.com/repos/joaodorast/geoshift/releases/tags/'+tag,{
   headers:process.env.GH_TOKEN ? {Authorization:'Bearer '+process.env.GH_TOKEN}:{},
   signal:AbortSignal.timeout(20000)
 })
 assert.equal(res.status,200)
 const release=await res.json()
 const file=release.assets.find(asset=>asset.browser_download_url===base+apkPath)
 assert.ok(file && file.state==='uploaded')
 assert.equal(file.size,size)
 assert.equal(file.digest,'sha256:'+hash)
 console.log('APK e arquivos conferidos',tag)
}
run().catch(error=>{console.error(error.message);process.exitCode=1})
