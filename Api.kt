package lexi
import kotlinx.coroutines.*
import org.json.*
import java.net.*
import java.util.concurrent.ConcurrentHashMap

const val API="https://api.dinonic.web.id/anime/gomunime"
const val APIKEY="dinonic-s-rwt94f1o"
const val SITE="https://gomunime.top"

/** Semua anime yang pernah dimuat, supaya halaman detail cukup bawa id lewat route. */
val CACHE=ConcurrentHashMap<String,Anime>()
fun byId(i:String)=CACHE[i]

class Load(val data:List<Anime>?=null,val err:String?=null){val busy get()=data==null&&err==null}

object Api{
 private val memo=ConcurrentHashMap<String,Pair<Long,List<Anime>>>()
 private const val TTL=5*60_000L
 fun key(path:String,q:Array<out Pair<String,String>>)=path+q.joinToString(""){"&${it.first}=${it.second}"}
 fun peek(k:String)=memo[k]?.takeIf{System.currentTimeMillis()-it.first<TTL}?.second

 suspend fun fetch(path:String,q:Array<out Pair<String,String>>,force:Boolean=false):List<Anime>{
  val k=key(path,q);if(!force)peek(k)?.let{return it}
  val out=withContext(Dispatchers.IO){
   val qs=(listOf("apikey" to APIKEY)+q).joinToString("&"){"${it.first}=${URLEncoder.encode(it.second,"UTF-8")}"}
   val c=URL("$API/$path?$qs").openConnection() as HttpURLConnection
   try{
    c.connectTimeout=15000;c.readTimeout=20000;c.setRequestProperty("Accept","application/json")
    if(c.responseCode !in 200..299)throw Exception("Server ${c.responseCode}")
    parse(c.inputStream.bufferedReader().use{it.readText()},when(path){"ongoing"->"Ongoing";"completed"->"Tamat";else->""})
   }finally{c.disconnect()}}
  memo[k]=System.currentTimeMillis() to out;return out}

 /** Bentuk respons gomunime: {result:[{title,link,poster}]}. Duplikat dibuang berdasar link. */
 private fun parse(body:String,tag:String):List<Anime>{
  val j=JSONObject(body);val a=j.optJSONArray("result")?:throw Exception("Respons tidak valid")
  val seen=HashSet<String>();val l=ArrayList<Anime>()
  for(i in 0 until a.length()){val o=a.optJSONObject(i)?:continue
   val t=clean(o.optString("title"));val lk=o.optString("link");val po=o.optString("poster")
   var x=Anime(t,lk,po,tag)
   if(tag.isEmpty()){val old=CACHE[x.id];if(old!=null&&old.st.isNotEmpty())x=Anime(t,lk,po,old.st)}
   if(x.link.isNotEmpty()&&x.title.isNotEmpty()&&seen.add(x.id)){CACHE[x.id]=x;l.add(x)}}
  return l}

 /** Beberapa judul dari API masih ter-encode (mis. "Ranma %c2%bd"). */
 private fun clean(t:String):String{if(!Regex("%[0-9a-fA-F]{2}").containsMatchIn(t))return t
  return try{URLDecoder.decode(t.replace("+","%2B"),"UTF-8")}catch(e:Exception){t}}
}
