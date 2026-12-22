package lexi
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import org.json.*
import java.util.Calendar

const val LEN=1440
val DAYS=listOf("Senin","Selasa","Rabu","Kamis","Jumat","Sabtu","Minggu")
val GENRES=ANIME.flatMap{it.genres}.distinct().sorted()
fun byId(i:String)=ANIME.first{it.id==i}
fun fmt(s:Int)="%02d:%02d".format(s/60,s%60)
data class Hist(val id:String,val ep:Int,val t:Int)
class Store(c:android.content.Context){
 private val sp=c.getSharedPreferences("lexi",0)
 var cfg by mutableStateOf(mapOf("theme" to "dark","accent" to "sakura","motion" to "1","autoplay" to "1","skip" to "0","notif" to "1","quality" to "720p","sub" to "Indonesia")+read("cfg"))
 var list by mutableStateOf(sp.getString("list","")!!.split(",").filter{it.isNotEmpty()})
 var hist by mutableStateOf(JSONArray(sp.getString("hist","[]")).let{a->List(a.length()){a.getJSONObject(it).run{Hist(getString("id"),getInt("ep"),getInt("t"))}}})
 var toast by mutableStateOf("")
 private fun read(k:String)=JSONObject(sp.getString(k,"{}")!!).let{o->o.keys().asSequence().associateWith{o.getString(it)}}
 fun save()=sp.edit().putString("cfg",JSONObject(cfg).toString()).putString("list",list.joinToString(",")).putString("hist",JSONArray(hist.map{JSONObject().put("id",it.id).put("ep",it.ep).put("t",it.t)}).toString()).apply()
 fun set(k:String,v:String){cfg=cfg+(k to v);save()}
 fun mark(id:String){toast=if(id in list)"Dihapus dari daftar" else "Ditambahkan ke daftar saya";list=if(id in list)list-id else listOf(id)+list;save()}
 fun watch(h:Hist){hist=(listOf(h)+hist.filter{it.id!=h.id}).take(40);save()}
}
class MainActivity:ComponentActivity(){override fun onCreate(b:Bundle?){super.onCreate(b);val s=Store(this);setContent{App(s)}}}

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
   if(s.toast.isNotEmpty()){LaunchedEffect(s.toast){delay(2200);s.toast=""}
    Box(Modifier.align(Alignment.BottomCenter).padding(bottom=96.dp).reveal().background(p.text,CircleShape).padding(18.dp,11.dp)){T(s.toast,14,700,p.bg)}}
  }}}
}

@Composable fun Card(a:Anime,go:(String)->Unit,m:Modifier=Modifier,i:Int=0)=Column(m.reveal(i).tap(.96f){go("anime/${a.id}")}){
 Box{Poster(a,Modifier.fillMaxWidth());Row(Modifier.fillMaxWidth().padding(9.dp),Arrangement.SpaceBetween){
  listOf("★ ${a.rating}" to false,(if(a.type=="Movie")"Movie" else "Ep ${a.aired}") to (a.status=="Ongoing")).forEach{(t,hot)->T(t,11,700,Color.White,Modifier.background(if(hot)LocalPal.current.accent else Color.Black.copy(.55f),RoundedCornerShape(7.dp)).padding(8.dp,3.dp))}}}
 T(a.title,14,700,m=Modifier.padding(top=10.dp),lines=1);T(a.genres.take(2).joinToString(" · ")+" · ${a.year}",12,color=LocalPal.current.muted,lines=1)}
