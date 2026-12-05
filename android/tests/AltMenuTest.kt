import nl.tader.toolkit.AltMenuState
import nl.tader.toolkit.MenuKeys
fun main(){
 val s=AltMenuState()
 s.down(true,false,0);check(s.up(true,false));check(!s.up(true,false))
 s.down(true,false,0);s.down(false,false,0);check(!s.up(true,false))
 s.down(true,true,0);check(!s.up(true,false))
 s.down(true,false,0);s.reset();check(!s.up(true,false))
 s.down(true,false,0);check(!s.up(true,true))
 println("PASS: Alt tap, single toggle, chord, modifier, focus loss, cancelled release")
 // Double tap: measured from the first release to the second press (hold time excluded); no triple; other keys or reset break it.
 val d=AltMenuState(400)
 fun tap(down:Long,up:Long):Boolean{d.down(true,false,0,down);check(d.up(true,false));return d.doubleTap(up)}
 check(!tap(1000,1250));check(tap(1450,1700)) // 200 ms gap, 450 ms up-to-up: still a double
 check(!tap(1800,1900)) // third tap starts a new pair
 check(!tap(5000,5100));check(!tap(5600,5700)) // 500 ms gap: two singles
 check(!tap(7000,7100));d.down(false,false,0,7150);check(!tap(7200,7300)) // other key in between
 check(!tap(9000,9100));d.reset();check(!tap(9200,9300))
 check(!tap(11000,11100));d.down(true,true,0,11150);d.up(true,false);check(!tap(11200,11300)) // Alt chord in between
 println("PASS: Alt double tap window, no triple, broken by other keys and reset")
 // Flat menu: a section header on top never traps the arrows.
 val rows=listOf(false,true,true,false,true) // header, item, item, header, item
 check(MenuKeys.first(rows)==1)
 check(MenuKeys.groupDelta(MenuKeys.RIGHT)==1&&MenuKeys.groupDelta(MenuKeys.LEFT)==-1)
 check(MenuKeys.itemDelta(MenuKeys.LEFT)==0&&MenuKeys.itemDelta(MenuKeys.RIGHT)==0)
 check(MenuKeys.groupDelta(MenuKeys.UP)==0&&MenuKeys.groupDelta(MenuKeys.DOWN)==0)
 check(MenuKeys.nextGroup(0,1,4)==1&&MenuKeys.nextGroup(0,-1,4)==3&&MenuKeys.nextGroup(3,1,4)==0)
 check(MenuKeys.nextItem(rows,2,1)==4);check(MenuKeys.nextItem(rows,4,1)==1);check(MenuKeys.nextItem(rows,1,-1)==4)
 check(MenuKeys.nextItem(listOf(false,false),0,1)==-1)
 println("PASS: Left/Right switch group, Up/Down skip section headers and wrap")
}
