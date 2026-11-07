import http from 'node:http';import fs from 'node:fs';import path from 'node:path';import {W}from './prepare.mjs';
const name='business-ontology-atomic-seven-repair-20261103.html',file=path.join(W,'public',name);
const server=http.createServer((req,res)=>{if(!['/'+name,'/'].includes(decodeURI(req.url.split('?')[0]))){res.writeHead(404);res.end();return;}res.writeHead(200,{'Content-Type':'text/html; charset=utf-8','Cache-Control':'no-store'});fs.createReadStream(file).pipe(res);});
server.listen(0,'127.0.0.1',()=>{const url='http://127.0.0.1:'+server.address().port+'/'+name;fs.writeFileSync(path.join(W,'preview.json'),JSON.stringify({url,pid:process.pid,scope:'single-file loopback preview'},null,2)+'\n');console.log(url);});