fun LazyListScope.head(t:String)=item{T(t,21,800,m=Modifier.padding(top=20.dp).reveal(),head=true)}
fun LazyListScope.row(l:List<Anime>,go:(String)->Unit)=item{LazyRow(horizontalArrangement=Arrangement.spacedBy(14.dp)){itemsIndexed(l){i,a->Card(a,go,Modifier.width(140.dp),i)}}}
fun LazyListScope.grid(l:List<Anime>,go:(String)->Unit)=items(l.chunked(2)){r->Row(horizontalArrangement=Arrangement.spacedBy(14.dp)){r.forEachIndexed{i,a->Card(a,go,Modifier.weight(1f),i)};if(r.size<2)Spacer(Modifier.weight(1f))}}
@Composable fun ListRow(a:Anime,sub:String,lead:String="",progress:Float?=null,m:Modifier=Modifier,click:()->Unit){val p=LocalPal.current
 Row(m.reveal().tap(.97f,onClick=click).background(p.surface).border(1.dp,p.line,RoundedCornerShape(18.dp)).padding(12.dp),Arrangement.spacedBy(14.dp),Alignment.CenterVertically){
  if(lead.isNotEmpty())T(lead,20,800,p.accent,head=true);Poster(a,Modifier.width(58.dp),false,38)
  Column(Modifier.weight(1f)){T(a.title,14,700,lines=1);T(sub,12,color=p.muted,lines=1)
   if(progress!=null){val g=remember{Animatable(0f)};LaunchedEffect(Unit){g.animateTo(progress,tween(1100,200,Ease))}
    Box(Modifier.padding(top=9.dp).fillMaxWidth().height(5.dp).clip(CircleShape).background(p.surface2)){Box(Modifier.fillMaxWidth(g.value).fillMaxHeight().background(Brush.horizontalGradient(listOf(p.accent,p.accent2))))}}}}}

@Composable fun Hero(go:(String)->Unit){val l=ANIME.filter{it.status=="Ongoing"}.sortedByDescending{it.rating}.take(5);var i by remember{mutableIntStateOf(0)};val motion=LocalMotion.current
 val fill=remember{Animatable(0f)};LaunchedEffect(i){fill.snapTo(0f);fill.animateTo(1f,tween(6000,easing=LinearEasing));i=(i+1)%l.size}
 Box(Modifier.fillMaxWidth().height(440.dp).clip(RoundedCornerShape(28.dp))){
  Crossfade(i,animationSpec=tween(if(motion)900 else 0),label="hero"){n->val a=l[n];val z=remember{Animatable(if(motion)1.2f else 1f)};LaunchedEffect(Unit){z.animateTo(1f,tween(7000,easing=LinearEasing))}
   Box(Modifier.fillMaxSize().drawBehind{art(a)}){T(a.k,260,800,Color.White.copy(.17f),Modifier.align(Alignment.TopEnd).scale(z.value))
    Column(Modifier.align(Alignment.BottomStart).padding(22.dp,0.dp,22.dp,54.dp),Arrangement.spacedBy(10.dp)){
     T("✦ Sorotan #${n+1}",11,700,Color.White,Modifier.reveal(0));T(a.title,34,800,Color.White,Modifier.reveal(1),head=true)
     T("★ ${a.rating}  ${a.year}  ${a.aired}/${a.eps} episode",13,600,Color.White,Modifier.reveal(2));T(a.syn,14,color=Color.White.copy(.82f),m=Modifier.reveal(3),lines=2)
     Row(Modifier.reveal(4),Arrangement.spacedBy(10.dp)){Btn("Tonton sekarang","play"){go("nonton/${a.id}/1")};Btn("Detail","info",false){go("anime/${a.id}")}}}}}
  Row(Modifier.align(Alignment.BottomStart).padding(22.dp),Arrangement.spacedBy(7.dp)){l.indices.forEach{n->val w by animateDpAsState(if(n==i)34.dp else 8.dp,tween(500,easing=Ease),label="dot")
   Box(Modifier.size(w,8.dp).clip(CircleShape).background(Color.White.copy(.3f)).clickable{i=n}){if(n==i)Box(Modifier.fillMaxWidth(fill.value).fillMaxHeight().background(Color.White))}}}}}

