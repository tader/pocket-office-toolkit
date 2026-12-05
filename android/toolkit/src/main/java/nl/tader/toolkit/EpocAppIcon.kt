package nl.tader.toolkit

import android.content.Context
import android.graphics.*
import android.view.View

/** Original vector drawings inspired by the document silhouettes of EPOC. */
class EpocAppIcon(context:Context,private val name:String):View(context){
 private val paint=Paint(Paint.ANTI_ALIAS_FLAG)
 override fun onDraw(canvas:Canvas){
  super.onDraw(canvas);canvas.save();val scale=minOf(width/80f,height/65f);canvas.translate((width-80*scale)/2,(height-65*scale)/2);canvas.scale(scale,scale)
  // One stroke weight and join for every app icon, so the family reads as one set.
  fun stroke(){paint.style=Paint.Style.STROKE;paint.strokeWidth=1.6f;paint.strokeJoin=Paint.Join.ROUND;paint.strokeCap=Paint.Cap.ROUND;paint.color=EpocTheme().ink}
  fun polygon(vararg xy:Float){val path=Path();path.moveTo(xy[0],xy[1]);for(i in 2 until xy.size step 2)path.lineTo(xy[i],xy[i+1]);path.close();paint.style=Paint.Style.FILL;paint.color=UiStyle.current().selection;canvas.drawPath(path,paint);stroke();canvas.drawPath(path,paint)}
  fun line(x1:Float,y1:Float,x2:Float,y2:Float){stroke();canvas.drawLine(x1,y1,x2,y2,paint)}
  when(name){
   "System"->{
    // A stepped tab and a single rounded front make the silhouette legible at list size.
    val back=Path().apply{moveTo(10f,21f);quadTo(10f,17f,14f,17f);lineTo(30f,17f);lineTo(36f,23f);lineTo(66f,23f);quadTo(70f,23f,70f,27f);lineTo(70f,51f);quadTo(70f,55f,66f,55f);lineTo(14f,55f);quadTo(10f,55f,10f,51f);close()}
    paint.style=Paint.Style.FILL;paint.color=EpocTheme().paper;canvas.drawPath(back,paint);stroke();canvas.drawPath(back,paint)
    val front=RectF(10f,28f,70f,55f);paint.style=Paint.Style.FILL;paint.color=UiStyle.current().selection;canvas.drawRoundRect(front,3f,3f,paint);stroke();canvas.drawRoundRect(front,3f,3f,paint)
   }
   "Word"->{
    val page=Path().apply{moveTo(17f,6f);lineTo(52f,6f);lineTo(65f,19f);lineTo(65f,59f);lineTo(17f,59f);close()}
    paint.style=Paint.Style.FILL;paint.color=EpocTheme().paper;canvas.drawPath(page,paint);stroke();canvas.drawPath(page,paint)
    polygon(52f,6f,52f,19f,65f,19f)
    for(y in floatArrayOf(27f,34f,41f,48f))line(25f,y,57f,y)
    line(25f,55f,45f,55f)
   }
   "Sheet"->{
    val page=Path().apply{moveTo(17f,6f);lineTo(52f,6f);lineTo(65f,19f);lineTo(65f,59f);lineTo(17f,59f);close()}
    paint.style=Paint.Style.FILL;paint.color=EpocTheme().paper;canvas.drawPath(page,paint);stroke();canvas.drawPath(page,paint)
    polygon(52f,6f,52f,19f,65f,19f)
    polygon(24f,25f,58f,25f,58f,54f,24f,54f)
    for(x in floatArrayOf(35f,46f))line(x,25f,x,54f)
    for(y in floatArrayOf(35f,44f))line(24f,y,58f,y)
   }
   "Email"->{polygon(8f,15f,70f,15f,70f,57f,8f,57f);line(8f,15f,39f,39f);line(70f,15f,39f,39f);line(8f,57f,29f,32f);line(70f,57f,49f,32f)}
   "Chat"->{polygon(8f,8f,58f,8f,58f,38f,31f,38f,18f,49f,18f,38f,8f,38f);polygon(31f,24f,73f,24f,73f,50f,64f,50f,64f,60f,52f,50f,31f,50f);for(i in 0..2)line(38f,31f+i*6,66f,31f+i*6);line(16f,17f,48f,17f)}
   "Browser"->{
    val win=RectF(8f,9f,72f,58f);paint.style=Paint.Style.FILL;paint.color=EpocTheme().paper;canvas.drawRoundRect(win,4f,4f,paint)
    canvas.save();canvas.clipRect(8f,9f,72f,20f);paint.color=UiStyle.current().selection;canvas.drawRoundRect(win,4f,4f,paint);canvas.restore()
    stroke();canvas.drawRoundRect(win,4f,4f,paint);line(8f,20f,72f,20f)
    for(i in 0..2){paint.style=Paint.Style.FILL;paint.color=EpocTheme().ink;canvas.drawCircle(15f+i*6f,14.5f,1.6f,paint)}
    stroke();canvas.drawCircle(40f,39f,14f,paint);canvas.drawOval(RectF(33f,25f,47f,53f),paint);line(26f,39f,54f,39f)
   }
   "Memo"->{
    val recorder=RectF(13f,7f,67f,59f);paint.style=Paint.Style.FILL;paint.color=EpocTheme().paper;canvas.drawRoundRect(recorder,4f,4f,paint);stroke();canvas.drawRoundRect(recorder,4f,4f,paint)
    paint.style=Paint.Style.FILL;paint.color=UiStyle.current().selection;canvas.drawRoundRect(RectF(29f,14f,51f,39f),11f,11f,paint);stroke();canvas.drawRoundRect(RectF(29f,14f,51f,39f),11f,11f,paint)
    canvas.drawArc(RectF(24f,21f,56f,49f),0f,180f,false,paint);line(40f,49f,40f,54f);line(33f,54f,47f,54f)
   }
   "Agenda"->{
    // Upright desk calendar on the shared grid: selection header band, binder rings, 4×3 day grid, today's date in the header.
    val page=RectF(12f,11f,68f,62f);paint.style=Paint.Style.FILL;paint.color=EpocTheme().paper;canvas.drawRoundRect(page,4f,4f,paint)
    canvas.save();canvas.clipRect(12f,11f,68f,25f);paint.color=UiStyle.current().selection;canvas.drawRoundRect(page,4f,4f,paint);canvas.restore()
    stroke();canvas.drawRoundRect(page,4f,4f,paint);line(12f,25f,68f,25f)
    for(x in floatArrayOf(26f,40f,54f)){paint.style=Paint.Style.FILL;paint.color=EpocTheme().paper;canvas.drawRoundRect(x-2.2f,5f,x+2.2f,16f,2.2f,2.2f,paint);stroke();canvas.drawRoundRect(x-2.2f,5f,x+2.2f,16f,2.2f,2.2f,paint)}
    for(i in 1..3)line(12f+i*14f,25f,12f+i*14f,62f);for(i in 1..2)line(12f,25f+i*12.33f,68f,25f+i*12.33f)
    paint.style=Paint.Style.FILL;paint.color=EpocTheme().ink;paint.typeface=Typeface.DEFAULT_BOLD;paint.textSize=9f;paint.textAlign=Paint.Align.CENTER
    canvas.drawText(java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_MONTH).toString(),40f,22.5f,paint);paint.textAlign=Paint.Align.LEFT;paint.typeface=Typeface.DEFAULT
   }
   "SSH"->{
    // Terminal window in the Agenda family: selection title band, paper body, ">_" prompt.
    val win=RectF(8f,9f,72f,58f);paint.style=Paint.Style.FILL;paint.color=EpocTheme().paper;canvas.drawRoundRect(win,4f,4f,paint)
    canvas.save();canvas.clipRect(8f,9f,72f,20f);paint.color=UiStyle.current().selection;canvas.drawRoundRect(win,4f,4f,paint);canvas.restore()
    stroke();canvas.drawRoundRect(win,4f,4f,paint);line(8f,20f,72f,20f)
    paint.style=Paint.Style.FILL;paint.color=EpocTheme().ink;for(i in 0..2)canvas.drawCircle(15f+i*6f,14.5f,1.6f,paint)
    paint.strokeWidth=2.4f;paint.style=Paint.Style.STROKE;paint.strokeCap=Paint.Cap.ROUND;paint.strokeJoin=Paint.Join.ROUND
    canvas.drawPath(Path().apply{moveTo(18f,30f);lineTo(27f,37.5f);lineTo(18f,45f)},paint);canvas.drawLine(32f,46f,46f,46f,paint)
   }
   "FreeCell"->{
    canvas.save();canvas.rotate(-12f,31f,33f);polygon(12f,10f,47f,10f,47f,56f,12f,56f);canvas.restore()
    polygon(31f,10f,66f,10f,66f,56f,31f,56f)
    paint.style=Paint.Style.FILL;paint.color=EpocTheme().ink;paint.textSize=13f;paint.typeface=Typeface.DEFAULT_BOLD
    canvas.drawText("A",36f,25f,paint);canvas.drawText("♠",44f,45f,paint);paint.typeface=Typeface.DEFAULT
   }
   "Mijnenveger"->{
    // Field in the Agenda family: a 4×3 board, covered cells in the selection fill, an opened corner with a
    // "1" and a pennant flag on one covered cell, and a round mine with short spokes breaking the frame.
    val board=RectF(8f,9f,66f,55f);val cw=(board.width())/4f;val ch=(board.height())/3f
    paint.style=Paint.Style.FILL;paint.color=EpocTheme().paper;canvas.drawRoundRect(board,4f,4f,paint)
    val open=setOf(0,1,4);for(i in 0 until 12)if(i !in open){val x=board.left+(i%4)*cw;val y=board.top+(i/4)*ch;paint.style=Paint.Style.FILL;paint.color=UiStyle.current().selection;canvas.drawRect(x+1.5f,y+1.5f,x+cw-1.5f,y+ch-1.5f,paint)}
    stroke();canvas.drawRoundRect(board,4f,4f,paint);for(i in 1..3)line(board.left+i*cw,board.top,board.left+i*cw,board.bottom);for(i in 1..2)line(board.left,board.top+i*ch,board.right,board.top+i*ch)
    paint.style=Paint.Style.FILL;paint.color=EpocTheme().ink;paint.typeface=Typeface.DEFAULT_BOLD;paint.textSize=10f;paint.textAlign=Paint.Align.CENTER
    canvas.drawText("1",board.left+cw*1.5f,board.top+ch*.5f+3.6f,paint);paint.textAlign=Paint.Align.LEFT;paint.typeface=Typeface.DEFAULT
    val fx=board.left+cw*2+cw*.38f;val fy=board.top+ch*.22f;polygon(fx,fy,fx+cw*.45f,fy+ch*.2f,fx,fy+ch*.4f);line(fx,fy,fx,fy+ch*.62f)
    val mx=62f;val my=52f;paint.style=Paint.Style.FILL;paint.color=EpocTheme().paper;canvas.drawCircle(mx,my,9.5f,paint)
    stroke();for(k in 0 until 8){val a=Math.PI*k/4;canvas.drawLine(mx+(7*Math.cos(a)).toFloat(),my+(7*Math.sin(a)).toFloat(),mx+(11*Math.cos(a)).toFloat(),my+(11*Math.sin(a)).toFloat(),paint)}
    paint.style=Paint.Style.FILL;paint.color=EpocTheme().ink;canvas.drawCircle(mx,my,6.5f,paint);paint.color=EpocTheme().paper;canvas.drawCircle(mx-2.2f,my-2.2f,1.5f,paint)
   }
   else->{canvas.rotate(-15f,40f,32f);polygon(18f,6f,54f,6f,65f,17f,65f,58f,18f,58f);line(54f,6f,54f,17f);line(54f,17f,65f,17f);for(i in 0..5)line(25f,24f+i*5,57f,24f+i*5)}
  };canvas.restore()
 }
}
internal class ExtrasLabel(context:Context):View(context){
 override fun onDraw(canvas:Canvas){super.onDraw(canvas);canvas.drawColor(EpocTheme().ink);val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=EpocTheme().paper;textSize=11*resources.displayMetrics.scaledDensity;textAlign=Paint.Align.CENTER};canvas.save();canvas.rotate(-90f,width/2f,height/2f);canvas.drawText("Apps",width/2f,height/2f+p.textSize*.35f,p);canvas.restore()}
}
