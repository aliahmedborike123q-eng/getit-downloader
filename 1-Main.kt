package com.ali.getit

import android.content.*
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.*
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import java.io.File

class Platform(val name: String, val icon: String, val hosts: List<String>, val hint: String, val home: String)

class Main : AppCompatActivity() {
  val BG = Color.parseColor("#0B0F17"); val CARD = Color.parseColor("#151B27"); val CHIP = Color.parseColor("#1F2736")
  val ACC = Color.parseColor("#22D3A6"); val ACC2 = Color.parseColor("#0EA5E9"); val TXT = Color.parseColor("#F1F5F9"); val SUB = Color.parseColor("#94A3B8")
  val ui = Handler(Looper.getMainLooper())
  val platforms = listOf(
    Platform("يوتيوب", "▶️", listOf("youtube.com", "youtu.be"), "ألصق رابط فيديو أو شورتس من يوتيوب", "https://m.youtube.com"),
    Platform("تيك توك", "🎵", listOf("tiktok.com"), "ألصق رابط فيديو تيك توك (يتحمل بدون علامة مائية)", "https://www.tiktok.com"),
    Platform("إنستجرام", "📸", listOf("instagram.com"), "ألصق رابط ريلز أو منشور من إنستجرام", "https://www.instagram.com"),
    Platform("فيسبوك", "📘", listOf("facebook.com", "fb.watch"), "ألصق رابط فيديو فيسبوك", "https://m.facebook.com"),
    Platform("بنترست", "📌", listOf("pinterest.", "pin.it"), "ألصق رابط بن من بنترست", "https://www.pinterest.com"),
    Platform("تيليجرام", "✈️", listOf("t.me", "telegram."), "ألصق رابط منشور عام من قناة تيليجرام", "https://t.me"),
    Platform("إكس / تويتر", "🐦", listOf("twitter.com", "x.com"), "ألصق رابط تغريدة فيها فيديو", "https://x.com"),
    Platform("سناب شات", "👻", listOf("snapchat.com"), "ألصق رابط سبوتلايت من سناب شات", "https://www.snapchat.com"),
    Platform("تويتش", "🎮", listOf("twitch.tv"), "ألصق رابط كليب أو بث مسجل من تويتش", "https://www.twitch.tv"),
    Platform("ريديت", "👽", listOf("reddit.com", "redd.it"), "ألصق رابط منشور فيديو من ريديت", "https://www.reddit.com"),
    Platform("ساوند كلاود", "🎧", listOf("soundcloud.com"), "ألصق رابط أغنية من ساوند كلاود", "https://soundcloud.com"),
    Platform("فيميو", "🎬", listOf("vimeo.com"), "ألصق رابط فيديو فيميو", "https://vimeo.com"),
    Platform("أي موقع", "🌐", listOf(), "ألصق أي رابط فيديو أو صوت من أكثر من 1000 موقع", "https://www.google.com")
  )
  var selPlatform = platforms.last()
  var kind = 0 // 0 mp4, 1 mp3, 2 m4a, 3 cover
  var vq = 0; var aq = 1
  val vqNames = listOf("أعلى جودة", "1080p", "720p", "480p", "360p"); val vqH = listOf(0, 1080, 720, 480, 360)
  val aqNames = listOf("320k", "192k", "128k"); val aqV = listOf("320K", "192K", "128K")
  var optPlaylist = false; var optSubs = false; var optThumb = false
  lateinit var urlBox: EditText; lateinit var hintView: TextView; lateinit var status: TextView; lateinit var bar: ProgressBar
  lateinit var dlBtn: TextView; lateinit var cancelBtn: TextView; lateinit var qualityRow: LinearLayout; lateinit var qualityTitle: TextView
  lateinit var platHolder: LinearLayout; lateinit var kindHolder: LinearLayout; lateinit var histHolder: LinearLayout
  lateinit var optSubsView: LinearLayout
  var ready = false; var busy = false

  fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
  fun rect(c: Int, r: Int, stroke: Int = 0): GradientDrawable = GradientDrawable().apply { setColor(c); cornerRadius = dp(r).toFloat(); if (stroke != 0) setStroke(dp(2), stroke) }
  fun tv(t: String, size: Float = 15f, color: Int = TXT, bold: Boolean = false) = TextView(this).apply {
    text = t; textSize = size; setTextColor(color); if (bold) typeface = Typeface.DEFAULT_BOLD; textDirection = View.TEXT_DIRECTION_RTL; textAlignment = View.TEXT_ALIGNMENT_VIEW_START }
  fun card(title: String, sub: String? = null): LinearLayout {
    val c = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = rect(CARD, 22); setPadding(dp(16), dp(16), dp(16), dp(16)) }
    c.addView(tv(title, 17f, TXT, true))
    if (sub != null) c.addView(tv(sub, 12.5f, SUB).apply { setPadding(0, dp(2), 0, dp(8)) })
    return c
  }
  fun lp(top: Int = 12) = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top) }
  fun chip(label: String, sel: Boolean, onClick: () -> Unit) = TextView(this).apply {
    text = label; textSize = 14f; gravity = Gravity.CENTER; setPadding(dp(14), dp(10), dp(14), dp(10))
    setTextColor(if (sel) Color.parseColor("#04201A") else TXT); typeface = if (sel) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    background = rect(if (sel) ACC else CHIP, 14); setOnClickListener { onClick() } }

  fun flow(parent: LinearLayout, items: List<View>, perRow: Int) {
    parent.removeAllViews()
    var row: LinearLayout? = null
    items.forEachIndexed { i, v ->
      if (i % perRow == 0) { row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }; parent.addView(row, lp(8)) }
      row!!.addView(v, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(6); marginStart = dp(6) })
    }
    val rem = items.size % perRow
    if (rem != 0) for (k in 0 until perRow - rem) row!!.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f).apply { marginEnd = dp(6); marginStart = dp(6) })
  }

  override fun onCreate(b: Bundle?) {
    super.onCreate(b)
    window.statusBarColor = BG; window.navigationBarColor = BG
    val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(40), dp(16), dp(30)); layoutDirection = View.LAYOUT_DIRECTION_RTL }
    // header
    val head = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = GradientDrawable(GradientDrawable.Orientation.RIGHT_LEFT, intArrayOf(ACC, ACC2)).apply { cornerRadius = dp(26).toFloat() }; setPadding(dp(20), dp(22), dp(20), dp(22)) }
    head.addView(tv("⬇️  جيت إت", 30f, Color.parseColor("#04141A"), true))
    head.addView(tv("حمّل أي فيديو أو صوت من أي منصة، بأعلى جودة وبدون علامة مائية", 14f, Color.parseColor("#06222B")).apply { setPadding(0, dp(6), 0, 0) })
    root.addView(head, lp(0))
    // link
    val c1 = card("1. الرابط", "ألصق الرابط أو شاركه للتطبيق مباشرة")
    urlBox = EditText(this).apply { hint = "https://..."; setHintTextColor(SUB); setTextColor(TXT); textSize = 14f; setSingleLine(false); minLines = 2; background = rect(CHIP, 14); setPadding(dp(12), dp(10), dp(12), dp(10)); textDirection = View.TEXT_DIRECTION_LTR; gravity = Gravity.START
      addTextChangedListener(object : android.text.TextWatcher { override fun afterTextChanged(s: android.text.Editable?) { detect() }; override fun beforeTextChanged(a: CharSequence?, b: Int, c: Int, d: Int) {}; override fun onTextChanged(a: CharSequence?, b: Int, c: Int, d: Int) {} }) }
    c1.addView(urlBox)
    val br = LinearLayout(this).apply { layoutDirection = View.LAYOUT_DIRECTION_RTL }
    br.addView(chip("📋 لصق", false) { val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager; urlBox.setText(cm.primaryClip?.getItemAt(0)?.text ?: "") }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(6) })
    br.addView(chip("✖ مسح", false) { urlBox.setText("") }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(6) })
    c1.addView(br, lp(10))
    root.addView(c1, lp())
    // platforms
    val c2 = card("2. المنصة", "اختر المنصة أو سيتم التعرف عليها تلقائيًا من الرابط")
    platHolder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    c2.addView(platHolder)
    hintView = tv("", 13f, ACC).apply { setPadding(0, dp(10), 0, 0) }
    c2.addView(hintView)
    c2.addView(chip("🔗 فتح المنصة لاختيار المحتوى", false) { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(selPlatform.home))) }, lp(10))
    root.addView(c2, lp())
    // kind
    val c3 = card("3. نوع التحميل")
    kindHolder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    c3.addView(kindHolder)
    root.addView(c3, lp())
    // quality
    val c4 = card("4. الجودة"); qualityTitle = c4.getChildAt(0) as TextView
    qualityRow = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    c4.addView(qualityRow)
    root.addView(c4, lp())
    // options
    val c5 = card("5. خيارات إضافية")
    c5.addView(switchRow("تحميل قائمة التشغيل كاملة (لو الرابط قائمة)") { optPlaylist = it }, lp(8))
    optSubsView = switchRow("تضمين الترجمة (عربي/إنجليزي) لو متوفرة") { optSubs = it }; c5.addView(optSubsView, lp(8))
    c5.addView(switchRow("حفظ صورة الغلاف كملف منفصل") { optThumb = it }, lp(8))
    root.addView(c5, lp())
    // action
    dlBtn = tv("⬇️  ابدأ التحميل", 18f, Color.parseColor("#04201A"), true).apply { gravity = Gravity.CENTER; setPadding(0, dp(16), 0, dp(16)); textAlignment = View.TEXT_ALIGNMENT_CENTER; alpha = 0.5f; setOnClickListener { start() } }
    dlBtn.background = GradientDrawable(GradientDrawable.Orientation.RIGHT_LEFT, intArrayOf(ACC, ACC2)).apply { cornerRadius = dp(18).toFloat() }
    root.addView(dlBtn, lp(16))
    cancelBtn = chip("⏹ إلغاء", false) {}; cancelBtn.visibility = View.GONE
    cancelBtn.setOnClickListener { YoutubeDL.getInstance().destroyProcessById("dl"); status.text = "تم الإلغاء" }
    root.addView(cancelBtn, lp(8))
    bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { max = 100; progressTintList = android.content.res.ColorStateList.valueOf(ACC) }
    root.addView(bar, lp(10))
    status = tv("جاري تجهيز المحرك...", 13.5f, SUB); root.addView(status, lp(4))
    // history
    val c6 = card("آخر التحميلات"); histHolder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; c6.addView(histHolder)
    root.addView(c6, lp(18))
    root.addView(tv("للاستخدام الشخصي. حمّل فقط المحتوى المسموح لك بتحميله واحترم حقوق صُنّاعه.", 11.5f, SUB).apply { setPadding(0, dp(14), 0, 0) })
    setContentView(ScrollView(this).apply { setBackgroundColor(BG); isFillViewport = true; addView(root) })
    refreshAll(); renderHistory()
    handleIntent(intent)
    Thread {
      try {
        YoutubeDL.getInstance().init(application); FFmpeg.getInstance().init(application)
        say("المحرك جاهز، جاري تحديثه لآخر نسخة...")
        try { YoutubeDL.getInstance().updateYoutubeDL(application, YoutubeDL.UpdateChannel.STABLE); say("جاهز ✅ المحرك محدّث") } catch (e: Exception) { say("جاهز ✅ (تعذّر التحديث، سيتم استخدام النسخة المدمجة)") }
        ready = true; ui.post { dlBtn.alpha = 1f }
      } catch (e: Throwable) { say("فشل تشغيل المحرك: $e") }
    }.start()
  }

  fun switchRow(label: String, onChange: (Boolean) -> Unit): LinearLayout {
    val r = LinearLayout(this).apply { layoutDirection = View.LAYOUT_DIRECTION_RTL; gravity = Gravity.CENTER_VERTICAL; background = rect(CHIP, 14); setPadding(dp(12), dp(8), dp(12), dp(8)) }
    r.addView(tv(label, 13.5f), LinearLayout.LayoutParams(0, -2, 1f))
    r.addView(Switch(this).apply { setOnCheckedChangeListener { _, v -> onChange(v) } })
    return r
  }

  fun refreshAll() {
    flow(platHolder, platforms.map { p -> chip(p.icon + "\n" + p.name, p == selPlatform) { selPlatform = p; refreshAll() }.apply { textSize = 12.5f } }, 3)
    hintView.text = selPlatform.hint
    val kinds = listOf("🎬 فيديو MP4", "🎵 صوت MP3", "🎧 صوت M4A", "🖼 صورة الغلاف")
    flow(kindHolder, kinds.mapIndexed { i, k -> chip(k, i == kind) { kind = i; refreshAll() } }, 2)
    when (kind) {
      0 -> { qualityTitle.text = "4. جودة الفيديو"; flow(qualityRow, vqNames.mapIndexed { i, n -> chip(n, i == vq) { vq = i; refreshAll() } }, 3) }
      1, 2 -> { qualityTitle.text = "4. جودة الصوت"; flow(qualityRow, aqNames.mapIndexed { i, n -> chip(n, i == aq) { aq = i; refreshAll() } }, 3) }
      else -> { qualityTitle.text = "4. الجودة"; qualityRow.removeAllViews(); qualityRow.addView(tv("سيتم حفظ أعلى جودة متاحة للغلاف (JPG)", 13f, SUB), lp(6)) }
    }
  }

  fun detect() {
    val u = urlBox.text.toString().lowercase()
    val p = platforms.firstOrNull { it.hosts.isNotEmpty() && it.hosts.any { h -> u.contains(h) } }
    if (p != null && p != selPlatform) { selPlatform = p; refreshAll() }
  }

  override fun onNewIntent(i: Intent) { super.onNewIntent(i); handleIntent(i) }
  fun handleIntent(i: Intent?) { if (i?.action == Intent.ACTION_SEND) i.getStringExtra(Intent.EXTRA_TEXT)?.let { urlBox.setText(it) } }
  fun say(s: String) = ui.post { status.text = s }

  fun start() {
    if (busy) return
    if (!ready) { say("المحرك لسه بيجهز، استنى ثواني"); return }
    val url = Regex("https?://\\S+").find(urlBox.text.toString())?.value ?: run { say("⚠️ مفيش رابط صحيح. ألصق الرابط أولًا."); return }
    busy = true; dlBtn.alpha = 0.5f; cancelBtn.visibility = View.VISIBLE; bar.progress = 0; say("جاري التحميل...")
    val k = kind; val h = vqH[vq]; val ab = aqV[aq]; val pl = optPlaylist; val sb = optSubs; val th = optThumb
    Thread {
      try {
        val dir = File(getExternalFilesDir(null), "dl").apply { deleteRecursively(); mkdirs() }
        val r = YoutubeDLRequest(url)
        r.addOption("-o", dir.absolutePath + "/%(title).80s.%(ext)s")
        r.addOption("--no-mtime"); r.addOption(if (pl) "--yes-playlist" else "--no-playlist")
        when (k) {
          0 -> {
            val hf = if (h == 0) "" else "[height<=$h]"
            r.addOption("-f", "bv*$hf[ext=mp4]+ba[ext=m4a]/b$hf[ext=mp4]/bv*$hf+ba/b$hf/b")
            r.addOption("--merge-output-format", "mp4")
          }
          1 -> { r.addOption("-x"); r.addOption("--audio-format", "mp3"); r.addOption("--audio-quality", ab) }
          2 -> { r.addOption("-x"); r.addOption("--audio-format", "m4a"); r.addOption("--audio-quality", ab) }
          3 -> { r.addOption("--skip-download"); r.addOption("--write-thumbnail"); r.addOption("--convert-thumbnails", "jpg") }
        }
        if (sb && k == 0) { r.addOption("--write-subs"); r.addOption("--write-auto-subs"); r.addOption("--sub-langs", "ar.*,en.*"); r.addOption("--embed-subs") }
        if (th && k != 3) { r.addOption("--write-thumbnail"); r.addOption("--convert-thumbnails", "jpg") }
        YoutubeDL.getInstance().execute(r, "dl") { p, eta, _ -> ui.post { bar.progress = p.toInt().coerceIn(0, 100); status.text = "جاري التحميل ${p.toInt().coerceAtLeast(0)}%" + (if (eta > 0) " · باقي ${eta} ثانية" else "") } }
        val files = dir.listFiles()?.filter { it.isFile } ?: emptyList()
        if (files.isEmpty()) { say("❌ ملقتش حاجة أحملها من الرابط ده."); return@Thread }
        say("جاري الحفظ...")
        val saved = files.map { save(it) }
        saved.forEach { addHistory(it.first, it.second) }
        ui.post { bar.progress = 100; renderHistory() }
        say("✅ تم الحفظ في مجلد التنزيلات/GetIt\n" + saved.joinToString("\n") { it.first })
      } catch (e: Throwable) {
        val m = (e.message ?: "").lowercase()
        say(when {
          m.contains("sign in") || m.contains("login") || m.contains("private") -> "❌ المحتوى خاص أو محتاج تسجيل دخول، مش هينفع تحميله."
          m.contains("unsupported url") -> "❌ الرابط ده غير مدعوم."
          m.contains("unable to resolve") || m.contains("network") || m.contains("urlopen") -> "❌ مشكلة اتصال بالإنترنت. جرّب تاني."
          m.contains("process") && m.contains("destroy") -> "تم الإلغاء"
          else -> "❌ فشل التحميل: " + (e.message ?: "").take(160)
        })
      }
      ui.post { busy = false; dlBtn.alpha = 1f; cancelBtn.visibility = View.GONE }
    }.start()
  }

  fun save(f: File): Pair<String, String> {
    val mime = when (f.extension.lowercase()) { "mp3" -> "audio/mpeg"; "m4a" -> "audio/mp4"; "webm" -> "video/webm"; "mkv" -> "video/x-matroska"; "jpg", "jpeg" -> "image/jpeg"; "png" -> "image/png"; "webp" -> "image/webp"; "vtt" -> "text/vtt"; "srt" -> "application/x-subrip"; else -> "video/mp4" }
    var uriStr = ""
    if (Build.VERSION.SDK_INT >= 29) {
      val v = ContentValues().apply { put(MediaStore.Downloads.DISPLAY_NAME, f.name); put(MediaStore.Downloads.MIME_TYPE, mime); put(MediaStore.Downloads.RELATIVE_PATH, "Download/GetIt") }
      val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v)!!
      contentResolver.openOutputStream(uri)!!.use { o -> f.inputStream().use { it.copyTo(o) } }
      uriStr = uri.toString()
    } else {
      val d = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "GetIt").apply { mkdirs() }
      val t = File(d, f.name); f.copyTo(t, true); uriStr = "file://" + t.absolutePath
    }
    f.delete(); return Pair(f.name, uriStr + "|" + mime)
  }

  fun addHistory(name: String, uriMime: String) {
    val sp = getSharedPreferences("h", MODE_PRIVATE)
    val list = (sp.getString("l", "") ?: "").split("\n").filter { it.isNotBlank() }.toMutableList()
    list.add(0, name.replace("\n", " ").replace("¦", " ") + "¦" + uriMime)
    sp.edit().putString("l", list.take(15).joinToString("\n")).apply()
  }

  fun renderHistory() {
    histHolder.removeAllViews()
    val list = (getSharedPreferences("h", MODE_PRIVATE).getString("l", "") ?: "").split("\n").filter { it.isNotBlank() }
    if (list.isEmpty()) { histHolder.addView(tv("لا يوجد تحميلات بعد", 13f, SUB), lp(6)); return }
    list.forEach { line ->
      val parts = line.split("¦"); if (parts.size < 2) return@forEach
      val um = parts[1].split("|")
      val row = LinearLayout(this).apply { layoutDirection = View.LAYOUT_DIRECTION_RTL; gravity = Gravity.CENTER_VERTICAL; background = rect(CHIP, 14); setPadding(dp(12), dp(10), dp(12), dp(10)) }
      row.addView(tv(parts[0], 13f), LinearLayout.LayoutParams(0, -2, 1f))
      row.addView(tv("فتح ▶", 13f, ACC, true))
      row.setOnClickListener {
        try { startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(um[0]), um.getOrElse(1) { "*/*" }).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) } catch (e: Exception) { say("مفيش تطبيق يفتح الملف ده") }
      }
      histHolder.addView(row, lp(8))
    }
  }
}
