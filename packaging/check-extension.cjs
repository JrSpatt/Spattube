const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const assert = require('node:assert/strict');
const root = path.join(__dirname, '..', 'extension');
const event = () => ({ addListener() {}, hasListener() { return false; } });
let listener;
const chrome = {
  permissions: {onAdded:event(), onRemoved:event()}, webRequest:{onHeadersReceived:event()},
  tabs:{onRemoved:event(), onUpdated:event()}, contextMenus:{onClicked:event()},
  runtime:{onInstalled:event(), onMessage:{addListener(f) { listener=f; }}}
};
const ctx = vm.createContext({URL, chrome, setTimeout, clearTimeout});
vm.runInContext(fs.readFileSync(path.join(root,'background.js'),'utf8'),ctx);
const get = () => {let data;listener({type:'media-list',tabId:17},{},v=>data=v);return data;};
const capture = (statusCode,url) => ctx.capture({tabId:17,url,statusCode,responseHeaders:[{name:'Content-Type',value:'video/mp4'}]});
capture(404,'https://media.example/absent.mp4'); assert.equal(get().length,0);
capture(206,'https://media.example/range.mp4'); assert.equal(get()[0].pageOnly,true); assert.equal(get()[0].url,null);
capture(200,'https://media.example/range.mp4?range=1-2');assert.equal(get().length,1);
capture(200,'https://media.example/whole.mp4');assert.equal(get()[0].url,'https://media.example/whole.mp4');
const buttons=[];const els={};let sent;
const current='https://www.youtube.com/watch?v=sample';
const el=()=>({append(x){buttons.push(x)},disabled:false});
const popup={URL,document:{getElementById:id=>els[id]??=el(),createElement:el},
 chrome:{tabs:{query:async()=>[{id:17,url:current}]},permissions:{contains:async()=>true},
 scripting:{executeScript:async()=>[]},runtime:{sendMessage:async msg=>{if(msg.type==='media-list')return get();sent=msg.url;return {ok:true}}}}};
vm.runInNewContext(fs.readFileSync(path.join(root,'popup.js'),'utf8'),popup);
setImmediate(async()=>{try{
 const button=buttons.find(b=>b.textContent.includes('sayfadan'));assert.ok(button);
 await button.onclick();assert.equal(sent,current);
 const direct=buttons.find(b=>b.textContent.startsWith('MP4'));assert.ok(direct);
 await direct.onclick();assert.equal(sent,'https://media.example/whole.mp4');
 console.log('Extension routing checks passed');
}catch(e){console.error(e);process.exitCode=1;}});
