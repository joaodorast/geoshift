package br.geoshift

import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.location.LocationManager
import android.net.*
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.*
import org.osmdroid.config.Configuration
import org.osmdroid.events.*
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import java.net.URL
import java.util.Locale

class Main : Activity() {
    private lateinit var db: Places
    private val prefs get() = db.prefs
    private val en get() = prefs.getBoolean("en",false)
    private val light get() = prefs.getBoolean("light",false)
    private fun t(pt:String,english:String) = if(en) english else pt
    private val bg get() = Color.parseColor(if(light) "#F2F7F5" else "#081915")
    private val panel get() = Color.parseColor(if(light) "#DDEDE6" else "#16332B")
    private val ink get() = if(light) Color.BLACK else Color.WHITE
    private val mint = Color.parseColor("#50E39C")
    private val accent get() = if(light) Color.parseColor("#006441") else mint
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var map: MapView
    private lateinit var point: Point
    private lateinit var address: TextView
    private lateinit var coords: TextView
    private lateinit var status: TextView
    private lateinit var start: Button
    private lateinit var stop: Button
    private lateinit var pin: ImageView
    private var pending = ""
    private var vpnDialog: Dialog? = null
    private var vpnText: TextView? = null
    private val installed by lazy { packageManager.getPackageInfo(packageName,0).versionName.orEmpty() }
    private val updater=java.util.concurrent.Executors.newSingleThreadExecutor()
    private lateinit var updateBanner:Button
    private var available:Updates.Release?=null
    private var downloading=false
    private var pendingApk:java.io.File?=null
    private var resumeGps=false
    private var resumeGuide=false
    private var awaitingDeveloper=false
    private var setupHint:String?=null
    private var setup:Dialog?=null
    private fun installVerified() {
        val file=pendingApk ?: return
        if(!packageManager.canRequestPackageInstalls()){
            AlertDialog.Builder(this).setTitle(t("Permitir atualização","Allow update"))
                .setMessage(t("Na próxima tela, permita instalações do GeoShift e volte para confirmar a atualização.","Allow installs from GeoShift, then return to confirm."))
                .setNegativeButton(android.R.string.cancel,null)
                .setPositiveButton(t("Abrir configurações","Open settings")) { _,_ ->
                    open(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:$packageName")))
                }.show()
            return
        }
        pendingApk=null
        val uri=androidx.core.content.FileProvider.getUriForFile(this,"$packageName.updates",file)
        open(Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }
    private fun offerUpdate() {
        if(downloading) return
        if(pendingApk!=null) { installVerified(); return }
        val release=available ?: return
        AlertDialog.Builder(this).setTitle(t("Atualizar para ","Update to ")+release.version)
            .setMessage(t("O GeoShift vai baixar e verificar o APK. O Android pedirá confirmação. Mantenha esta tela aberta.","GeoShift will download and verify the APK. Confirm in Android. Keep this screen open."))
            .setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(t("Atualizar","Update")) { _,_ ->
                downloading=true
                updateBanner.isEnabled=false
                updateBanner.text=t("Baixando…","Downloading…")
                updater.execute {
                    val result=runCatching { Updates.download(applicationContext,release) { n ->
                        handler.post { if(!isDestroyed) updateBanner.text=t("Baixando","Downloading")+" $n%" }
                    } }
                    handler.post {
                        if(!isDestroyed && !isFinishing) {
                            downloading=false
                            updateBanner.isEnabled=true
                            pendingApk=result.getOrNull()
                            if(pendingApk!=null){
                                updateBanner.text=t("Instalar atualização","Install update")
                                if(hasWindowFocus()) installVerified()
                            } else {
                                updateBanner.text=t("Tentar atualizar novamente","Retry update")
                                say(t("Não foi possível baixar ou verificar. Nada foi instalado.","Download or verification failed. Nothing was installed."))
                            }
                        }
                    }
                }
            }.show()
    }
    private var checking=false
    private var manualRequested=false
    private var retryDelay=900000L
    private val pollUpdates=object:Runnable {
        override fun run() {
            checkRelease()
            handler.postDelayed(this,60000L)
        }
    }
    private var checkedAt=0L
    private fun checkRelease(manual:Boolean=false) {
        if(downloading) { if(manual) say(updateBanner.text.toString()); return }
        if(manual) manualRequested=true
        if(checking) return
        val now=SystemClock.elapsedRealtime()
        if(!manual && checkedAt!=0L && now-checkedAt<retryDelay) return
        checking=true
        checkedAt=now
        if(manual) say(t("Verificando versão…","Checking for updates…"))
        updater.execute {
            val release=runCatching { Updates.latest() }.getOrNull()
            val version=release?.version
            handler.post {
                checking=false
                val feedback=manualRequested
                manualRequested=false
                retryDelay=if(version==null) 60000L else 900000L
                if(!isDestroyed && !isFinishing) {
                    if(version==null) {
                        if(feedback) say(t("Sem resposta do GitHub. Tente mais tarde.","GitHub unavailable. Try later."))
                    } else if(Updates.newer(version,installed)) {
                        available=release
                        updateBanner.text=t("Atualização disponível • baixar v$version","Update available • get v$version")
                        updateBanner.visibility=View.VISIBLE
                        if(feedback) offerUpdate()
                    } else {
                        updateBanner.visibility=View.GONE
                        if(feedback) say(t("Você já tem a versão mais recente: $installed","Already up to date: $installed"))
                    }
                }
            }
        }
    }
    private var serial = 0
    private var routePick = false
    private var stopping = false
    private lateinit var hint: TextView
    private var movedByUser = false
    private fun dp(i:Int) = (resources.displayMetrics.density*i).toInt()
    private val subtle get()=Color.parseColor(if(light) "#425F55" else "#ACC8BE")
    private fun surface(fill:Int,radius:Int,outline:Boolean=false)=GradientDrawable().apply {
        setColor(fill)
        cornerRadius=dp(radius).toFloat()
        if(outline) setStroke(dp(1),if(light) 0x200F4537 else 0x20B4F4D6)
    }
    private fun TextView.icon(symbol:Symbol,color:Int=accent,size:Int=21,above:Boolean=false) {
        val mark=LineIcon(symbol,color,dp(size))
        compoundDrawablePadding=dp(if(above) 5 else 10)
        if(above) setCompoundDrawables(null,mark,null,null)
        else setCompoundDrawables(mark,null,null,null)
    }
    private fun LinearLayout.placeRow(p:Point,choose:()->Unit) {
        button(p.label.ifBlank { p.coords },action=choose).apply {
            gravity=Gravity.CENTER_VERTICAL or Gravity.START
            setCompoundDrawables(LineIcon(Symbol.PIN,accent,dp(20)),null,LineIcon(Symbol.NEXT,subtle,dp(16)),null)
            compoundDrawablePadding=dp(12)
            setPadding(dp(15),dp(12),dp(15),dp(12))
        }
    }
    private fun box() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bg) }
    private fun LinearLayout.row() = LinearLayout(this@Main).also { addView(it,-1,-2) }
    private fun LinearLayout.label(s:String,size:Int=15) = TextView(this@Main).apply {
        text = s; textSize = size.toFloat(); setTextColor(ink)
        setPadding(dp(10),dp(7),dp(10),dp(7))
        if(size>=19) setTypeface(null,Typeface.BOLD)
        this@label.addView(this,-1,-2)
    }
    private fun LinearLayout.button(s:String,primary:Boolean=false, action:()->Unit) = Button(this@Main).apply {
        text = s; isAllCaps = false; textSize = 15f; minWidth = 0; minimumWidth = 0
        setTextColor(if(primary) Color.BLACK else ink)
        background = android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x33888888),
            surface(if(primary) mint else panel,15,!primary),null)
        typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL)
        setPadding(dp(9),dp(10),dp(9),dp(10)); minimumHeight = dp(48)
        setOnClickListener { performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); action() }
        val horizontal = this@button.orientation == LinearLayout.HORIZONTAL
        this@button.addView(this,LinearLayout.LayoutParams(if(horizontal) 0 else -1,-2,if(horizontal) 1f else 0f).apply {
            setMargins(dp(3),dp(3),dp(3),dp(3))
        })
    }
    private fun LinearLayout.input(h:String,value:String="") = EditText(this@Main).apply {
        hint=h; setText(value); setTextColor(ink); setHintTextColor(subtle); setSingleLine()
        background=surface(panel,16,true)
        setPadding(dp(16),dp(14),dp(16),dp(14))
        textSize=16f
        this@input.addView(this,-1,-2)
    }
    private fun sheet(title:String,build:LinearLayout.(Dialog)->Unit):Dialog {
        val d = Dialog(this,if(light) android.R.style.Theme_Material_Light_NoActionBar else android.R.style.Theme_Material_NoActionBar)
        val content = box().apply {
            setPadding(dp(15),dp(16),dp(15),dp(20))
            row().apply {
                gravity=Gravity.CENTER_VERTICAL
                button(t("Voltar","Back")) { d.dismiss() }.apply {
                    icon(Symbol.ARROW,accent,18)
                    layoutParams=LinearLayout.LayoutParams(-2,-2)
                    background=surface(Color.TRANSPARENT,0)
                }
                label(title,21).apply {
                    gravity=Gravity.END
                    layoutParams=LinearLayout.LayoutParams(0,-2,1f)
                }
            }
            addView(View(this@Main).apply { setBackgroundColor(panel) },LinearLayout.LayoutParams(-1,dp(1)).apply {
                setMargins(0,dp(8),0,dp(14))
            })
            build(d)
        }
        d.setContentView(ScrollView(this).apply { setBackgroundColor(bg); addView(content); isFillViewport=true })
        insets(d.window!!)
        d.show()
        return d
    }
    private fun insets(w:Window) {
        w.decorView.setOnApplyWindowInsetsListener { v,i ->
            v.setPadding(i.systemWindowInsetLeft,i.systemWindowInsetTop,i.systemWindowInsetRight,i.systemWindowInsetBottom)
            i.consumeSystemWindowInsets()
        }
    }
    private fun say(s:String) = Toast.makeText(this,s,Toast.LENGTH_LONG).show()
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        db = Places(this)
        Simulation.speed=prefs.getFloat("speed",1.5f)
        Simulation.precision=prefs.getFloat("accuracy",5f)
        pending = state?.getString("pending").orEmpty()
        point = db.read("selected").firstOrNull() ?: rio.first()
        Configuration.getInstance().apply {
            userAgentValue = "GeoShift/1.0 (github.com/joaodorast/geoshift)"
            osmdroidBasePath = filesDir
            osmdroidTileCache = java.io.File(cacheDir,"tiles")
        }
        val root = box().apply { setPadding(dp(9),dp(5),dp(9),dp(9)) }
        val top = root.row().apply { gravity=Gravity.CENTER_VERTICAL }
        top.addView(ImageView(this).apply { setImageResource(R.drawable.logo); alpha=0f; animate().alpha(1f).setDuration(450).start() },dp(48),dp(48))
        top.label("GeoShift  v$installed",21).apply {
            setTypeface(null,Typeface.BOLD)
            setPadding(0,0,0,0)
            text=android.text.SpannableString(text).apply {
                setSpan(android.text.style.RelativeSizeSpan(.61f),10,length,0)
                setSpan(android.text.style.ForegroundColorSpan(subtle),10,length,0)
            }
        }.layoutParams=LinearLayout.LayoutParams(0,-2,1f)
        top.button(t("Ajustes","Settings")) { settings() }.apply {
            icon(Symbol.SETTINGS,accent,19)
            layoutParams=LinearLayout.LayoutParams(-2,-2)
            background=surface(Color.TRANSPARENT,0)
        }
        updateBanner=root.button("",true) { offerUpdate() }
        updateBanner.visibility=View.GONE
        root.button(t("Endereço, bairro ou coordenadas","Address, area or coordinates")) { search() }.apply {
            icon(Symbol.SEARCH)
            gravity=Gravity.CENTER_VERTICAL or Gravity.START
            setPadding(dp(16),dp(10),dp(12),dp(10))
            (layoutParams as LinearLayout.LayoutParams).setMargins(0,dp(6),0,dp(10))
        }
        val frame = FrameLayout(this).apply { background=surface(panel,23); clipToOutline=true }
        map = MapView(this).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            setOnTouchListener { _, event ->
                if(event.actionMasked==MotionEvent.ACTION_MOVE) movedByUser=true
                false
            }
            zoomController.setVisibility(org.osmdroid.views.CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(15.0)
            controller.setCenter(GeoPoint(point.lat,point.lon))
            overlays.add(MapEventsOverlay(object:MapEventsReceiver {
                override fun singleTapConfirmedHelper(p:GeoPoint):Boolean { select(Point(p.latitude,p.longitude)); return true }
                override fun longPressHelper(p:GeoPoint) = singleTapConfirmedHelper(p)
            }))
            addMapListener(object:MapListener {
                override fun onZoom(e:ZoomEvent) = false
                override fun onScroll(e:ScrollEvent):Boolean {
                    if(movedByUser) {
                        handler.removeCallbacks(center)
                        handler.postDelayed(center,550)
                    }
                    return false
                }
            })
        }
        frame.addView(map,-1,-1)
        pin = ImageView(this).apply { setImageResource(R.drawable.pin); translationY = -dp(17).toFloat() }
        frame.addView(pin,FrameLayout.LayoutParams(dp(43),dp(43),Gravity.CENTER))
        frame.addView(TextView(this).apply {
            text=" © OpenStreetMap contributors "; setBackgroundColor(0xddffffff.toInt()); setTextColor(Color.BLACK)
            setOnClickListener { open(Intent(Intent.ACTION_VIEW,Uri.parse("https://www.openstreetmap.org/copyright"))) }
        },FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM or Gravity.END))
        val zoom=box().apply {
            background=surface(bg,18,true)
            elevation=dp(5).toFloat()
            fun control(symbol:Symbol,description:String,step:()->Unit) {
                addView(ImageButton(this@Main).apply {
                    setImageDrawable(LineIcon(symbol,ink,dp(20)))
                    scaleType=ImageView.ScaleType.CENTER
                    background=android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x3350E39C),null,surface(Color.WHITE,16))
                    contentDescription=description
                    setOnClickListener { step() }
                },dp(48),dp(48))
            }
            control(Symbol.PLUS,t("Aproximar mapa","Zoom in")) { map.controller.zoomIn() }
            control(Symbol.MINUS,t("Afastar mapa","Zoom out")) { map.controller.zoomOut() }
        }
        frame.addView(zoom,FrameLayout.LayoutParams(-2,-2,Gravity.END or Gravity.CENTER_VERTICAL).apply { marginEnd=dp(12) })
        frame.addOnLayoutChangeListener { _,_,_,_,bottom,_,_,_,_ -> zoom.visibility=if(bottom>=dp(148)) View.VISIBLE else View.GONE }
        root.addView(frame,LinearLayout.LayoutParams(-1,0,1f))
        val lower = box().apply { setPadding(0,dp(10),0,0) }
        val card=box().apply {
            background=surface(if(light) Color.WHITE else 0xff102922.toInt(),22,true)
            setPadding(dp(8),dp(7),dp(8),dp(8))
        }
        lower.addView(card,-1,-2)
        status = card.label("",13).apply {
            setTextColor(accent)
            setTypeface(null,Typeface.BOLD)
            setPadding(dp(10),dp(5),dp(10),dp(3))
        }
        address = card.label("",23).apply { setPadding(dp(10),dp(1),dp(10),0); maxLines=2; ellipsize=android.text.TextUtils.TruncateAt.END }
        coords = card.label("",14).apply {
            setTextColor(subtle)
            icon(Symbol.COPY,subtle,16)
            typeface=Typeface.MONOSPACE
            setOnClickListener {
                getSystemService(android.content.ClipboardManager::class.java)
                    .setPrimaryClip(ClipData.newPlainText("GeoShift",point.coords))
                if(Build.VERSION.SDK_INT<33) say(t("Coordenadas copiadas","Coordinates copied"))
            }
        }
        hint=card.label("",13).apply { setTextColor(subtle); setPadding(dp(10),0,dp(8),dp(8)) }
        val actions = card.row()
        start = actions.button(t("Ativar GPS virtual","Start virtual GPS"),true) { activate() }.apply { icon(Symbol.GO,Color.BLACK); textSize=17f; setPadding(dp(18),dp(12),dp(18),dp(12)) }
        stop = actions.button(t("Parar GPS virtual","Stop virtual GPS"),true) {
            stopping=true
            routePick=false
            handler.removeCallbacks(center)
            movedByUser=false
            stopService(Intent(this,Simulation::class.java))
        }
        stop.apply { icon(Symbol.STOP,Color.BLACK); textSize=17f; setPadding(dp(18),dp(12),dp(18),dp(12)) }
        val links = lower.row().apply { setPadding(0,dp(5),0,0) }
        links.button(t("Favoritos","Favorites")) { favorites() }
        links.button("VPN") { vpn() }
        links.button(t("Trajeto","Route")) { controls() }
        listOf(Symbol.HEART,Symbol.SHIELD,Symbol.ROUTE).forEachIndexed { i,symbol ->
            (links.getChildAt(i) as Button).apply {
                icon(symbol,accent,22,true)
                textSize=13f
                setPadding(dp(4),dp(7),dp(4),dp(6))
                background=android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x2250E39C),null,surface(Color.WHITE,15))
            }
        }
        val scroll = ScrollView(this).apply { addView(lower) }
        root.addView(scroll,-1,-2)
        root.addOnLayoutChangeListener { _,_,_,_,_,_,_,_,_ ->
            val max = (root.height * .62).toInt()
            val h = minOf(lower.measuredHeight,max)
            if(h>0 && scroll.layoutParams.height!=h) scroll.layoutParams = scroll.layoutParams.apply { height=h }
        }
        setContentView(root)
        insets(window)
        render()
        val info=packageManager.getPackageInfo(packageName,0)
        if(info.lastUpdateTime>info.firstInstallTime && prefs.getString("seenBuild","")!=installed) {
            prefs.edit().putString("seenBuild",installed).apply()
            say(t("GeoShift atualizado para v$installed","GeoShift updated to v$installed"))
        }
        if(state==null) handlePoint(intent)
        else { resumeGps=state.getBoolean("resumeGps"); resumeGuide=state.getBoolean("resumeGuide"); awaitingDeveloper=state.getBoolean("awaitingDeveloper") }
    }
    private val center = Runnable {
        if(map.width==0 || map.height==0) return@Runnable
        if(kotlin.math.abs(point.lat)>85.0511 && kotlin.math.abs(map.mapCenter.latitude)>85.0) return@Runnable
        val p = map.mapCenter
        if(kotlin.math.abs(p.latitude-point.lat)>0.00003 || kotlin.math.abs(p.longitude-point.lon)>0.00003)
            select(Point(p.latitude,p.longitude),false)
    }
    private fun render() {
        address.text = point.label.ifBlank { t("Ponto selecionado","Selected point") }
        coords.text = String.format(Locale.US,"%.6f   /   %.6f",point.lat,point.lon)
    }
    private fun select(p:Point,pan:Boolean=true,applyLive:Boolean=true) {
        if(pan) { movedByUser=false; handler.removeCallbacks(center) }
        point=p; render(); db.write("selected",listOf(p))
        if(pan) map.controller.setCenter(GeoPoint(p.lat.coerceIn(-85.0511,85.0511),p.lon))
        pin.animate().cancel(); pin.translationY = -dp(28).toFloat(); pin.animate().translationY(-dp(17).toFloat()).setDuration(270).start()
        if(applyLive && !stopping && Simulation.current!=null) {
            if(routePick) {
                Simulation.destination=p
                Simulation.paused=false
                routePick=false
            } else activate()
        }
        val id=++serial
        if(p.label.isEmpty()) db.reverse.execute {
            val result = runCatching { db.find("",p,if(en)"en" else "pt-BR").firstOrNull() }.getOrNull()
            handler.post { if(!isDestroyed && id==serial && result!=null) { point=result; render(); db.write("selected",listOf(result)) } }
        }
    }
    private val refresh = object:Runnable {
        override fun run() {
            val live = Simulation.current
            val v = Vault.active.ifEmpty { t("desligada","off") }
            val gpsState = when {
                live == null && Simulation.error.isNotEmpty() -> t("erro • veja Ajustes","error • see Settings")
                live == null -> t("inativo","off")
                Simulation.destination == null -> t("ativo","on")
                Simulation.paused -> t("pausado","paused")
                else -> t("em movimento","moving")
            }
            if(live==null) { stopping=false; routePick=false }
            val newStatus = "●   GPS virtual • $gpsState" + if(Vault.active.isBlank()) "" else "   •   VPN $v"
            if(status.text!=newStatus) status.text=newStatus
            val help = when {
                live==null && setupHint!=null -> setupHint.orEmpty()
                live==null -> t("Toque no mapa ou pesquise outro local.","Search or tap the map, then start GPS.")
                routePick -> t("Escolha o destino para iniciar o trajeto.","Choose a destination to start the route.")
                Simulation.destination!=null -> t("Destino selecionado. Toque em Trajeto para controlar.","Destination selected. Tap Route for controls.")
                else -> t("O GPS muda automaticamente ao trocar o ponto.","Selecting a point updates GPS automatically.")
            }
            if(hint.text!=help) hint.text=help
            start.visibility = if(live==null) View.VISIBLE else View.GONE
            stop.visibility = if(live==null) View.GONE else View.VISIBLE
            vpnText?.text = "VPN  •  $v\n" + if(Vault.busy) "…" else Vault.message
            handler.postDelayed(this,700)
        }
    }
    override fun onResume() {
        super.onResume()
        map.onResume()
        setupHint=when {
            mock() -> null
            developerEnabled() -> t("Em Localização, selecione GeoShift como app de localização simulada.","In Location, select GeoShift as the mock location app.")
            Build.MANUFACTURER.equals("samsung",true) -> t("Informações do software → toque várias vezes em Número de compilação.","Software information → tap Build number repeatedly.")
            else -> t("Em Sobre o telefone, toque várias vezes em Número de compilação.","In About phone, tap Build number repeatedly.")
        }
        refresh.run()
        pollUpdates.run()
        if(pendingApk!=null && packageManager.canRequestPackageInstalls()) installVerified()
        if(resumeGuide) {
            resumeGuide=false
            setup?.dismiss()
            tutorial(false)
        } else if(resumeGps) {
            resumeGps=false
            setup?.dismiss()
            val advance=awaitingDeveloper && developerEnabled()
            awaitingDeveloper=false
            if(!mock() && advance) openGpsSettings(true)
            else if(mock() && getSystemService(LocationManager::class.java).isLocationEnabled) activate()
            else if(!mock()) tutorial(true)
            else say(t("Ative a localização do aparelho para continuar.","Turn on device location to continue."))
        }
    }
    override fun onNewIntent(intent:Intent) { super.onNewIntent(intent); setIntent(intent); handlePoint(intent) }
    private fun handlePoint(intent:Intent) {
        val uri=intent.data ?: return
        if(intent.action!=Intent.ACTION_VIEW || uri.scheme!="geoshift" || uri.host!="point") return
        val xy=uri.pathSegments
        val p=if(xy.size==2) Point.parse(xy.joinToString(",")) else null
        if(p==null) { say(t("Coordenadas inválidas","Invalid coordinates")); return }
        AlertDialog.Builder(this).setTitle(t("Usar este ponto?","Use this point?"))
            .setMessage(p.coords+"\n"+t("O GPS virtual mudará nos apps compatíveis.","Virtual GPS will change for compatible apps."))
            .setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(t("Usar localização","Use location")) { _,_ ->
                routePick=false
                select(p,applyLive=false)
                activate()
            }.show()
    }
    override fun onPause() { handler.removeCallbacks(pollUpdates); handler.removeCallbacks(refresh); map.onPause(); super.onPause() }
    override fun onDestroy() { updater.shutdownNow(); db.close(); handler.removeCallbacksAndMessages(null); map.onDetach(); super.onDestroy() }
    override fun onSaveInstanceState(outState:Bundle) { outState.putBoolean("resumeGps",resumeGps); outState.putBoolean("resumeGuide",resumeGuide); outState.putBoolean("awaitingDeveloper",awaitingDeveloper); outState.putString("pending",pending); super.onSaveInstanceState(outState) }
    private fun open(i:Intent) { runCatching { startActivity(i) }.onFailure { say(t("Opção indisponível","Unavailable")) } }
    private fun mock() = getSystemService(AppOpsManager::class.java).unsafeCheckOpNoThrow(
        "android:mock_location",android.os.Process.myUid(),packageName)==AppOpsManager.MODE_ALLOWED
    private fun developerEnabled()=Settings.Global.getInt(contentResolver,Settings.Global.DEVELOPMENT_SETTINGS_ENABLED,0)==1
    private fun openGpsSettings(activateAfter:Boolean) {
        val enabled=developerEnabled()
        val action=if(enabled) Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS else Settings.ACTION_DEVICE_INFO_SETTINGS
        resumeGps=activateAfter
        resumeGuide=!activateAfter
        awaitingDeveloper=activateAfter && !enabled
        try {
            startActivity(Intent(action))
        } catch(_:Exception) {
            resumeGps=false
            resumeGuide=false
            awaitingDeveloper=false
            setup?.dismiss()
            tutorial(activateAfter)
            open(Intent(Settings.ACTION_SETTINGS))
        }
    }
    private fun tutorial(activateAfter:Boolean=false) {
        val enabled=developerEnabled()
        val guide=GpsGuide.forDevice(Build.MANUFACTURER,Build.MODEL,enabled,en)
        setup=sheet(t("Configurar GPS","Set up GPS")) { d ->
            label(guide.device,15).setTextColor(accent)
            if(mock()) {
                label(t("GeoShift já está autorizado. Escolha um ponto no mapa e ative o GPS.","GeoShift is authorized. Select a point and start GPS."))
            } else {
                label(guide.title,21)
                label(guide.instructions,16)
                button(t("Abrir configurações","Open settings")+" • "+guide.target,true) {
                    openGpsSettings(activateAfter)
                }
                if(enabled) label(t("Se o atalho abrir a tela inicial das configurações, procure Opções do desenvolvedor no fim da lista ou em Sistema.","If the shortcut opens Settings, look for Developer options near the bottom or under System."))
                label(t("Não precisa ativar a depuração USB.","USB debugging is not required."))
                button(t("Já autorizei","Already authorized")) {
                    if(mock()){ d.dismiss(); if(activateAfter) activate() }
                    else say(t("Selecione GeoShift nas opções do desenvolvedor.","Select GeoShift in Developer options."))
                }
            }
            button(t("Voltar ao mapa","Return to map")) { d.dismiss() }
        }
    }
    private fun fine() = checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED
    private fun activate() {
        if(!mock()) { openGpsSettings(true); return }
        if(!getSystemService(LocationManager::class.java).isLocationEnabled) { resumeGps=true; open(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)); return }
        if(!fine()) {
            requestPermissions(arrayOf(android.Manifest.permission.ACCESS_COARSE_LOCATION,android.Manifest.permission.ACCESS_FINE_LOCATION),7)
            return
        }
        runCatching {
            startForegroundService(Intent(this,Simulation::class.java).putExtra("point",point.coords))
            db.write("history",listOf(point)+db.read("history"))
        }.onFailure { say(it.javaClass.simpleName) }
    }
    override fun onRequestPermissionsResult(code:Int,names:Array<out String>,results:IntArray) {
        super.onRequestPermissionsResult(code,names,results)
        if(code==7) { if(fine()) activate() else say(t("Permita localização precisa nos ajustes.","Allow precise location in settings.")) }
    }
    private fun search() = sheet(t("Buscar local","Search")) { d ->
        val field = input(t("Rua e cidade ou -22.97, -43.18","Street and city or -22.97, -43.18"))
        val results = box()
        var seq=0
        fun choose(p:Point) {
            select(p); db.write("history",listOf(p)+db.read("history")); d.dismiss()
        }
        fun query() {
            val q=field.text.toString().trim()
            val n=++seq
            results.removeAllViews()
            Point.parse(q)?.let { choose(it); return }
            if(q.length<2) return
            results.label(t("Buscando…","Looking up…"))
            handler.postDelayed({
                if(n==seq && d.isShowing) db.worker.execute {
                    val term=normalize(q)
                    val local = cities().asSequence().filter { it.first.contains(term) }
                        .sortedBy { it.first.indexOf(term) }.take(12).map { it.second }.toList()
                    handler.post {
                        if(n==seq && d.isShowing && local.isNotEmpty()) {
                            results.label("Brasil • offline",19)
                            local.forEach { p -> results.placeRow(p) { choose(p) } }
                        }
                    }
                    db.online.execute {
                        val matches = runCatching { db.find(q,null,if(en)"en" else "pt-BR") }.getOrDefault(emptyList())
                        handler.post {
                            if(n==seq && d.isShowing) {
                                results.removeAllViews()
                                if(matches.isEmpty()) results.label(t("Sem resultados online. Confira a rede ou use coordenadas.","No online results. Check network or use coordinates."))
                                matches.forEach { p -> results.placeRow(p) { choose(p) } }
                                if(local.isNotEmpty()) results.label("Brasil • offline",19)
                                local.forEach { p -> results.placeRow(p) { choose(p) } }
                            }
                        }
                    }
                }
            },400)
        }
        field.setOnEditorActionListener { _,_,_ -> query(); true }
        button(t("Pesquisar","Search"),true) { query() }
        addView(results)
        if(db.read("fav").size>30) button(t("Todos os favoritos","All favorites")) { d.dismiss(); favorites() }
        for((title,list) in listOf(t("Recentes","Recent") to db.read("history"),t("Favoritos","Favorites") to db.read("fav"),"Rio de Janeiro" to rio)) {
            if(list.isNotEmpty()) label(title,19)
            list.take(30).forEach { p -> placeRow(p) { choose(p) } }
        }
    }
    private val accents = Regex("\\p{M}")
    private fun normalize(s:String) = java.text.Normalizer.normalize(s.lowercase(),java.text.Normalizer.Form.NFD).replace(accents,"")
    private val catalog by lazy {
        assets.open("br.txt").bufferedReader().useLines { lines ->
            lines.map { row ->
                val data=row.split("|")
                val p=Point(data[0].toDouble(),data[1].toDouble(),data[2])
                normalize(p.label) to p
            }.sortedBy { it.first }.toList()
        }
    }
    private fun cities() = catalog
    private fun favorites(page:Int=0): Dialog = sheet(t("Favoritos","Favorites")) { d ->
        val saved=db.read("fav")
        fun edit(p:Point) {
            sheet(t("Nome do local","Place name")) { form ->
                val name=input(t("Nome","Name"),p.label)
                button(t("Salvar","Save"),true) {
                    db.write("fav",listOf(p.copy(label=name.text.toString().take(240)))+saved)
                    form.dismiss(); d.dismiss(); favorites()
                }
            }
        }
        button(t("★   Salvar ponto atual","★   Save selected point"),true) { edit(point) }
        row().apply {
            button(t("Importar","Import")) { pick(11,"*/*"); d.dismiss() }
            button(t("Exportar","Export")) { startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").putExtra(Intent.EXTRA_TITLE,"GeoShift.json"),12) }
        }
        val lastPage = maxOf(0,(saved.size-1)/20)
        val currentPage = page.coerceIn(0,lastPage)
        if(lastPage>0) {
            label("${currentPage+1} / ${lastPage+1}   •   ${saved.size}")
            row().apply {
                if(currentPage>0) button(t("Anterior","Previous")) { d.dismiss(); favorites(currentPage-1) }
                if(currentPage<lastPage) button(t("Próxima","Next")) { d.dismiss(); favorites(currentPage+1) }
            }
        }
        saved.drop(currentPage*20).take(20).forEach { p ->
            label(p.label.ifEmpty { p.coords },19)
            row().apply {
                button(t("Mapa","Map")) { select(p); d.dismiss() }
                button("GPS") { routePick=false; select(p,applyLive=false); d.dismiss(); activate() }
                button(t("Editar","Edit")) { edit(p) }
                button(t("Excluir","Delete")) {
                    AlertDialog.Builder(this@Main).setTitle(t("Excluir favorito?","Delete favorite?"))
                        .setMessage(p.label.ifBlank { p.coords })
                        .setNegativeButton(android.R.string.cancel,null)
                        .setPositiveButton(t("Excluir","Delete")) { _,_ ->
                            db.write("fav",saved-p); d.dismiss(); favorites(currentPage)
                        }.show()
                }
            }
        }
    }
    private fun controls() = sheet(t("Movimento","Motion")) { d ->
        label(t("Ative o GPS na origem. Toque em Escolher destino e selecione o próximo ponto.","Start GPS at the origin. Tap Choose destination and select the next point."))
        val speed=input("m/s",Simulation.speed.toString())
        val accuracy=input(t("Precisão • m","Accuracy • m"),Simulation.precision.toString())
        button(t("Aplicar parâmetros","Apply settings")) {
            val newSpeed=speed.text.toString().toFloatOrNull()?.takeIf { it in 0.1f..350f } ?: return@button say("0.1 – 350 m/s")
            val newAccuracy=accuracy.text.toString().toFloatOrNull()?.takeIf { it in 1f..10000f } ?: return@button say("1 – 10000 m")
            Simulation.speed=newSpeed
            Simulation.precision=newAccuracy
            prefs.edit().putFloat("speed",newSpeed).putFloat("accuracy",newAccuracy).apply()
            say("OK")
        }
        button(if(routePick) t("Cancelar escolha","Cancel selection") else t("Escolher destino","Choose destination"),true) {
            if(Simulation.current==null) say(t("Ative o GPS primeiro","Start GPS first"))
            else { routePick=!routePick; d.dismiss() }
        }
        button(t("Pausar / continuar","Pause / resume")) { Simulation.paused=!Simulation.paused; say(if(Simulation.paused)"Ⅱ" else "▶") }
        label(t("Mover 10 metros","Move 10 meters"),19)
        row().apply {
            listOf("↑","→","↓","←").forEachIndexed { i,s -> button(s) {
                Simulation.current?.let { routePick=false; select(it.move(i*90.0,10.0)) } ?: say(t("GPS inativo","GPS off"))
            } }
        }
    }
    private fun settings() = sheet(t("Ajustes","Settings")) { d ->
        label(t("Versão instalada • $installed","Installed version • $installed"),19)
        button(t("Verificar atualização","Check for updates")) { d.dismiss(); checkRelease(true) }
        label(t("Com o app aberto, o GeoShift verifica atualizações a cada 15 minutos. Se a conexão falhar, tenta novamente em um minuto.","While open, GeoShift checks every 15 minutes and retries after a minute if offline."))
        button(t("Novidades desta versão","What's new")) {
            AlertDialog.Builder(this@Main).setTitle("GeoShift v$installed")
                .setMessage(t("Toque nas coordenadas para copiá-las. Use + e − para ajustar o mapa. O novo guia reconhece o Galaxy A17 4G. A exclusão de favoritos pede confirmação.","Tap coordinates to copy them. Zoom with + and −. The location card groups your address and GPS controls. Deleting a favorite now requires confirmation."))
                .setPositiveButton("OK",null).show()
        }
        label(t("Aparência e idioma","Appearance and language"),19)
        fun toggle(key:String) { prefs.edit().putBoolean(key,!prefs.getBoolean(key,false)).apply(); d.dismiss(); recreate() }
        row().apply {
            button(if(light)t("Tema escuro","Dark") else t("Tema claro","Light")) { toggle("light") }
            button(if(en)"Português" else "English") { toggle("en") }
        }
        label(t("Configuração do Android","Android setup"),19)
        button(t("Guia inicial","Setup guide")) { tutorial() }
        button(t("Permissões e bateria","Permissions and battery")) { open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:$packageName"))) }
        if(Build.VERSION.SDK_INT>=33) button(t("Permitir notificações","Allow notifications")) { requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),8) }
        label(t("Segundo plano","Background"),19)
        addView(CheckBox(this@Main).apply {
            setTextColor(ink)
            text=t("Parar GPS ao remover o GeoShift dos recentes","Stop GPS when swiping GeoShift away")
            isChecked=prefs.getBoolean("stopOnRemove",false)
            setOnCheckedChangeListener { _,value -> prefs.edit().putBoolean("stopOnRemove",value).apply() }
        },-1,-2)
        label(t("O GPS continua ao trocar de app. A economia de bateria pode interromper atualizações com a tela desligada.","GPS continues across apps. Battery saving may interrupt screen-off updates."))
        label(t("Diagnóstico","Diagnostics"),19)
        val last=try {
            if(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)
                getSystemService(LocationManager::class.java).getLastKnownLocation("gps") else null
        } catch (_: SecurityException) { null }
        label("Android ${Build.VERSION.RELEASE}  •  GeoShift $installed\nMock: ${mock()}  •  GPS: ${Simulation.error}\n"+t("Seleção","Selection")+"  ${point.coords}\n"+t("Enviado","Sent")+"  ${Simulation.current?.coords ?: "—"}\n"+t("Último GPS","Last GPS")+"  "+(last?.let { "${it.latitude}, ${it.longitude} • mock=${it.isFromMockProvider}" } ?: "—"))
        if(last!=null) {
            val age=((SystemClock.elapsedRealtimeNanos()-last.elapsedRealtimeNanos)/1_000_000_000L).coerceAtLeast(0)
            val source=if(last.isFromMockProvider) t("Simulado","Mock") else t("Provedor do aparelho","Device provider")
            label("$source   •   ${age} s   •   ±${last.accuracy} m").setTextColor(accent)
            val difference=FloatArray(1)
            android.location.Location.distanceBetween(point.lat,point.lon,last.latitude,last.longitude,difference)
            label(t("Distância entre seleção e último GPS","Selection to last GPS distance")+" • %.1f m".format(difference[0]))
        }
        label(t("Privacidade","Privacy"),19)
        label(t("O mapa consulta o OpenStreetMap. Buscas e pontos são enviados ao geocodificador do Android. O teste de IP consulta ipify. Perfis VPN ficam criptografados aqui.","Map tiles use OpenStreetMap. Queries and pins go to Android Geocoder. IP checks use ipify. VPN profiles are encrypted locally."))
        button(t("Limpar histórico","Clear history")) { db.write("history",emptyList()); say("OK") }
        button(t("Restaurar preferências","Reset preferences")) {
            prefs.edit().remove("light").remove("en").remove("intro").remove("selected").remove("stopOnRemove").remove("speed").remove("accuracy").apply()
            Simulation.precision=5f; Simulation.speed=1.5f; d.dismiss(); recreate()
        }
    }
    private fun vpnTask(action:()->String) {
        if(Vault.busy) return
        Vault.busy=true
        Vault.worker.execute {
            Vault.message=try { action() } catch(e:Exception) { t("Falha","Failed")+" • "+e.javaClass.simpleName }
            Vault.busy=false
            handler.post { if(!isDestroyed) { say(Vault.message); if(vpnDialog?.isShowing==true) { vpnDialog?.dismiss(); vpn() } } }
        }
    }
    private fun connect(name:String) = vpnTask {
        Vault.switch(applicationContext,name)
        if(name.isBlank()) t("Desligada","Disconnected") else t("Túnel ativo • verifique o IP","Tunnel up • check IP")
    }
    private fun vpn() {
        vpnDialog=sheet("WireGuard") { d ->
            vpnText=label("VPN",19)
            label(t("O IP depende do servidor e das rotas do perfil. Um túnel ativo não confirma resposta do servidor. Use um arquivo .conf de confiança. O provedor pode cobrar.","IP depends on server and routes. An active tunnel does not confirm a server response. Import a trusted .conf file. Provider fees may apply."))
            button(t("Importar arquivo .conf","Import .conf"),true) { pick(10,"*/*") }
            if(Vault.active.isNotBlank()) button(t("Desconectar","Disconnect")) { connect("") }
            row().apply {
                button(t("IP público","Public IP")) { vpnTask {
                    val conn=URL("https://api64.ipify.org").openConnection()
                    conn.connectTimeout=7000; conn.readTimeout=7000
                    "IP • "+conn.getInputStream().bufferedReader().use { it.readLine().take(64) }
                } }
                button(t("Tráfego","Traffic")) { vpnTask { Vault.stats() } }
            }
            for(name in Vault.names(this@Main)) {
                label(name,19)
                row().apply {
                    if(Vault.active.isEmpty()) button(t("Conectar","Connect")) {
                        pending=name
                        val prompt=VpnService.prepare(this@Main)
                        if(prompt==null) connect(name) else startActivityForResult(prompt,13)
                    }
                    if(Vault.active!=name) button(t("Excluir","Delete")) {
                        AlertDialog.Builder(this@Main).setTitle(name).setNegativeButton(android.R.string.cancel,null)
                            .setPositiveButton(t("Excluir","Delete")) { _,_ ->
                                if(!Vault.busy && Vault.active!=name) { Vault.delete(this@Main,name); d.dismiss(); vpn() }
                            }.show()
                    }
                }
            }
        }
    }
    private fun pick(code:Int,type:String) {
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(type),code)
    }
    private fun bytes(uri:Uri,limit:Int):ByteArray = contentResolver.openInputStream(uri)!!.use { stream ->
        val out=java.io.ByteArrayOutputStream()
        val buffer=ByteArray(4096)
        while(true) {
            val n=stream.read(buffer)
            if(n<0) break
            require(out.size()+n <= limit)
            out.write(buffer,0,n)
        }
        out.toByteArray()
    }
    override fun onActivityResult(code:Int,result:Int,data:Intent?) {
        super.onActivityResult(code,result,data)
        if(result!=RESULT_OK) { if(code==13) say(t("VPN não autorizada","VPN permission denied")); return }
        if(code==13) { if(pending.isNotEmpty()) connect(pending); return }
        val uri=data?.data ?: return
        when(code) {
            10 -> sheet(t("Cadastrar servidor","Add server")) { d ->
                val name=input(t("Nome e região","Name and region"))
                button(t("Salvar perfil","Save profile"),true) {
                    val key=name.text.toString().trim().take(80)
                    if(key.isNotEmpty()) {
                        d.dismiss()
                        vpnTask { Vault.save(applicationContext,key,bytes(uri,262144)); t("Perfil salvo","Profile saved") }
                    }
                }
            }
            11,12 -> db.worker.execute {
                val ok=runCatching {
                    if(code==11) db.write("fav",db.decode(String(bytes(uri,8388608)))+db.read("fav"))
                    else contentResolver.openOutputStream(uri,"wt")!!.use { it.write(prefs.getString("fav","[]")!!.toByteArray()) }
                }.isSuccess
                handler.post { if(!isDestroyed) say(if(ok)"OK" else t("Falha no arquivo","File error")) }
            }
        }
    }
}
