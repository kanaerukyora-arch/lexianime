package lexi
import android.app.Activity
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import org.json.*
import java.util.Calendar

const val LEN=1440
val DAYS=listOf("Senin","Selasa","Rabu","Kamis","Jumat","Sabtu","Minggu")
val DEF=mapOf("theme" to "dark","accent" to "sakura","motion" to "1","autoplay" to "1","skip" to "0","notif" to "1","quality" to "720p","sub" to "Indonesia")
fun fmt(s:Int)="%02d:%02d".format(s/60,s%60)
class Hist(val a:Anime,val ep:Int,val t:Int)
fun Anime.json()=JSONObject().put("t",title).put("l",link).put("p",poster).put("s",st)
fun JSONObject.anime()=Anime(getString("t"),getString("l"),getString("p"),optString("s"))

class Store(c:android.content.Context){
 private val sp=c.getSharedPreferences("lexi",0)
 private fun arr(k:String)=try{JSONArray(sp.getString(k,"[]"))}catch(e:Exception){JSONArray()}
 private fun read(k:String)=JSONObject(sp.getString(k,"{}")!!).let{o->o.keys().asSequence().associateWith{o.getString(it)}}
 var cfg by mutableStateOf(DEF+read("cfg"))
 var list by mutableStateOf(arr("list2").let{a->List(a.length()){a.getJSONObject(it).anime()}})
 var hist by mutableStateOf(try{arr("hist3").let{a->List(a.length()){a.getJSONObject(it).run{Hist(anime(),getInt("ep"),getInt("t"))}}}}catch(e:Exception){emptyList<Hist>()})
 var toast by mutableStateOf("")
 init{(list+hist.map{it.a}).forEach{CACHE[it.id]=it}}
 fun save()=sp.edit().putString("cfg",JSONObject(cfg).toString()).putString("list2",JSONArray(list.map{it.json()}).toString()).putString("hist3",JSONArray(hist.map{it.a.json().put("ep",it.ep).put("t",it.t)}).toString()).apply()
 fun set(k:String,v:String){cfg=cfg+(k to v);save()}
 fun mark(a:Anime){val has=list.any{it.id==a.id};toast=if(has)"Dihapus dari daftar" else "Ditambahkan ke daftar saya";list=if(has)list.filter{it.id!=a.id} else listOf(a)+list;save()}
 fun watch(a:Anime,ep:Int,t:Int){hist=(listOf(Hist(a,ep,t))+hist.filter{it.a.id!=a.id}).take(40);save()}
}
class MainActivity:ComponentActivity(){override fun onCreate(b:Bundle?){super.onCreate(b);val s=Store(this);setContent{App(s)}}}

@Composable fun load(retry:Int,path:String,vararg q:Pair<String,String>):Load{
 val k=Api.key(path,q)
 var r by remember(k,retry){mutableStateOf(if(retry==0)Api.peek(k)?.let{Load(it)}?:Load() else Load())}
 LaunchedEffect(k,retry){if(r.data!=null)return@LaunchedEffect
  r=try{Load(Api.fetch(path,q,retry>0))}catch(e:CancellationException){throw e}catch(e:Exception){Load(err=e.message?:"Periksa koneksi")}}
 return r}

