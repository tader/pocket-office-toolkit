package nl.tader.toolkit
class AltMenuState(private val doubleTapMs:Long=400) { private var pending=false;private var lastUp=-1L;private var secondTap=false
 /** [now] is the key-down event time; a double tap is measured from the previous clean Alt release to this press, so how long a key is held does not count. */
 fun down(alt:Boolean,otherModifier:Boolean,repeat:Int,now:Long=-1L){if(alt){if(repeat==0){pending=!otherModifier;secondTap=!otherModifier&&lastUp>=0&&now>=0&&now-lastUp in 0..doubleTapMs};if(otherModifier)lastUp=-1}else{pending=false;lastUp=-1;secondTap=false}}
 fun up(alt:Boolean,canceled:Boolean):Boolean {val toggle=alt&&pending&&!canceled;if(alt)pending=false;if(!toggle&&alt)secondTap=false;return toggle}
 /** Call after a clean Alt tap with its release time: true when this tap is the second of a pair; any other key in between breaks the pair. */
 fun doubleTap(now:Long):Boolean{val double=secondTap;secondTap=false;lastUp=if(double)-1 else now;return double}
 fun reset(){pending=false;lastUp=-1;secondTap=false}
}
/** Pure key model of the flat EPOC menu: Left/Right always switch group, Up/Down only move between selectable rows. */
object MenuKeys {
 const val UP=19;const val DOWN=20;const val LEFT=21;const val RIGHT=22
 fun groupDelta(key:Int)=when(key){LEFT->-1;RIGHT->1;else->0}
 fun itemDelta(key:Int)=when(key){UP->-1;DOWN->1;else->0}
 fun nextGroup(current:Int,delta:Int,size:Int)=if(size<=0)0 else ((current+delta)%size+size)%size
 /** Index of the first selectable row (section headers are not), or -1. */
 fun first(selectable:List<Boolean>)=selectable.indexOfFirst{it}
 fun nextItem(selectable:List<Boolean>,current:Int,delta:Int):Int{
  if(selectable.none{it})return -1;if(delta==0)return current
  var i=current;repeat(selectable.size){i=((i+delta)%selectable.size+selectable.size)%selectable.size;if(selectable[i])return i};return current
 }
}