@Composable fun Page(route:String,s:Store,go:(String)->Unit){
 val p=LocalPal.current;val part=route.split("/");var q by remember{mutableStateOf("")};var status by remember{mutableStateOf("")};var sort by remember{mutableStateOf("populer")}
 var day by remember{mutableIntStateOf((Calendar.getInstance().get(Calendar.DAY_OF_WEEK)+5)%7)};var ask by remember{mutableStateOf<Pair<String,()->Unit>?>(null)}
 ask?.let{(t,f)->AlertDialog({ask=null},{TextButton({f();ask=null}){Text("OK")}},dismissButton={TextButton({ask=null}){Text("Batal")}},title={Text(t)})}
 LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(16.dp,4.dp,16.dp,110.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
  fun title(eye:String,t:String)=item{Column(Modifier.reveal()){T(eye.uppercase(),11,700,p.accent);T(t,30,800,head=true)}}
  fun empty(icon:String,t:String)=item{Column(Modifier.fillMaxWidth().padding(50.dp).reveal(),horizontalAlignment=Alignment.CenterHorizontally){
   Box(Modifier.offset(y=Loop(0f,-8f,2000).dp).size(84.dp).background(p.surface,RoundedCornerShape(26.dp)),Alignment.Center){Ic(icon,p.accent,34.dp)};T(t,22,800,head=true)}}
  fun chips(l:List<String>,sel:String,f:(String)->Unit)=item{LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){items(l){Chip(it,it==sel){f(it)}}}}
  when(part[0]){
   "home"->{item{Hero(go)};chips(GENRES,""){go("genre/$it")}
    if(s.hist.isNotEmpty()){head("Lanjutkan menonton");items(s.hist.take(8)){h->ListRow(byId(h.id),"Episode ${h.ep} · sisa ${fmt(LEN-h.t)}",progress=h.t/LEN.toFloat()){go("nonton/${h.id}/${h.ep}")}}}
    head("Sedang tayang");row(ANIME.filter{it.status=="Ongoing"},go)
    head("Top 10 minggu ini");item{LazyRow{itemsIndexed(ANIME.sortedByDescending{it.rating}.take(10)){i,a->Row(verticalAlignment=Alignment.Bottom){T("${i+1}",88,800,p.accent.copy(.7f),head=true);Card(a,go,Modifier.width(140.dp),i)}}}}
    head("Rilis hari ${DAYS[day]}");items(ANIME.filter{it.day==day&&it.status=="Ongoing"}){ListRow(it,it.genres[0],it.time){go("anime/${it.id}")}}
    head("Sudah tamat, siap maraton");grid(ANIME.filter{it.status=="Tamat"}.take(12),go)}
   "cari"->{title("Pencarian","Mau nonton apa hari ini?")
    item{BasicTextField(q,{q=it},Modifier.fillMaxWidth().background(p.surface,RoundedCornerShape(20.dp)).border(1.dp,if(q.isEmpty())p.line else p.accent,RoundedCornerShape(20.dp)).padding(20.dp,17.dp),singleLine=true,textStyle=TextStyle(p.text,17.sp),cursorBrush=SolidColor(p.accent),decorationBox={f->if(q.isEmpty())T("Ketik judul, genre, atau studio…",color=p.muted);f()})}
    chips(listOf("Ongoing","Tamat"),status){status=if(status==it)"" else it};chips(listOf("populer","terbaru","A-Z"),sort){sort=it}
    val found=ANIME.filter{a->(listOf(a.title,a.alt,a.studio)+a.genres).joinToString(" ").contains(q.trim(),true)&&(status==""||a.status==status)}
    val r=when(sort){"terbaru"->found.sortedByDescending{it.year};"A-Z"->found.sortedBy{it.title};else->found.sortedByDescending{it.rating}}
    if(r.isEmpty())empty("search","Tidak ketemu") else grid(r,go)}
   "genre"->if(part.size==1){title("Genre","Pilih suasana tontonanmu");items(GENRES.chunked(2)){r->Row(horizontalArrangement=Arrangement.spacedBy(14.dp)){r.forEach{g->val h=(GENRES.indexOf(g)*37+340)%360f
      Column(Modifier.weight(1f).height(112.dp).reveal(GENRES.indexOf(g)).tap{go("genre/$g")}.background(Brush.linearGradient(listOf(hsl(h,.72f,.48f),hsl(h+40,.7f,.22f)))).padding(16.dp),Arrangement.Bottom){T(g,19,800,Color.White,head=true);T("${ANIME.count{g in it.genres}} judul",12,color=Color.White)}};if(r.size<2)Spacer(Modifier.weight(1f))}}}
     else{title("Genre",part[1]);chips(GENRES,part[1]){go("genre/$it")};grid(ANIME.filter{part[1] in it.genres}.sortedByDescending{it.rating},go)}
   "jadwal"->{title("Jadwal rilis","Episode baru tiap hari");chips(DAYS,DAYS[day]){day=DAYS.indexOf(it)}
    val l=ANIME.filter{it.day==day&&it.status=="Ongoing"}.sortedBy{it.time};if(l.isEmpty())empty("cal","Libur dulu") else items(l,key={it.id}){ListRow(it,"Episode ${minOf(it.aired+1,it.eps)} · ${it.genres[0]}",it.time){go("anime/${it.id}")}}}
   "anime","nonton"->{val a=byId(part[1]);val last=s.hist.find{it.id==a.id};val ep=part.getOrNull(2)?.toInt()
    if(ep!=null)item{Player(a,ep,s,go)} else item{Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).drawBehind{art(a)}.padding(20.dp)){Row(verticalAlignment=Alignment.Bottom){Poster(a,Modifier.width(118.dp).reveal());Column(Modifier.padding(start=18.dp)){T("${a.type} · ${a.status}",11,700,Color.White);T(a.title,26,800,Color.White,head=true);T(a.alt,13,color=Color.White);T("★ ${a.rating} · ${a.year} · ${a.aired}/${a.eps} eps",12,700,Color.White)}}}}
    item{Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){if(ep==null)Btn(if(last!=null)"Lanjut Episode ${last.ep}" else "Mulai nonton","play"){go("nonton/${a.id}/${last?.ep?:1}")}
      else{T(a.title,20,800,m=Modifier.weight(1f),head=true)};Btn(if(a.id in s.list)"Tersimpan" else "Daftar saya",if(a.id in s.list)"check" else "plus",false,a.id in s.list){s.mark(a.id)}}}
    if(ep==null){chips(a.genres,""){go("genre/$it")};head("Sinopsis")}
    item{T(a.syn,color=p.muted,m=Modifier.reveal())}
    if(ep==null)items(listOf("Studio" to a.studio,"Tayang" to "${DAYS[a.day]}, ${a.time} WIB","Subtitle" to "Indonesia · English")){(k,v)->Column(Modifier.fillMaxWidth().background(p.surface,RoundedCornerShape(14.dp)).padding(14.dp,12.dp)){T(k.uppercase(),11,color=p.muted);T(v,14,700)}}
    head("Daftar episode");items((1..a.aired).chunked(5)){r->Row(horizontalArrangement=Arrangement.spacedBy(9.dp)){r.forEach{n->Box(Modifier.weight(1f).height(46.dp).tap(.92f){go("nonton/${a.id}/$n")}.background(if(n==ep)p.accent else p.surface),Alignment.Center){T("$n",15,700,if(n==ep)p.on else if(last!=null&&n<last.ep)p.muted else p.text)}};repeat(5-r.size){Spacer(Modifier.weight(1f))}}}
    if(ep==null){head("Mirip dengan ini");row(ANIME.filter{x->x.id!=a.id&&x.genres.any{it in a.genres}}.sortedByDescending{it.rating}.take(10),go)}}
   "riwayat"->{title("Riwayat","Riwayat tontonan");if(s.hist.isEmpty())empty("clock","Belum ada riwayat") else{item{Btn("Hapus semua","trash",false,small=true){ask="Hapus semua riwayat tontonan?" to {s.hist=emptyList();s.save()}}}
     items(s.hist,key={it.id}){h->Row(Modifier.animateItem(),verticalAlignment=Alignment.CenterVertically){ListRow(byId(h.id),"Episode ${h.ep} · ${fmt(h.t)} / ${fmt(LEN)}",progress=h.t/LEN.toFloat(),m=Modifier.weight(1f)){go("nonton/${h.id}/${h.ep}")}
       Box(Modifier.padding(start=8.dp).size(42.dp).tap(.9f,CircleShape){s.hist=s.hist-h;s.save();s.toast="Dihapus dari riwayat"}.background(p.surface),Alignment.Center){Ic("x")}}}}}
   "daftar"->{title("Daftar saya","Tersimpan untuk nanti");if(s.list.isEmpty())empty("mark","Daftarmu masih kosong") else grid(s.list.map(::byId),go)}
   "atur"->{title("Pengaturan","Atur sesukamu")
    head("Tema");chips(listOf("dark","light","amoled"),s.cfg["theme"]!!){s.set("theme",it)}
    head("Warna aksen");item{Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){ACCENTS.forEach{(n,c)->val on=s.cfg["accent"]==n;val z by animateFloatAsState(if(on)1.1f else 1f,label="sw");Box(Modifier.size(34.dp).scale(z).border(2.dp,if(on)Color(c.first) else Color.Transparent,CircleShape).padding(4.dp).clip(CircleShape).background(Color(c.first)).clickable{s.set("accent",n)})}}}
    head("Kualitas video");chips(listOf("360p","480p","720p","1080p"),s.cfg["quality"]!!){s.set("quality",it)}
    head("Bahasa subtitle");chips(listOf("Indonesia","English","Mati"),s.cfg["sub"]!!){s.set("sub",it)}
    items(listOf("motion" to "Animasi halus","autoplay" to "Putar otomatis episode berikutnya","skip" to "Lewati opening","notif" to "Episode baru")){(k,l)->Row(verticalAlignment=Alignment.CenterVertically){T(l,15,700,m=Modifier.weight(1f));Switch(s.cfg[k]=="1",{s.set(k,if(it)"1" else "0")})}}
    item{Btn("Reset data","trash",false){ask="Reset semua pengaturan dan data?" to {s.list=emptyList();s.hist=emptyList();s.cfg=s.cfg+mapOf("theme" to "dark","accent" to "sakura","motion" to "1","autoplay" to "1","skip" to "0","notif" to "1","quality" to "720p","sub" to "Indonesia");s.save()}}}}
  }
 }
}

/* Pemutar simulasi, sama seperti HTML */
@Composable fun Player(a:Anime,ep:Int,s:Store,go:(String)->Unit){val p=LocalPal.current
 var t by remember{mutableIntStateOf((s.hist.find{it.id==a.id&&it.ep==ep&&it.t<LEN-5}?.t?:0).let{if(s.cfg["skip"]=="1"&&it<90)90 else it})}
 var playing by remember{mutableStateOf(false)}
 LaunchedEffect(Unit){s.watch(Hist(a.id,ep,t))}
 DisposableEffect(Unit){onDispose{if(s.hist.any{it.id==a.id&&it.ep==ep})s.watch(Hist(a.id,ep,t))}}
 LaunchedEffect(playing){while(playing&&t<LEN){delay(1000);t++;if(t%5==0)s.watch(Hist(a.id,ep,t))}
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
   Slider(t.toFloat(),{t=it.toInt()},Modifier.weight(1f).padding(horizontal=8.dp),valueRange=0f..LEN.toFloat(),onValueChangeFinished={s.watch(Hist(a.id,ep,t))})
   T(fmt(LEN),12,color=Color.White)}}}