@Composable fun App(s:Store){
 var stack by remember{mutableStateOf(listOf("home"))};val route=stack.last()
 val go:(String)->Unit={if(it!=route)stack=stack+it}
 BackHandler(stack.size>1){stack=stack.dropLast(1)}
 val p=pal(s.cfg["theme"]!!,s.cfg["accent"]!!);val motion=s.cfg["motion"]=="1"
 val bg by animateColorAsState(p.bg,tween(400),label="bg")
 MaterialTheme(colorScheme=if(s.cfg["theme"]=="light")lightColorScheme(primary=p.accent) else darkColorScheme(primary=p.accent)){
 CompositionLocalProvider(LocalPal provides p,LocalMotion provides motion,LocalFonts provides loadFonts(),LocalContentColor provides p.text){
  Box(Modifier.fillMaxSize().background(bg).background(Brush.linearGradient(listOf(Color.Transparent,p.accent.copy(.09f),Color.Transparent).reversed())).systemBarsPadding()){
   Column{
    Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically){
     val pop=remember{Animatable(if(motion)0f else 1f)};LaunchedEffect(Unit){pop.animateTo(1f,tween(900,easing=Ease))}
     Box(Modifier.graphicsLayer{scaleX=.4f+.6f*pop.value;scaleY=scaleX;rotationZ=-30*(1-pop.value)}.size(34.dp).clip(RoundedCornerShape(11.dp)).background(Brush.linearGradient(listOf(p.accent,p.accent2))),Alignment.Center){T("L",20,800,p.on,head=true)}
     Spacer(Modifier.width(10.dp));T("Lexi",22,800,head=true);T("anime",22,800,p.accent,head=true);Spacer(Modifier.weight(1f))
     listOf("cal" to "jadwal","mark" to "daftar").forEach{(i,r)->Box(Modifier.padding(start=8.dp).size(42.dp).tap(.9f,CircleShape){go(r)}.background(p.surface),Alignment.Center){Ic(i)}}
    }
    AnimatedContent(route,Modifier.weight(1f),transitionSpec={(fadeIn(tween(if(motion)550 else 0,if(motion)180 else 0,Ease))+slideInVertically(tween(if(motion)550 else 0,if(motion)180 else 0,Ease)){40}) togetherWith fadeOut(tween(if(motion)180 else 0))},label="page"){r->Page(r,s,go)}
   }
   Row(Modifier.align(Alignment.BottomCenter).padding(10.dp).height(68.dp).clip(RoundedCornerShape(24.dp)).background(p.surface.copy(.96f)).border(1.dp,p.line,RoundedCornerShape(24.dp)).padding(6.dp)){
    listOf(Triple("home","Beranda","home"),Triple("cari","Cari","search"),Triple("genre","Genre","grid"),Triple("riwayat","Riwayat","clock"),Triple("atur","Atur","gear")).forEach{(r,l,i)->
     val on=route==r;val k by animateFloatAsState(if(on)1f else 0f,tween(350,easing=Ease),label="tab");val c=if(on)p.accent else p.muted
     Column(Modifier.weight(1f).fillMaxHeight().tap(.92f){stack=if(r=="home")listOf(r) else listOf("home",r)},Arrangement.Center,Alignment.CenterHorizontally){
      Ic(i,c,m=Modifier.offset(y=(-2*k).dp).scale(1+.12f*k));T(l,11,600,c);Box(Modifier.size((18*k).dp,3.dp).background(p.accent,CircleShape))}}
   }
   if(route.startsWith("web/"))byId(route.removePrefix("web/"))?.let{Web(it){stack=stack.dropLast(1)}}
   if(s.toast.isNotEmpty()){LaunchedEffect(s.toast){delay(2200);s.toast=""}
    Box(Modifier.align(Alignment.BottomCenter).padding(bottom=96.dp).reveal().background(p.text,CircleShape).padding(18.dp,11.dp)){T(s.toast,14,700,p.bg)}}
  }}}
}

