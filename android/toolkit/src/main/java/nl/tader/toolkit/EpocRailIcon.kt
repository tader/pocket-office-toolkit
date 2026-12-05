package nl.tader.toolkit

import android.graphics.*
import android.graphics.drawable.Drawable

/** Small original line drawings, shared by every application's command rail. */
internal class EpocRailIcon(private val label:String):Drawable(){
 private val p=Paint(Paint.ANTI_ALIAS_FLAG)
 private var opacity=255
 override fun draw(c:Canvas){
  c.save();c.translate(bounds.left.toFloat(),bounds.top.toFloat());c.scale(bounds.width()/40f,bounds.height()/40f)
  val layer=c.saveLayerAlpha(0f,0f,40f,40f,opacity)
  p.strokeWidth=1.6f;p.strokeJoin=Paint.Join.ROUND;p.strokeCap=Paint.Cap.ROUND;p.color=EpocTheme().ink;p.alpha=255;p.style=Paint.Style.STROKE
  fun line(a:Float,b:Float,x:Float,y:Float)=c.drawLine(a,b,x,y,p)
  fun box(a:Float,b:Float,x:Float,y:Float)=c.drawRect(a,b,x,y,p)
  fun page(){p.style=Paint.Style.FILL;p.color=UiStyle.current().selection;c.drawRect(8f,7f,31f,34f,p);p.style=Paint.Style.STROKE;p.color=EpocTheme().ink;box(8f,7f,31f,34f);for(y in 14..28 step 5)line(12f,y.toFloat(),27f,y.toFloat())}
  when(label.trimEnd('…','.',' ')){
   "Gesprekken","Sessions","Sessies","Conversations"->{c.drawRoundRect(3f,5f,29f,25f,3f,3f,p);line(9f,25f,9f,32f);line(9f,32f,18f,25f);c.drawRoundRect(18f,19f,37f,33f,2f,2f,p);line(30f,33f,34f,38f);line(34f,38f,34f,33f)}
   "Bewaren","Save"->{box(5f,4f,35f,36f);box(11f,4f,28f,15f);box(11f,23f,29f,36f);line(24f,7f,24f,12f);line(15f,28f,25f,28f);line(15f,32f,25f,32f)}
   "Mappen","Map","Folders","Folder"->{val path=Path().apply{moveTo(4f,12f);lineTo(4f,6f);lineTo(16f,6f);lineTo(21f,12f);lineTo(36f,12f);lineTo(36f,34f);lineTo(4f,34f);close()};c.drawPath(path,p);line(5f,17f,35f,17f)}
   "Beantwoorden","Reply","Antwoord"->{line(17f,8f,5f,19f);line(5f,19f,17f,29f);line(5f,19f,23f,19f);c.drawArc(14f,18f,36f,40f,270f,115f,false,p)}
   "Postvak uit","Postvak Uit","Outbox"->{box(4f,25f,36f,36f);line(20f,28f,20f,5f);line(12f,13f,20f,5f);line(20f,5f,28f,13f);line(4f,25f,12f,25f);line(28f,25f,36f,25f)}
   "Adres","Address"->{c.drawRoundRect(4f,9f,36f,31f,3f,3f,p);line(9f,16f,31f,16f);line(9f,23f,23f,23f)}
   "Terug","Back"->{line(31f,20f,9f,20f);line(9f,20f,17f,12f);line(9f,20f,17f,28f)}
   "Vooruit","Forward"->{line(9f,20f,31f,20f);line(31f,20f,23f,12f);line(31f,20f,23f,28f)}
   "Vernieuwen","Refresh"->{c.drawArc(6f,6f,34f,34f,40f,285f,false,p);line(32f,6f,32f,16f);line(22f,16f,32f,16f)}
   "Som","Sum"->{line(31f,6f,9f,6f);line(9f,6f,23f,20f);line(23f,20f,9f,34f);line(9f,34f,31f,34f)}
   "Formule","Formula"->{p.style=Paint.Style.FILL;p.textSize=28f;p.typeface=Typeface.create("serif",Typeface.ITALIC);c.drawText("fx",4f,30f,p)}
   "Nieuw","New","New session","Nieuwe sessie"->{page();line(28f,23f,28f,37f);line(21f,30f,35f,30f)}
   "Bronnen"->{box(4f,5f,17f,16f);box(23f,24f,36f,35f);line(11f,16f,11f,29f);line(11f,29f,23f,29f);line(17f,10f,29f,10f);line(29f,10f,29f,24f)}
   "Zoeken","Find","Search"->{c.drawCircle(17f,16f,11f,p);line(25f,24f,36f,36f)}
   "Details"->{c.drawCircle(20f,20f,16f,p);c.drawCircle(20f,11f,1f,p);line(20f,17f,20f,30f);line(16f,30f,24f,30f)}
   "Instellingen"->{box(5f,8f,35f,33f);for(y in intArrayOf(14,21,28)){line(9f,y.toFloat(),31f,y.toFloat());box((if(y==21)23 else 14).toFloat(),y-2f,(if(y==21)27 else 18).toFloat(),y+2f)}}
   "Recent"->{box(6f,7f,27f,30f);box(11f,11f,32f,35f);c.drawCircle(26f,27f,9f,p);line(26f,21f,26f,27f);line(26f,27f,30f,29f)}
   "Nieuwe map"->{val path=Path().apply{moveTo(4f,13f);lineTo(4f,8f);lineTo(17f,8f);lineTo(21f,13f);lineTo(35f,13f);lineTo(35f,33f);lineTo(4f,33f);close()};p.style=Paint.Style.FILL;p.color=UiStyle.current().selection;c.drawPath(path,p);p.style=Paint.Style.STROKE;p.color=EpocTheme().ink;c.drawPath(path,p);line(20f,18f,20f,29f);line(14f,24f,26f,24f)}
   "Nieuw bestand"->{page();line(28f,23f,28f,37f);line(21f,30f,35f,30f)}
   "Android-app"->{c.drawRoundRect(8f,13f,32f,33f,3f,3f,p);c.drawArc(8f,5f,32f,23f,180f,180f,false,p);line(12f,6f,9f,2f);line(28f,6f,31f,2f);c.drawCircle(15f,11f,1f,p);c.drawCircle(25f,11f,1f,p);line(4f,16f,4f,28f);line(36f,16f,36f,28f);line(14f,34f,14f,38f);line(26f,34f,26f,38f)}
   "Week","Weergave","View","Wissel weergave","Switch view","Vandaag","Ga naar"->{box(6f,8f,34f,34f);line(6f,15f,34f,15f);line(12f,4f,12f,11f);line(28f,4f,28f,11f);if(label in listOf("Week","Weergave","View","Wissel weergave","Switch view")){for(x in intArrayOf(15,25))line(x.toFloat(),16f,x.toFloat(),34f);line(6f,25f,34f,25f)}else if(label=="Vandaag"){p.style=Paint.Style.FILL;c.drawRect(14f,20f,26f,29f,p)}else{line(12f,25f,29f,25f);line(23f,19f,29f,25f);line(23f,31f,29f,25f)}}
   "Werkblad"->{box(5f,6f,35f,34f);for(x in intArrayOf(14,24))line(x.toFloat(),6f,x.toFloat(),34f);for(y in intArrayOf(13,20,27))line(5f,y.toFloat(),35f,y.toFloat())}
   "Grafiek"->{line(5f,5f,5f,34f);line(5f,34f,36f,34f);box(10f,23f,16f,33f);box(20f,15f,26f,33f);box(30f,7f,36f,33f)}
   "Sorteren"->{line(10f,5f,10f,34f);line(5f,11f,10f,5f);line(15f,11f,10f,5f);line(30f,5f,30f,34f);line(25f,28f,30f,34f);line(35f,28f,30f,34f);line(17f,13f,23f,13f);line(17f,26f,23f,26f)}
   "Afdrukken"->{box(11f,4f,29f,15f);c.drawRoundRect(4f,14f,36f,30f,3f,3f,p);p.style=Paint.Style.FILL;p.color=UiStyle.current().selection;c.drawRect(10f,23f,30f,37f,p);p.style=Paint.Style.STROKE;p.color=EpocTheme().ink;box(10f,23f,30f,37f);line(14f,28f,26f,28f);line(14f,32f,26f,32f)}
   // Mijnenveger: a covered 3×3 field with the "new" plus; ascending level steps; a stopwatch; a pennant flag.
   "Nieuw spel"->{p.style=Paint.Style.FILL;p.color=UiStyle.current().selection;c.drawRect(5f,5f,29f,29f,p);p.style=Paint.Style.STROKE;p.color=EpocTheme().ink;box(5f,5f,29f,29f);for(i in 1..2){line(5f+i*8f,5f,5f+i*8f,29f);line(5f,5f+i*8f,29f,5f+i*8f)};p.style=Paint.Style.FILL;p.color=EpocTheme().paper;c.drawRect(22f,22f,37f,37f,p);p.style=Paint.Style.STROKE;p.color=EpocTheme().ink;line(30f,24f,30f,37f);line(23.5f,30.5f,36.5f,30.5f)}
   "Niveau"->{p.style=Paint.Style.FILL;p.color=UiStyle.current().selection;c.drawRect(6f,25f,13f,34f,p);c.drawRect(17f,16f,24f,34f,p);p.style=Paint.Style.STROKE;p.color=EpocTheme().ink;box(6f,25f,13f,34f);box(17f,16f,24f,34f);box(28f,6f,35f,34f);line(4f,34f,37f,34f)}
   "Beste tijden"->{c.drawCircle(20f,23f,13f,p);box(17f,4f,23f,7f);line(20f,7f,20f,10f);line(30f,10f,33f,7f);line(20f,23f,20f,15f);line(20f,23f,26f,26f);p.style=Paint.Style.FILL;c.drawCircle(20f,23f,1.6f,p)}
   "Vlag-modus"->{val flag=Path().apply{moveTo(13f,6f);lineTo(33f,13f);lineTo(13f,20f);close()};p.style=Paint.Style.FILL;p.color=UiStyle.current().selection;c.drawPath(flag,p);p.style=Paint.Style.STROKE;p.color=EpocTheme().ink;c.drawPath(flag,p);line(13f,5f,13f,34f);line(7f,34f,21f,34f);line(10f,30f,16f,30f)}
   "Spelling"->{box(6f,5f,31f,35f);line(11f,5f,11f,35f);p.style=Paint.Style.FILL;p.typeface=Typeface.DEFAULT_BOLD;p.textSize=17f;c.drawText("Ab",13f,22f,p);p.style=Paint.Style.STROKE;line(18f,28f,22f,32f);line(22f,32f,35f,19f)}
   "Afbeelding"->{box(5f,7f,35f,33f);c.drawCircle(14f,15f,3f,p);line(6f,31f,18f,20f);line(18f,20f,25f,26f);line(25f,26f,30f,21f);line(30f,21f,35f,26f)}
   "Plakken","Paste"->{box(9f,8f,31f,36f);p.style=Paint.Style.FILL;p.color=UiStyle.current().selection;c.drawRect(15f,4f,25f,11f,p);p.style=Paint.Style.STROKE;p.color=EpocTheme().ink;box(15f,4f,25f,11f);for(y in intArrayOf(18,23,28))line(14f,y.toFloat(),26f,y.toFloat())}
   "Stop uitvoering","Stop run","Stop","Stoppen"->{c.drawCircle(20f,20f,15f,p);p.style=Paint.Style.FILL;c.drawRect(14f,14f,26f,26f,p)}
   "Opname starten / stoppen","Start / stop recording"->{c.drawCircle(20f,20f,15f,p);p.style=Paint.Style.FILL;c.drawCircle(20f,20f,7f,p)}
   "Afspelen / stoppen","Play / stop"->{c.drawCircle(20f,20f,15f,p);val triangle=Path().apply{moveTo(16f,12f);lineTo(28f,20f);lineTo(16f,28f);close()};p.style=Paint.Style.FILL;c.drawPath(triangle,p)}
   "Zijknop instellen","Set up side button"->{c.drawRoundRect(7f,5f,31f,35f,4f,4f,p);line(31f,14f,35f,14f);line(35f,14f,35f,22f);line(35f,22f,31f,22f);line(13f,30f,25f,30f)}
   "Activiteit","Activity"->{val path=Path().apply{moveTo(3f,21f);lineTo(11f,21f);lineTo(15f,9f);lineTo(22f,32f);lineTo(26f,17f);lineTo(29f,21f);lineTo(37f,21f)};c.drawPath(path,p)}
   "Archiveren","Archive"->{p.style=Paint.Style.FILL;p.color=UiStyle.current().selection;c.drawRect(4f,7f,36f,14f,p);p.style=Paint.Style.STROKE;p.color=EpocTheme().ink;box(4f,7f,36f,14f);box(7f,14f,33f,34f);line(16f,20f,24f,20f)}
   "Verbinden","Connect"->{line(3f,20f,10f,20f);box(10f,13f,18f,27f);line(18f,16f,25f,16f);line(18f,24f,25f,24f);p.style=Paint.Style.FILL;p.color=UiStyle.current().selection;c.drawRect(25f,11f,31f,29f,p);p.style=Paint.Style.STROKE;p.color=EpocTheme().ink;box(25f,11f,31f,29f);line(31f,20f,37f,20f)}
   "Verbreken","Disconnect"->{line(3f,20f,8f,20f);box(8f,13f,15f,27f);line(15f,16f,19f,16f);line(15f,24f,19f,24f);box(26f,11f,32f,29f);line(32f,20f,37f,20f);line(19f,34f,24f,6f)}
   "Nieuwe host","New host"->{box(5f,7f,29f,17f);box(5f,21f,29f,31f);p.style=Paint.Style.FILL;c.drawCircle(10f,12f,1.3f,p);c.drawCircle(10f,26f,1.3f,p);p.style=Paint.Style.STROKE;line(15f,12f,24f,12f);line(15f,26f,24f,26f);line(32f,24f,32f,38f);line(25f,31f,39f,31f)}
   "Bewerken","Edit"->{val path=Path().apply{moveTo(7f,33f);lineTo(9f,25f);lineTo(26f,8f);lineTo(32f,14f);lineTo(15f,31f);close()};p.style=Paint.Style.FILL;p.color=UiStyle.current().selection;c.drawPath(path,p);p.style=Paint.Style.STROKE;p.color=EpocTheme().ink;c.drawPath(path,p);line(23f,11f,29f,17f);line(9f,25f,15f,31f)}
   "Publieke sleutel kopiëren","Copy public key"->{c.drawCircle(11f,24f,6f,p);line(17f,24f,34f,24f);line(30f,24f,30f,30f);line(25f,24f,25f,28f);box(21f,4f,30f,13f);p.style=Paint.Style.FILL;p.color=UiStyle.current().selection;c.drawRect(25f,8f,34f,17f,p);p.style=Paint.Style.STROKE;p.color=EpocTheme().ink;box(25f,8f,34f,17f)}
   "Appwinkel","App store"->{
    box(6f,16f,34f,35f);box(5f,7f,35f,16f);line(10f,7f,10f,16f);line(20f,7f,20f,16f);line(30f,7f,30f,16f);box(11f,22f,19f,35f);box(24f,22f,30f,28f)
   }
   "Hint"->{
    c.drawArc(RectF(9f,3f,31f,27f),180f,360f,false,p);line(9f,15f,14f,29f);line(31f,15f,26f,29f);line(14f,29f,26f,29f);line(15f,33f,25f,33f);line(17f,37f,23f,37f)
   }
   "Ongedaan maken","Undo"->{
    val path=Path().apply{moveTo(7f,15f);cubicTo(32f,5f,41f,30f,21f,33f)};c.drawPath(path,p);line(7f,15f,8f,5f);line(7f,15f,18f,18f)
   }
   else->page()
  }
  c.restoreToCount(layer);c.restore()
 }
 override fun setAlpha(alpha:Int){opacity=alpha;invalidateSelf()}
 override fun setColorFilter(filter:ColorFilter?){}
 @Suppress("DEPRECATION") override fun getOpacity()=PixelFormat.TRANSLUCENT
}
