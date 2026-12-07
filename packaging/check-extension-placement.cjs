const {readFileSync}=require('node:fs'),vm=require('node:vm'),assert=require('node:assert/strict');
const events={}, elements=[];
function box(left,top,width,height){return {left,top,width,height,right:left+width,bottom:top+height};}
let playerBox=box(0,80,800,450), widgetBox=box(710,45,90,30), metadata;
function node(){let n={dataset:{},style:{},classList:{toggle(){}},setAttribute(){},append(x){x.parentNode=this;x.isConnected=true},remove(){this.isConnected=false},isConnected:true,offsetWidth:90,offsetHeight:30,getBoundingClientRect:()=>widgetBox,before(x){this.previousElementSibling=x;this.nextElementSibling=null;x.isConnected=true},after(x){this.nextElementSibling=x;this.previousElementSibling=null;x.isConnected=true}};return n}
const player=node();player.getBoundingClientRect=()=>playerBox;player.contains=()=>false;player.closest=(selector)=>selector.includes("#primary-inner") ? metadata : null;
metadata=node();const loc={pathname:'/watch',search:'?v=1&list=mix',href:'https://example.com'};
const doc={body:node(),createElement(){let n=node();elements.push(n);return n},querySelector:(s)=>s==='#masthead-container'?null:player,addEventListener(k,f){events[k]=f}};
let corner="top-right";
const env={document:doc,location:loc,innerWidth:850,innerHeight:650,URLSearchParams,window:{addEventListener(k,f){events[k]=f}},MutationObserver:class{observe(){}},ResizeObserver:class{disconnect(){}observe(){}},chrome:{runtime:{sendMessage(m,cb){if(m.type==='settings')cb({corner})}}}};
vm.runInNewContext(readFileSync(require('node:path').join(__dirname,'../extension/content.js'),'utf8'),env);
const [,button,close,row]=elements;assert.equal(button.textContent,'İndir');assert.equal(metadata.previousElementSibling,row);assert.equal(row.style.visibility,'visible');
widgetBox=box(600,100,90,30);events.resize();assert.equal(row.style.visibility,'hidden');
metadata=node();widgetBox=box(710,45,90,30);loc.search='?v=2&list=mix';events['yt-navigate-finish']();assert.equal(metadata.previousElementSibling,row);assert.equal(row.style.visibility,'visible');
for(const c of ['bottom-right','bottom-left','top-left','top-right']){
 corner=c; const left=c.endsWith('left'),top=c.startsWith('top');widgetBox=box(left?0:710,top?45:535,90,30);
 events.focus();assert.equal(top?metadata.previousElementSibling:metadata.nextElementSibling,row);
 assert.equal(row.style.justifyContent,left?'flex-start':'flex-end');assert.equal(row.style.visibility,'visible');
}
doc.fullscreenElement=player;events.fullscreenchange();assert.equal(row.isConnected,false);doc.fullscreenElement=null;events.fullscreenchange();
close.onclick({stopPropagation(){}});events.resize();assert.equal(row.isConnected,false);
loc.pathname='/shorts/3';playerBox=box(0,0,850,650);events['yt-navigate-finish']();assert.equal(row.style.visibility,'hidden');
playerBox=box(250,0,320,650);events.resize();assert.equal(row.style.visibility,'visible');assert.ok(parseFloat(row.style.left)>playerBox.right);
console.log('Placement checks passed');
