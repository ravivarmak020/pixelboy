/* Pixelboy service worker: newest files when online, saved copy when offline. */
const CACHE='pixelboy-v1';
const FILES=['./','index.html','manifest.webmanifest','fonts/press-start-2p.woff2','icons/icon-180.png','icons/icon-192.png','icons/icon-512.png','icons/maskable-512.png'];
self.addEventListener('install',e=>{e.waitUntil(caches.open(CACHE).then(c=>c.addAll(FILES.map(f=>new Request(f,{cache:'reload'})))).then(()=>self.skipWaiting()));});
/* only remove Pixelboy's own old caches: other apps on the same github.io address keep theirs */
self.addEventListener('activate',e=>{e.waitUntil(caches.keys().then(k=>Promise.all(k.filter(n=>n.startsWith('pixelboy-')&&n!==CACHE).map(n=>caches.delete(n)))).then(()=>self.clients.claim()));});
self.addEventListener('fetch',e=>{
  const req=e.request,url=new URL(req.url);
  if(req.method!=='GET'||url.origin!==location.origin||!url.href.startsWith(self.registration.scope))return;
  const nav=req.mode==='navigate',check=url.search==='?check';
  const key=nav||check?'index.html':req;
  e.respondWith((async()=>{
    const c=await caches.open(CACHE);
    const net=fetch(req.url,{cache:'no-cache'}).then(async r=>{if(r.ok)await c.put(key,r.clone());return r;});
    let res;
    try{res=await Promise.race([net,new Promise((_,no)=>setTimeout(()=>no(new Error('slow')),4000))]);if(!res.ok)throw new Error('bad');}
    catch(err){res=(await c.match(key,{ignoreSearch:true}))||(await net);}
    if(nav)await c.put('__running__',res.clone());
    return res;
  })());
});
