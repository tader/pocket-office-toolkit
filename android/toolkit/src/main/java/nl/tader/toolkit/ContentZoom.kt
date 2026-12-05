package nl.tader.toolkit
import android.content.Context
import android.view.*
import android.widget.FrameLayout
import kotlin.math.roundToInt
class ContentZoom(context:Context,private val app:String,content:View):FrameLayout(context){
 private val prefs=context.getSharedPreferences("content-zoom",Context.MODE_PRIVATE)
 private var factor=prefs.getFloat(app,1f).coerceIn(.75f,2f)
 private val pinch=ScaleGestureDetector(context,object:ScaleGestureDetector.SimpleOnScaleGestureListener(){override fun onScale(d:ScaleGestureDetector):Boolean{setZoom(factor*d.scaleFactor);return true}})
 init{clipChildren=true;addView(content);transform()}
 fun value()=factor
 fun setZoom(v:Float){factor=v.coerceIn(.75f,2f);prefs.edit().putFloat(app,factor).apply();transform();requestLayout()}
 fun step(d:Int){val a=floatArrayOf(.75f,.9f,1f,1.1f,1.25f,1.5f,1.75f,2f);setZoom(if(d>0)a.firstOrNull{it>factor+.01f}?:2f else a.lastOrNull{it<factor-.01f}?:.75f)}
 private fun transform(){getChildAt(0)?.apply{pivotX=0f;pivotY=0f;scaleX=factor;scaleY=factor}}
 override fun onMeasure(w:Int,h:Int){val x=MeasureSpec.getSize(w);val y=MeasureSpec.getSize(h);setMeasuredDimension(x,y);getChildAt(0).measure(MeasureSpec.makeMeasureSpec((x/factor).roundToInt(),MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec((y/factor).roundToInt(),MeasureSpec.EXACTLY))}
 override fun onLayout(c:Boolean,l:Int,t:Int,r:Int,b:Int){getChildAt(0).apply{layout(0,0,measuredWidth,measuredHeight)}}
 override fun onInterceptTouchEvent(e:MotionEvent):Boolean{pinch.onTouchEvent(e);if(e.pointerCount>1||pinch.isInProgress)return true;return super.onInterceptTouchEvent(e)}
 override fun onTouchEvent(e:MotionEvent):Boolean{pinch.onTouchEvent(e);return true}
}
