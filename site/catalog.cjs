const fs=require("node:fs")
const assert=require("node:assert/strict")
const files=fs.readdirSync("favoritos").sort().flatMap(uf=>fs.readdirSync("favoritos/"+uf).sort().map(n=>uf+"/"+n))
assert.equal(files.length,5571)
const packs=files.map(file=>{
 const rows=JSON.parse(fs.readFileSync("favoritos/"+file))
 assert.equal(rows.length,6)
 assert.equal(new Set(rows.map(p=>p.slice(0,2).join(","))).size,6)
 for(const [lat,lon,label] of rows)assert.ok(Number.isFinite(lat)&&Math.abs(lat)<=90&&Number.isFinite(lon)&&Math.abs(lon)<=180&&label.length)
 return rows
})
const index=new Map(packs.map((r,i)=>[JSON.stringify(r[0]),i]))
assert.equal(index.size,packs.length)
const table=packs.map((r,i)=>[files[i].slice(3,-5),...r[0],r.slice(1).map(p=>{
 const key=index.get(JSON.stringify(p))
 assert.ok(Number.isInteger(key))
 return key
})])
fs.writeFileSync("dist/locais.js","export default "+JSON.stringify(table))