/** Nonton = buka halaman gomunime di WebView. Navigasi ke domain lain (iklan) diblok, iframe player tidak. */
@Composable fun Web(a:Anime,close:()->Unit){val p=LocalPal.current;val ctx=LocalContext.current
 var custom by remember{mutableStateOf<View?>(null)};var cb by remember{mutableStateOf<WebChromeClient.CustomViewCallback?>(null)}
 var back by remember{mutableStateOf(false)};var prog by remember{mutableIntStateOf(0)}
 val wv=remember{WebView(ctx).apply{
  settings.javaScriptEnabled=true;settings.domStorageEnabled=true;settings.mediaPlaybackRequiresUserGesture=false;settings.setSupportMultipleWindows(false)
  webViewClient=object:WebViewClient(){
   override fun shouldOverrideUrlLoading(v:WebView?,r:WebResourceRequest?):Boolean{if(r==null||!r.isForMainFrame)return false;return r.url.host?.endsWith("gomunime.top")!=true}
   override fun doUpdateVisitedHistory(v:WebView?,u:String?,reload:Boolean){back=v?.canGoBack()==true}}
  webChromeClient=object:WebChromeClient(){
   override fun onShowCustomView(v:View?,c:CustomViewCallback?){custom=v;cb=c;(ctx as? Activity)?.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE}
   override fun onHideCustomView(){custom=null;cb=null;(ctx as? Activity)?.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED}
   override fun onProgressChanged(v:WebView?,n:Int){prog=n}}
  loadUrl(a.link)}}
 DisposableEffect(Unit){onDispose{(ctx as? Activity)?.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED;wv.loadUrl("about:blank");wv.onPause()}}
 BackHandler(custom!=null){cb?.onCustomViewHidden()}
 BackHandler(back&&custom==null){wv.goBack()}
 Box(Modifier.fillMaxSize().background(p.bg)){
  Column{
   Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically){
    Box(Modifier.size(42.dp).tap(.9f,CircleShape){close()},Alignment.Center){Ic("left")}
    T(a.title,15,700,m=Modifier.weight(1f).padding(horizontal=8.dp),lines=1)}
   if(prog in 1..99)LinearProgressIndicator({prog/100f},Modifier.fillMaxWidth().height(2.dp),color=p.accent)
   AndroidView({wv},Modifier.fillMaxWidth().weight(1f))}
  custom?.let{v->AndroidView({v},Modifier.fillMaxSize().background(Color.Black))}}
}

@Composable fun Card(a:Anime,go:(String)->Unit,m:Modifier=Modifier,i:Int=0)=Column(m.reveal(i).tap(.96f){go("anime/${a.id}")}){
 Box{Poster(a,Modifier.fillMaxWidth());Row(Modifier.fillMaxWidth().padding(9.dp),Arrangement.SpaceBetween){
  listOf("★ ${a.rating}" to false,(if(a.type=="Movie")"Movie" else "Ep ${a.aired}") to (a.status=="Ongoing")).forEach{(t,hot)->T(t,11,700,Color.White,Modifier.background(if(hot)LocalPal.current.accent else Color.Black.copy(.55f),RoundedCornerShape(7.dp)).padding(8.dp,3.dp))}}}
 T(a.title,14,700,m=Modifier.padding(top=10.dp),lines=1);T(a.genres.take(2).joinToString(" · ")+" · ${a.year}",12,color=LocalPal.current.muted,lines=1)}
fun LazyListScope.head(t:String,more:(()->Unit)?=null)=item{Row(Modifier.fillMaxWidth().padding(top=20.dp).reveal(),verticalAlignment=Alignment.CenterVertically){
 T(t,21,800,m=Modifier.weight(1f),head=true)
 if(more!=null)Box(Modifier.tap(.9f,RoundedCornerShape(50),more).padding(12.dp,6.dp)){T("Semua",13,700,LocalPal.current.accent)}}}
fun LazyListScope.row(l:List<Anime>,go:(String)->Unit)=item{LazyRow(horizontalArrangement=Arrangement.spacedBy(14.dp)){itemsIndexed(l){i,a->Card(a,go,Modifier.width(140.dp),i)}}}
fun LazyListScope.grid(l:List<Anime>,go:(String)->Unit)=items(l.chunked(2)){r->Row(horizontalArrangement=Arrangement.spacedBy(14.dp)){r.forEachIndexed{i,a->Card(a,go,Modifier.weight(1f),i)};if(r.size<2)Spacer(Modifier.weight(1f))}}
fun LazyListScope.spin()=item{Box(Modifier.fillMaxWidth().padding(40.dp),Alignment.Center){CircularProgressIndicator(color=LocalPal.current.accent)}}
fun LazyListScope.fail(e:String,again:()->Unit)=item{Column(Modifier.fillMaxWidth().padding(30.dp),Arrangement.spacedBy(14.dp),Alignment.CenterHorizontally){
 T("Gagal memuat: $e",13,color=LocalPal.current.muted);Btn("Coba lagi","spark",false,small=true){again()}}}
