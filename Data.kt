package lexi
private val EPR=Regex("-episode-(\\d+)$")
/** Dari API gomunime cuma ada title, link, poster (+ st = Ongoing/Tamat kalau tahu dari endpoint).
 *  Blok "DATA STATIS" di bawah itu PLACEHOLDER deterministik (diturunkan dari judul), ganti kalau API sudah punya datanya. */
class Anime(val title:String,val link:String,val poster:String,val st:String=""){
 val id=link.trimEnd('/').substringBefore('?').substringAfterLast('/')
 val ep=EPR.find(id)?.groupValues?.get(1)?.toIntOrNull()
 val series=id.replace(EPR,"")
 val movie=title.contains("movie",true)
 private val seed=title.hashCode() and 0x7fffffff
 // ---------- DATA STATIS (placeholder) ----------
 val status=when{st.isNotEmpty()->st;ep!=null->"Ongoing";movie->"Tamat";seed%3==0->"Ongoing";else->"Tamat"}
 val type=if(movie)"Movie" else "TV"
 val eps:Int=if(movie)1 else listOf(12,13,24,25,26,12)[(seed/7)%6].let{if(ep!=null&&ep>=it)ep+12 else it}
 val aired:Int=when{movie->1;status=="Tamat"->eps;else->(ep?:(1+(seed/11)%(eps-1))).coerceIn(1,eps)}
 val rating=(75+(seed/19)%20)/10.0
 val year=2023+(seed/5)%4
 val studio=listOf("Studio Kirameki","Hakkou Works","Aoi Atelier","Mayonaka Lab","Tobira Animation")[(seed/3)%5]
 val day=(seed/13)%7
 val time=listOf("17:00","18:30","19:30","20:30","21:30","22:30","23:30","00:30")[(seed/17)%8]
 val genres=GENRES.size.let{n->listOf(seed%n,(seed/7+3)%n,(seed/13+9)%n)}.distinct().map{GENRES[it]}
 val alt="Subtitle Indonesia"
 val syn="$title: kisah bergenre ${genres.joinToString(", ")} dari $studio. (Sinopsis asli belum tersedia dari API, ini teks placeholder.)"
 // ---------- tampilan ----------
 val h1=(seed)%360f
 val h2=(h1+50f)%360f
 val k=title.firstOrNull()?.uppercase()?:"?"
}
/** Slug genre = nama huruf kecil, spasi jadi "-". Baru "action" yang terbukti jalan, sisanya tebakan. */
val GENRES=listOf("Action","Adventure","Comedy","Drama","Ecchi","Fantasy","Horror","Isekai","Magic","Martial Arts","Mecha","Music","Mystery","Psychological","Romance","School","Sci-Fi","Seinen","Shoujo","Shounen","Slice of Life","Sports","Supernatural","Thriller")
fun slug(g:String)=g.lowercase().replace(" ","-")
val ICONS=mapOf(
"home" to "M3 11 12 3l9 8v9a1 1 0 0 1-1 1h-5v-6h-6v6H4a1 1 0 0 1-1-1z",
"search" to "M4.0 11.0a7.0 7.0 0 1 0 14.0 0a7.0 7.0 0 1 0 -14.0 0zM0 0m20 20-3.5-3.5",
"grid" to "M5.0 3.0h3.0a2.0 2.0 0 0 1 2.0 2.0v3.0a2.0 2.0 0 0 1 -2.0 2.0h-3.0a2.0 2.0 0 0 1 -2.0 -2.0v-3.0a2.0 2.0 0 0 1 2.0 -2.0zM16.0 3.0h3.0a2.0 2.0 0 0 1 2.0 2.0v3.0a2.0 2.0 0 0 1 -2.0 2.0h-3.0a2.0 2.0 0 0 1 -2.0 -2.0v-3.0a2.0 2.0 0 0 1 2.0 -2.0zM5.0 14.0h3.0a2.0 2.0 0 0 1 2.0 2.0v3.0a2.0 2.0 0 0 1 -2.0 2.0h-3.0a2.0 2.0 0 0 1 -2.0 -2.0v-3.0a2.0 2.0 0 0 1 2.0 -2.0zM16.0 14.0h3.0a2.0 2.0 0 0 1 2.0 2.0v3.0a2.0 2.0 0 0 1 -2.0 2.0h-3.0a2.0 2.0 0 0 1 -2.0 -2.0v-3.0a2.0 2.0 0 0 1 2.0 -2.0z",
"cal" to "M6.0 5.0h12.0a3.0 3.0 0 0 1 3.0 3.0v10.0a3.0 3.0 0 0 1 -3.0 3.0h-12.0a3.0 3.0 0 0 1 -3.0 -3.0v-10.0a3.0 3.0 0 0 1 3.0 -3.0zM8 3v4M16 3v4M3 10h18",
"clock" to "M3.0 12.0a9.0 9.0 0 1 0 18.0 0a9.0 9.0 0 1 0 -18.0 0zM12 7v5l3 2",
"mark" to "M6 4h12v17l-6-4-6 4z",
"gear" to "M9.0 12.0a3.0 3.0 0 1 0 6.0 0a3.0 3.0 0 1 0 -6.0 0zM19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-2.8 1.2V21a2 2 0 1 1-4 0v-.1A1.7 1.7 0 0 0 7 19.4a1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1A1.7 1.7 0 0 0 3.1 14H3a2 2 0 1 1 0-4h.1A1.7 1.7 0 0 0 4.6 7a1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1A1.7 1.7 0 0 0 10 3.1V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 2.9 1.2l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0 1.2 2.9h.1a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z",
"play" to "M7 4v16l13-8z",
"pause" to "M7 4h3v16H7zM14 4h3v16h-3z",
"star" to "M0 0m12 2 3 6.6 7 .8-5.2 4.8 1.5 7-6.3-3.6L5.7 21l1.5-7L2 9.4l7-.8z",
"plus" to "M12 5v14M5 12h14",
"check" to "M0 0m5 12 5 5 9-10",
"x" to "M6 6l12 12M18 6 6 18",
"right" to "M0 0m9 6 6 6-6 6",
"left" to "M0 0m15 6-6 6 6 6",
"trash" to "M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13",
"full" to "M4 9V4h5M20 9V4h-5M4 15v5h5M20 15v5h-5",
"info" to "M3.0 12.0a9.0 9.0 0 1 0 18.0 0a9.0 9.0 0 1 0 -18.0 0zM12 11v6M12 7.5v.5",
"tv" to "M5.0 6.0h14.0a2.0 2.0 0 0 1 2.0 2.0v9.0a2.0 2.0 0 0 1 -2.0 2.0h-14.0a2.0 2.0 0 0 1 -2.0 -2.0v-9.0a2.0 2.0 0 0 1 2.0 -2.0zM0 0m8 2 4 4 4-4",
"spark" to "M12 3v6M12 15v6M3 12h6M15 12h6M6 6l3 3M15 15l3 3M18 6l-3 3M9 15l-3 3",
)
