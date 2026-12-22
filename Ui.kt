@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
package lexi
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

val Ease=CubicBezierEasing(.22f,1f,.36f,1f)
class Pal(val bg:Color,val surface:Color,val surface2:Color,val text:Color,val muted:Color,val accent:Color,val accent2:Color,val on:Color){val line=text.copy(.09f)}
val ACCENTS=mapOf("sakura" to Triple(0xFFFF4D6D,0xFFFFB347,0xFFFFFFFF),"violet" to Triple(0xFF8B5CF6,0xFF22D3EE,0xFFFFFFFF),"cyan" to Triple(0xFF06B6D4,0xFFA3E635,0xFF04222A),"lime" to Triple(0xFFA3E635,0xFF34D399,0xFF16210A),"amber" to Triple(0xFFF59E0B,0xFFFB7185,0xFF241703))
fun pal(theme:String,acc:String):Pal{val a=ACCENTS.getValue(acc)
 val c=when(theme){"light"->listOf(0xFFF5F3EF,0xFFFFFFFF,0xFFECE9F2,0xFF17141F,0xFF6C6880);"amoled"->listOf(0xFF000000,0xFF0E0E13,0xFF1A1A21,0xFFF4F2F9,0xFF9B97AE);else->listOf(0xFF0C0B12,0xFF191726,0xFF242134,0xFFF4F2F9,0xFF9B97AE)}
 return Pal(Color(c[0]),Color(c[1]),Color(c[2]),Color(c[3]),Color(c[4]),Color(a.first),Color(a.second),Color(a.third))}
val LocalPal=staticCompositionLocalOf{pal("dark","sakura")}
val LocalMotion=staticCompositionLocalOf{true}
class Fonts(val d:FontFamily,val b:FontFamily)
val LocalFonts=staticCompositionLocalOf{Fonts(FontFamily.SansSerif,FontFamily.SansSerif)}
@Composable fun loadFonts():Fonts{val am=LocalContext.current.assets
 fun fam(f:String)=if(am.list("")?.contains(f)==true)FontFamily(listOf(400,500,600,700,800).map{Font(f,am,FontWeight(it),variationSettings=FontVariation.Settings(FontVariation.weight(it)))}) else FontFamily.SansSerif
 return remember{Fonts(fam("bricolage.ttf"),fam("jakarta.ttf"))}}

@Composable fun T(s:String,size:Int=15,w:Int=400,color:Color=LocalPal.current.text,m:Modifier=Modifier,lines:Int=Int.MAX_VALUE,head:Boolean=false)=
 Text(s,m,maxLines=lines,overflow=TextOverflow.Ellipsis,style=TextStyle(color=color,fontSize=size.sp,fontWeight=FontWeight(w),fontFamily=if(head)LocalFonts.current.d else LocalFonts.current.b,lineHeight=(size*if(head)1.15 else 1.45).sp))
@Composable fun Ic(n:String,color:Color=LocalPal.current.text,size:Dp=20.dp,fill:Boolean=false,m:Modifier=Modifier){
 val p=remember(n){PathParser().parsePathString(ICONS[n]?:"").toPath()}
 Canvas(m.size(size)){scale(this.size.width/24f,Offset.Zero){drawPath(p,color,style=if(fill)Fill else Stroke(1.9f,cap=StrokeCap.Round,join=StrokeJoin.Round))}}}
/* :active scale + ripple */
@Composable fun Modifier.tap(down:Float=.95f,shape:Shape=RoundedCornerShape(16.dp),onClick:()->Unit):Modifier{
 val src=remember{MutableInteractionSource()};val pressed by src.collectIsPressedAsState()
 val s by animateFloatAsState(if(pressed&&LocalMotion.current)down else 1f,tween(200,easing=Ease),label="p")
 return scale(s).clip(shape).clickable(src,LocalIndication.current,onClick=onClick)}
/* .reveal */
@Composable fun Modifier.reveal(i:Int=0):Modifier{val on=LocalMotion.current
 val a=remember{Animatable(if(on)0f else 1f)};LaunchedEffect(Unit){a.animateTo(1f,tween(750,(i%8)*55,Ease))}
 return graphicsLayer{alpha=a.value;translationY=(1-a.value)*24.dp.toPx();scaleX=.985f+.015f*a.value;scaleY=scaleX}}
@Composable fun Loop(from:Float,to:Float,ms:Int,back:Boolean=true):Float{if(!LocalMotion.current)return from
 val v by rememberInfiniteTransition(label="l").animateFloat(from,to,infiniteRepeatable(tween(ms),if(back)RepeatMode.Reverse else RepeatMode.Restart),label="v");return v}
fun hsl(h:Float,s:Float,l:Float,a:Float=1f)=Color.hsl(h%360,s,l,a)
fun DrawScope.art(a:Anime){drawRect(Brush.linearGradient(listOf(hsl(a.h1,.72f,.46f),hsl(a.h1,.6f,.14f))))
 drawRect(Brush.radialGradient(listOf(hsl(a.h2,.85f,.62f,.9f),Color.Transparent),Offset(size.width*.8f,0f),size.maxDimension*.8f))
 var x=-size.height;while(x<size.width){drawLine(Color.White.copy(.05f),Offset(x,size.height),Offset(x+size.height*.47f,0f),2.dp.toPx());x+=18.dp.toPx()}
 drawRect(Brush.verticalGradient(.45f to Color.Transparent,1f to Color.Black.copy(.8f)))}
@Composable fun Poster(a:Anime,m:Modifier,title:Boolean=true,kanji:Int=100)=Box(m.aspectRatio(2/3f).clip(RoundedCornerShape(if(title)18.dp else 12.dp)).drawBehind{art(a)}){
 T(a.k,kanji,800,Color.White.copy(.3f),Modifier.align(Alignment.Center))
 AsyncImage(a.poster,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)}
fun DrawScope.scrim(){drawRect(Brush.verticalGradient(.35f to Color.Transparent,1f to Color.Black.copy(.85f)))}
@Composable fun Btn(label:String,icon:String?=null,primary:Boolean=true,on:Boolean=false,small:Boolean=false,click:()->Unit){val p=LocalPal.current;val sh=RoundedCornerShape(50)
 val c=if(primary)p.on else if(on)p.accent else p.text
 Row(Modifier.tap(shape=sh,onClick=click).background(if(primary)p.accent else p.text.copy(.09f)).border(1.dp,if(on)p.accent else Color.Transparent,sh).height(if(small)36.dp else 46.dp).padding(horizontal=if(small)14.dp else 22.dp),Arrangement.spacedBy(8.dp),Alignment.CenterVertically){
  if(icon!=null)Ic(icon,c,18.dp,icon=="play");T(label,if(small)13 else 15,700,c)}}
@Composable fun Chip(label:String,active:Boolean=false,click:()->Unit){val p=LocalPal.current;val bg by androidx.compose.animation.animateColorAsState(if(active)p.accent else p.surface,label="c")
 Box(Modifier.tap(.94f,RoundedCornerShape(50),click).background(bg).border(1.dp,p.line,RoundedCornerShape(50)).padding(15.dp,8.dp)){T(label,13,600,if(active)p.on else p.muted)}}
