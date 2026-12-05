package nl.tader.toolkit

import android.content.Context
import android.graphics.*
import android.os.*
import android.view.View
import java.time.LocalTime
import kotlin.math.*

/** No seconds animation: only the currently attached clock wakes once per minute. */
internal class EpocClock(context:Context):View(context){
 private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
 private val handler=Handler(Looper.getMainLooper())
 init{Ui.watch(this,"clock-locale"){invalidate()};UiStyle.watch(this,"clock-theme"){invalidate()}}
 private val tick=object:Runnable{override fun run(){invalidate();handler.postDelayed(this,60000-System.currentTimeMillis()%60000)}}
 override fun onAttachedToWindow(){super.onAttachedToWindow();tick.run()}
 override fun onDetachedFromWindow(){handler.removeCallbacks(tick);super.onDetachedFromWindow()}
 override fun onDraw(c:Canvas){super.onDraw(c);val d=resources.displayMetrics.density;val x=width/2f;val y=height/2f;val r=min(width,height)/2f-8*d
  if(r<=0)return
  paint.style=Paint.Style.FILL;paint.color=UiStyle.current().surface;c.drawCircle(x,y,r,paint)
  paint.style=Paint.Style.STROKE;paint.strokeWidth=d;paint.color=EpocTheme().ink;c.drawCircle(x,y,r,paint);c.drawCircle(x,y,r-3*d,paint)
  for(i in 0..11){val a=i*PI/6;val inner=r-(if(i%3==0)12 else 8)*d;c.drawLine(x+(sin(a)*inner).toFloat(),y-(cos(a)*inner).toFloat(),x+(sin(a)*(r-5*d)).toFloat(),y-(cos(a)*(r-5*d)).toFloat(),paint)}
  val now=LocalTime.now();val minute=now.minute*PI/30;val hour=(now.hour%12+now.minute/60.0)*PI/6
  paint.strokeCap=Paint.Cap.ROUND;paint.strokeWidth=3*d;c.drawLine(x,y,x+(sin(hour)*r*.54).toFloat(),y-(cos(hour)*r*.54).toFloat(),paint)
  paint.strokeWidth=1.7f*d;c.drawLine(x,y,x+(sin(minute)*r*.81).toFloat(),y-(cos(minute)*r*.81).toFloat(),paint)
  paint.style=Paint.Style.FILL;c.drawCircle(x,y,2.5f*d,paint);contentDescription=Ui.format("Klok %1\$s",now.format(java.time.format.DateTimeFormatter.ofLocalizedTime(java.time.format.FormatStyle.SHORT).withLocale(Ui.locale())))
 }
}
