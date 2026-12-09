const assert=require('node:assert/strict');
const fs=require('node:fs');
const vm=require('node:vm');
const script=fs.readFileSync(require('node:path').join(__dirname,'../editor.html'),'utf8').match(/<script>([\s\S]*)<\/script>/)[1];
const prefs=new Map(), samples=[];
let now=100;
function start(){
  const nodes=new Map();
  class Node {
    constructor(){this.listeners={};this.style={setProperty(){}};this.dataset={};this.hidden=true;this.offsetWidth=108;this.offsetHeight=123}
    addEventListener(e,fn){this.listeners[e]=fn}
    emit(e,v={}){this.listeners[e]?.({...v,type:e})}
    setAttribute(k,v){this[k]=v}
    append(){}
    getContext(){return {clearRect(){},fillRect(){},strokeRect(){}}}
    setPointerCapture(){}
    getBoundingClientRect(){return {left:20,top:130,width:320,height:320}}
  }
  const doc={getElementById(id){if(!nodes.has(id))nodes.set(id,new Node());return nodes.get(id)},querySelectorAll(){return []},createElement(){return new Node()},addEventListener(){}};
  const android={playSound:(kind,volume)=>samples.push({kind,volume}),savePng(){}};
  const c=vm.createContext({document:doc,window:{PixelForgeAndroid:android,innerWidth:360,innerHeight:600},performance:{now:()=>now},localStorage:{getItem:k=>prefs.get(k)||null,setItem:(k,v)=>prefs.set(k,v)}});
  vm.runInContext(script,c);
  return {e:expr=>vm.runInContext(expr,c), $:id=>doc.getElementById(id),event(kind,x,y){doc.getElementById('canvas').emit(kind,{clientX:25+x*10,clientY:135+y*10,pointerType:'touch',pointerId:1,isPrimary:true,button:0,preventDefault(){}})}};
}
let t=start();
assert.equal(t.$('soundLevel').textContent,'20%');
t.event('pointerdown',2,2);
assert.deepEqual(samples.pop(),{kind:'pixel',volume:.10400000000000001});
now+=50;t.event('pointermove',7,2);t.event('pointerup',7,2);
assert.equal(t.e('pixels.filter(Boolean).length'),6);
t.e("selectColor('#ff9b71')");now+=50;t.event('pointerdown',8,2);t.event('pointerup',8,2);
t.e("selectColor('#ffffff');selectTool('sample')");
t.event('pointerdown',2,2);
assert.equal(t.$('pickerLens').hidden,false);
assert.equal(t.$('pickerValue').textContent,'#262135');
assert.equal(t.e('color'),'#ffffff');
t.event('pointermove',8,2);
assert.equal(t.$('pickerValue').textContent,'#FF9B71');
assert.equal(t.e('color'),'#ffffff');
t.event('pointerup',8,2);
assert.equal(t.e('color'),'#ff9b71');
assert.equal(t.e('tool'),'brush');
assert.equal(t.$('pickerLens').hidden,true);
assert.equal(t.e('pixels.filter(Boolean).length'),7);
assert.equal(samples.at(-1).kind,'pick');
t.e("selectTool('sample')");
t.event('pointerdown',2,2);t.event('pointercancel',2,2);
assert.equal(t.e('color'),'#ff9b71');
assert.equal(t.$('pickerLens').hidden,true);
t.event('pointerdown',12,12);t.event('pointerup',12,12);
assert.equal(t.e('color'),'#ff9b71');
assert.equal(t.e('tool'),'sample');
t.event('pointerdown',2,2);t.event('pointermove',-2,2);assert.equal(t.$('pickerLens').hidden,true);t.event('pointerup',-2,2);
assert.equal(t.e('color'),'#ff9b71');
t.$('soundVolume').emit('input',{target:{value:'13'}});
assert.equal(t.$('soundLevel').textContent,'13%');
t.$('soundToggle').emit('click');
const saved=samples.length;
t.e("selectTool('brush')");now+=50;t.event('pointerdown',2,3);t.event('pointerup',2,3);
assert.equal(samples.length,saved);
t=start();assert.equal(t.$('soundLevel').textContent,'13%');assert.equal(t.$('soundToggle')['aria-pressed'],'true');
console.log('Pass: draw interpolation, picker hold/move/release and cancellation, transparent pixel, default volume, mute and persistence');