fun LazyListScope.loaded(l:Load?,again:()->Unit,body:LazyListScope.(List<Anime>)->Unit){val d=l?.data;val e=l?.err
 when{
  d!=null->if(d.isEmpty())item{Box(Modifier.fillMaxWidth().padding(40.dp),Alignment.Center){T("Tidak ada hasil",16,700)}} else body(d)
  e!=null->fail(e,again)
  else->spin()}}
@Composable fun ListRow(a:Anime,sub:String,lead:String="",progress:Float?=null,m:Modifier=Modifier,click:()->Unit){val p=LocalPal.current
 Row(m.reveal().tap(.97f,onClick=click).background(p.surface).border(1.dp,p.line,RoundedCornerShape(18.dp)).padding(12.dp),Arrangement.spacedBy(14.dp),Alignment.CenterVertically){
  if(lead.isNotEmpty())T(lead,20,800,p.accent,head=true);Poster(a,Modifier.width(58.dp),false,38)
  Column(Modifier.weight(1f)){T(a.title,14,700,lines=1);T(sub,12,color=p.muted,lines=1)
   if(progress!=null){val g=remember{Animatable(0f)};LaunchedEffect(Unit){g.animateTo(progress,tween(1100,200,Ease))}
    Box(Modifier.padding(top=9.dp).fillMaxWidth().height(5.dp).clip(CircleShape).background(p.surface2)){Box(Modifier.fillMaxWidth(g.value).fillMaxHeight().background(Brush.horizontalGradient(listOf(p.accent,p.accent2))))}}}}}

@Composable fun Hero(l:List<Anime>,go:(String)->Unit){var i by remember{mutableIntStateOf(0)};val motion=LocalMotion.current
 val fill=remember{Animatable(0f)};LaunchedEffect(i){fill.snapTo(0f);fill.animateTo(1f,tween(6000,easing=LinearEasing));i=(i+1)%l.size}
 Box(Modifier.fillMaxWidth().height(440.dp).clip(RoundedCornerShape(28.dp))){
  Crossfade(i,animationSpec=tween(if(motion)900 else 0),label="hero"){n->val a=l[n];val z=remember{Animatable(if(motion)1.2f else 1f)};LaunchedEffect(Unit){z.animateTo(1f,tween(7000,easing=LinearEasing))}
   Box(Modifier.fillMaxSize().drawBehind{art(a)}){T(a.k,260,800,Color.White.copy(.17f),Modifier.align(Alignment.TopEnd).scale(z.value))
    AsyncImage(a.poster,null,Modifier.fillMaxSize().graphicsLayer{scaleX=z.value;scaleY=z.value},contentScale=ContentScale.Crop)
    Box(Modifier.fillMaxSize().drawBehind{scrim()})
    Column(Modifier.align(Alignment.BottomStart).padding(22.dp,0.dp,22.dp,54.dp),Arrangement.spacedBy(10.dp)){
     T("✦ Sorotan #${n+1}",11,700,Color.White,Modifier.reveal(0));T(a.title,30,800,Color.White,Modifier.reveal(1),lines=3,head=true)
     T("★ ${a.rating}  ${a.year}  ${a.aired}/${a.eps} episode",13,600,Color.White,Modifier.reveal(2));T(a.syn,14,color=Color.White.copy(.82f),m=Modifier.reveal(3),lines=2)
     Row(Modifier.reveal(4),Arrangement.spacedBy(10.dp)){Btn("Tonton sekarang","play"){go("nonton/${a.id}/1")};Btn("Detail","info",false){go("anime/${a.id}")}}}}}
  Row(Modifier.align(Alignment.BottomStart).padding(22.dp),Arrangement.spacedBy(7.dp)){l.indices.forEach{n->val w by animateDpAsState(if(n==i)34.dp else 8.dp,tween(500,easing=Ease),label="dot")
   Box(Modifier.size(w,8.dp).clip(CircleShape).background(Color.White.copy(.3f)).clickable{i=n}){if(n==i)Box(Modifier.fillMaxWidth(fill.value).fillMaxHeight().background(Color.White))}}}}}

