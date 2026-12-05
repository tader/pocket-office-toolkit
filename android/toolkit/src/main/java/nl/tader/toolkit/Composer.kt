package nl.tader.toolkit

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

/** Shared chat composer (human and agent chat): one bordered field box holding a muted destination
 *  chip, an editor that grows to 4 lines and a square in-box send key with its "Enter" hint.
 *  The send key carries [send] as its tag, so it stays one logical command for menu and shortcuts. */
class ComposerView(context:Context,val send:EpocCommand):LinearLayout(context){
 private fun dp(n:Int)=(n*resources.displayMetrics.density+.5f).toInt()
 /** Small muted chip at the box's top-left ("Aan: Sam · Signal · Privé"). */
 val destination=TextView(context).apply{textSize=11f;setSingleLine(true);ellipsize=TextUtils.TruncateAt.END;includeFontPadding=false;setPadding(dp(5),dp(1),dp(5),dp(2))}
 val input=EditText(context).apply{background=null;setPadding(dp(2),dp(2),dp(2),dp(2));inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE or android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES;setSingleLine(false);minLines=1;maxLines=4;isVerticalScrollBarEnabled=true;textSize=14f}
 val sendButton=Button(context).apply{text="↵";textSize=16f;isAllCaps=false;includeFontPadding=false;minWidth=0;minimumWidth=0;minHeight=0;minimumHeight=0;setPadding(0,0,0,0);gravity=Gravity.CENTER;tag=send}
 private val enterHint=TextView(context).apply{text="Enter";textSize=10f;includeFontPadding=false;setPadding(0,0,dp(4),dp(2))}
 /** Owners may build [send] from fields assigned after construction: availability is read only once built. */
 private var built=false
 private val row=LinearLayout(context).apply{orientation=HORIZONTAL;gravity=Gravity.BOTTOM}
 init{
  orientation=VERTICAL;setPadding(dp(6),dp(6),dp(6),dp(6))
  addView(destination,LayoutParams(-2,-2).apply{bottomMargin=dp(3)})
  row.addView(input,LayoutParams(0,-2,1f));row.addView(enterHint,LayoutParams(-2,-2).apply{gravity=Gravity.BOTTOM});row.addView(sendButton,LayoutParams(dp(28),dp(28)).apply{gravity=Gravity.BOTTOM})
  addView(row,LayoutParams(-1,-2))
  UiStyle.bindText(input)
  sendButton.setOnClickListener{if(send.available()){(context as?EpocActivity)?.recordCommand(send);send.invokeCurrent()};refresh()}
  UiStyle.watch(this,"composer-theme"){paint()}
  UiStyle.watch(sendButton,"composer-send"){paint()}
  Ui.watch(sendButton,"composer-send-label"){sendButton.contentDescription=Ui.text(Ui.commandKey(send.label))+(send.shortcutLabel?.let{" · $it"}?:"")}
  built=true
 }
 /** Destination text; an empty value hides the chip. */
 fun destination(text:CharSequence){destination.text=text;destination.visibility=if(text.isEmpty())GONE else VISIBLE}
 /** Re-evaluate the send key after text or availability changes. */
 fun refresh()=NativeToolbar.refresh(this)
 private fun paint(){
  val t=UiStyle.current();val enabled=built&&send.available();val r=t.cornerRadiusDp*resources.displayMetrics.density;val stroke=maxOf(1,resources.displayMetrics.density.toInt())
  background=UiStyle.background(context,t.paper,stroke=true)
  destination.setTextColor(t.muted);destination.background=GradientDrawable().apply{setColor(t.surface);cornerRadius=r}
  enterHint.setTextColor(t.muted);enterHint.visibility=if(enabled)VISIBLE else INVISIBLE
  sendButton.isEnabled=enabled;sendButton.setTextColor(if(enabled)t.paper else t.disabled)
  sendButton.background=GradientDrawable().apply{setColor(if(enabled)t.ink else t.paper);cornerRadius=r;setStroke(stroke,if(enabled)t.ink else t.border)}
 }
}
