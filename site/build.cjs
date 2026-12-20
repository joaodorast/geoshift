const fs = require('node:fs')
require('esbuild').buildSync({entryPoints:['main.jsx'],bundle:true,minify:true,outfile:'dist/app.js',define:{'process.env.NODE_ENV':'"production"'}})
for (const file of ['index.html','style.css','mapa.png']) fs.copyFileSync(file,'dist/'+file)