@Composable fun Page(route:String,s:Store,go:(String)->Unit){
 val p=LocalPal.current;val part=route.split("/");val r=part[0]
 var q by remember{mutableStateOf("")};var sq by remember{mutableStateOf("")};var retry by remember{mutableIntStateOf(0)}
 var status by remember{mutableStateOf("")};var sort by remember{mutableStateOf("populer")}
 var day by remember{mutableIntStateOf((Calendar.getInstance().get(Calendar.DAY_OF_WEEK)+5)%7)};var ask by remember{mutableStateOf<Pair<String,()->Unit>?>(null)}
 LaunchedEffect(q){delay(450);sq=q.trim()}
 ask?.let{(t,f)->AlertDialog({ask=null},{TextButton({f();ask=null}){Text("OK")}},dismissButton={TextButton({ask=null}){Text("Batal")}},title={Text(t)})}
 val again:()->Unit={retry++}
 /** Putar sungguhan: buka halaman gomunime di WebView. Pola link episode: {slug}-episode-{n} (dilihat dari endpoint home). */
 val web:(Anime,Int?)->Unit={a,e->val t=if(e==null||a.movie)a else Anime(a.title,"$SITE/${a.series}-episode-$e",a.poster,a.st);CACHE[t.id]=t;go("web/${t.id}")}
 val homeL=if(r=="home"||r=="anime"||r=="nonton")load(retry,"home") else null
 val ongL=if(r=="home"||r=="ongoing"||r=="jadwal")load(retry,"ongoing") else null
 val doneL=if(r=="home"||r=="tamat")load(retry,"completed") else null
 val genreL=if(r=="genre"&&part.size>1)load(retry,"genre","genre" to slug(part[1])) else null
 val searchL=if(r=="cari"&&sq.length>=2)load(retry,"search","q" to sq) else null
 LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(16.dp,4.dp,16.dp,110.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
  fun title(eye:String,t:String)=item{Column(Modifier.reveal()){T(eye.uppercase(),11,700,p.accent);T(t,30,800,head=true)}}
  fun empty(icon:String,t:String)=item{Column(Modifier.fillMaxWidth().padding(50.dp).reveal(),horizontalAlignment=Alignment.CenterHorizontally){
   Box(Modifier.offset(y=Loop(0f,-8f,2000).dp).size(84.dp).background(p.surface,RoundedCornerShape(26.dp)),Alignment.Center){Ic(icon,p.accent,34.dp)};T(t,22,800,head=true)}}
  fun chips(l:List<String>,sel:String,f:(String)->Unit)=item{LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){items(l){Chip(it,it==sel){f(it)}}}}
  when(r){
   "home"->{val o=ongL?.data;val h=homeL?.data;val d=doneL?.data
    val busy=listOf(ongL,homeL,doneL).any{it!=null&&it.busy}
    val bad=listOf(ongL,homeL,doneL).filterNotNull().firstOrNull{it.err!=null}
    if(!o.isNullOrEmpty())item{Hero(o.sortedByDescending{it.rating}.take(5),go)} else if(busy)spin()
    chips(GENRES,""){go("genre/$it")}
    if(s.hist.isNotEmpty()){head("Lanjutkan menonton");items(s.hist.take(8)){h2->ListRow(h2.a,"Episode ${h2.ep} · sisa ${fmt(LEN-h2.t)}",progress=h2.t/LEN.toFloat()){go("nonton/${h2.a.id}/${h2.ep}")}}}
    if(!h.isNullOrEmpty()){head("Rilis terbaru");row(h.take(20),go)}
    if(!o.isNullOrEmpty()){head("Sedang tayang"){go("ongoing")};row(o,go)}
    val all=((o?:emptyList())+(h?:emptyList())+(d?:emptyList())).distinctBy{it.id}
    if(all.isNotEmpty()){head("Top 10 minggu ini");item{LazyRow{itemsIndexed(all.sortedByDescending{it.rating}.take(10)){i,a->Row(verticalAlignment=Alignment.Bottom){T("${i+1}",88,800,p.accent.copy(.7f),head=true);Card(a,go,Modifier.width(140.dp),i)}}}}}
    if(!o.isNullOrEmpty()){head("Rilis hari ${DAYS[day]}");items(o.filter{it.day==day}){ListRow(it,it.genres[0],it.time){go("anime/${it.id}")}}}
    if(!d.isNullOrEmpty()){head("Sudah tamat, siap maraton"){go("tamat")};grid(d.take(12),go)}
    if(bad!=null)fail(bad.err!!,again)}
   "ongoing"->{title("Sedang tayang","Update terbaru");loaded(ongL,again){grid(it,go)}}
   "tamat"->{title("Sudah tamat","Siap maraton");loaded(doneL,again){grid(it,go)}}
   "cari"->{title("Pencarian","Mau nonton apa hari ini?")
    item{BasicTextField(q,{q=it},Modifier.fillMaxWidth().background(p.surface,RoundedCornerShape(20.dp)).border(1.dp,if(q.isEmpty())p.line else p.accent,RoundedCornerShape(20.dp)).padding(20.dp,17.dp),singleLine=true,textStyle=TextStyle(p.text,17.sp),cursorBrush=SolidColor(p.accent),decorationBox={f->if(q.isEmpty())T("Ketik judul, genre, atau studio…",color=p.muted);f()})}
    chips(listOf("Ongoing","Tamat"),status){status=if(status==it)"" else it};chips(listOf("populer","terbaru","A-Z"),sort){sort=it}
    if(sq.length<2)empty("search","Ketik minimal 2 huruf") else{
     val local=CACHE.values.filter{a->(listOf(a.title,a.studio)+a.genres).joinToString(" ").contains(sq,true)}
     val found=((searchL?.data?:emptyList())+local).distinctBy{it.id}.filter{status==""||it.status==status}
     val rs=when(sort){"terbaru"->found.sortedByDescending{it.year};"A-Z"->found.sortedBy{it.title};else->found.sortedByDescending{it.rating}}
     if(rs.isNotEmpty())grid(rs,go) else if(searchL?.busy==true)spin() else{val e=searchL?.err;if(e!=null)fail(e,again) else empty("search","Tidak ketemu")}}}
   "genre"->if(part.size==1){title("Genre","Pilih suasana tontonanmu");items(GENRES.chunked(2)){r2->Row(horizontalArrangement=Arrangement.spacedBy(14.dp)){r2.forEach{g->val h=(GENRES.indexOf(g)*37+340)%360f
      Column(Modifier.weight(1f).height(112.dp).reveal(GENRES.indexOf(g)).tap{go("genre/$g")}.background(Brush.linearGradient(listOf(hsl(h,.72f,.48f),hsl(h+40,.7f,.22f)))).padding(16.dp),Arrangement.Bottom){T(g,19,800,Color.White,head=true);T("${CACHE.values.count{g in it.genres}} judul",12,color=Color.White)}};if(r2.size<2)Spacer(Modifier.weight(1f))}}}
    else{title("Genre",part[1]);chips(GENRES,part[1]){go("genre/$it")};loaded(genreL,again){l->grid(l.sortedByDescending{it.rating},go)}}
   "jadwal"->{title("Jadwal rilis","Episode baru tiap hari");chips(DAYS,DAYS[day]){day=DAYS.indexOf(it)}
    loaded(ongL,again){l->val d=l.filter{it.day==day}.sortedBy{it.time};if(d.isEmpty())empty("cal","Libur dulu") else items(d,key={it.id}){ListRow(it,"Episode ${minOf(it.aired+1,it.eps)} · ${it.genres[0]}",it.time){go("anime/${it.id}")}}}}
   "anime","nonton"->byId(part[1])?.let{a->val last=s.hist.find{it.a.id==a.id};val ep=part.getOrNull(2)?.toIntOrNull()
    if(ep!=null)item{Player(a,ep,s,go)} else item{Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).drawBehind{art(a)}.padding(20.dp)){Row(verticalAlignment=Alignment.Bottom){Poster(a,Modifier.width(118.dp).reveal());Column(Modifier.padding(start=18.dp)){T("${a.type} · ${a.status}",11,700,Color.White);T(a.title,26,800,Color.White,head=true);T(a.alt,13,color=Color.White);T("★ ${a.rating} · ${a.year} · ${a.aired}/${a.eps} eps",12,700,Color.White)}}}}
    item{Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){if(ep==null)Btn(if(last!=null)"Lanjut Episode ${last.ep}" else "Mulai nonton","play"){go("nonton/${a.id}/${last?.ep?:1}")}
      else{T(a.title,20,800,m=Modifier.weight(1f),head=true)};Btn(if(s.list.any{it.id==a.id})"Tersimpan" else "Daftar saya",if(s.list.any{it.id==a.id})"check" else "plus",false,s.list.any{it.id==a.id}){s.mark(a)}}}
    item{Btn(if(ep!=null)"Putar Ep $ep di gomunime" else "Putar di gomunime","tv",false){web(a,ep)}}
    if(a.ep!=null&&ep==null)item{Btn("Buka halaman serial","right",false){web(Anime(a.title,"$SITE/${a.series}",a.poster,a.st),null)}}
    if(ep==null){chips(a.genres,""){go("genre/$it")};head("Sinopsis")}
    item{T(a.syn,color=p.muted,m=Modifier.reveal())}
    if(ep==null)items(listOf("Studio" to a.studio,"Tayang" to "${DAYS[a.day]}, ${a.time} WIB","Subtitle" to "Indonesia · English")){(k,v)->Column(Modifier.fillMaxWidth().background(p.surface,RoundedCornerShape(14.dp)).padding(14.dp,12.dp)){T(k.uppercase(),11,color=p.muted);T(v,14,700)}}
    head("Daftar episode");items((1..a.aired).chunked(5)){rw->Row(horizontalArrangement=Arrangement.spacedBy(9.dp)){rw.forEach{n->Box(Modifier.weight(1f).height(46.dp).tap(.92f){go("nonton/${a.id}/$n")}.background(if(n==ep)p.accent else p.surface),Alignment.Center){T("$n",15,700,if(n==ep)p.on else if(last!=null&&n<last.ep)p.muted else p.text)}};repeat(5-rw.size){Spacer(Modifier.weight(1f))}}}
    if(ep==null){val pool=((homeL?.data?:emptyList())+CACHE.values).distinctBy{it.id}
     head("Mirip dengan ini");row(pool.filter{x->x.title!=a.title&&x.genres.any{it in a.genres}}.distinctBy{it.title}.sortedByDescending{it.rating}.take(10),go)}}
   "riwayat"->{title("Riwayat","Riwayat tontonan");if(s.hist.isEmpty())empty("clock","Belum ada riwayat") else{item{Btn("Hapus semua","trash",false,small=true){ask="Hapus semua riwayat tontonan?" to {s.hist=emptyList();s.save()}}}
     items(s.hist,key={it.a.id}){h->Row(Modifier.animateItem(),verticalAlignment=Alignment.CenterVertically){ListRow(h.a,"Episode ${h.ep} · ${fmt(h.t)} / ${fmt(LEN)}",progress=h.t/LEN.toFloat(),m=Modifier.weight(1f)){go("nonton/${h.a.id}/${h.ep}")}
       Box(Modifier.padding(start=8.dp).size(42.dp).tap(.9f,CircleShape){s.hist=s.hist-h;s.save();s.toast="Dihapus dari riwayat"}.background(p.surface),Alignment.Center){Ic("x")}}}}}
   "daftar"->{title("Daftar saya","Tersimpan untuk nanti");if(s.list.isEmpty())empty("mark","Daftarmu masih kosong") else grid(s.list,go)}
   "atur"->{title("Pengaturan","Atur sesukamu")
    head("Tema");chips(listOf("dark","light","amoled"),s.cfg["theme"]!!){s.set("theme",it)}
    head("Warna aksen");item{Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){ACCENTS.forEach{(n,c)->val on=s.cfg["accent"]==n;val z by animateFloatAsState(if(on)1.1f else 1f,label="sw");Box(Modifier.size(34.dp).scale(z).border(2.dp,if(on)Color(c.first) else Color.Transparent,CircleShape).padding(4.dp).clip(CircleShape).background(Color(c.first)).clickable{s.set("accent",n)})}}}
    head("Kualitas video");chips(listOf("360p","480p","720p","1080p"),s.cfg["quality"]!!){s.set("quality",it)}
    head("Bahasa subtitle");chips(listOf("Indonesia","English","Mati"),s.cfg["sub"]!!){s.set("sub",it)}
    items(listOf("motion" to "Animasi halus","autoplay" to "Putar otomatis episode berikutnya","skip" to "Lewati opening","notif" to "Episode baru")){(k,l)->Row(verticalAlignment=Alignment.CenterVertically){T(l,15,700,m=Modifier.weight(1f));Switch(s.cfg[k]=="1",{s.set(k,if(it)"1" else "0")})}}
    item{T("Kualitas, subtitle, autoplay, dan lewati opening dipakai pemutar simulasi. Data: gomunime.top lewat api.dinonic.web.id",12,color=p.muted)}
    item{Btn("Reset data","trash",false){ask="Reset semua pengaturan dan data?" to {s.list=emptyList();s.hist=emptyList();s.cfg=DEF;s.save()}}}}
  }
 }
}

