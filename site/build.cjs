const fs = require('node:fs')
require('esbuild').buildSync({entryPoints:['main.jsx'],bundle:true,minify:true,external:['/scene.js','/locais.js'],outfile:'dist/app.js',define:{'process.env.NODE_ENV':'"production"'}})
require('esbuild').buildSync({entryPoints:['scene.js'],bundle:true,minify:true,format:'esm',outfile:'dist/scene.js'})
for (const file of ['icon.svg','vercel.json','index.html','style.css','mapa.webp','rio.webp','escudo.webp','busca.webp','vpn.webp']) fs.copyFileSync(file,'dist/'+file)
const font='node_modules/@fontsource-variable/manrope/'
fs.copyFileSync(font+'files/manrope-latin-wght-normal.woff2','dist/manrope.woff2')
fs.copyFileSync(font+'LICENSE','dist/manrope-license.txt')
require('./catalog.cjs')