/* Pemutar simulasi, sama seperti HTML. Untuk nonton sungguhan ada tombol "Putar di gomunime". */
@Composable fun Player(a:Anime,ep:Int,s:Store,go:(String)->Unit){val p=LocalPal.current
 var t by remember{mutableIntStateOf((s.hist.find{it.a.id==a.id&&it.ep==ep&&it.t<LEN-5}?.t?:0).let{if(s.cfg["skip"]=="1"&&it<90)90 else it})}
 var playing by remember{mutableStateOf(false)}
 LaunchedEffect(Unit){s.watch(a,ep,t)}
 DisposableEffect(Unit){onDispose{if(s.hist.any{it.a.id==a.id&&it.ep==ep})s.watch(a,ep,t)}}
 LaunchedEffect(playing){while(playing&&t<LEN){delay(1000);t++;if(t%5==0)s.watch(a,ep,t)}
  if(t>=LEN){playing=false;if(s.cfg["autoplay"]=="1"&&ep<a.aired)go("nonton/${a.id}/${ep+1}") else s.toast="Episode selesai"}}
 val pulse=Loop(0f,1f,2200,false);val breath=Loop(1f,1.12f,3000)
 Column(Modifier.reveal().clip(RoundedCornerShape(22.dp)).background(Color.Black)){
  Box(Modifier.fillMaxWidth().aspectRatio(16/9f).drawBehind{art(a)}.clickable{playing=!playing},Alignment.Center){
   T(a.k,150,800,Color.White.copy(.12f),Modifier.scale(if(playing)breath else 1f))
   val k by animateFloatAsState(if(playing)1f else 0f,tween(350,easing=Ease),label="big")
   Box(Modifier.graphicsLayer{alpha=1-k;scaleX=1+.6f*k;scaleY=scaleX}.drawBehind{drawCircle(p.accent.copy(.6f*(1-pulse)),size.minDimension/2+26.dp.toPx()*pulse)}.size(84.dp).background(p.accent,CircleShape),Alignment.Center){Ic("play",p.on,32.dp,true)}}
  Row(Modifier.padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically){
   Box(Modifier.size(38.dp).tap(.85f,CircleShape){playing=!playing},Alignment.Center){Ic(if(playing)"pause" else "play",Color.White)}
   T(fmt(t),12,color=Color.White)
   Slider(t.toFloat(),{t=it.toInt()},Modifier.weight(1f).padding(horizontal=8.dp),valueRange=0f..LEN.toFloat(),onValueChangeFinished={s.watch(a,ep,t)})
   T(fmt(LEN),12,color=Color.White)}}}
