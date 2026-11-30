package com.pofra.media
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

import android.app.AlertDialog
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.AudioManager
import android.net.Uri
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.view.GestureDetector
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.*
import androidx.mediarouter.app.MediaRouteButton
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaMetadata
import com.google.android.gms.cast.MediaLoadRequestData
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.SessionManagerListener
import com.google.android.gms.cast.framework.CastButtonFactory
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.integration.android.IntentIntegrator
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.ServerSocket
import java.net.Socket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Inet4Address
import java.util.Collections
import java.security.SecureRandom
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.AgeRestrictedTreatment
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.text.DateFormatSymbols
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import java.text.NumberFormat
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.Semaphore

data class MediaEntry(
    val title: String,
    val url: String,
    val logoUrl: String = ""
)

data class SavedPlaylist(
    val title: String,
    val source: String
)

class MainActivity : AppCompatActivity() {

    private var player: ExoPlayer? = null
    private var isMuted = false
    private var isFullscreen = false
    private var lastVolume = 1f

    // Video display mode: Fit is the safe default and the selection is persisted.
    private var fullscreenResizeMode =
        AspectRatioFrameLayout.RESIZE_MODE_FIT
    private var fullscreenResizeButton: TextView? = null
    private val fullscreenControlsHandler = Handler(Looper.getMainLooper())
    // Android TV: two quick DPAD_RIGHT presses on the same channel toggle its favorite state.
    private var lastFavoriteDpadRightAt = 0L
    private var lastFavoriteDpadTargetUrl: String? = null
    private val hideFullscreenControlsRunnable = Runnable {
        if (isFullscreen) {
            fullscreenResizeButton?.visibility = View.GONE
            if (::playerView.isInitialized) playerView.requestFocus()
        }
    }

    private lateinit var playerView: PlayerView
    private lateinit var mainContent: LinearLayout
    private lateinit var mediaUrlInput: EditText
    private lateinit var nowPlayingText: TextView
    private lateinit var mediaListView: ListView
    private lateinit var favoritesListView: ListView
    private lateinit var favoritesEmptyText: TextView
    private lateinit var searchInput: EditText

    private var originalPlayerParams: LinearLayout.LayoutParams? = null
    private var originalContentHeight = 0
    private var originalContentPadding = IntArray(4)

    private val originalChildVisibility =
        mutableListOf<Pair<View, Int>>()

    private var originalSystemUiVisibility = 0

    private var originalOrientation =
        ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED

    private val executor = Executors.newFixedThreadPool(4)

    private val logoCache =
        ConcurrentHashMap<String, Bitmap>()

    private val loadingLogos =
        ConcurrentHashMap.newKeySet<String>()

    private val preferences by lazy {
        getSharedPreferences("root_player_data", MODE_PRIVATE)
    }

    private val currentEntries = mutableListOf<MediaEntry>()
    private val displayedEntries = mutableListOf<MediaEntry>()
    private val favorites = mutableListOf<MediaEntry>()
    private val history = mutableListOf<MediaEntry>()
    private val savedPlaylists = mutableListOf<SavedPlaylist>()

    private var currentPlaylistSource = ""

    private lateinit var mediaAdapter: ChannelAdapter
    private lateinit var favoritesAdapter: ChannelAdapter

    // Google Mobile Ads SDK (Legacy) 25.5.0 is used because this exact Maven
    // artifact/version family is listed in Google Play's Families self-certified
    // ads SDK program. Keep demo ad units enabled until release QA is complete.
    private val USE_TEST_ADS = true
    private val POFRA_WEBSITE_URL = "https://n3wroz.com.tr/pofra-media-player/"
    private val CORPORATE_WEBSITE_URL = "https://n3wroz.com.tr/"
    private val ADMOB_APP_ID = "ca-app-pub-5325225325156932~4044969943"
    private val BANNER_AD_UNIT_ID = "ca-app-pub-5325225325156932/2181097620"
    // Additional banner placed between playback controls and the Media / IPTV section.
    private val PLAYER_AREA_BANNER_AD_UNIT_ID = "ca-app-pub-5325225325156932/9428302335"
    private val NATIVE_AD_UNIT_ID = "ca-app-pub-5325225325156932/6591242235"
    private val TEST_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/9214589741"
    private val TEST_NATIVE_AD_UNIT_ID = "ca-app-pub-3940256099942544/2247696110"
    private var bannerAdView: AdView? = null
    private var playerAreaBannerAdView: AdView? = null
    private var menuNativeAd: NativeAd? = null
    private var ageGroup: String? = null
    private var adsInitialized = false
    private var adsInitializationStarted = false
    private lateinit var consentInformation: ConsentInformation
    private var privacyOptionsRequired = false

    // POFRA Connect is a local-network receiver. Media URLs are sent to the TV;
    // local device files are never uploaded by this feature.
    @Volatile private var connectServerSocket: ServerSocket? = null
    private var connectServerThread: Thread? = null
    @Volatile private var connectPin: String = ""
    @Volatile private var connectFailedAttempts: Int = 0
    @Volatile private var connectStartedAt: Long = 0L
    // Limit unauthenticated local clients so a LAN peer cannot create an unbounded
    // number of worker threads by repeatedly opening TCP connections.
    private val connectClientSlots = Semaphore(4)
    private val connectExpiryHandler = Handler(Looper.getMainLooper())
    private var connectExpiryRunnable: Runnable? = null
    private var castContext: CastContext? = null
    private val castSessionListener = object : SessionManagerListener<CastSession> {
        override fun onSessionStarting(session: CastSession) = Unit
        override fun onSessionStarted(session: CastSession, sessionId: String) = castCurrentMedia(session)
        override fun onSessionStartFailed(session: CastSession, error: Int) {
            Log.e("POFRA_CAST", "Cast session start failed")
            runOnUiThread { showMessage(words("cast_failed")) }
        }
        override fun onSessionEnding(session: CastSession) = Unit
        override fun onSessionEnded(session: CastSession, error: Int) {
            runOnUiThread { showMessage(words("cast_disconnected")) }
        }
        override fun onSessionSuspended(session: CastSession, reason: Int) = Unit
        override fun onSessionResuming(session: CastSession, sessionId: String) = Unit
        override fun onSessionResumed(session: CastSession, wasSuspended: Boolean) = castCurrentMedia(session)
        override fun onSessionResumeFailed(session: CastSession, error: Int) {
            runOnUiThread { showMessage(words("cast_failed")) }
        }
    }

    // Android TV is distributed from the same package, but mobile AdMob placements
    // are deliberately not initialized on TV. A separate TV ad provider can be added later.
    private val isTelevisionDevice: Boolean by lazy {
        packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_LEANBACK)
    }

    private fun activeLanguage(): String {
        val saved = preferences.getString("language", "") ?: ""
        if (saved.isNotBlank()) return saved
        val system = resources.configuration.locales[0].language.lowercase()
        return if (system in listOf("tr", "en", "es", "ar")) system else "tr"
    }

    private fun words(key: String): String {
        val language = activeLanguage()
        val translations = mapOf(
            "age_title" to listOf("Yaşınızı doğrulayın", "Verify your age", "Verifica tu edad", "تحقّق من عمرك"),
            "age_scroll_mode" to listOf("Kaydırarak seç", "Scroll to select", "Deslizar para elegir", "التمرير للاختيار"),
            "age_manual_mode" to listOf("Elle gir", "Enter manually", "Introducir manualmente", "إدخال يدوي"),
            "age_prompt" to listOf("Lütfen doğum tarihinizi girin.", "Please enter your date of birth.", "Introduce tu fecha de nacimiento.", "يرجى إدخال تاريخ ميلادك."),
            "age_day" to listOf("Gün", "Day", "Día", "اليوم"),
            "age_month" to listOf("Ay", "Month", "Mes", "الشهر"),
            "age_year" to listOf("Yıl", "Year", "Año", "السنة"),
            "age_privacy_note" to listOf(
                "Doğum tarihiniz yalnızca yaş grubunuzu belirlemek için bu cihazda işlenir; tarih saklanmaz.",
                "Your date of birth is processed on this device only to determine your age group; the date is not stored.",
                "Tu fecha de nacimiento se procesa solo en este dispositivo para determinar tu grupo de edad; no se almacena.",
                "تتم معالجة تاريخ ميلادك على هذا الجهاز فقط لتحديد فئتك العمرية؛ ولا يتم حفظ التاريخ."
            ),
            "age_invalid" to listOf("Geçerli bir doğum tarihi seçin.", "Select a valid date of birth.", "Selecciona una fecha de nacimiento válida.", "يرجى اختيار تاريخ ميلاد صالح."),
            "continue" to listOf("Devam et", "Continue", "Continuar", "متابعة"),
            "media" to listOf("Medya / IPTV", "Media / IPTV", "Medios / IPTV", "الوسائط / IPTV"),
            "add_playlist" to listOf("Ekle", "Add", "Añadir", "إضافة"),
            "playlist_saved" to listOf("Liste kayıtlı listelere eklendi", "Playlist added to saved lists", "Lista añadida a las listas guardadas", "تمت إضافة القائمة إلى القوائم المحفوظة"),
            "playlist_already_saved" to listOf("Bu liste zaten kayıtlı", "This playlist is already saved", "Esta lista ya está guardada", "هذه القائمة محفوظة بالفعل"),
            "playlist_source_needed" to listOf("Önce bir M3U / M3U8 bağlantısı girin veya dosya seçin", "Enter an M3U / M3U8 URL or select a file first", "Introduce una URL M3U / M3U8 o selecciona un archivo", "أدخل رابط M3U / M3U8 أو اختر ملفًا أولاً"),
            "url_hint" to listOf("Medya veya M3U / M3U8 bağlantısını girin", "Enter a media or M3U / M3U8 URL", "Introduce un enlace multimedia o M3U / M3U8", "أدخل رابط وسائط أو M3U / M3U8"),
            "play" to listOf("Aç / Oynat", "Open / Play", "Abrir / Reproducir", "فتح / تشغيل"),
            "select_file" to listOf("Dosya / Liste Seç", "Select File / Playlist", "Seleccionar archivo / lista", "اختيار ملف / قائمة"),
            "formats" to listOf("MP4 · MKV · AVI · MOV · FLV · MPG · MPEG · TS · M3U · M3U8", "MP4 · MKV · AVI · MOV · FLV · MPG · MPEG · TS · M3U · M3U8", "MP4 · MKV · AVI · MOV · FLV · MPG · MPEG · TS · M3U · M3U8", "MP4 · MKV · AVI · MOV · FLV · MPG · MPEG · TS · M3U · M3U8"),
            "playlists" to listOf("Listelerim", "My Playlists", "Mis listas", "قوائمي"),
            "now_playing" to listOf("Şimdi Oynatılıyor", "Now Playing", "Reproduciendo", "قيد التشغيل"),
            "none_selected" to listOf("Henüz medya seçilmedi", "No media selected yet", "Aún no se ha seleccionado contenido", "لم يتم اختيار وسائط بعد"),
            "media_list" to listOf("Medya ve Kanal Listesi", "Media & Channel List", "Lista de medios y canales", "قائمة الوسائط والقنوات"),
            "search" to listOf("Listede ara...", "Search list...", "Buscar en la lista...", "ابحث في القائمة..."),
            "favorites" to listOf("Favorilerim", "Favorites", "Favoritos", "المفضلة"),
            "about" to listOf("Hakkında", "About", "Acerca de", "حول التطبيق"),
            "history" to listOf("Son Oynatılanlar", "Recently Played", "Reproducidos recientemente", "تم تشغيلها مؤخرًا"),
            "saved_lists" to listOf("Listelerim", "My Playlists", "Mis listas", "قوائمي"),
            "settings" to listOf("Ayarlar", "Settings", "Ajustes", "الإعدادات"),
            "terms" to listOf("Kullanıcı Sözleşmesi", "User Agreement", "Acuerdo de usuario", "اتفاقية المستخدم"),
            "privacy" to listOf("Gizlilik Politikası", "Privacy Policy", "Política de privacidad", "سياسة الخصوصية"),
            "privacy_options" to listOf("Gizlilik seçenekleri", "Privacy choices", "Opciones de privacidad", "خيارات الخصوصية"),
            "contact" to listOf("Bize Ulaşın", "Contact Us", "Contáctanos", "اتصل بنا"),
            "exit" to listOf("Uygulamadan Çıkış", "Exit App", "Salir de la aplicación", "الخروج من التطبيق"),
            "close" to listOf("Kapat", "Close", "Cerrar", "إغلاق"),
            "language" to listOf("Dil / Language", "Language", "Idioma", "اللغة"),
            "auto_language" to listOf("Cihaz dili (Otomatik)", "Device language (Automatic)", "Idioma del dispositivo (Automático)", "لغة الجهاز (تلقائي)"),
            "volume" to listOf("Ses", "Volume", "Volumen", "مستوى الصوت"),
            "mute" to listOf("Sesi aç veya kapat", "Mute or unmute", "Silenciar o activar el sonido", "كتم الصوت أو إلغاء كتمه"),
            "brightness" to listOf("Ekran parlaklığı", "Screen brightness", "Brillo de pantalla", "سطوع الشاشة"),
            "orientation" to listOf("Ekran yönü", "Screen orientation", "Orientación de pantalla", "اتجاه الشاشة"),
            "text_size" to listOf("Yazı boyutu", "Text size", "Tamaño del texto", "حجم النص"),
            "clear_cache" to listOf("Önbelleği temizle", "Clear cache", "Borrar caché", "مسح ذاكرة التخزين المؤقت"),
            "clear_history" to listOf("Oynatma geçmişini temizle", "Clear playback history", "Borrar historial de reproducción", "مسح سجل التشغيل"),
            "menu_title" to listOf("POFRA IPTV MEDIA PLAYER", "POFRA IPTV MEDIA PLAYER", "POFRA IPTV MEDIA PLAYER", "POFRA IPTV MEDIA PLAYER"),
            "ad_label" to listOf("Reklam", "Ad", "Anuncio", "إعلان"),
            "ad_loading" to listOf("Reklam yükleniyor…", "Loading ad…", "Cargando anuncio…", "جارٍ تحميل الإعلان…"),
            "playback_error" to listOf("Yayın Oynatılamadı", "Playback Failed", "Error de reproducción", "تعذر تشغيل البث"),
            "ok" to listOf("Tamam", "OK", "Aceptar", "حسنًا"),
            "cancel" to listOf("İptal", "Cancel", "Cancelar", "إلغاء"),
            "save" to listOf("Kaydet", "Save", "Guardar", "حفظ"),
            "exit_title" to listOf("Uygulamadan çıkış", "Exit app", "Salir de la aplicación", "الخروج من التطبيق"),
            "exit_question" to listOf("POFRA IPTV Media Player uygulamasından çıkmak istiyor musunuz?", "Do you want to exit POFRA IPTV Media Player?", "¿Quieres salir de POFRA IPTV Media Player?", "هل تريد الخروج من POFRA IPTV Media Player؟"),
            "exit_confirm" to listOf("Çıkış", "Exit", "Salir", "خروج"),
            "no_history" to listOf("Henüz oynatma geçmişi yok", "No playback history yet", "Aún no hay historial de reproducción", "لا يوجد سجل تشغيل بعد"),
            "no_favorites" to listOf("Henüz favori kanalınız yok", "You have no favorite channels yet", "Aún no tienes canales favoritos", "لا توجد قنوات مفضلة بعد"),
            "brightness_title" to listOf("Ekran parlaklığı", "Screen brightness", "Brillo de pantalla", "سطوع الشاشة"),
            "orientation_title" to listOf("Ekran yönü", "Screen orientation", "Orientación de pantalla", "اتجاه الشاشة"),
            "text_size_title" to listOf("Yazı boyutu", "Text size", "Tamaño del texto", "حجم النص"),
            "clear_cache_title" to listOf("Önbelleği temizle", "Clear cache", "Borrar caché", "مسح ذاكرة التخزين المؤقت"),
            "clear_history_title" to listOf("Geçmişi temizle", "Clear history", "Borrar historial", "مسح السجل"),
            "cache_cleared" to listOf("Önbellek temizlendi", "Cache cleared", "Caché borrada", "تم مسح ذاكرة التخزين المؤقت"),
            "history_cleared" to listOf("Oynatma geçmişi temizlendi", "Playback history cleared", "Historial de reproducción borrado", "تم مسح سجل التشغيل"),
            "about_title" to listOf("POFRA Hakkında", "About POFRA", "Acerca de POFRA", "حول POFRA"),
            "media_error" to listOf("Medya açılamadı: bağlantıyı kontrol edin", "Media could not be opened: check the link", "No se pudo abrir el medio: comprueba el enlace", "تعذر فتح الوسائط: تحقق من الرابط"),
            "link_needed" to listOf("Lütfen bir medya bağlantısı girin", "Please enter a media URL", "Introduce un enlace multimedia", "يرجى إدخال رابط وسائط"),
            "invalid_url" to listOf("Geçerli bir internet bağlantısı girin", "Enter a valid internet URL", "Introduce una URL válida", "أدخل رابط إنترنت صالحًا"),
            "loading_list" to listOf("Liste yükleniyor…", "Loading playlist…", "Cargando lista…", "جارٍ تحميل القائمة…"),
            "opening_hls" to listOf("HLS yayını açılıyor…", "Opening HLS stream…", "Abriendo emisión HLS…", "جارٍ فتح بث HLS…"),
            "reading_playlist" to listOf("Oynatma listesi okunuyor…", "Reading playlist…", "Leyendo lista…", "جارٍ قراءة قائمة التشغيل…"),
            "file_read_error" to listOf("Dosya okunamadı", "Could not read file", "No se pudo leer el archivo", "تعذرت قراءة الملف"),
            "favorite_removed" to listOf("Favorilerden çıkarıldı", "Removed from favorites", "Eliminado de favoritos", "تمت الإزالة من المفضلة"),
            "favorite_added" to listOf("Favorilere eklendi", "Added to favorites", "Añadido a favoritos", "تمت الإضافة إلى المفضلة"),
            "saved_lists_title" to listOf("Kayıtlı Listeler", "Saved Playlists", "Listas guardadas", "قوائم التشغيل المحفوظة"),
            "no_saved_lists" to listOf("Henüz kayıtlı bir listeniz yok.", "You don't have any saved playlists yet.", "Aún no tienes listas guardadas.", "ليس لديك قوائم محفوظة بعد."),
            "save_current_list" to listOf("Mevcut Listeyi Kaydet", "Save Current Playlist", "Guardar lista actual", "حفظ القائمة الحالية"),
            "need_playlist_first" to listOf("Önce bir IPTV listesi yüklemelisiniz", "Load an IPTV playlist first", "Primero debes cargar una lista IPTV", "يجب تحميل قائمة IPTV أولاً"),
            "name_playlist" to listOf("Listeye isim ver", "Name your playlist", "Pon nombre a la lista", "أدخل اسمًا للقائمة"),
            "save_done" to listOf("Liste kaydedildi", "Playlist saved", "Lista guardada", "تم حفظ القائمة"),
            "apply" to listOf("Uygula", "Apply", "Aplicar", "تطبيق"),
            "clear" to listOf("Temizle", "Clear", "Borrar", "مسح"),
            "open" to listOf("Aç", "Open", "Abrir", "فتح"),
            "delete" to listOf("Sil", "Delete", "Eliminar", "حذف"),
            "cache_clear_failed" to listOf("Önbellek temizlenemedi", "Could not clear cache", "No se pudo borrar la caché", "تعذر مسح ذاكرة التخزين المؤقت"),
            "cache_clear_message" to listOf("Uygulamanın geçici dosyaları ve kanal logo önbelleği temizlenecek. Favorileriniz ve kayıtlı listeleriniz silinmez.", "The app's temporary files and channel-logo cache will be cleared. Your favorites and saved playlists will not be deleted.", "Se borrarán los archivos temporales y la caché de logotipos. No se eliminarán tus favoritos ni listas guardadas.", "سيتم مسح الملفات المؤقتة وذاكرة شعارات القنوات. لن تُحذف المفضلة أو القوائم المحفوظة."),
            "clear_history_message" to listOf("Son oynatılanlar listesini silmek istiyor musunuz?", "Do you want to clear the recently played list?", "¿Quieres borrar la lista de reproducciones recientes?", "هل تريد مسح قائمة التشغيل الأخيرة؟"),
            "cast_connect" to listOf("Chromecast", "Chromecast", "Chromecast", "Chromecast"),
            "pofra_connect" to listOf("POFRA Connect (QR / PIN)", "POFRA Connect (QR / PIN)", "POFRA Connect (QR / PIN)", "POFRA Connect (QR / PIN)"),
            "connect_title" to listOf("Cihaz bağlantısı", "Connect a device", "Conectar un dispositivo", "اتصال جهاز"),
            "connect_show_qr" to listOf("Bu cihazda QR kodu göster (Alıcı)", "Show QR code on this device (Receiver)", "Mostrar QR en este dispositivo (Receptor)", "عرض رمز QR على هذا الجهاز (مستقبل)"),
            "connect_scan_qr" to listOf("QR kodu tara ve bağlan (Gönderici)", "Scan QR code and connect (Sender)", "Escanear QR y conectar (Emisor)", "امسح رمز QR واتصل (مرسل)"),
            "connect_tv_title" to listOf("POFRA cihazı bağlantıya hazır", "POFRA device is ready to connect", "El dispositivo POFRA está listo para conectarse", "جهاز POFRA جاهز للاتصال"),
            "connect_scan" to listOf("Diğer cihazın kamerasıyla bu QR kodu tarayın. İki cihaz aynı Wi-Fi ağında olmalıdır. Kod 10 dakika geçerlidir.", "Scan this QR code with the other device. Both devices must be on the same Wi-Fi network. The code is valid for 10 minutes.", "Escanea este código QR con el otro dispositivo. Ambos deben estar en la misma red Wi-Fi. El código dura 10 minutos.", "امسح رمز QR هذا بالجهاز الآخر. يجب أن يكون الجهازان على شبكة Wi-Fi نفسها. الرمز صالح لمدة 10 دقائق."),
            "connect_scan_phone" to listOf("Bağlanacağınız cihazda gösterilen POFRA Connect QR kodunu tarayın.", "Scan the POFRA Connect QR code displayed on the device you want to connect to.", "Escanea el código QR de POFRA Connect del dispositivo al que deseas conectarte.", "امسح رمز POFRA Connect المعروض على الجهاز الذي تريد الاتصال به."),
            "connect_refresh" to listOf("QR kodunu yenile", "Refresh QR code", "Actualizar código QR", "تحديث رمز QR"),
            "connect_pin" to listOf("Güvenlik PIN'i", "Security PIN", "PIN de seguridad", "رمز PIN للأمان"),
            "connect_no_media" to listOf("Önce bu cihazda oynatılabilir bir internet yayını açın.", "Start an internet stream on this device first.", "Primero inicia una emisión de Internet en este dispositivo.", "ابدأ تشغيل بث إنترنت على هذا الجهاز أولاً."),
            "seek_back" to listOf("10 saniye geri sar", "Seek back 10 seconds", "Retroceder 10 segundos", "الرجوع 10 ثوانٍ"),
            "seek_forward" to listOf("10 saniye ileri sar", "Seek forward 10 seconds", "Avanzar 10 segundos", "التقديم 10 ثوانٍ"),
            "connect_sent" to listOf("Yayın POFRA cihazına gönderildi.", "Stream sent to the POFRA device.", "Emisión enviada al dispositivo POFRA.", "تم إرسال البث إلى جهاز POFRA."),
            "connect_failed" to listOf("Bağlantı kurulamadı. İki cihazın aynı Wi-Fi ağında olduğunu kontrol edin.", "Could not connect. Make sure both devices are on the same Wi-Fi network.", "No se pudo conectar. Comprueba que ambos dispositivos estén en la misma red Wi-Fi.", "تعذر الاتصال. تأكد من أن الجهازين على شبكة Wi-Fi نفسها."),
            "connect_invalid" to listOf("Geçersiz bağlantı QR kodu.", "Invalid connection QR code.", "Código QR de conexión no válido.", "رمز QR للاتصال غير صالح."),
            "cast_failed" to listOf("Chromecast bağlantısı başarısız oldu.", "Chromecast connection failed.", "Falló la conexión con Chromecast.", "فشل اتصال Chromecast."),
            "cast_disconnected" to listOf("Chromecast bağlantısı kesildi.", "Chromecast disconnected.", "Chromecast desconectado.", "تم قطع اتصال Chromecast."),
            "connect_web_title" to listOf("POFRA cihazına medya gönder", "Send media to POFRA device", "Enviar medios al dispositivo POFRA", "إرسال الوسائط إلى جهاز POFRA"),
            "website" to listOf("Web sitesi", "Website", "Sitio web", "الموقع الإلكتروني"),
            "github" to listOf("GitHub", "GitHub", "GitHub", "GitHub")
        )
        val index = when (language) { "en" -> 1; "es" -> 2; "ar" -> 3; else -> 0 }
        return translations[key]?.get(index) ?: key
    }

    private fun applyLocalizedUi() {
        fun text(id: Int, value: String) { findViewById<TextView>(id)?.text = value }
        fun hint(id: Int, value: String) { findViewById<EditText>(id)?.hint = value }
        text(R.id.mediaSectionTitle, words("media"))
        text(R.id.addPlaylistButton, words("add_playlist"))
        findViewById<ImageButton>(R.id.muteButton)?.contentDescription = words("mute")
        hint(R.id.mediaUrlInput, words("url_hint"))
        text(R.id.playButton, words("play"))
        text(R.id.selectMediaButton, words("select_file"))
        text(R.id.supportedFormatsText, words("formats"))
        text(R.id.savedPlaylistsButton, words("playlists"))
        text(R.id.nowPlayingSectionTitle, words("now_playing"))
        text(R.id.nowPlayingText, words("none_selected"))
        text(R.id.mediaListSectionTitle, words("media_list"))
        hint(R.id.searchInput, words("search"))
        text(R.id.favoritesSectionTitle, words("favorites"))
        text(R.id.favoritesEmptyText, words("no_favorites"))
        text(R.id.languageButton, when (activeLanguage()) { "en" -> "EN"; "es" -> "ES"; "ar" -> "AR"; else -> "TR" })
        findViewById<ImageButton>(R.id.connectButton)?.contentDescription = words("connect_title")
        findViewById<ImageButton>(R.id.rootRewButton)?.contentDescription = words("seek_back")
        findViewById<ImageButton>(R.id.rootFfwdButton)?.contentDescription = words("seek_forward")
        val rtl = activeLanguage() == "ar"
        val direction = if (rtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        window.decorView.layoutDirection = direction
        findViewById<View>(R.id.mainScroll).layoutDirection = direction
        findViewById<View>(R.id.mainContent).layoutDirection = direction
        findViewById<View>(R.id.headerLayout).layoutDirection = direction
    }

    /**
     * Age is selected once on first launch. The exact date is used only in memory
     * to calculate the age band; only "child" or "adult" is stored locally.
     */
    private fun continueAfterAgeSelection() {
        ageGroup = preferences.getString("age_group", null)
        if (ageGroup != "child" && ageGroup != "adult") {
            showAgeVerificationScreen()
            return
        }
        if (!isTelevisionDevice) {
            gatherConsentAndInitializeAds()
        }
    }

    private fun showAgeVerificationScreen() {
        val locale = when (activeLanguage()) {
            "en" -> Locale.ENGLISH
            "es" -> Locale("es")
            "ar" -> Locale("ar")
            else -> Locale("tr")
        }
        val today = Calendar.getInstance()
        val currentYear = today.get(Calendar.YEAR)
        val months = DateFormatSymbols.getInstance(locale).months.take(12)
            .map { it.replaceFirstChar { c -> c.titlecase(locale) } }
        val night = (resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        val bg = if (night) Color.rgb(28, 25, 35) else Color.rgb(248, 249, 252)
        val surface = if (night) Color.rgb(48, 43, 58) else Color.WHITE
        val textColor = if (night) Color.rgb(250, 248, 255) else Color.rgb(30, 27, 38)
        val mutedColor = if (night) Color.rgb(205, 198, 216) else Color.rgb(83, 78, 94)
        val accent = if (night) Color.rgb(190, 150, 255) else Color.rgb(103, 57, 183)
        val accentText = if (night) Color.rgb(30, 20, 45) else Color.WHITE
        val stroke = if (night) Color.rgb(105, 88, 128) else Color.rgb(205, 198, 218)

        fun rounded(color: Int, border: Int = stroke): GradientDrawable =
            GradientDrawable().apply {
                setColor(color)
                cornerRadius = dp(12).toFloat()
                setStroke(dp(1), border)
            }

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(if (isTelevisionDevice) 36 else 22), dp(22),
                dp(if (isTelevisionDevice) 36 else 22), dp(18))
            background = rounded(bg, bg)
            layoutDirection = if (activeLanguage() == "ar") View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.pofra_mark)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "POFRA"
        }
        panel.addView(logo, LinearLayout.LayoutParams(dp(if (isTelevisionDevice) 76 else 58),
            dp(if (isTelevisionDevice) 76 else 58)).apply { bottomMargin = dp(8) })

        val title = TextView(this).apply {
            text = words("age_title")
            textSize = if (isTelevisionDevice) 25f else 21f
            setTextColor(textColor)
            gravity = Gravity.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        panel.addView(title, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(8) })
        val subtitle = TextView(this).apply {
            text = words("age_prompt")
            textSize = if (isTelevisionDevice) 17f else 14f
            setTextColor(mutedColor)
            gravity = Gravity.CENTER
        }
        panel.addView(subtitle, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(14) })

        // The scroll selector occupies the full row. Manual entry is revealed only
        // when the compact keyboard icon is activated.
        val modeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(surface, stroke)
            setPadding(dp(12), dp(2), dp(6), dp(2))
        }
        val scrollModeLabel = TextView(this).apply {
            text = words("age_scroll_mode")
            textSize = if (isTelevisionDevice) 17f else 14f
            setTextColor(textColor)
            gravity = Gravity.CENTER_VERTICAL
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            isFocusable = false
        }
        modeRow.addView(scrollModeLabel, LinearLayout.LayoutParams(0,
            dp(if (isTelevisionDevice) 54 else 44), 1f))
        val keyboardModeButton = ImageButton(this).apply {
            id = View.generateViewId()
            setImageResource(R.drawable.ic_keyboard)
            contentDescription = words("age_manual_mode")
            setColorFilter(textColor)
            background = rounded(surface, stroke)
            setPadding(dp(10), dp(10), dp(10), dp(10))
            scaleType = ImageView.ScaleType.FIT_CENTER
            isFocusable = true
            isFocusableInTouchMode = true
            if (isTelevisionDevice) foreground = getDrawable(R.drawable.tv_focus_ring)
        }
        modeRow.addView(keyboardModeButton, LinearLayout.LayoutParams(
            dp(if (isTelevisionDevice) 54 else 44), dp(if (isTelevisionDevice) 48 else 40)
        ))
        panel.addView(modeRow, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(12) })

        val pickerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            weightSum = 3f
        }
        fun makePicker(labelText: String, values: Array<String>, description: String): NumberPicker {
            val column = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = rounded(surface)
                setPadding(dp(3), dp(5), dp(3), dp(5))
            }
            val label = TextView(this).apply {
                text = labelText
                textSize = if (isTelevisionDevice) 15f else 12f
                setTextColor(mutedColor)
                gravity = Gravity.CENTER
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            }
            column.addView(label, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(3) })
            val picker = NumberPicker(this).apply {
                id = View.generateViewId()
                minValue = 0
                maxValue = values.size - 1
                displayedValues = values
                value = 0
                wrapSelectorWheel = false
                descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
                contentDescription = description
                isFocusable = true
                isFocusableInTouchMode = true
                setOnValueChangedListener { _, _, _ -> }
                setBackgroundColor(Color.TRANSPARENT)
                setOnFocusChangeListener { _, hasFocus ->
                    column.background = rounded(surface, if (hasFocus) accent else stroke)
                }
            }
            for (i in 0 until picker.childCount) {
                (picker.getChildAt(i) as? EditText)?.apply {
                    setTextColor(textColor)
                    textSize = if (isTelevisionDevice) 23f else 19f
                    gravity = Gravity.CENTER
                    isFocusable = false
                    isCursorVisible = false
                }
            }
            column.addView(picker, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(if (isTelevisionDevice) 164 else 132)
            ))
            pickerRow.addView(column, LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(3); marginEnd = dp(3)
            })
            return picker
        }

        val dayValues = arrayOf("--") + (1..31).map { it.toString() }
        val monthValues = arrayOf("--") + months.toTypedArray()
        // Plain strings deliberately avoid locale thousands separators (e.g. 1.911).
        val yearValues = arrayOf("--") + (1900..currentYear).map { it.toString() }
        val dayPicker = makePicker(words("age_day"), dayValues, words("age_day"))
        val monthPicker = makePicker(words("age_month"), monthValues, words("age_month"))
        val yearPicker = makePicker(words("age_year"), yearValues, words("age_year"))
        panel.addView(pickerRow, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(10) })

        val manualRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            visibility = View.GONE
        }
        fun manualField(labelText: String, hint: String, maxLength: Int): EditText {
            val column = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = rounded(surface)
                setPadding(dp(5), dp(6), dp(5), dp(6))
            }
            column.addView(TextView(this).apply {
                text = labelText
                textSize = if (isTelevisionDevice) 14f else 11f
                setTextColor(mutedColor)
                gravity = Gravity.CENTER
            })
            val edit = EditText(this).apply {
                id = View.generateViewId()
                this.hint = hint
                inputType = android.text.InputType.TYPE_CLASS_NUMBER
                setSingleLine(true)
                textSize = if (isTelevisionDevice) 22f else 18f
                setTextColor(textColor)
                setHintTextColor(mutedColor)
                gravity = Gravity.CENTER
                filters = arrayOf(android.text.InputFilter.LengthFilter(maxLength))
                isFocusable = true
                isFocusableInTouchMode = true
                background = null
                setPadding(dp(2), dp(4), dp(2), dp(4))
            }
            edit.setOnFocusChangeListener { _, hasFocus ->
                column.background = rounded(surface, if (hasFocus) accent else stroke)
            }
            column.addView(edit, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(if (isTelevisionDevice) 58 else 48)
            ))
            manualRow.addView(column, LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(3); marginEnd = dp(3)
            })
            return edit
        }
        val manualDay = manualField(words("age_day"), "DD", 2)
        val manualMonth = manualField(words("age_month"), "MM", 2)
        val manualYear = manualField(words("age_year"), "YYYY", 4)
        panel.addView(manualRow, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(10) })

        var manualMode = false
        fun setMode(manual: Boolean) {
            manualMode = manual
            pickerRow.visibility = if (manual) View.GONE else View.VISIBLE
            manualRow.visibility = if (manual) View.VISIBLE else View.GONE
            keyboardModeButton.contentDescription = if (manual) words("age_scroll_mode") else words("age_manual_mode")
            keyboardModeButton.background = rounded(
                if (manual) accent else surface,
                if (manual) accent else stroke
            )
            keyboardModeButton.setColorFilter(if (manual) accentText else textColor)
            if (manual) manualDay.requestFocus() else dayPicker.requestFocus()
        }
        keyboardModeButton.setOnFocusChangeListener { view, hasFocus ->
            view.background = rounded(
                if (manualMode) accent else surface,
                if (hasFocus) accent else if (manualMode) accent else stroke
            )
            view.scaleX = if (hasFocus && isTelevisionDevice) 1.06f else 1f
            view.scaleY = if (hasFocus && isTelevisionDevice) 1.06f else 1f
        }
        keyboardModeButton.setOnClickListener { setMode(!manualMode) }

        val privacyNote = TextView(this).apply {
            text = words("age_privacy_note")
            textSize = if (isTelevisionDevice) 13f else 11f
            setTextColor(mutedColor)
            gravity = Gravity.CENTER
        }
        panel.addView(privacyNote, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(14) })

        val continueButton = Button(this).apply {
            id = View.generateViewId()
            text = words("continue")
            isAllCaps = false
            textSize = if (isTelevisionDevice) 18f else 16f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(accentText)
            minHeight = dp(if (isTelevisionDevice) 60 else 52)
            minWidth = dp(if (isTelevisionDevice) 260 else 180)
            setPadding(dp(24), dp(10), dp(24), dp(10))
            background = rounded(accent, accent)
            isFocusable = true
            isFocusableInTouchMode = true
            elevation = dp(2).toFloat()
        }
        panel.addView(continueButton, LinearLayout.LayoutParams(
            if (isTelevisionDevice) dp(280) else ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.CENTER
            topMargin = dp(2)
        })

        val dialog = AlertDialog.Builder(this)
            .setView(panel)
            .create()
        dialog.setCancelable(false)
        dialog.setCanceledOnTouchOutside(false)
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
            val width = if (isTelevisionDevice) {
                dp(700).coerceAtMost(resources.displayMetrics.widthPixels - dp(64))
            } else {
                (resources.displayMetrics.widthPixels - dp(32)).coerceAtLeast(dp(280))
            }
            dialog.window?.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT)
            continueButton.setOnFocusChangeListener { view, hasFocus ->
                view.background = rounded(accent, if (hasFocus) textColor else accent)
                view.scaleX = if (hasFocus && isTelevisionDevice) 1.04f else 1f
                view.scaleY = if (hasFocus && isTelevisionDevice) 1.04f else 1f
            }

            // NumberPicker uses DPAD_UP/DOWN to change its value. Keep that behavior,
            // but provide an explicit horizontal route from the final date column
            // to Continue, plus OK/Enter as a quick focus-to-confirm action.
            if (isTelevisionDevice) {
                val agePickers = listOf(dayPicker, monthPicker, yearPicker)
                agePickers.forEachIndexed { index, picker ->
                    picker.nextFocusRightId = if (index < agePickers.lastIndex) {
                        agePickers[index + 1].id
                    } else {
                        continueButton.id
                    }
                    picker.nextFocusLeftId = if (index > 0) {
                        agePickers[index - 1].id
                    } else {
                        keyboardModeButton.id
                    }
                    picker.setOnKeyListener { _, keyCode, event ->
                        if (event.action != KeyEvent.ACTION_DOWN) {
                            false
                        } else {
                            when (keyCode) {
                                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                    if (index < agePickers.lastIndex) agePickers[index + 1].requestFocus()
                                    else continueButton.requestFocus()
                                    true
                                }
                                KeyEvent.KEYCODE_DPAD_LEFT -> {
                                    if (index > 0) agePickers[index - 1].requestFocus()
                                    else keyboardModeButton.requestFocus()
                                    true
                                }
                                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
                                KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                    continueButton.requestFocus()
                                    true
                                }
                                else -> false
                            }
                        }
                    }
                }
                continueButton.nextFocusUpId = yearPicker.id
                continueButton.nextFocusLeftId = yearPicker.id
                keyboardModeButton.nextFocusDownId = dayPicker.id

                val manualFields = listOf(manualDay, manualMonth, manualYear)
                manualFields.forEachIndexed { index, field ->
                    field.nextFocusRightId = if (index < manualFields.lastIndex) {
                        manualFields[index + 1].id
                    } else {
                        continueButton.id
                    }
                    field.nextFocusDownId = if (index == manualFields.lastIndex) {
                        continueButton.id
                    } else {
                        View.NO_ID
                    }
                    field.setOnKeyListener { _, keyCode, event ->
                        if (event.action != KeyEvent.ACTION_DOWN) {
                            false
                        } else {
                            when (keyCode) {
                                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                    if (index < manualFields.lastIndex) manualFields[index + 1].requestFocus()
                                    else continueButton.requestFocus()
                                    true
                                }
                                else -> false
                            }
                        }
                    }
                }
                continueButton.nextFocusUpId = manualYear.id
            }

            continueButton.setOnClickListener {
                    val day: Int
                    val month: Int
                    val year: Int
                    if (manualMode) {
                        day = manualDay.text.toString().toIntOrNull() ?: 0
                        month = manualMonth.text.toString().toIntOrNull() ?: 0
                        year = manualYear.text.toString().toIntOrNull() ?: 0
                    } else {
                        day = dayPicker.value
                        month = monthPicker.value
                        year = if (yearPicker.value == 0) 0 else 1899 + yearPicker.value
                    }
                    if (day !in 1..31 || month !in 1..12 || year !in 1900..currentYear) {
                        Toast.makeText(this@MainActivity, words("age_invalid"), Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }
                    val entered = GregorianCalendar().apply {
                        isLenient = false
                        clear()
                        set(Calendar.YEAR, year)
                        set(Calendar.MONTH, month - 1)
                        set(Calendar.DAY_OF_MONTH, day)
                    }
                    val validDate = try {
                        entered.timeInMillis
                        true
                    } catch (_: IllegalArgumentException) { false }
                    if (!validDate || entered.after(today)) {
                        Toast.makeText(this@MainActivity, words("age_invalid"), Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }
                    var years = currentYear - year
                    val currentMonth = today.get(Calendar.MONTH) + 1
                    val currentDay = today.get(Calendar.DAY_OF_MONTH)
                    if (currentMonth < month || (currentMonth == month && currentDay < day)) years--
                    if (years < 0) {
                        Toast.makeText(this@MainActivity, words("age_invalid"), Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }
                    // The full date is used only in memory; only the age band is persisted.
                    val selectedGroup = if (years < 18) "child" else "adult"
                    preferences.edit().putString("age_group", selectedGroup).apply()
                    ageGroup = selectedGroup
                    dialog.dismiss()
                    if (!isTelevisionDevice) gatherConsentAndInitializeAds()
            }
            if (isTelevisionDevice) {
                dayPicker.requestFocus()
            } else {
                dayPicker.requestFocus()
            }
        }
        dialog.show()
    }

    /**
     * Refresh UMP consent information after the age category is known.
     * Under-18 users are conservatively tagged as under the age of consent so
     * UMP does not request consent directly from the child. Adult users follow
     * the standard regional UMP flow.
     */
    private fun gatherConsentAndInitializeAds() {
        if (isTelevisionDevice) return
        val isChild = ageGroup == "child"
        consentInformation = UserMessagingPlatform.getConsentInformation(this)
        val requestParameters = ConsentRequestParameters.Builder()
            .setTagForUnderAgeOfConsent(isChild)
            .build()

        consentInformation.requestConsentInfoUpdate(
            this,
            requestParameters,
            {
                updatePrivacyOptionsRequirement()
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(this) { formError ->
                    if (formError != null) {
                        Log.w("POFRA_PRIVACY", "Consent form: ${formError.message}")
                    }
                    updatePrivacyOptionsRequirement()
                    if (consentInformation.canRequestAds()) {
                        initializeAds()
                    }
                }
                if (consentInformation.canRequestAds()) {
                    initializeAds()
                }
            },
            { requestError ->
                Log.w("POFRA_PRIVACY", "Consent info update failed: ${requestError.message}")
                updatePrivacyOptionsRequirement()
                if (consentInformation.canRequestAds()) {
                    initializeAds()
                }
            }
        )
    }

    private fun updatePrivacyOptionsRequirement() {
        if (!::consentInformation.isInitialized) return
        privacyOptionsRequired =
            consentInformation.privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
    }

    private fun showPrivacyOptionsForm() {
        if (!::consentInformation.isInitialized || !privacyOptionsRequired) return
        UserMessagingPlatform.showPrivacyOptionsForm(this) { formError ->
            if (formError != null) {
                Log.w("POFRA_PRIVACY", "Privacy options form: ${formError.message}")
            }
            updatePrivacyOptionsRequirement()
            if (consentInformation.canRequestAds()) {
                initializeAds()
            }
        }
    }

    private fun initializeAds() {
        if (isTelevisionDevice) return
        if (adsInitializationStarted || !::consentInformation.isInitialized ||
            !consentInformation.canRequestAds() || ageGroup == null
        ) return

        adsInitializationStarted = true
        Thread {
            try {
                val isChild = ageGroup == "child"
                val requestConfiguration = RequestConfiguration.Builder()
                    .setAgeRestrictedTreatment(
                        if (isChild) AgeRestrictedTreatment.CHILD
                        else AgeRestrictedTreatment.UNSPECIFIED
                    )
                    .setMaxAdContentRating(
                        if (isChild) RequestConfiguration.MAX_AD_CONTENT_RATING_G
                        else RequestConfiguration.MAX_AD_CONTENT_RATING_T
                    )
                    .build()
                MobileAds.setRequestConfiguration(requestConfiguration)
                MobileAds.initialize(this) {
                    runOnUiThread {
                        adsInitialized = true
                        loadHomeBanner()
                        loadPlayerAreaBanner()
                    }
                }
            } catch (error: Exception) {
                adsInitializationStarted = false
                Log.e("POFRA_ADS", "Google Mobile Ads initialization failed", error)
            }
        }.start()
    }

    private fun loadHomeBanner() {
        if (isTelevisionDevice || !adsInitialized) return
        val container = findViewById<FrameLayout>(R.id.adContainer) ?: return

        bannerAdView?.destroy()
        container.removeAllViews()

        val adUnit = if (USE_TEST_ADS) TEST_BANNER_AD_UNIT_ID else BANNER_AD_UNIT_ID
        val adView = AdView(this)
        bannerAdView = adView
        adView.setAdSize(AdSize.BANNER)
        adView.adUnitId = adUnit
        adView.adListener = object : AdListener() {
            override fun onAdLoaded() {
                Log.d("POFRA_ADS", "Home banner loaded")
            }

            override fun onAdFailedToLoad(adError: LoadAdError) {
                Log.w("POFRA_ADS", "Home banner failed: $adError")
                runOnUiThread {
                    if (!isFinishing && !isDestroyed && bannerAdView === adView) {
                        container.removeAllViews()
                        bannerAdView = null
                        adView.destroy()
                    }
                }
            }
        }
        container.addView(
            adView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        )
        adView.loadAd(AdRequest.Builder().build())
    }

    /**
     * Additional home banner shown directly below playback controls and above
     * the Media / IPTV section. The TV layout keeps this placement hidden.
     * Test ad units remain active while USE_TEST_ADS is true.
     */
    private fun loadPlayerAreaBanner() {
        if (isTelevisionDevice || !adsInitialized) return
        val container = findViewById<FrameLayout>(R.id.playerAreaBannerContainer) ?: return

        playerAreaBannerAdView?.destroy()
        container.removeAllViews()
        container.visibility = View.GONE

        val adUnit = if (USE_TEST_ADS) TEST_BANNER_AD_UNIT_ID else PLAYER_AREA_BANNER_AD_UNIT_ID
        val adView = AdView(this)
        playerAreaBannerAdView = adView
        adView.setAdSize(AdSize.BANNER)
        adView.adUnitId = adUnit
        adView.adListener = object : AdListener() {
            override fun onAdLoaded() {
                if (!isFinishing && !isDestroyed && playerAreaBannerAdView === adView) {
                    container.visibility = View.VISIBLE
                    Log.d("POFRA_ADS", "Player-area banner loaded")
                }
            }

            override fun onAdFailedToLoad(adError: LoadAdError) {
                Log.w("POFRA_ADS", "Player-area banner failed: $adError")
                runOnUiThread {
                    if (!isFinishing && !isDestroyed && playerAreaBannerAdView === adView) {
                        container.removeAllViews()
                        container.visibility = View.GONE
                        playerAreaBannerAdView = null
                        adView.destroy()
                    }
                }
            }
        }
        container.addView(
            adView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        )
        adView.loadAd(AdRequest.Builder().build())
    }

    private val documentPicker =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->

            if (uri != null) {

                try {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {
                }

                openSelectedDocument(uri)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        applyLocalizedUi()
        initializeCast()

        volumeControlStream = AudioManager.STREAM_MUSIC

        playerView = findViewById(R.id.playerView)
        mainContent = findViewById(R.id.mainContent)
        mediaUrlInput = findViewById(R.id.mediaUrlInput)
        nowPlayingText = findViewById(R.id.nowPlayingText)
        mediaListView = findViewById(R.id.mediaListView)
        favoritesListView = findViewById(R.id.favoritesListView)
        favoritesEmptyText = findViewById(R.id.favoritesEmptyText)
        searchInput = findViewById(R.id.searchInput)

        originalPlayerParams = LinearLayout.LayoutParams(
            playerView.layoutParams as LinearLayout.LayoutParams
        )

        originalContentHeight = mainContent.layoutParams.height

        originalContentPadding = intArrayOf(
            mainContent.paddingLeft,
            mainContent.paddingTop,
            mainContent.paddingRight,
            mainContent.paddingBottom
        )

        originalSystemUiVisibility =
            window.decorView.systemUiVisibility

        originalOrientation = requestedOrientation
        fullscreenResizeMode = preferences.getInt(
            "video_resize_mode",
            AspectRatioFrameLayout.RESIZE_MODE_FIT
        )

        initializePlayer()
        initializeLists()
        setupControls()
        setupBackButton()
        loadStoredData()
        applySavedSettings()
        applySavedTextSize()

        if (isTelevisionDevice) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            originalOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            Log.i("POFRA_TV", "Android TV mode: mobile AdMob placements are disabled")
        }
        // The age screen is shared by mobile and Android TV. Existing users see it
        // once after this update; later launches use the locally stored age category.
        continueAfterAgeSelection()
    }

    // ------------------------------------------------
    // PLAYER
    // ------------------------------------------------

    private fun initializePlayer() {

        player = ExoPlayer.Builder(this).build()

        playerView.player = player

        // PlayerView üzerindeki dahili kontroller kapalı.
        playerView.useController = false

        playerView.setResizeMode(fullscreenResizeMode)

        player?.addListener(object : Player.Listener {

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                updatePlaybackButtons()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                updatePlaybackButtons()
            }

            override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
                updatePlaybackButtons()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                updatePlaybackButtons()
                castContext?.sessionManager?.currentCastSession?.let { session ->
                    castCurrentMedia(session)
                }
            }

            override fun onPlayerError(error: PlaybackException) {

                // Keep diagnostics useful without recording source URLs or headers.
                Log.e("POFRA", "Playback error: ${error.errorCodeName}")

                val causeText =
                    generateSequence(error as Throwable?) {
                        it.cause
                    }.take(5).joinToString("\n") {
                        "${it.javaClass.simpleName}: ${it.message ?: "Ayrıntı yok"}"
                    }

                runOnUiThread {

                    AlertDialog.Builder(this@MainActivity)
                        .setTitle(words("playback_error"))
                        .setMessage(
                            "Oynatma başarısız.\n" +
                                    "Hata: ${error.errorCodeName}\n\n$causeText"
                        )
                        .setPositiveButton(words("ok"), null)
                        .show()
                }
            }
        })
    }

    private fun playEntry(entry: MediaEntry) {
        try {
            val uri = Uri.parse(entry.url)
            val builder = MediaItem.Builder().setUri(uri)
            mediaMimeTypeFor(uri, entry.title)?.let { builder.setMimeType(it) }

            player?.apply {
                setMediaItem(builder.build())
                prepare()
                playWhenReady = true
                play()
            }

            nowPlayingText.text = entry.title
            addToHistory(entry)
            updatePlaybackButtons()
        } catch (e: Exception) {
            // Playback exceptions can include the full media URL.
            Log.e("POFRA", "Medya başlatılamadı")
            showMessage(words("media_error"))
        }
    }

    /**
     * MIME hints help Media3 select the correct playlist/container path when a URL
     * has a recognizable extension. The actual codec still has to be supported
     * by the device's decoder.
     */
    private fun mediaMimeTypeFor(uri: Uri, displayName: String? = null): String? {
        val lastSegment = uri.lastPathSegment.orEmpty()
        val path = (if (lastSegment.contains('.')) lastSegment else displayName ?: uri.path ?: "")
            .substringBefore('?')
            .lowercase()
        return when {
            path.endsWith(".m3u8") -> MimeTypes.APPLICATION_M3U8
            path.endsWith(".ts") || path.endsWith(".m2ts") -> "video/mp2t"
            path.endsWith(".mpg") || path.endsWith(".mpeg") ||
                path.endsWith(".mpe") || path.endsWith(".vob") -> "video/mp2p"
            path.endsWith(".mp4") || path.endsWith(".m4v") ||
                path.endsWith(".mpeg4") -> MimeTypes.VIDEO_MP4
            path.endsWith(".mov") -> "video/quicktime"
            path.endsWith(".mkv") -> "video/x-matroska"
            path.endsWith(".avi") -> "video/x-msvideo"
            path.endsWith(".flv") -> "video/x-flv"
            else -> null
        }
    }

    private fun channelEntryForFocusedView(focused: View?): MediaEntry? {
        var current = focused
        while (current != null) {
            val parent = current.parent
            if (parent === mediaListView) {
                val position = mediaListView.getPositionForView(current)
                return displayedEntries.getOrNull(position)
            }
            if (parent === favoritesListView) {
                val position = favoritesListView.getPositionForView(current)
                return favorites.getOrNull(position)
            }
            current = parent as? View
        }
        return null
    }

    // ------------------------------------------------
    // CHANNEL ADAPTER
    // ------------------------------------------------

    private inner class ChannelAdapter(
        private val entries: MutableList<MediaEntry>
    ) : BaseAdapter() {

        override fun getCount(): Int = entries.size

        override fun getItem(position: Int): MediaEntry =
            entries[position]

        override fun getItemId(position: Int): Long =
            position.toLong()

        override fun getView(
            position: Int,
            convertView: View?,
            parent: ViewGroup
        ): View {

            val view = convertView ?: LayoutInflater.from(this@MainActivity)
                .inflate(R.layout.item_channel, parent, false)

            val logo = view.findViewById<ImageView>(R.id.channelLogo)

            val title = view.findViewById<TextView>(R.id.channelTitle)

            val favoriteButton =
                view.findViewById<TextView>(R.id.favoriteButton)

            val entry = getItem(position)

            title.text = entry.title

            title.textSize =
                preferences.getFloat("text_size", if (isTelevisionDevice) 19f else 14f)

            logo.tag = entry.logoUrl

            val cachedBitmap = logoCache[entry.logoUrl]

            if (entry.logoUrl.isNotBlank() && cachedBitmap != null) {

                logo.setImageBitmap(cachedBitmap)
                logo.clearColorFilter()

            } else {

                logo.setImageResource(
                    android.R.drawable.ic_menu_gallery
                )

                logo.setColorFilter(
                    Color.parseColor("#A879E0")
                )

                if (entry.logoUrl.isNotBlank()) {
                    loadChannelLogo(entry.logoUrl)
                }
            }

            val isFavorite =
                favorites.any { it.url == entry.url }

            favoriteButton.text =
                if (isFavorite) "★" else "☆"

            favoriteButton.setTextColor(
                if (isFavorite) {
                    Color.parseColor("#FFD54F")
                } else {
                    Color.parseColor("#B9AFC8")
                }
            )

            favoriteButton.contentDescription =
                if (isFavorite) {
                    "Favorilerden çıkar"
                } else {
                    "Favorilere ekle"
                }

            favoriteButton.isClickable = true
            favoriteButton.isFocusable = true
            favoriteButton.setOnFocusChangeListener { focusedView, hasFocus ->
                if (hasFocus) focusedView.post { ensureMainPageShows(focusedView) }
            }
            favoriteButton.setOnClickListener {
                toggleFavorite(entry)
                // Keep D-pad focus on the star after the adapter refreshes.
                favoriteButton.post { favoriteButton.requestFocus() }
            }
            favoriteButton.setOnKeyListener { _, keyCode, event ->
                if (event.action == KeyEvent.ACTION_UP && keyCode in listOf(
                        KeyEvent.KEYCODE_DPAD_CENTER,
                        KeyEvent.KEYCODE_ENTER,
                        KeyEvent.KEYCODE_NUMPAD_ENTER,
                        KeyEvent.KEYCODE_SPACE
                    )) {
                    favoriteButton.performClick()
                    true
                } else {
                    false
                }
            }

            view.isClickable = true
            view.isFocusable = true
            view.setOnFocusChangeListener { focusedView, hasFocus ->
                if (hasFocus) focusedView.post { ensureMainPageShows(focusedView) }
            }
            view.setOnClickListener {
                playEntry(entry)
            }

            return view
        }
    }

    private fun loadChannelLogo(address: String) {

        if (logoCache.containsKey(address)) return

        if (!loadingLogos.add(address)) return

        executor.execute {

            var connection: HttpURLConnection? = null

            try {

                connection =
                    URL(address).openConnection() as HttpURLConnection

                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                connection.setRequestProperty(
                    "User-Agent",
                    "POFRA/1.0"
                )

                connection.connect()

                if (connection.responseCode in 200..299) {

                    val bitmap = connection.inputStream.use {
                        BitmapFactory.decodeStream(it)
                    }

                    if (bitmap != null) {
                        logoCache[address] = bitmap
                    }
                }

            } catch (e: Exception) {

                // Playlist/logo URLs may contain usernames, passwords or tokens.
                // Never write the URL or exception details to logcat.
                Log.w("POFRA", "Logo request failed")

            } finally {

                connection?.disconnect()

                loadingLogos.remove(address)
            }

            runOnUiThread {

                if (::mediaAdapter.isInitialized) {
                    mediaAdapter.notifyDataSetChanged()
                }

                if (::favoritesAdapter.isInitialized) {
                    favoritesAdapter.notifyDataSetChanged()
                }
            }
        }
    }

    // ------------------------------------------------
    // LISTS
    // ------------------------------------------------

    private fun initializeLists() {

        mediaAdapter = ChannelAdapter(displayedEntries)

        favoritesAdapter = ChannelAdapter(favorites)

        mediaListView.adapter = mediaAdapter

        favoritesListView.adapter = favoritesAdapter

        // Each list is capped at five visible rows. Additional rows scroll inside
        // the ListView; the outer ScrollView reveals the Favorites section below.
        mediaListView.isNestedScrollingEnabled = true
        favoritesListView.isNestedScrollingEnabled = true
        mediaListView.isVerticalScrollBarEnabled = true
        favoritesListView.isVerticalScrollBarEnabled = true
        mediaListView.overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
        favoritesListView.overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS

        // Let each five-row ListView handle vertical swipes itself instead of the
        // surrounding ScrollView stealing the gesture. The page remains scrollable
        // when the user starts a gesture outside either list.
        val keepListSwipeInside = View.OnTouchListener { list, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> list.parent?.requestDisallowInterceptTouchEvent(true)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                    list.parent?.requestDisallowInterceptTouchEvent(false)
            }
            false
        }
        mediaListView.setOnTouchListener(keepListSwipeInside)
        favoritesListView.setOnTouchListener(keepListSwipeInside)

        mediaListView.isFocusable = isTelevisionDevice
        favoritesListView.isFocusable = isTelevisionDevice
        // List rows contain their own star button. Allow child focus so TV remotes
        // can reach and activate it instead of the ListView swallowing D-pad focus.
        mediaListView.itemsCanFocus = true
        favoritesListView.itemsCanFocus = true
        mediaListView.descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
        favoritesListView.descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
        favoritesListView.emptyView = favoritesEmptyText
        favoritesEmptyText.text = words("no_favorites")
        favoritesEmptyText.isFocusable = isTelevisionDevice
        favoritesEmptyText.setOnFocusChangeListener { focusedView, hasFocus ->
            if (hasFocus) focusedView.post { ensureMainPageShows(focusedView) }
        }

        mediaListView.setOnItemClickListener { _, _, position, _ ->

            if (position in displayedEntries.indices) {
                playEntry(displayedEntries[position])
            }
        }

        favoritesListView.setOnItemClickListener { _, _, position, _ ->

            if (position in favorites.indices) {
                playEntry(favorites[position])
            }
        }

        searchInput.addTextChangedListener(
            object : android.text.TextWatcher {

                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int
                ) {
                }

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int
                ) {
                    filterMedia(s.toString())
                }

                override fun afterTextChanged(
                    s: android.text.Editable?
                ) {
                }
            }
        )
    }

    private fun updateListHeight(
        listView: ListView,
        count: Int
    ) {
        val params = listView.layoutParams
        val rowHeight = dp(if (isTelevisionDevice) 84 else 64)
        // Bound the list height so it becomes a real independently scrollable panel.
        // A nested ListView with wrap_content inside the page ScrollView otherwise
        // expands to all rows and appears not to scroll.
        val visibleRows = count.coerceIn(1, 5)
        val divider = if (visibleRows > 1) listView.dividerHeight * (visibleRows - 1) else 0
        params.height = rowHeight * visibleRows + divider
        listView.layoutParams = params
        listView.isVerticalScrollBarEnabled = count > visibleRows
        listView.isNestedScrollingEnabled = true
    }

    private fun ensureMainPageShows(view: View) {
        val scroll = findViewById<ScrollView>(R.id.mainScroll) ?: return

        // Adapter rows can be recycled/detached while focus callbacks are queued.
        // Only convert coordinates for a view that is still attached below this ScrollView.
        if (!view.isAttachedToWindow || !scroll.isAttachedToWindow) return
        var ancestor: View? = view
        while (ancestor != null && ancestor !== scroll) {
            ancestor = ancestor.parent as? View
        }
        if (ancestor !== scroll) return

        val rect = Rect()
        view.getDrawingRect(rect)
        try {
            scroll.offsetDescendantRectToMyCoords(view, rect)
        } catch (_: IllegalArgumentException) {
            // The hierarchy may have changed between a queued focus callback and execution.
            return
        }

        val visibleTop = scroll.scrollY
        val visibleBottom = visibleTop + scroll.height
        when {
            rect.bottom > visibleBottom -> scroll.smoothScrollTo(0, rect.bottom - scroll.height + dp(24))
            rect.top < visibleTop -> scroll.smoothScrollTo(0, (rect.top - dp(24)).coerceAtLeast(0))
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    // ------------------------------------------------
    // PLAYER CONTROLS
    // ------------------------------------------------

    private fun setupControls() {

        val playButton =
            findViewById<Button>(R.id.playButton)

        val selectMediaButton =
            findViewById<Button>(R.id.selectMediaButton)

        val savedPlaylistsButton =
            findViewById<Button>(R.id.savedPlaylistsButton)

        val addPlaylistButton = findViewById<Button>(R.id.addPlaylistButton)

        // Kontroller artık PlayerView içinde değil,
        // activity_main.xml içerisinde ayrı bir panelde.

        val rootPlayButton =
            findViewById<ImageButton>(R.id.rootPlayButton)

        val rootPauseButton =
            findViewById<ImageButton>(R.id.rootPauseButton)

        val rootRewButton =
            findViewById<ImageButton>(R.id.rootRewButton)

        val rootFfwdButton =
            findViewById<ImageButton>(R.id.rootFfwdButton)

        val muteButton =
            findViewById<ImageButton>(R.id.muteButton)

        val fullscreenButton =
            findViewById<ImageButton>(R.id.fullscreenButton)

        val volumeSeekBar =
            findViewById<SeekBar>(R.id.volumeSeekBar)

        // PLAY

        rootPlayButton.setOnClickListener {

            player?.play()

            updatePlaybackButtons()
        }

        // PAUSE

        rootPauseButton.setOnClickListener {

            player?.pause()

            updatePlaybackButtons()
        }

        // Keep the seek direction explicit: rewind is negative, forward is positive.
        rootRewButton.setOnClickListener { seekBy(-10_000L) }
        rootFfwdButton.setOnClickListener { seekBy(10_000L) }

        updatePlaybackButtons()

        // VOLUME

        volumeSeekBar.max = 100

        volumeSeekBar.progress = 100

        volumeSeekBar.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {

                override fun onProgressChanged(
                    seekBar: SeekBar?,
                    progress: Int,
                    fromUser: Boolean
                ) {

                    if (!fromUser) return

                    val volume = progress / 100f

                    player?.volume = volume

                    if (volume > 0f) {

                        lastVolume = volume

                        isMuted = false

                    } else {

                        isMuted = true
                    }

                    updateMuteButton(muteButton)
                }

                override fun onStartTrackingTouch(
                    seekBar: SeekBar?
                ) {
                }

                override fun onStopTrackingTouch(
                    seekBar: SeekBar?
                ) {
                }
            }
        )

        // MUTE

        muteButton.setOnClickListener {

            if (isMuted) {

                isMuted = false

                player?.volume =
                    lastVolume.coerceIn(0.01f, 1f)

                volumeSeekBar.progress =
                    (lastVolume * 100).toInt()

            } else {

                val currentVolume =
                    player?.volume ?: 1f

                if (currentVolume > 0f) {
                    lastVolume = currentVolume
                }

                isMuted = true

                player?.volume = 0f

                volumeSeekBar.progress = 0
            }

            updateMuteButton(muteButton)
        }

        updateMuteButton(muteButton)

        // FULLSCREEN BUTTON

        fullscreenButton.setOnClickListener {

            if (isFullscreen) {
                exitFullscreen()
            } else {
                enterFullscreen()
            }
        }

        // DOUBLE TAP FULLSCREEN

        val gestureDetector = GestureDetector(
            this,
            object : GestureDetector.SimpleOnGestureListener() {
                override fun onDown(event: MotionEvent): Boolean = true

                override fun onSingleTapUp(event: MotionEvent): Boolean {
                    if (isFullscreen) showFullscreenResizeControl()
                    return true
                }

                override fun onDoubleTap(event: MotionEvent): Boolean {
                    if (isFullscreen) exitFullscreen() else enterFullscreen()
                    return true
                }
            }
        )

        playerView.setOnTouchListener { _, event ->
            if (isFullscreen) showFullscreenResizeControl()
            gestureDetector.onTouchEvent(event)
            true
        }

        setupFullscreenResizeButton()

        // URL PLAY BUTTON

        playButton.setOnClickListener {

            val input =
                mediaUrlInput.text.toString().trim()

            if (input.isEmpty()) {

                showMessage(words("link_needed"))

                return@setOnClickListener
            }

            val normalizedInput = normalizeInternetUrl(input)
            if (normalizedInput == null) {
                showMessage(words("invalid_url"))
                return@setOnClickListener
            }

            // Make the inferred scheme visible so users can verify the final URL.
            if (normalizedInput != input) mediaUrlInput.setText(normalizedInput)

            if (isPlaylistCandidate(normalizedInput)) {
                loadRemotePlaylist(normalizedInput)
            } else {
                playEntry(MediaEntry(normalizedInput, normalizedInput))
            }
        }

        // FILE PICKER

        selectMediaButton.setOnClickListener {

            documentPicker.launch(arrayOf("*/*"))
        }

        // ADD THE CURRENT M3U / M3U8 URL OR SELECTED PLAYLIST FILE TO SAVED LISTS
        addPlaylistButton.setOnClickListener {
            addPlaylistToSavedLists()
        }

        // SAVED PLAYLISTS

        savedPlaylistsButton.setOnClickListener {

            showSavedPlaylists()
        }

        // MENU

        findViewById<ImageButton>(R.id.menuButton)
            .setOnClickListener {
                showMainMenu()
            }

        // LANGUAGE

        findViewById<TextView>(R.id.languageButton)
            .setOnClickListener {
                showLanguageSetting()
            }

        findViewById<ImageButton>(R.id.connectButton).setOnClickListener {
            showConnectOptions()
        }
    }

    private fun seekBy(deltaMs: Long) {
        val activePlayer = player ?: return
        if (activePlayer.currentMediaItem == null || !activePlayer.isCurrentMediaItemSeekable) {
            updatePlaybackButtons()
            return
        }
        val duration = activePlayer.duration
        val target = (activePlayer.currentPosition + deltaMs).coerceAtLeast(0L)
        activePlayer.seekTo(if (duration > 0L) target.coerceAtMost(duration) else target)
    }

    private fun updatePlaybackButtons() {
        val playButton = findViewById<ImageButton>(R.id.rootPlayButton)
        val pauseButton = findViewById<ImageButton>(R.id.rootPauseButton)
        val rewindButton = findViewById<ImageButton>(R.id.rootRewButton)
        val forwardButton = findViewById<ImageButton>(R.id.rootFfwdButton)

        val activePlayer = player
        val hasMedia = activePlayer?.currentMediaItem != null
        val isPlaying = activePlayer?.isPlaying == true
        val canSeek = hasMedia && activePlayer?.isCurrentMediaItemSeekable == true

        playButton.visibility = if (isPlaying) View.GONE else View.VISIBLE
        pauseButton.visibility = if (isPlaying) View.VISIBLE else View.GONE
        playButton.isEnabled = hasMedia
        pauseButton.isEnabled = hasMedia
        rewindButton.isEnabled = canSeek
        forwardButton.isEnabled = canSeek
        rewindButton.alpha = if (canSeek) 1f else 0.42f
        forwardButton.alpha = if (canSeek) 1f else 0.42f
    }

    // ------------------------------------------------
    // PLAYLIST LOADING
    // ------------------------------------------------

    private fun normalizeInternetUrl(raw: String): String? {
        val value = raw.trim().trim('"', '\'')
        if (value.isBlank() || value.any { it.isWhitespace() }) return null
        val candidate = when {
            value.startsWith("//") -> "https:$value"
            Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://").containsMatchIn(value) -> value
            else -> "https://$value"
        }
        return try {
            val uri = Uri.parse(candidate)
            if (uri.scheme?.lowercase() in listOf("http", "https") && !uri.host.isNullOrBlank()) candidate else null
        } catch (_: Exception) {
            null
        }
    }

    private fun isPlaylistCandidate(address: String): Boolean {
        val uri = Uri.parse(address)
        val path = uri.path.orEmpty().lowercase()
        val query = uri.encodedQuery.orEmpty().lowercase()
        return path.endsWith(".m3u") || path.endsWith(".m3u8") ||
            Regex("(?:^|[&;])(?:type|format|output)=m3u(?:8|_plus)?(?:[&;]|$)").containsMatchIn(query) ||
            query.contains("playlist=m3u") || query.contains("action=get_m3u") ||
            (path.endsWith("get.php") && query.contains("username=") && query.contains("password="))
    }

    private fun loadRemotePlaylist(address: String) {
        val schemeWasProvided = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://").containsMatchIn(address.trim())
        val normalizedAddress = normalizeInternetUrl(address)
        if (normalizedAddress == null) {
            showMessage(words("invalid_url"))
            return
        }
        showMessage(words("loading_list"))

        executor.execute {
            var connection: HttpURLConnection? = null
            var effectiveAddress = normalizedAddress
            try {
                fun connectTo(candidate: String): HttpURLConnection {
                    val conn = URL(candidate).openConnection() as HttpURLConnection
                    conn.connectTimeout = 15000
                    conn.readTimeout = 20000
                    conn.requestMethod = "GET"
                    conn.instanceFollowRedirects = true
                    conn.setRequestProperty("User-Agent", "POFRA/1.0")
                    conn.connect()
                    if (conn.responseCode !in 200..299) {
                        val status = conn.responseCode
                        conn.disconnect()
                        throw java.io.IOException("HTTP $status")
                    }
                    return conn
                }

                val activeConnection = try {
                    connectTo(effectiveAddress)
                } catch (httpsError: Exception) {
                    // Many IPTV providers expose legacy HTTP-only playlist endpoints.
                    // Only infer HTTP fallback when the user omitted the scheme.
                    if (schemeWasProvided || !effectiveAddress.startsWith("https://", true)) throw httpsError
                    val httpFallback = "http://" + effectiveAddress.substringAfter("://")
                    // The exception may contain the credential-bearing source URL.
                Log.w("POFRA", "HTTPS playlist request failed; retrying HTTP for this endpoint")
                    effectiveAddress = httpFallback
                    connectTo(httpFallback)
                }
                connection = activeConnection

                val content = activeConnection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val entries = parsePlaylist(content, effectiveAddress)
                val isHls = isHlsManifest(content)

                runOnUiThread {
                    when {
                        entries.isNotEmpty() -> {
                            currentPlaylistSource = effectiveAddress
                            displayPlaylist(entries)
                            nowPlayingText.text = when (activeLanguage()) {
                                "en" -> "${entries.size} channels loaded"
                                "es" -> "${entries.size} canales cargados"
                                "ar" -> "تم تحميل ${entries.size} قناة"
                                else -> "${entries.size} kanal yüklendi"
                            }
                            showMessage(when (activeLanguage()) { "en" -> "${entries.size} channels loaded"; "es" -> "${entries.size} canales cargados"; "ar" -> "تم تحميل ${entries.size} قناة"; else -> "${entries.size} kanal yüklendi" })
                        }
                        isHls -> {
                            showMessage(words("opening_hls"))
                            playEntry(MediaEntry(effectiveAddress, effectiveAddress))
                        }
                        else -> showMessage("Listede oynatılabilir kanal bulunamadı")
                    }
                }
            } catch (e: Exception) {
                // Avoid logging the exception: URL-bearing exceptions can expose credentials.
            Log.e("POFRA", "IPTV listesi yüklenemedi")
                runOnUiThread { showMessage("Liste yüklenemedi: ${e.message ?: "Bağlantı hatası"}") }
            } finally {
                connection?.disconnect()
            }
        }
    }

    private fun isHlsManifest(content: String): Boolean {

        return content.contains(
            "#EXT-X-",
            ignoreCase = true
        )
    }

    // ------------------------------------------------
    // LOCAL FILES
    // ------------------------------------------------

    private fun openSelectedDocument(uri: Uri) {

        val fileName = getFileName(uri)

        val lowerName = fileName.lowercase()

        if (
            lowerName.endsWith(".m3u") ||
            lowerName.endsWith(".m3u8")
        ) {
            currentPlaylistSource = uri.toString()
            mediaUrlInput.setText("")
            showMessage(words("reading_playlist"))

            executor.execute {

                try {

                    val content = contentResolver
                        .openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() } ?: ""

                    val entries = parsePlaylist(content, null)

                    runOnUiThread {

                        if (entries.isNotEmpty()) {

                            currentPlaylistSource = uri.toString()

                            displayPlaylist(entries)

                            nowPlayingText.text = when (activeLanguage()) {
                                "en" -> "${entries.size} channels loaded"
                                "es" -> "${entries.size} canales cargados"
                                "ar" -> "تم تحميل ${entries.size} قناة"
                                else -> "${entries.size} kanal yüklendi"
                            }

                            showMessage(when (activeLanguage()) { "en" -> "${entries.size} channels loaded"; "es" -> "${entries.size} canales cargados"; "ar" -> "تم تحميل ${entries.size} قناة"; else -> "${entries.size} kanal yüklendi" })

                        } else if (isHlsManifest(content)) {

                            playEntry(
                                MediaEntry(fileName, uri.toString())
                            )

                        } else {

                            showMessage(
                                "Listede oynatılabilir kanal bulunamadı"
                            )
                        }
                    }

                } catch (e: Exception) {

                    Log.e(
                        "POFRA",
                        "Dosya okunamadı",
                        e
                    )

                    runOnUiThread {
                        showMessage(words("file_read_error"))
                    }
                }
            }

        } else {
            currentPlaylistSource = ""
            playEntry(
                MediaEntry(fileName, uri.toString())
            )
        }
    }

    private fun getFileName(uri: Uri): String {

        var name = "Seçilen medya"

        contentResolver.query(
            uri,
            null,
            null,
            null,
            null
        )?.use { cursor ->

            val index =
                cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)

            if (cursor.moveToFirst() && index >= 0) {

                name = cursor.getString(index) ?: name
            }
        }

        return name
    }

    // ------------------------------------------------
    // M3U PARSER
    // ------------------------------------------------

    private fun parsePlaylist(
        content: String,
        baseAddress: String?
    ): MutableList<MediaEntry> {

        val result = mutableListOf<MediaEntry>()

        val cleanContent =
            content.removePrefix("\uFEFF")

        if (isHlsManifest(cleanContent)) {
            return result
        }

        if (!cleanContent.contains("#EXTINF", ignoreCase = true)) {
            return result
        }

        var currentTitle = "İsimsiz kanal"

        var currentLogo = ""

        val lines = cleanContent
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .lines()

        for (line in lines) {

            val value = line.trim()

            if (value.isEmpty()) continue

            if (value.startsWith("#EXTINF", ignoreCase = true)) {

                val commaPosition = value.indexOf(',')

                currentTitle =
                    if (commaPosition >= 0) {
                        value.substring(commaPosition + 1).trim()
                    } else {
                        "İsimsiz kanal"
                    }

                if (currentTitle.isEmpty()) {
                    currentTitle = "İsimsiz kanal"
                }

                // Logo adresini M3U içinden oku.

                val logoMatch = Regex(
                    """tvg-logo\s*=\s*["']([^"']*)["']""",
                    RegexOption.IGNORE_CASE
                ).find(value)

                val rawLogo =
                    logoMatch?.groupValues?.getOrNull(1) ?: ""

                currentLogo =
                    if (rawLogo.isNotBlank()) {
                        resolveMediaAddress(rawLogo, baseAddress)
                    } else {
                        ""
                    }

            } else if (!value.startsWith("#")) {

                val mediaAddress =
                    resolveMediaAddress(value, baseAddress)

                if (isSupportedPlaylistAddress(mediaAddress)) {

                    result.add(
                        MediaEntry(
                            title = currentTitle,
                            url = mediaAddress,
                            logoUrl = currentLogo
                        )
                    )
                }

                currentTitle = "İsimsiz kanal"

                currentLogo = ""
            }
        }

        return result
    }

    private fun resolveMediaAddress(
        address: String,
        baseAddress: String?
    ): String {

        val value = address.trim()

        if (
            value.startsWith("http://", true) ||
            value.startsWith("https://", true) ||
            value.startsWith("content://", true) ||
            value.startsWith("file://", true)
        ) {
            return value
        }

        if (baseAddress.isNullOrBlank()) {
            return value
        }

        return try {

            URI(baseAddress).resolve(value).toString()

        } catch (_: Exception) {

            value
        }
    }

    private fun isSupportedPlaylistAddress(address: String): Boolean {

        return address.startsWith("http://", true) ||
                address.startsWith("https://", true) ||
                address.startsWith("content://", true) ||
                address.startsWith("file://", true)
    }

    // ------------------------------------------------
    // DISPLAY AND SEARCH
    // ------------------------------------------------

    private fun displayPlaylist(entries: List<MediaEntry>) {

        currentEntries.clear()

        currentEntries.addAll(entries)

        filterMedia(searchInput.text.toString())
    }

    private fun filterMedia(query: String) {

        displayedEntries.clear()

        val filtered =
            if (query.isBlank()) {
                currentEntries
            } else {
                currentEntries.filter {
                    it.title.contains(query, ignoreCase = true)
                }
            }

        displayedEntries.addAll(filtered)

        mediaAdapter.notifyDataSetChanged()

        updateListHeight(
            mediaListView,
            displayedEntries.size
        )
    }

    // ------------------------------------------------
    // FAVORITES
    // ------------------------------------------------

    private fun toggleFavorite(entry: MediaEntry) {

        val existing =
            favorites.any { it.url == entry.url }

        if (existing) {

            favorites.removeAll {
                it.url == entry.url
            }

            showMessage(words("favorite_removed"))

        } else {

            favorites.add(entry)

            showMessage(words("favorite_added"))
        }

        saveEntries("favorites", favorites)

        refreshFavorites()

        if (::mediaAdapter.isInitialized) {
            mediaAdapter.notifyDataSetChanged()
        }
    }

    private fun refreshFavorites() {

        if (::favoritesAdapter.isInitialized) {
            favoritesAdapter.notifyDataSetChanged()
            updateListHeight(favoritesListView, favorites.size)
            if (::favoritesEmptyText.isInitialized) {
                favoritesEmptyText.text = words("no_favorites")
                // ListView.emptyView toggles automatically; keep a clear TV focus target.
                favoritesEmptyText.isFocusable = isTelevisionDevice && favorites.isEmpty()
            }
        }
    }

    // ------------------------------------------------
    // HISTORY
    // ------------------------------------------------

    private fun addToHistory(entry: MediaEntry) {

        history.removeAll {
            it.url == entry.url
        }

        history.add(0, entry)

        if (history.size > 30) {
            history.removeAt(history.lastIndex)
        }

        saveEntries("history", history)
    }

    // ------------------------------------------------
    // SAVED PLAYLISTS
    // ------------------------------------------------

    private fun addPlaylistToSavedLists() {
        val typedValue = mediaUrlInput.text?.toString()?.trim().orEmpty()
        val source: String
        val suggestedTitle: String

        if (typedValue.startsWith("content://")) {
            source = typedValue
            suggestedTitle = getFileName(Uri.parse(typedValue))
                .substringBeforeLast('.', getFileName(Uri.parse(typedValue)))
        } else if (typedValue.isNotBlank()) {
            val normalized = normalizeInternetUrl(typedValue)
            if (normalized == null) {
                showMessage(words("invalid_url"))
                return
            }
            if (!isPlaylistCandidate(normalized)) {
                showMessage(words("playlist_source_needed"))
                return
            }
            source = normalized
            suggestedTitle = Uri.parse(normalized).lastPathSegment
                ?.substringBefore('?')?.takeIf { it.isNotBlank() }
                ?: "IPTV Listesi ${savedPlaylists.size + 1}"
        } else {
            val selectedSource = currentPlaylistSource.trim()
            if (!selectedSource.startsWith("content://")) {
                showMessage(words("playlist_source_needed"))
                return
            }
            source = selectedSource
            val selectedName = getFileName(Uri.parse(selectedSource))
            suggestedTitle = selectedName.substringBeforeLast('.', selectedName)
        }

        if (savedPlaylists.any { it.source == source }) {
            showMessage(words("playlist_already_saved"))
            return
        }

        val nameInput = EditText(this).apply {
            setText(suggestedTitle)
            setSelection(text.length)
            setSingleLine(true)
        }
        AlertDialog.Builder(this)
            .setTitle(words("name_playlist"))
            .setView(nameInput)
            .setPositiveButton(words("save")) { _, _ ->
                val title = nameInput.text.toString().trim()
                    .ifEmpty { "IPTV Listesi ${savedPlaylists.size + 1}" }
                savedPlaylists.add(SavedPlaylist(title, source))
                savePlaylists()
                showMessage(words("playlist_saved"))
            }
            .setNegativeButton(words("cancel"), null)
            .show()
    }

    private fun showSavedPlaylists() {
        val dialog = AlertDialog.Builder(this)
            .setTitle(words("saved_lists_title"))
            .setPositiveButton(words("save_current_list")) { _, _ -> saveCurrentPlaylist() }
            .setNegativeButton(words("close"), null)
            .create()

        val surfaceColor = resolveThemeColor(
            com.google.android.material.R.attr.colorSurface,
            Color.TRANSPARENT
        )
        val onSurfaceColor = resolveThemeColor(
            com.google.android.material.R.attr.colorOnSurface,
            Color.BLACK
        )
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(8))
            setBackgroundColor(surfaceColor)
        }
        if (savedPlaylists.isEmpty()) {
            container.addView(TextView(this).apply {
                text = words("no_saved_lists")
                setTextColor(onSurfaceColor)
                setPadding(dp(8), dp(16), dp(8), dp(16))
            })
        } else {
            val scroll = ScrollView(this)
            val rows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            savedPlaylists.toList().forEach { playlist ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dp(4), 0, dp(4))
                }
                val load = TextView(this).apply {
                    text = playlist.title
                    textSize = 16f
                    setTextColor(onSurfaceColor)
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(10), dp(12), dp(8), dp(12))
                    isClickable = true
                    isFocusable = true
                    setOnClickListener { dialog.dismiss(); loadSavedPlaylist(playlist) }
                }
                row.addView(load, LinearLayout.LayoutParams(0, dp(52), 1f))
                val open = Button(this).apply {
                    text = words("open")
                    contentDescription = words("open") + " " + playlist.title
                    setOnClickListener { dialog.dismiss(); loadSavedPlaylist(playlist) }
                }
                row.addView(open, LinearLayout.LayoutParams(dp(88), dp(48)))
                val remove = Button(this).apply {
                    text = words("delete")
                    contentDescription = words("delete") + " " + playlist.title
                    setOnClickListener {
                        AlertDialog.Builder(this@MainActivity)
                            .setTitle(words("delete") + "? ")
                            .setMessage(playlist.title)
                            .setPositiveButton(words("delete")) { _, _ ->
                                savedPlaylists.remove(playlist)
                                savePlaylists()
                                dialog.dismiss()
                                showSavedPlaylists()
                            }
                            .setNegativeButton(words("cancel"), null)
                            .show()
                    }
                }
                row.addView(remove, LinearLayout.LayoutParams(dp(88), dp(48)))
                rows.addView(row)
            }
            scroll.addView(rows)
            container.addView(scroll, LinearLayout.LayoutParams(-1, dp(300)))
        }
        dialog.setView(container)
        dialog.show()
    }

    private fun saveCurrentPlaylist() {

        if (currentPlaylistSource.isBlank()) {

            showMessage(
                words("need_playlist_first")
            )

            return
        }

        val input = EditText(this)

        input.setText(
            "IPTV Listesi ${savedPlaylists.size + 1}"
        )

        AlertDialog.Builder(this)
            .setTitle(words("name_playlist"))
            .setView(input)
            .setPositiveButton(words("save")) { _, _ ->

                val title = input.text.toString()
                    .trim()
                    .ifEmpty { "IPTV Listesi" }

                savedPlaylists.add(
                    SavedPlaylist(
                        title,
                        currentPlaylistSource
                    )
                )

                savePlaylists()

                showMessage(words("save_done"))
            }
            .setNegativeButton(words("cancel"), null)
            .show()
    }

    private fun loadSavedPlaylist(playlist: SavedPlaylist) {

        mediaUrlInput.setText(playlist.source)

        if (
            playlist.source.startsWith("http://") ||
            playlist.source.startsWith("https://")
        ) {

            loadRemotePlaylist(playlist.source)

        } else {

            openSelectedDocument(
                Uri.parse(playlist.source)
            )
        }
    }

    // ------------------------------------------------
    // MAIN MENU
    // ------------------------------------------------

    // ------------------------------------------------
    // CHROMECAST + POFRA CONNECT
    // ------------------------------------------------

    private fun initializeCast() {
        try {
            castContext = CastContext.getSharedInstance(this)
            castContext?.sessionManager?.addSessionManagerListener(
                castSessionListener,
                CastSession::class.java
            )
        } catch (error: Exception) {
            Log.w("POFRA_CAST", "Google Cast is not available on this device", error)
        }
    }

    private fun showConnectOptions() {
        val options = arrayOf(words("cast_connect"), words("pofra_connect"))
        AlertDialog.Builder(this)
            .setTitle(words("connect_title"))
            .setItems(options) { _, which ->
                if (which == 0) showGoogleCastPicker() else showPofraConnectModeOptions()
            }
            .setNegativeButton(words("cancel"), null)
            .show()
    }

    private fun showPofraConnectModeOptions() {
        val canScan = packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_CAMERA_ANY)
        val options = if (canScan) {
            arrayOf(words("connect_show_qr"), words("connect_scan_qr"))
        } else {
            arrayOf(words("connect_show_qr"))
        }
        AlertDialog.Builder(this)
            .setTitle(words("pofra_connect"))
            .setItems(options) { _, which ->
                if (which == 0) showPofraReceiverQr() else startPofraQrScanner()
            }
            .setNegativeButton(words("cancel"), null)
            .show()
    }

    private fun showGoogleCastPicker() {
        try {
            if (castContext == null) initializeCast()
            if (castContext == null) return showMessage(words("cast_failed"))
            val routeButton = MediaRouteButton(this).apply {
                contentDescription = words("cast_connect")
                isFocusable = true
                isClickable = true
                minimumWidth = dp(64)
                minimumHeight = dp(64)
            }
            CastButtonFactory.setUpMediaRouteButton(this, routeButton)
            val content = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(20), dp(20), dp(20), dp(20))
                addView(routeButton, LinearLayout.LayoutParams(dp(64), dp(64)))
                addView(TextView(this@MainActivity).apply {
                    text = words("cast_connect")
                    gravity = Gravity.CENTER
                    setTextColor(Color.WHITE)
                    textSize = 16f
                })
            }
            val dialog = AlertDialog.Builder(this)
                .setTitle(words("connect_title"))
                .setView(content)
                .setNegativeButton(words("close"), null)
                .create()
            dialog.show()
            routeButton.post { routeButton.performClick() }
        } catch (error: Exception) {
            Log.e("POFRA_CAST", "Could not open Cast device picker", error)
            showMessage(words("cast_failed"))
        }
    }

    private fun castCurrentMedia(session: CastSession) {
        val currentUri = player?.currentMediaItem?.localConfiguration?.uri?.toString().orEmpty()
        val rawUri = when {
            currentUri.startsWith("http://", true) || currentUri.startsWith("https://", true) -> currentUri
            currentUri.isNotBlank() -> {
                // A content:// or file:// URI is private to this Android device and
                // cannot be opened by a Chromecast receiver without an HTTP server.
                showMessage(words("connect_no_media"))
                return
            }
            else -> mediaUrlInput.text?.toString()?.trim().orEmpty()
        }
        val uri = normalizeInternetUrl(rawUri)
        if (uri == null) {
            showMessage(words("connect_no_media"))
            return
        }
        try {
            val castUri = Uri.parse(uri)
            val castPath = castUri.lastPathSegment.orEmpty().lowercase()
            // Prefer the MIME hint already selected for the active Media3 item;
            // fall back to the URL extension when the source did not expose one.
            val activeMimeType = player?.currentMediaItem?.localConfiguration?.mimeType
                ?.takeIf { it.isNotBlank() }
            val contentType = activeMimeType ?: when {
                castPath.endsWith(".m3u8") || castPath.endsWith(".m3u") -> "application/x-mpegURL"
                castPath.endsWith(".mpd") -> "application/dash+xml"
                castPath.endsWith(".ts") || castPath.endsWith(".m2ts") -> "video/mp2t"
                castPath.endsWith(".mpg") || castPath.endsWith(".mpeg") ||
                    castPath.endsWith(".mpe") || castPath.endsWith(".vob") -> "video/mpeg"
                castPath.endsWith(".mov") -> "video/quicktime"
                castPath.endsWith(".mkv") -> "video/x-matroska"
                castPath.endsWith(".avi") -> "video/x-msvideo"
                castPath.endsWith(".flv") -> "video/x-flv"
                castPath.endsWith(".webm") -> "video/webm"
                castPath.endsWith(".m4v") -> "video/x-m4v"
                castPath.endsWith(".mp3") -> "audio/mpeg"
                castPath.endsWith(".aac") -> "audio/aac"
                castPath.endsWith(".wav") -> "audio/wav"
                else -> "video/mp4"
            }
            val isLive = player?.isCurrentMediaItemLive == true
            val metadata = MediaMetadata(MediaMetadata.MEDIA_TYPE_GENERIC).apply {
                putString(
                    MediaMetadata.KEY_TITLE,
                    nowPlayingText.text?.toString().orEmpty().ifBlank { "POFRA Media" }
                )
            }
            val mediaInfo = MediaInfo.Builder(uri)
                .setContentType(contentType)
                .setStreamType(if (isLive) MediaInfo.STREAM_TYPE_LIVE else MediaInfo.STREAM_TYPE_BUFFERED)
                .setMetadata(metadata)
                .build()
            val remoteClient = session.remoteMediaClient
            if (remoteClient == null) {
                showMessage(words("cast_failed"))
                return
            }
            remoteClient.load(
                MediaLoadRequestData.Builder().setMediaInfo(mediaInfo).build()
            ).setResultCallback { result ->
                if (!result.status.isSuccess) {
                    Log.e("POFRA_CAST", "Receiver rejected media: ${result.status.statusCode}")
                    runOnUiThread { showMessage(words("cast_failed")) }
                }
            }
        } catch (error: Exception) {
            Log.e("POFRA_CAST", "Could not send current media to Cast receiver")
            showMessage(words("cast_failed"))
        }
    }

    private fun showPofraReceiverQr() {
        val qrUrl = startPofraConnectServer()
        if (qrUrl == null) {
            showMessage(words("connect_failed"))
            return
        }

        val imageCard = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(16).toFloat()
            }
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        val image = ImageView(this).apply {
            setImageBitmap(createQrBitmap(qrUrl, 720))
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "POFRA Connect QR code"
        }
        imageCard.addView(
            image,
            FrameLayout.LayoutParams(dp(244), dp(244), Gravity.CENTER)
        )

        val pinLabel = TextView(this).apply {
            text = words("connect_pin")
            textSize = 13f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#B9A8D8"))
            setPadding(dp(8), dp(12), dp(8), 0)
        }
        val pinValue = TextView(this).apply {
            text = connectPin
            textSize = 30f
            letterSpacing = 0.18f
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#72E5FF"))
            setPadding(dp(8), dp(2), dp(8), dp(8))
        }
        val message = TextView(this).apply {
            text = words("connect_scan")
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(dp(12), dp(4), dp(12), dp(8))
        }
        val addressText = TextView(this).apply {
            text = qrUrl
            textSize = 10f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#B9A8D8"))
            setTextIsSelectable(true)
            setPadding(dp(8), 0, dp(8), dp(8))
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(14), dp(18), dp(14))
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.parseColor("#211A32"))
                setStroke(dp(1), Color.parseColor("#7454B8"))
            }
            addView(imageCard, LinearLayout.LayoutParams(dp(260), dp(260)))
            addView(pinLabel, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            addView(pinValue, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            addView(message, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            addView(addressText, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle(words("connect_tv_title"))
            .setView(content)
            .setPositiveButton(words("connect_refresh")) { _, _ ->
                stopPofraConnectServer()
                connectExpiryHandler.post { showPofraReceiverQr() }
            }
            .setNegativeButton(words("close"), null)
            .create()
        dialog.show()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
    }

    private fun startPofraConnectServer(): String? {
        if (connectServerSocket?.isClosed == false) {
            val ip = localIpv4Address() ?: return null
            return "http://$ip:${connectServerSocket?.localPort}/?pin=$connectPin"
        }
        return try {
            // Bind only to the selected private LAN address, not 0.0.0.0 / every
            // available network interface.
            val bindIp = localIpv4Address() ?: return null
            val socket = ServerSocket().apply {
                reuseAddress = true
                bind(InetSocketAddress(InetAddress.getByName(bindIp), 0), 4)
            }
            connectServerSocket = socket
            connectPin = (100000 + SecureRandom().nextInt(900000)).toString()
            connectFailedAttempts = 0
            connectStartedAt = System.currentTimeMillis()
            val receiverStartedAt = connectStartedAt
            connectExpiryRunnable?.let { connectExpiryHandler.removeCallbacks(it) }
            connectExpiryRunnable = Runnable {
                if (connectStartedAt == receiverStartedAt && connectServerSocket?.isClosed == false) {
                    stopPofraConnectServer()
                }
            }
            connectExpiryHandler.postDelayed(connectExpiryRunnable!!, 10 * 60 * 1000L)
            connectServerThread = Thread {
                while (!socket.isClosed) {
                    try {
                        val client = socket.accept()
                        if (!connectClientSlots.tryAcquire()) {
                            try { client.close() } catch (_: Exception) { }
                            continue
                        }
                        Thread {
                            try {
                                handlePofraConnectClient(client)
                            } finally {
                                connectClientSlots.release()
                            }
                        }.apply {
                            name = "POFRA-Connect-Client"
                            isDaemon = true
                            start()
                        }
                    } catch (error: Exception) {
                        if (!socket.isClosed) Log.w("POFRA_CONNECT", "Receiver accept failed", error)
                    }
                }
            }.apply { name = "POFRA-Connect-Receiver"; isDaemon = true; start() }
            val ip = localIpv4Address() ?: run { stopPofraConnectServer(); return null }
            "http://$ip:${socket.localPort}/?pin=$connectPin"
        } catch (error: Exception) {
            Log.e("POFRA_CONNECT", "Could not start local receiver", error)
            stopPofraConnectServer()
            null
        }
    }

    private fun localIpv4Address(): String? {
        return try {
            val connectivity = getSystemService(ConnectivityManager::class.java)
            val preferredNetworks = connectivity.allNetworks
                .filter { network ->
                    val caps = connectivity.getNetworkCapabilities(network)
                    caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true ||
                        caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
                }
                .sortedByDescending { it == connectivity.activeNetwork }

            val activeLanAddress = preferredNetworks.asSequence()
                .flatMap { network ->
                    connectivity.getLinkProperties(network)?.linkAddresses.orEmpty().asSequence()
                }
                .mapNotNull { it.address as? Inet4Address }
                .firstOrNull {
                    !it.isLoopbackAddress &&
                        !it.isLinkLocalAddress &&
                        !it.hostAddress.orEmpty().startsWith("169.254.")
                }
                ?.hostAddress

            if (!activeLanAddress.isNullOrBlank()) return activeLanAddress

            // Fallback for devices where ConnectivityManager does not expose
            // Wi-Fi/Ethernet link properties (some older Android TV firmware).
            val interfaces = Collections.list(NetworkInterface.getNetworkInterfaces())
                .filter { iface ->
                    if (!iface.isUp || iface.isLoopback) return@filter false
                    val name = (iface.name + " " + iface.displayName).lowercase()
                    name.contains("wlan") || name.contains("wifi") ||
                        name.contains("eth") || name.contains("ethernet") ||
                        name.contains("lan")
                }
                .sortedBy { iface ->
                    val name = (iface.name + " " + iface.displayName).lowercase()
                    if (name.contains("wlan") || name.contains("wifi")) 0 else 1
                }
            interfaces.asSequence()
                .flatMap { Collections.list(it.inetAddresses).asSequence() }
                .filterIsInstance<Inet4Address>()
                .firstOrNull {
                    !it.isLoopbackAddress && !it.isLinkLocalAddress &&
                        it.hostAddress?.startsWith("169.254.") != true
                }
                ?.hostAddress
        } catch (error: Exception) {
            Log.w("POFRA_CONNECT", "Could not determine local IPv4 address", error)
            null
        }
    }

    private fun createQrBitmap(value: String, size: Int): Bitmap {
        val matrix = QRCodeWriter().encode(value, BarcodeFormat.QR_CODE, size, size)
        val pixels = IntArray(size * size)
        for (y in 0 until size) for (x in 0 until size) {
            pixels[y * size + x] = if (matrix[x, y]) Color.BLACK else Color.WHITE
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun registerInvalidConnectPinAttempt(): Int {
        val attempts = synchronized(this) {
            connectFailedAttempts += 1
            connectFailedAttempts
        }
        if (attempts >= 5) {
            stopPofraConnectServer()
        }
        return attempts
    }

    private fun handlePofraConnectClient(client: Socket) {
        client.use { socket ->
            try {
                socket.soTimeout = 8000
                val input = BufferedInputStream(socket.getInputStream())
                val headerBytes = ByteArrayOutputStream()
                var matched = 0
                while (headerBytes.size() < 8192 && matched < 4) {
                    val b = input.read()
                    if (b == -1) return
                    headerBytes.write(b)
                    matched = when {
                        matched == 0 && b == 13 -> 1
                        matched == 1 && b == 10 -> 2
                        matched == 2 && b == 13 -> 3
                        matched == 3 && b == 10 -> 4
                        b == 13 -> 1
                        else -> 0
                    }
                }
                if (matched != 4) {
                    writeHttpResponse(socket, 400, "text/plain", "Bad request".toByteArray())
                    return
                }

                val headerText = headerBytes.toString(Charsets.ISO_8859_1.name())
                val lines = headerText.split("\r\n")
                val request = lines.firstOrNull().orEmpty().split(" ")
                val method = request.getOrNull(0).orEmpty()
                val path = request.getOrNull(1).orEmpty()
                if (path.isBlank() || path.length > 2048) {
                    writeHttpResponse(socket, 400, "text/plain", "Bad request".toByteArray())
                    return
                }

                val transferEncoding = lines.firstOrNull { it.startsWith("Transfer-Encoding:", true) }
                    ?.substringAfter(':')?.trim()
                if (!transferEncoding.isNullOrBlank() && !transferEncoding.equals("identity", true)) {
                    writeHttpResponse(socket, 400, "text/plain", "Unsupported request".toByteArray())
                    return
                }

                val contentLengthHeader = lines.firstOrNull { it.startsWith("Content-Length:", true) }
                    ?.substringAfter(':')?.trim()
                val contentLength = contentLengthHeader?.toIntOrNull() ?: 0
                if (contentLength < 0 || contentLength > 16384) {
                    writeHttpResponse(socket, 413, "text/plain", "Request too large".toByteArray())
                    return
                }

                val bodyBytes = ByteArray(contentLength)
                var offset = 0
                while (offset < contentLength) {
                    val count = input.read(bodyBytes, offset, contentLength - offset)
                    if (count <= 0) break
                    offset += count
                }
                if (offset != contentLength) {
                    writeHttpResponse(socket, 400, "text/plain", "Incomplete request".toByteArray())
                    return
                }

                val query = Uri.parse("http://pofra.local$path")
                val suppliedPin = query.getQueryParameter("pin")
                val expired = System.currentTimeMillis() - connectStartedAt > 10 * 60 * 1000L

                if (method == "GET") {
                    if (expired || suppliedPin != connectPin || connectPin.isBlank()) {
                        registerInvalidConnectPinAttempt()
                        writeHttpResponse(socket, 403, "text/plain", "PIN expired or invalid".toByteArray())
                        return
                    }
                    val html = pofraConnectWebPage(suppliedPin.orEmpty())
                    writeHttpResponse(socket, 200, "text/html; charset=utf-8", html.toByteArray(Charsets.UTF_8))
                    return
                }

                if (method != "POST" || expired || connectPin.isBlank()) {
                    writeHttpResponse(socket, 403, "application/json", "{\"ok\":false}".toByteArray())
                    return
                }

                val payload = try {
                    JSONObject(String(bodyBytes, 0, offset, Charsets.UTF_8))
                } catch (_: Exception) {
                    registerInvalidConnectPinAttempt()
                    writeHttpResponse(socket, 400, "application/json", "{\"ok\":false}".toByteArray())
                    return
                }

                if (payload.optString("pin") != connectPin) {
                    registerInvalidConnectPinAttempt()
                    writeHttpResponse(socket, 403, "application/json", "{\"ok\":false,\"error\":\"pin\"}".toByteArray())
                    return
                }

                val mediaUrl = normalizeInternetUrl(payload.optString("url"))
                if (mediaUrl == null) {
                    writeHttpResponse(socket, 400, "application/json", "{\"ok\":false,\"error\":\"url\"}".toByteArray())
                    return
                }
                val title = payload.optString("title").ifBlank { "POFRA Connect" }.take(160)
                runOnUiThread {
                    if (isPlaylistCandidate(mediaUrl)) {
                        nowPlayingText.text = "POFRA Connect · $title"
                        // A remote M3U/M3U8 playlist is a channel list, not a video
                        // container. Reuse POFRA's existing playlist loader/parser
                        // so the receiver displays its channels for selection.
                        loadRemotePlaylist(mediaUrl)
                    } else {
                        // Preserve the existing direct media URL playback path.
                        playEntry(MediaEntry(title, mediaUrl))
                        nowPlayingText.text = "POFRA Connect · $title"
                        showMessage(words("connect_sent"))
                    }
                }
                writeHttpResponse(socket, 200, "application/json", "{\"ok\":true}".toByteArray())
            } catch (_: Exception) {
                // Do not log request bodies, URLs, PINs, or exception text.
                Log.w("POFRA_CONNECT", "Client request failed")
                try { writeHttpResponse(socket, 400, "application/json", "{\"ok\":false}".toByteArray()) } catch (_: Exception) { }
            }
        }
    }

    private fun writeHttpResponse(socket: Socket, status: Int, contentType: String, body: ByteArray) {
        val reason = when (status) {
            200 -> "OK"
            403 -> "Forbidden"
            413 -> "Payload Too Large"
            else -> "Bad Request"
        }
        val header = "HTTP/1.1 $status $reason\r\nContent-Type: $contentType\r\nContent-Length: ${body.size}\r\nConnection: close\r\nCache-Control: no-store\r\n\r\n"
        socket.getOutputStream().apply { write(header.toByteArray(Charsets.US_ASCII)); write(body); flush() }
    }

    private fun pofraConnectWebPage(pin: String): String {
        val copy = when (activeLanguage()) {
            "en" -> listOf("Send media to POFRA", "Send a media URL or an M3U/M3U8 playlist URL to this POFRA receiver. Both devices must be on the same Wi-Fi network.", "Security PIN", "Media / M3U playlist URL (HTTP/HTTPS)", "Title (optional)", "Send to POFRA", "Sending…", "Sent to POFRA device.", "Could not send. Check the PIN and URL.", "Connection failed. Check that both devices use the same Wi-Fi.")
            "es" -> listOf("Enviar medios a POFRA", "Envía una URL multimedia o una lista M3U/M3U8 a este receptor POFRA. Ambos dispositivos deben estar en la misma red Wi-Fi.", "PIN de seguridad", "URL multimedia / lista M3U (HTTP/HTTPS)", "Título (opcional)", "Enviar a POFRA", "Enviando…", "Enviado al dispositivo POFRA.", "No se pudo enviar. Comprueba el PIN y la URL.", "Error de conexión. Comprueba que ambos dispositivos estén en la misma red Wi-Fi.")
            "ar" -> listOf("إرسال الوسائط إلى POFRA", "أرسل رابط وسائط أو قائمة تشغيل M3U/M3U8 إلى جهاز POFRA المستقبل. يجب أن يكون الجهازان على شبكة Wi-Fi نفسها.", "رمز PIN للأمان", "رابط وسائط / قائمة M3U (HTTP/HTTPS)", "العنوان (اختياري)", "إرسال إلى POFRA", "جارٍ الإرسال…", "تم الإرسال إلى جهاز POFRA.", "تعذر الإرسال. تحقق من رمز PIN والرابط.", "فشل الاتصال. تأكد من أن الجهازين على شبكة Wi-Fi نفسها.")
            else -> listOf("POFRA cihazına medya gönder", "Bu POFRA alıcı cihaza medya bağlantısı veya M3U/M3U8 kanal listesi gönderin. İki cihaz da aynı Wi-Fi ağında olmalıdır.", "Güvenlik PIN'i", "Medya / M3U liste URL'si (HTTP/HTTPS)", "Başlık (isteğe bağlı)", "POFRA cihazına gönder", "Gönderiliyor…", "POFRA cihazına gönderildi.", "Gönderilemedi. PIN ve URL'yi kontrol edin.", "Bağlantı başarısız. İki cihazın aynı Wi-Fi ağında olduğunu kontrol edin.")
        }
        val rtl = activeLanguage() == "ar"
        return """<!doctype html><html lang="${activeLanguage()}" dir="${if (rtl) "rtl" else "ltr"}"><meta name="viewport" content="width=device-width,initial-scale=1"><meta charset="utf-8"><title>POFRA Connect</title><style>body{font:16px system-ui;background:#15111d;color:#fff;max-width:520px;margin:30px auto;padding:20px}input,button{box-sizing:border-box;width:100%;padding:14px;margin:8px 0;border-radius:10px;border:1px solid #59476e;background:#241d30;color:#fff}button{background:#8056b5;border:0;font-weight:700}</style><h1>${copy[0]}</h1><p>${copy[1]}</p><form id="f"><label>${copy[2]}</label><input id="pin" value="$pin" inputmode="numeric" maxlength="6" required><label>${copy[3]}</label><input id="url" type="text" inputmode="url" placeholder="example.com/video.m3u8 veya playlist.m3u" required><label>${copy[4]}</label><input id="title" placeholder="POFRA"><button>${copy[5]}</button></form><p id="status"></p><script>const c=${org.json.JSONArray(copy).toString()};document.getElementById('f').onsubmit=async e=>{e.preventDefault();let s=document.getElementById('status');s.textContent=c[6];try{let r=await fetch(location.pathname,{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({pin:document.getElementById('pin').value,url:document.getElementById('url').value,title:document.getElementById('title').value})});s.textContent=r.ok?c[7]:c[8]}catch(e){s.textContent=c[9]}}</script></html>"""
    }

    private fun startPofraQrScanner() {
        try {
            IntentIntegrator(this)
                .setPrompt(words("connect_scan_phone"))
                .setBeepEnabled(false)
                .setOrientationLocked(false)
                .initiateScan()
        } catch (error: Exception) {
            Log.e("POFRA_CONNECT", "QR scanner could not be started", error)
            showMessage(words("connect_invalid"))
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        val scan = IntentIntegrator.parseActivityResult(requestCode, resultCode, data)
        if (scan != null) {
            val contents = scan.contents
            if (contents.isNullOrBlank()) return
            sendCurrentMediaToPofraTv(contents)
            return
        }
        super.onActivityResult(requestCode, resultCode, data)
    }

    private fun sendCurrentMediaToPofraTv(qrContents: String) {
        val target = Uri.parse(qrContents)
        val pin = target.getQueryParameter("pin").orEmpty()
        val scheme = target.scheme.orEmpty()
        val host = target.host.orEmpty()
        val port = if (target.port > 0) target.port else 80
        if (scheme != "http" || host.isBlank() || pin.length != 6) {
            showMessage(words("connect_invalid"))
            return
        }
        val currentUri = player?.currentMediaItem?.localConfiguration?.uri?.toString().orEmpty()
        val rawMediaUrl = if (currentUri.startsWith("http://", true) || currentUri.startsWith("https://", true)) currentUri else mediaUrlInput.text?.toString()?.trim().orEmpty()
        val mediaUrl = normalizeInternetUrl(rawMediaUrl)
        if (mediaUrl == null) {
            showMessage(words("connect_no_media"))
            return
        }
        val title = nowPlayingText.text?.toString().orEmpty().ifBlank { "POFRA Media" }
        executor.execute {
            var connection: HttpURLConnection? = null
            try {
                connection = URL("http://$host:$port/").openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.connectTimeout = 7000
                connection.readTimeout = 7000
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                val payload = JSONObject().put("pin", pin).put("url", mediaUrl).put("title", title)
                connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                if (connection.responseCode !in 200..299) throw IllegalStateException("HTTP ${connection.responseCode}")
                runOnUiThread { showMessage(words("connect_sent")) }
            } catch (error: Exception) {
                Log.e("POFRA_CONNECT", "Could not send media to POFRA TV")
                runOnUiThread { showMessage(words("connect_failed")) }
            } finally {
                connection?.disconnect()
            }
        }
    }

    private fun stopPofraConnectServer() {
        connectExpiryRunnable?.let { connectExpiryHandler.removeCallbacks(it) }
        connectExpiryRunnable = null
        try { connectServerSocket?.close() } catch (_: Exception) { }
        connectServerSocket = null
        connectServerThread = null
        connectPin = ""
    }

    private fun showMainMenu() {
        val dark = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
        val surface = if (dark) Color.rgb(30, 24, 39) else Color.rgb(250, 248, 253)
        val primary = if (dark) Color.WHITE else Color.rgb(35, 29, 43)
        val secondary = if (dark) Color.rgb(185, 175, 200) else Color.rgb(95, 85, 108)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            setBackgroundColor(surface)
            layoutDirection = if (activeLanguage() == "ar") View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        }
        val title = TextView(this).apply {
            text = words("menu_title")
            textSize = 17f
            setTextColor(primary)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), dp(14))
        }
        root.addView(title, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        data class MenuAction(val label: String, val icon: Int, val action: () -> Unit)
        val items = mutableListOf(
            MenuAction(words("history"), android.R.drawable.ic_menu_recent_history) { showHistory() },
            MenuAction(words("favorites"), android.R.drawable.btn_star_big_on) { showFavoritesDialog() },
            MenuAction(words("saved_lists"), android.R.drawable.ic_menu_agenda) { showSavedPlaylists() },
            MenuAction(words("settings"), android.R.drawable.ic_menu_preferences) { showSettings() },
            MenuAction(words("about"), android.R.drawable.ic_menu_info_details) { showAbout() },
            MenuAction(words("terms"), android.R.drawable.ic_menu_view) { showLegalDocument("terms") },
            MenuAction(words("privacy"), android.R.drawable.ic_lock_lock) { showLegalDocument("privacy") }
        )

        if (privacyOptionsRequired) {
            items.add(MenuAction(words("privacy_options"), android.R.drawable.ic_menu_preferences) { showPrivacyOptionsForm() })
        }
        items.add(MenuAction(words("contact"), android.R.drawable.ic_menu_send) { showContact() })
        items.add(MenuAction(words("exit"), android.R.drawable.ic_lock_power_off) { confirmExit() })

        lateinit var menuDialog: AlertDialog
        items.forEach { item ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutDirection = if (activeLanguage() == "ar") View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
                setPadding(dp(12), 0, dp(12), 0)
                minimumHeight = dp(if (isTelevisionDevice) 62 else 50)
                isClickable = true
                isFocusable = true
                setBackgroundResource(android.R.drawable.list_selector_background)
                setOnClickListener { menuDialog.dismiss(); item.action() }
            }
            val icon = ImageView(this).apply {
                setImageResource(item.icon)
                imageTintList = android.content.res.ColorStateList.valueOf(secondary)
                scaleType = ImageView.ScaleType.FIT_CENTER
                contentDescription = null
            }
            row.addView(icon, LinearLayout.LayoutParams(dp(24), dp(24)).apply {
                if (activeLanguage() == "ar") leftMargin = dp(12) else rightMargin = dp(12)
            })
            val label = TextView(this).apply {
                text = item.label
                textSize = if (isTelevisionDevice) 18f else 15f
                setTextColor(primary)
                gravity = if (activeLanguage() == "ar") Gravity.RIGHT or Gravity.CENTER_VERTICAL else Gravity.LEFT or Gravity.CENTER_VERTICAL
                maxLines = 2
                ellipsize = android.text.TextUtils.TruncateAt.END
                includeFontPadding = true
            }
            row.addView(label, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            content.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(if (isTelevisionDevice) 62 else 50)))
        }
        val nativeCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(if (dark) Color.rgb(43, 35, 55) else Color.rgb(239, 234, 246))
                setStroke(dp(1), if (dark) Color.rgb(76, 62, 94) else Color.rgb(218, 208, 230))
            }
            visibility = View.GONE
        }
        val adLabel = TextView(this).apply {
            text = words("ad_label")
            textSize = 10f
            setTextColor(secondary)
            setPadding(0, 0, 0, dp(5))
        }
        nativeCard.addView(adLabel)
        val isLandscapeMenu = !isTelevisionDevice &&
            resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        if (!isLandscapeMenu) {
            // Keep the existing portrait layout unchanged.
            content.addView(
                nativeCard,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(132)).apply {
                    topMargin = dp(10)
                }
            )
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        if (isLandscapeMenu) {
            // In landscape the ad has its own footer slot; it cannot cover menu rows.
            root.addView(
                nativeCard,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(116)).apply {
                    topMargin = dp(8)
                }
            )
        }
        menuDialog = AlertDialog.Builder(this).setView(root).create()
        menuDialog.setOnDismissListener {
            menuNativeAd?.destroy()
            menuNativeAd = null
        }
        menuDialog.show()
        val menuWidth = if (isTelevisionDevice) {
            dp(560).coerceAtMost(resources.displayMetrics.widthPixels - dp(80))
        } else {
            (resources.displayMetrics.widthPixels - dp(36)).coerceAtLeast(dp(280))
        }
        val screenHeight = resources.displayMetrics.heightPixels
        val landscapeHeight = resources.configuration.orientation ==
            android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val desiredHeight = (screenHeight * if (landscapeHeight && !isTelevisionDevice) 0.92f else 0.82f).toInt()
        menuDialog.window?.setLayout(
            menuWidth,
            desiredHeight.coerceAtMost(screenHeight - dp(24)).coerceAtLeast(dp(240))
        )
        if (activeLanguage() == "ar") menuDialog.window?.decorView?.layoutDirection = View.LAYOUT_DIRECTION_RTL
        if (!isTelevisionDevice) {
            loadMenuNativeAd(nativeCard, primary, secondary, dark)
        } else {
            nativeCard.visibility = View.GONE
        }
    }

    private fun loadMenuNativeAd(container: LinearLayout, primary: Int, secondary: Int, dark: Boolean) {
        if (!adsInitialized || ageGroup == null || isTelevisionDevice) return
        val adUnit = if (USE_TEST_ADS) TEST_NATIVE_AD_UNIT_ID else NATIVE_AD_UNIT_ID
        val adLoader = AdLoader.Builder(this, adUnit)
            .forNativeAd { nativeAd ->
                runOnUiThread {
                    if (isFinishing || isDestroyed || !container.isAttachedToWindow) {
                        nativeAd.destroy()
                        return@runOnUiThread
                    }
                    menuNativeAd?.destroy()
                    menuNativeAd = nativeAd
                    val nativeView = NativeAdView(this@MainActivity).apply {
                        setPadding(dp(4), dp(2), dp(4), dp(2))
                        layoutDirection = if (activeLanguage() == "ar") View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
                    }
                    val row = LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                    }
                    // Use the static image asset, not MediaView, so an ad video cannot
                    // interrupt playback in the POFRA player.
                    val mediaImage = ImageView(this@MainActivity).apply {
                        scaleType = ImageView.ScaleType.CENTER_CROP
                    }
                    row.addView(mediaImage, LinearLayout.LayoutParams(dp(64), dp(52)).apply { marginEnd = dp(8) })
                    val icon = ImageView(this@MainActivity).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
                    row.addView(icon, LinearLayout.LayoutParams(dp(36), dp(36)).apply { marginEnd = dp(8) })
                    val textColumn = LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.VERTICAL
                        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    }
                    val headline = TextView(this@MainActivity).apply {
                        textSize = 13f
                        setTextColor(primary)
                        maxLines = 2
                        typeface = android.graphics.Typeface.DEFAULT_BOLD
                    }
                    val body = TextView(this@MainActivity).apply {
                        textSize = 11f
                        setTextColor(secondary)
                        maxLines = 2
                        setPadding(0, dp(3), 0, 0)
                    }
                    val cta = Button(this@MainActivity).apply {
                        textSize = 11f
                        isAllCaps = false
                        minHeight = dp(34)
                        setPadding(dp(8), 0, dp(8), 0)
                    }
                    textColumn.addView(headline)
                    textColumn.addView(body)
                    row.addView(textColumn)
                    row.addView(cta, LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, dp(38)
                    ).apply { marginStart = dp(8) })
                    nativeView.addView(row, LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                    ))
                    nativeView.headlineView = headline
                    nativeView.bodyView = body
                    nativeView.iconView = icon
                    nativeView.imageView = mediaImage
                    nativeView.callToActionView = cta
                    headline.text = nativeAd.headline ?: ""
                    body.text = nativeAd.body ?: ""
                    cta.text = nativeAd.callToAction ?: ""
                    icon.setImageDrawable(nativeAd.icon?.drawable)
                    val imageDrawable = nativeAd.images?.firstOrNull()?.drawable
                    mediaImage.setImageDrawable(imageDrawable)
                    body.visibility = if (nativeAd.body.isNullOrBlank()) View.GONE else View.VISIBLE
                    icon.visibility = if (nativeAd.icon == null) View.GONE else View.VISIBLE
                    cta.visibility = if (nativeAd.callToAction.isNullOrBlank()) View.GONE else View.VISIBLE
                    mediaImage.visibility = if (imageDrawable == null) View.GONE else View.VISIBLE
                    nativeView.setNativeAd(nativeAd)
                    container.removeAllViews()
                    val label = TextView(this@MainActivity).apply {
                        text = words("ad_label")
                        textSize = 10f
                        setTextColor(secondary)
                        setPadding(dp(4), 0, dp(4), dp(4))
                    }
                    container.addView(label)
                    container.addView(nativeView, LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                    ))
                    container.visibility = View.VISIBLE
                }
            }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(adError: LoadAdError) {
                    Log.w("POFRA_ADS", "Menu native ad failed: $adError")
                }
            })
            .build()
        adLoader.loadAd(AdRequest.Builder().build())
    }

    private fun confirmExit() {

        AlertDialog.Builder(this)
            .setTitle(words("exit_title"))
            .setMessage(
                words("exit_question")
            )
            .setPositiveButton(words("exit_confirm")) { _, _ ->

                finish()
            }
            .setNegativeButton(words("cancel"), null)
            .show()
    }

    private fun showHistory() {

        if (history.isEmpty()) {

            showMessage(words("no_history"))

            return
        }

        AlertDialog.Builder(this)
            .setTitle(words("history"))
            .setItems(
                history.map { it.title }.toTypedArray()
            ) { _, which ->

                playEntry(history[which])
            }
            .setNegativeButton(words("close"), null)
            .show()
    }

    private fun showFavoritesDialog() {
        val dialog = AlertDialog.Builder(this)
            .setTitle(words("favorites"))
            .setNegativeButton(words("close"), null)
            .create()
        val surfaceColor = resolveThemeColor(
            com.google.android.material.R.attr.colorSurface,
            Color.TRANSPARENT
        )
        val onSurfaceColor = resolveThemeColor(
            com.google.android.material.R.attr.colorOnSurface,
            Color.BLACK
        )
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(8))
            setBackgroundColor(surfaceColor)
        }
        if (favorites.isEmpty()) {
            container.addView(TextView(this).apply {
                text = words("no_favorites")
                setTextColor(onSurfaceColor)
                setPadding(dp(8), dp(16), dp(8), dp(16))
            })
        } else {
            val scroll = ScrollView(this)
            val rows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            favorites.toList().forEach { entry ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dp(4), 0, dp(4))
                }
                val play = TextView(this).apply {
                    text = entry.title
                    textSize = 16f
                    setTextColor(onSurfaceColor)
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(10), dp(12), dp(8), dp(12))
                    isClickable = true
                    isFocusable = true
                    setOnClickListener { dialog.dismiss(); playEntry(entry) }
                }
                row.addView(play, LinearLayout.LayoutParams(0, dp(52), 1f))
                val open = Button(this).apply {
                    text = words("open")
                    contentDescription = words("open") + " " + entry.title
                    setOnClickListener { dialog.dismiss(); playEntry(entry) }
                }
                row.addView(open, LinearLayout.LayoutParams(dp(88), dp(48)))
                val remove = Button(this).apply {
                    text = words("delete")
                    contentDescription = words("delete") + " " + entry.title
                    setOnClickListener {
                        AlertDialog.Builder(this@MainActivity)
                            .setTitle(words("delete") + "? ")
                            .setMessage(entry.title)
                            .setPositiveButton(words("delete")) { _, _ ->
                                toggleFavorite(entry)
                                dialog.dismiss()
                                showFavoritesDialog()
                            }
                            .setNegativeButton(words("cancel"), null)
                            .show()
                    }
                }
                row.addView(remove, LinearLayout.LayoutParams(dp(88), dp(48)))
                rows.addView(row)
            }
            scroll.addView(rows)
            container.addView(scroll, LinearLayout.LayoutParams(-1, dp(300)))
        }
        dialog.setView(container)
        dialog.show()
    }

    private fun showAbout() {
        val content = when (activeLanguage()) {
            "en" -> """POFRA IPTV Media Player
YOUR MEDIA, YOUR WAY

POFRA is a media player designed to play users' own media files and M3U/M3U8 playlists that they provide or are authorized to use.

FEATURES
• M3U / M3U8 playlists
• Local media playback
• Favorites and playback history
• Saved playlists
• Channel logos when provided by the source
• Playback controls

IMPORTANT NOTICE
POFRA does not provide TV channels, movies, series, streams or subscriptions. Users are responsible for ensuring that the content they add is lawful and that they hold the necessary rights.

DEVELOPER
Harun Evik
N3WROZ Interactive (independent developer brand)
Web: $POFRA_WEBSITE_URL
GitHub: https://github.com/n3wroz
Email: n3wroz.dev@gmail.com

© N3WROZ Interactive""".trimIndent()
            "es" -> """POFRA IPTV Media Player
YOUR MEDIA, YOUR WAY

POFRA es un reproductor multimedia diseñado para reproducir archivos propios del usuario y listas M3U/M3U8 que proporcione o esté autorizado a utilizar.

FUNCIONES
• Listas M3U / M3U8
• Reproducción de archivos locales
• Favoritos e historial de reproducción
• Listas guardadas
• Logotipos de canales cuando la fuente los proporciona
• Controles de reproducción

AVISO IMPORTANTE
POFRA no proporciona canales de televisión, películas, series, emisiones ni suscripciones. El usuario es responsable de la legalidad del contenido que añade y de disponer de los derechos necesarios.

DESARROLLADOR
Harun Evik
N3WROZ Interactive (marca de desarrollador independiente)
Web: $POFRA_WEBSITE_URL
GitHub: https://github.com/n3wroz
Correo: n3wroz.dev@gmail.com

© N3WROZ Interactive""".trimIndent()
            "ar" -> """POFRA IPTV Media Player
وسائطك، بطريقتك

POFRA مشغل وسائط يتيح تشغيل ملفات المستخدم وقوائم M3U/M3U8 التي يضيفها أو يملك حق استخدامها.

الميزات
• قوائم تشغيل M3U / M3U8
• تشغيل ملفات الوسائط المحلية
• المفضلة وسجل التشغيل
• قوائم التشغيل المحفوظة
• شعارات القنوات عند توفرها من المصدر
• أدوات التحكم بالتشغيل

تنبيه مهم
لا يوفر POFRA قنوات تلفزيونية أو أفلامًا أو مسلسلات أو بثًا أو اشتراكات. يتحمل المستخدم مسؤولية قانونية المحتوى الذي يضيفه وامتلاك حقوق استخدامه.

المطور
Harun Evik
N3WROZ Interactive (علامة مطور مستقل)
الموقع: $POFRA_WEBSITE_URL
GitHub: https://github.com/n3wroz
البريد: n3wroz.dev@gmail.com

© N3WROZ Interactive""".trimIndent()
            else -> """POFRA IPTV Media Player
YOUR MEDIA, YOUR WAY

POFRA; kullanıcıların kendi medya dosyalarını ve sahip oldukları veya kullanma yetkisine sahip oldukları M3U/M3U8 oynatma listelerini oynatabilmeleri için geliştirilmiş bir medya oynatıcıdır.

ÖZELLİKLER
• M3U / M3U8 oynatma listeleri
• Yerel medya dosyalarını oynatma
• Favoriler ve oynatma geçmişi
• Kayıtlı oynatma listeleri
• Kanal logoları (kaynakta mevcutsa)
• Oynatma kontrolleri

ÖNEMLİ BİLGİLENDİRME
POFRA herhangi bir televizyon kanalı, film, dizi, yayın veya abonelik sağlamaz. Kullanıcılar ekledikleri içeriklerin hukuka uygunluğundan ve gerekli kullanım haklarına sahip olmaktan kendileri sorumludur.

GELİŞTİRİCİ
Harun Evik
N3WROZ Interactive (bağımsız geliştirici markası)
Web: $POFRA_WEBSITE_URL
GitHub: https://github.com/n3wroz
E-posta: n3wroz.dev@gmail.com

© N3WROZ Interactive""".trimIndent()
        }
        val versionName = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0.3"
        } catch (_: Exception) {
            "1.0.3"
        }
        val featureDetails = when (activeLanguage()) {
            "en" -> """
                VERSION
                $versionName

                CONNECTIVITY & PLAYBACK
                • Google Cast / Chromecast receiver support
                • POFRA Connect QR and security PIN pairing
                • Fit, Zoom and Fill display modes
                • Local media and network stream playback
                • Android phone, tablet and TV layouts

                FORMAT NOTE
                Playback support depends on the media codec and the capabilities of the Android device.
            """.trimIndent()
            "es" -> """
                VERSIÓN
                $versionName

                CONEXIÓN Y REPRODUCCIÓN
                • Compatibilidad con Google Cast / Chromecast
                • Emparejamiento POFRA Connect mediante QR y PIN
                • Modos de imagen Fit, Zoom y Fill
                • Reproducción de archivos locales y transmisiones de red
                • Interfaces para teléfonos, tabletas y Android TV

                NOTA SOBRE FORMATOS
                La reproducción depende del códec y de las capacidades del dispositivo Android.
            """.trimIndent()
            "ar" -> """
                الإصدار
                $versionName

                الاتصال والتشغيل
                • دعم Google Cast / Chromecast
                • الاقتران عبر QR ورمز PIN باستخدام POFRA Connect
                • أوضاع العرض Fit وZoom وFill
                • تشغيل الملفات المحلية والبث عبر الشبكة
                • واجهات للهواتف والأجهزة اللوحية وAndroid TV

                ملاحظة حول التنسيقات
                يعتمد التشغيل على برنامج الترميز وإمكانات جهاز Android.
            """.trimIndent()
            else -> """
                SÜRÜM
                $versionName

                BAĞLANTI VE OYNATMA ÖZELLİKLERİ
                • Google Cast / Chromecast desteği
                • QR kod ve güvenlik PIN'i ile POFRA Connect eşleştirmesi
                • Fit, Zoom ve Fill görüntüleme modları
                • Yerel medya dosyaları ve ağ üzerinden yayın oynatma
                • Android telefon, tablet ve Android TV arayüzleri

                FORMAT BİLGİSİ
                Oynatma desteği, medya codec'ine ve Android cihazının donanım/yazılım yeteneklerine bağlıdır.
            """.trimIndent()
        }
        showScrollableInfoDialog(
            title = words("about_title"),
            message = "$content\n\n$featureDetails",
            onPositive = { showContact() }
        )
    }

    private fun showLegalDocument(type: String) {
        val isTerms = type == "terms"
        val title = if (isTerms) words("terms") else words("privacy")
        val content = if (isTerms) userAgreementText() else privacyPolicyText()
        val onlineLabel = when (activeLanguage()) {
            "en" -> "Open web page"
            "es" -> "Abrir página web"
            "ar" -> "فتح صفحة الويب"
            else -> "Web sayfasını aç"
        }
        showScrollableInfoDialog(
            title,
            content,
            { openExternalUrl(legalDocumentUrl(isTerms)) },
            onlineLabel
        )
    }

    private fun legalDocumentUrl(isTerms: Boolean): String = when (activeLanguage()) {
        "en" -> if (isTerms) {
            "https://n3wroz.com.tr/en/terms-of-use.html"
        } else {
            "https://n3wroz.com.tr/en/privacy-policy.html"
        }
        "es" -> if (isTerms) {
            "https://n3wroz.com.tr/terms-of-use-es.html"
        } else {
            "https://n3wroz.com.tr/privacy-policy-es.html"
        }
        "ar" -> if (isTerms) {
            "https://n3wroz.com.tr/terms-of-use-ar.html"
        } else {
            "https://n3wroz.com.tr/privacy-policy-ar.html"
        }
        else -> if (isTerms) {
            "https://n3wroz.com.tr/terms-of-use-tr.html"
        } else {
            "https://n3wroz.com.tr/privacy-policy-tr.html"
        }
    }
    private fun userAgreementText(): String = when (activeLanguage()) {
        "en" -> """POFRA IPTV MEDIA PLAYER – USER AGREEMENT AND TERMS OF USE
Last updated: 27 November 2026

1. SCOPE
These terms govern the use of POFRA IPTV Media Player software made available under the N3WROZ Interactive developer brand. By installing or using the app, you agree to these terms. If you do not agree, stop using the app and uninstall it from your device.

2. PURPOSE OF THE APP
POFRA IPTV Media Player is a media player that helps users play media files stored on their own devices and media, M3U, or M3U8 links they provide. The app itself does not provide TV channels, films, series, live broadcasts, subscriptions, or a content catalogue. External content accessed through the app is supplied by the relevant third-party sources.

3. LICENSE TO USE
You are granted a limited, non-exclusive, non-transferable, revocable permission to use the app for personal and lawful purposes in accordance with these terms. Rights in the app's source code, design, brand, logo, and other developer-owned materials remain with their respective rights holders. These terms do not transfer ownership of the app or any trademark rights to the user.
Except to the extent permitted by mandatory applicable law, you must not copy, modify, distribute, rent, reverse engineer, or attempt to circumvent security measures in the app.

4. USER RESPONSIBILITIES
POFRA Connect lets Android phones, tablets, and Android TV devices act as sender or receiver on the same local Wi-Fi network. The receiving device displays its own temporary QR code and six-digit PIN (valid for up to 10 minutes and refreshable); the sender scans it and transfers a media URL and title. The receiving device plays the media directly from the source URL; the file itself is not uploaded to the app server. Only connect devices you own or are authorized to use. Keep the QR code and PIN private. Google Cast may send supported media links to compatible receivers under Google's and the receiver's terms. POFRA Connect transfers media links, not the entire phone or computer screen.
You are responsible for having all rights and permissions needed to use the media files, URLs, and playlists you add. You must comply with copyright, intellectual property, privacy, personality rights, and other applicable laws. Accessing unlawful content, recording, reproducing, publishing, or sharing it is your responsibility.
Do not provide access credentials to untrusted sources or add malicious, harmful, or unlawful links. The app does not verify that every link added by a user is safe or lawful.

Age screening and advertising: On first use, the app asks for a date of birth to determine an age category. The date is processed on the device and is not stored or sent to POFRA; only the age category is saved locally. Under-18 ad requests use child-protective settings, but these settings do not filter user-added streams. Parents or guardians should supervise external media sources used by minors.
5. THIRD-PARTY CONTENT AND SERVICES
The relevant providers are responsible for the content, availability, quality, accuracy, continuity, and legality of external media sources. The developer does not control, operate, or endorse those sources. Third-party services may be subject to their own terms of use and privacy policies. Review those terms before using such services.

6. PROHIBITED USE
You must not use the app for unlawful activity, infringement of others' rights, distribution of malicious software, compromising the security of the app or networks, unauthorized access, or overloading a service. Do not engage in conduct that disrupts the app's normal operation or infringes the rights of others.

6.1 COPYRIGHT AND INTELLECTUAL PROPERTY NOTICES
POFRA does not host, select, verify, endorse, or distribute media files, URLs, or playlists added by users, and it does not grant licences or broadcasting rights to that content. The app is not designed to bypass DRM or other technical access or protection measures. You must not use the app for unauthorized access, circumvention of protection measures, unauthorized copying, recording, retransmission, or sharing. If you believe that content or a use infringes your copyright or other intellectual property rights, send a notice to n3wroz.dev@gmail.com identifying your rights and providing the relevant URL or sufficient details of the material concerned. Notices will be reviewed reasonably, and appropriate action will be taken regarding material or functionality under the developer's control. External media sources and their content are not controlled by the developer.

7. UPDATES AND AVAILABILITY
App features, compatibility, and these terms may change over time. Interruptions, delays, or incompatibility may result from external streams, internet connectivity, device capabilities, or third-party services. The developer does not guarantee that a particular external stream or file will work on every device. Updates may be distributed through the app store and device mechanisms.

8. LIABILITY AND CONSUMER RIGHTS
Subject to mandatory applicable law and non-waivable consumer rights, the app is provided on an “as available” basis. The developer does not guarantee uninterrupted availability, accuracy, or security of third-party content, links, or services outside the developer's control.
Nothing in these terms excludes or limits liability that cannot lawfully be excluded or limited, liability arising from wilful misconduct or gross negligence where such limitation is prohibited, or mandatory consumer rights. To the extent permitted by applicable law, users remain responsible for their use of the app and for choosing the sources they add.

9. TERMINATION
You may stop using the app by uninstalling it from your device. If you breach these terms, the developer may restrict access to or distribution of the app in accordance with applicable law. The reviewed app does not provide user accounts, so no account-closure process applies.

10. PRIVACY
The processing of personal and device information is described in the Privacy Policy available in the app and on the public webpage designated by the publisher. Review that policy before using the app.

11. CHANGES AND APPLICABLE LAW
These terms may be updated when the app, services, or applicable requirements change. The current text is made available in the app. These terms are subject to mandatory applicable law and non-waivable consumer rights; competent authorities and courts are determined under the applicable law.

12. DEVELOPER AND CONTACT
Developer: Harun Evik
Developer brand: N3WROZ Interactive
Email: n3wroz.dev@gmail.com
Official website: https://n3wroz.com.tr/
POFRA product page: https://n3wroz.com.tr/pofra-media-player/

These terms are an informational agreement for app use. Legal review may be needed to account for mandatory consumer and contract laws in the countries where the app is distributed.""".trimIndent()
        "es" -> """POFRA IPTV MEDIA PLAYER – ACUERDO DE USUARIO Y CONDICIONES DE USO
Última actualización: 27 de noviembre de 2026

1. ÁMBITO
Estas condiciones regulan el uso del software POFRA IPTV Media Player, ofrecido bajo la marca de desarrollador N3WROZ Interactive. Al instalar o utilizar la aplicación, acepta estas condiciones. Si no está de acuerdo, deje de utilizarla y desinstálela.

2. FINALIDAD DE LA APLICACIÓN
POFRA IPTV Media Player es un reproductor que permite reproducir archivos multimedia almacenados en el dispositivo del usuario y enlaces multimedia o listas M3U/M3U8 que este proporcione. La aplicación no ofrece canales de televisión, películas, series, emisiones en directo, suscripciones ni un catálogo de contenidos. El contenido externo al que se accede mediante la aplicación procede de los proveedores correspondientes.

3. LICENCIA DE USO
Se concede al usuario un permiso limitado, no exclusivo, intransferible y revocable para utilizar la aplicación con fines personales y lícitos conforme a estas condiciones. Los derechos sobre el código fuente, diseño, marca, logotipo y demás elementos propiedad del desarrollador permanecen en manos de sus respectivos titulares. Estas condiciones no transfieren al usuario la propiedad de la aplicación ni derechos sobre marcas.
Salvo en la medida permitida por la legislación imperativa aplicable, no está permitido copiar, modificar, distribuir, alquilar, realizar ingeniería inversa ni intentar eludir las medidas de seguridad de la aplicación.

4. RESPONSABILIDADES DEL USUARIO
POFRA Connect permite que teléfonos Android, tabletas y dispositivos Android TV actúen como emisor o receptor en la misma red Wi-Fi local. El receptor muestra su propio código QR temporal y un PIN de seis dígitos (válido hasta 10 minutos y renovable); el emisor lo escanea y transfiere una URL multimedia y su título. El receptor reproduce el contenido directamente desde la URL de origen; el archivo no se carga en el servidor de la aplicación. Conecte únicamente dispositivos propios o autorizados y mantenga privado el código QR y el PIN. Google Cast puede enviar enlaces compatibles a receptores compatibles conforme a las condiciones de Google y del receptor. POFRA Connect transfiere enlaces multimedia, no toda la pantalla del teléfono u ordenador.
El usuario es responsable de disponer de todos los derechos y permisos necesarios para utilizar los archivos multimedia, URL y listas que añada. Debe cumplir las leyes de derechos de autor, propiedad intelectual, privacidad, derechos de la personalidad y demás normas aplicables. El acceso a contenido ilícito, su grabación, reproducción, publicación o difusión es responsabilidad del usuario.
No proporcione credenciales a fuentes que no sean de confianza ni añada enlaces maliciosos, dañinos o ilícitos. La aplicación no verifica que todos los enlaces añadidos sean seguros o legales.

Verificación de edad y publicidad: En el primer uso, la aplicación solicita la fecha de nacimiento para determinar una categoría de edad. La fecha se procesa en el dispositivo y no se guarda ni se envía a POFRA; solo se conserva localmente la categoría de edad. Las solicitudes de anuncios para menores de 18 años utilizan ajustes de protección infantil, pero estos ajustes no filtran las emisiones añadidas por el usuario. Los padres o tutores deben supervisar las fuentes multimedia externas utilizadas por menores.
5. CONTENIDO Y SERVICIOS DE TERCEROS
Los proveedores correspondientes son responsables del contenido, disponibilidad, calidad, exactitud, continuidad y legalidad de las fuentes multimedia externas. El desarrollador no controla, opera ni respalda esas fuentes. Los servicios de terceros pueden estar sujetos a sus propias condiciones de uso y políticas de privacidad. Revise esas condiciones antes de utilizarlos.

6. USO PROHIBIDO
No utilice la aplicación para actividades ilícitas, infringir derechos ajenos, distribuir software malicioso, comprometer la seguridad de la aplicación o de las redes, obtener acceso no autorizado o sobrecargar un servicio. Evite cualquier conducta que altere el funcionamiento normal de la aplicación o vulnere derechos de terceros.

6.1 AVISOS SOBRE DERECHOS DE AUTOR Y PROPIEDAD INTELECTUAL
POFRA no aloja, selecciona, verifica, respalda ni distribuye archivos multimedia, URL o listas añadidos por los usuarios, ni concede licencias o derechos de emisión sobre ese contenido. La aplicación no está diseñada para eludir DRM ni otras medidas técnicas de acceso o protección. No debe utilizarse para obtener acceso no autorizado, eludir medidas de protección, copiar, grabar, retransmitir o compartir contenido sin autorización. Si considera que un contenido o uso infringe sus derechos de autor u otros derechos de propiedad intelectual, envíe una notificación a n3wroz.dev@gmail.com identificando sus derechos e indicando la URL pertinente o detalles suficientes del material. Las notificaciones se revisarán razonablemente y se tomarán las medidas adecuadas respecto del material o las funciones bajo el control del desarrollador. Las fuentes multimedia externas y su contenido no están bajo el control del desarrollador.

7. ACTUALIZACIONES Y DISPONIBILIDAD
Las funciones, la compatibilidad y estas condiciones pueden cambiar. Pueden producirse interrupciones, retrasos o incompatibilidades por emisiones externas, conexión a Internet, capacidades del dispositivo o servicios de terceros. El desarrollador no garantiza que una emisión o archivo externo concreto funcione en todos los dispositivos. Las actualizaciones pueden distribuirse mediante la tienda de aplicaciones y los mecanismos del dispositivo.

8. RESPONSABILIDAD Y DERECHOS DEL CONSUMIDOR
Sujeta a la legislación imperativa aplicable y a los derechos irrenunciables del consumidor, la aplicación se ofrece según su disponibilidad. El desarrollador no garantiza la disponibilidad ininterrumpida, exactitud ni seguridad de contenidos, enlaces o servicios de terceros que estén fuera de su control.
Ninguna disposición excluye o limita responsabilidades que no puedan excluirse o limitarse legalmente, responsabilidades por dolo o negligencia grave cuando la ley lo prohíba, ni derechos imperativos del consumidor. En la medida permitida por la ley, el usuario sigue siendo responsable del uso de la aplicación y de elegir las fuentes que añade.

9. FINALIZACIÓN
El usuario puede dejar de utilizar la aplicación desinstalándola. Si incumple estas condiciones, el desarrollador podrá restringir el acceso o la distribución de la aplicación conforme a la legislación aplicable. La versión revisada no ofrece cuentas de usuario, por lo que no existe un proceso de cierre de cuenta.

10. PRIVACIDAD
El tratamiento de información personal y del dispositivo se describe en la Política de privacidad disponible en la aplicación y en la página web pública designada por el editor. Consulte esa política antes de utilizar la aplicación.

11. CAMBIOS Y LEGISLACIÓN APLICABLE
Estas condiciones pueden actualizarse cuando cambien la aplicación, los servicios o los requisitos aplicables. El texto vigente estará disponible en la aplicación. Estas condiciones respetan la legislación imperativa y los derechos irrenunciables del consumidor; las autoridades y tribunales competentes se determinarán conforme a la legislación aplicable.

12. DESARROLLADOR Y CONTACTO
Desarrollador: Harun Evik
Marca del desarrollador: N3WROZ Interactive
Correo: n3wroz.dev@gmail.com
Sitio web oficial: https://n3wroz.com.tr/
Página de POFRA: https://n3wroz.com.tr/pofra-media-player/

Estas condiciones son un texto informativo de uso de la aplicación. Puede ser necesaria una revisión jurídica para adaptarlas a las normas imperativas de consumo y contratación de los países de distribución.""".trimIndent()
        "ar" -> """POFRA IPTV MEDIA PLAYER – اتفاقية المستخدم وشروط الاستخدام
آخر تحديث: 27 نوفمبر 2026

1. النطاق
تنظم هذه الشروط استخدام برنامج POFRA IPTV Media Player المقدم تحت علامة المطور N3WROZ Interactive. بتثبيت التطبيق أو استخدامه، فإنك توافق على هذه الشروط. إذا لم توافق، فتوقف عن استخدام التطبيق وأزله من جهازك.

2. الغرض من التطبيق
POFRA IPTV Media Player مشغل وسائط يساعد المستخدم على تشغيل ملفات الوسائط المخزنة على جهازه والروابط أو قوائم M3U/M3U8 التي يقدمها. لا يوفر التطبيق قنوات تلفزيونية أو أفلامًا أو مسلسلات أو بثًا مباشرًا أو اشتراكات أو كتالوج محتوى. ويأتي المحتوى الخارجي الذي يتم الوصول إليه عبر التطبيق من المصادر الخارجية المعنية.

3. ترخيص الاستخدام
يُمنح المستخدم إذنًا محدودًا وغير حصري وغير قابل للتحويل وقابلًا للإلغاء لاستخدام التطبيق لأغراض شخصية وقانونية وفقًا لهذه الشروط. وتظل الحقوق المتعلقة بالشفرة المصدرية والتصميم والعلامة والشعار والمواد الأخرى المملوكة للمطور لدى أصحاب الحقوق المعنيين. ولا تنقل هذه الشروط ملكية التطبيق أو أي حقوق علامة تجارية إلى المستخدم.
باستثناء الحدود التي يسمح بها القانون الإلزامي المعمول به، يُحظر نسخ التطبيق أو تعديله أو توزيعه أو تأجيره أو إجراء هندسة عكسية له أو محاولة تجاوز تدابير الأمان فيه.

4. مسؤوليات المستخدم
يتيح POFRA Connect لهواتف Android والأجهزة اللوحية وأجهزة Android TV العمل كمرسل أو مستقبل على شبكة Wi-Fi المحلية نفسها. يعرض جهاز الاستقبال رمز QR خاصاً به ورمز PIN مؤقتاً من ستة أرقام (صالح لمدة تصل إلى 10 دقائق ويمكن تجديده)؛ ويمسحه جهاز الإرسال لنقل رابط الوسائط وعنوانها. يشغّل جهاز الاستقبال الوسائط مباشرة من رابط المصدر؛ ولا يتم رفع الملف إلى خادم التطبيق. اتصل فقط بالأجهزة التي تملكها أو لديك إذن باستخدامها، واحتفظ برمز QR وPIN بشكل خاص. قد يرسل Google Cast روابط الوسائط المدعومة إلى أجهزة استقبال متوافقة وفقاً لشروط Google والجهاز المستقبل. ينقل POFRA Connect روابط الوسائط وليس شاشة الهاتف أو الكمبيوتر بالكامل.
يتحمل المستخدم مسؤولية امتلاك جميع الحقوق والأذونات اللازمة لاستخدام ملفات الوسائط وعناوين URL وقوائم التشغيل التي يضيفها. ويجب عليه الالتزام بقوانين حقوق النشر والملكية الفكرية والخصوصية والحقوق الشخصية وغيرها من القوانين المعمول بها. ويتحمل المستخدم مسؤولية الوصول إلى المحتوى غير القانوني أو تسجيله أو نسخه أو نشره أو مشاركته.
لا تقدم بيانات اعتماد الوصول إلى مصادر غير موثوقة ولا تضف روابط ضارة أو خبيثة أو غير قانونية. لا يتحقق التطبيق من أن كل رابط يضيفه المستخدم آمن أو قانوني.

التحقق من العمر والإعلانات: عند الاستخدام الأول، يطلب التطبيق تاريخ الميلاد لتحديد الفئة العمرية. تتم معالجة التاريخ على الجهاز ولا يُحفظ ولا يُرسل إلى POFRA؛ ويتم حفظ فئة العمر فقط محليًا. تستخدم طلبات الإعلانات للمستخدمين دون 18 عامًا إعدادات وقائية للأطفال، لكن هذه الإعدادات لا تصفي البث الذي يضيفه المستخدم. ينبغي للوالدين أو الأوصياء الإشراف على مصادر الوسائط الخارجية التي يستخدمها القاصرون.
5. محتوى وخدمات الجهات الخارجية
يتحمل المزودون المعنيون مسؤولية محتوى مصادر الوسائط الخارجية وتوفرها وجودتها ودقتها واستمراريتها وقانونيتها. لا يتحكم المطور في هذه المصادر ولا يشغلها ولا يقرّها. وقد تخضع خدمات الجهات الخارجية لشروط استخدام وسياسات خصوصية خاصة بها. راجع تلك الشروط قبل استخدام هذه الخدمات.

6. الاستخدام المحظور
يُحظر استخدام التطبيق في أنشطة غير قانونية أو لانتهاك حقوق الآخرين أو توزيع برامج ضارة أو الإضرار بأمن التطبيق أو الشبكات أو الحصول على وصول غير مصرح به أو تحميل خدمة فوق طاقتها. تجنب أي سلوك يعطل التشغيل الطبيعي للتطبيق أو ينتهك حقوق الآخرين.

6.1 إشعارات حقوق النشر والملكية الفكرية
لا يستضيف POFRA ملفات الوسائط أو عناوين URL أو قوائم التشغيل التي يضيفها المستخدمون، ولا يختارها أو يتحقق منها أو يوصي بها أو يوزعها، ولا يمنح تراخيص أو حقوق بث لتلك المحتويات. لم يُصمم التطبيق لتجاوز DRM أو غيرها من تدابير الوصول أو الحماية التقنية. يُحظر استخدام التطبيق للوصول غير المصرح به أو تجاوز تدابير الحماية أو النسخ أو التسجيل أو إعادة البث أو المشاركة دون إذن. إذا كنت تعتقد أن محتوى أو استخدامًا ما ينتهك حقوق النشر أو حقوق الملكية الفكرية الأخرى الخاصة بك، فأرسل إشعارًا إلى n3wroz.dev@gmail.com يوضح حقوقك ويتضمن عنوان URL المعني أو تفاصيل كافية عن المادة. ستتم مراجعة الإشعارات بصورة معقولة، وسيُتخذ الإجراء المناسب بشأن المواد أو الوظائف الخاضعة لسيطرة المطور. مصادر الوسائط الخارجية ومحتوياتها ليست تحت سيطرة المطور.

7. التحديثات والتوفر
قد تتغير ميزات التطبيق وتوافقه وهذه الشروط بمرور الوقت. وقد تحدث انقطاعات أو تأخيرات أو مشكلات توافق بسبب البث الخارجي أو الاتصال بالإنترنت أو قدرات الجهاز أو خدمات الجهات الخارجية. لا يضمن المطور تشغيل بث أو ملف خارجي معين على كل جهاز. وقد يتم توزيع التحديثات من خلال متجر التطبيقات وآليات الجهاز.

8. المسؤولية وحقوق المستهلك
مع مراعاة القوانين الإلزامية المعمول بها وحقوق المستهلك التي لا يجوز التنازل عنها، يتم توفير التطبيق بحسب توفره. ولا يضمن المطور استمرار أو دقة أو أمان محتوى أو روابط أو خدمات الجهات الخارجية الخارجة عن سيطرته.
لا يجوز تفسير أي حكم في هذه الشروط على أنه يستبعد أو يحد من مسؤولية لا يجوز استبعادها أو الحد منها قانونًا، أو المسؤولية الناتجة عن سوء السلوك المتعمد أو الإهمال الجسيم حيث يحظر القانون ذلك، أو حقوق المستهلك الإلزامية. وفي الحدود التي يسمح بها القانون، يظل المستخدم مسؤولًا عن استخدام التطبيق واختيار المصادر التي يضيفها.

9. الإنهاء
يمكن للمستخدم التوقف عن استخدام التطبيق بإلغاء تثبيته من جهازه. وإذا خالف المستخدم هذه الشروط، يجوز للمطور تقييد الوصول إلى التطبيق أو توزيعه وفقًا للقانون المعمول به. ولا يوفر الإصدار الذي تمت مراجعته حسابات للمستخدمين، ولذلك لا توجد عملية لإغلاق الحساب.

10. الخصوصية
تُشرح معالجة المعلومات الشخصية ومعلومات الجهاز في سياسة الخصوصية المتاحة داخل التطبيق وعلى صفحة الويب العامة التي يحددها الناشر. يرجى مراجعة تلك السياسة قبل استخدام التطبيق.

11. التغييرات والقانون المعمول به
قد يتم تحديث هذه الشروط عند تغيير التطبيق أو الخدمات أو المتطلبات المعمول بها. يتوفر النص الحالي داخل التطبيق. وتخضع هذه الشروط للقوانين الإلزامية وحقوق المستهلك التي لا يجوز التنازل عنها؛ وتُحدد الجهات والمحاكم المختصة وفقًا للقانون المعمول به.

12. المطور والتواصل
المطور: Harun Evik
علامة المطور: N3WROZ Interactive
البريد الإلكتروني: n3wroz.dev@gmail.com
الموقع الإلكتروني الرسمي: https://n3wroz.com.tr/
صفحة POFRA: https://n3wroz.com.tr/pofra-media-player/

هذه الشروط نص معلوماتي لاستخدام التطبيق. وقد تكون هناك حاجة إلى مراجعة قانونية لمواءمتها مع قواعد حماية المستهلك والتعاقد الإلزامية في بلدان التوزيع.""".trimIndent()
        else -> """POFRA IPTV MEDIA PLAYER – KULLANICI SÖZLEŞMESİ VE KULLANIM KOŞULLARI
Son güncelleme: 27 Kasım 2026

1. SÖZLEŞMENİN KAPSAMI
Bu koşullar, N3WROZ Interactive geliştirici markası altında sunulan POFRA IPTV Media Player yazılımının kullanımını düzenler. Uygulamayı yükleyerek veya kullanarak bu koşulları kabul etmiş olursunuz. Kabul etmiyorsanız uygulamayı kullanmayı bırakıp cihazınızdan kaldırın.

2. UYGULAMANIN AMACI
POFRA IPTV Media Player; kullanıcının kendi cihazında bulunan medya dosyalarını ve kendi sağladığı medya, M3U veya M3U8 bağlantılarını oynatmasına yardımcı olan bir medya oynatıcıdır. Uygulama kendi başına televizyon kanalı, film, dizi, canlı yayın, abonelik veya içerik kataloğu sağlamaz. Uygulama üzerinden erişilen harici içerikler ilgili üçüncü taraf kaynaklar tarafından sunulur.

3. KULLANIM LİSANSI
Kullanıcıya, bu koşullara uygun şekilde uygulamayı kişisel ve hukuka uygun amaçlarla kullanması için sınırlı, münhasır olmayan, devredilemeyen ve geri alınabilir bir kullanım izni verilir. Uygulamanın kaynak kodu, tasarımı, markası, logosu ve geliştiriciye ait diğer unsurlar üzerindeki haklar ilgili hak sahiplerinde kalır. Bu sözleşme kullanıcıya uygulamanın mülkiyetini veya marka haklarını devretmez.
Yürürlükteki emredici mevzuatın izin verdiği sınırlar dışında uygulamayı kopyalamak, değiştirmek, dağıtmak, kiralamak, tersine mühendislik yapmak veya güvenlik önlemlerini aşmaya çalışmak yasaktır.

4. KULLANICININ SORUMLULUKLARI
POFRA Connect, Android telefon, tablet ve Android TV cihazlarının aynı yerel Wi-Fi ağında gönderici veya alıcı olarak çalışmasını sağlar. Alıcı cihaz kendine özel, geçici bir QR kodu ve altı haneli PIN gösterir (en fazla 10 dakika geçerlidir ve yenilenebilir); gönderici cihaz bu kodu tarayarak medya URL'sini ve başlığını aktarır. Alıcı cihaz medyayı doğrudan kaynak URL'den oynatır; dosyanın kendisi uygulama sunucusuna yüklenmez. Yalnızca size ait veya kullanma yetkiniz bulunan cihazları bağlayın. QR kodunu ve PIN'i gizli tutun. Google Cast, desteklenen medya bağlantılarını Google'ın ve alıcının koşullarına tabi olarak uyumlu alıcılara gönderebilir. POFRA Connect medya bağlantısını aktarır; telefon veya bilgisayar ekranının tamamını yansıtmaz.
Kullanıcı, uygulamaya eklediği medya dosyalarını, URL'leri ve oynatma listelerini kullanmak için gerekli izin ve haklara sahip olduğunu kabul eder. Kullanıcı; telif hakkı, fikrî mülkiyet, kişilik hakları, mahremiyet ve diğer uygulanabilir mevzuata uymaktan sorumludur. Hukuka aykırı içeriğe erişim, içeriğin kaydedilmesi, çoğaltılması, yayımlanması veya başkalarıyla paylaşılması kullanıcının sorumluluğundadır.
Kullanıcı, güvenmediği kaynaklara erişim bilgisi vermemeli; kötü amaçlı, zararlı veya hukuka aykırı bağlantılar eklememelidir. Uygulama, kullanıcının eklediği her bağlantının güvenli veya hukuka uygun olduğunu doğrulamaz.

Yaş doğrulama ve reklamlar: İlk kullanımda uygulama yaş kategorisini belirlemek için doğum tarihi ister. Tarih cihazda işlenir; POFRA'ya gönderilmez veya saklanmaz, yalnızca yaş kategorisi cihazda tutulur. 18 yaş altı reklam istekleri çocuk koruma ayarlarıyla gönderilir; ancak bu ayarlar kullanıcının eklediği yayınları filtrelemez. Reşit olmayanların kullandığı harici medya kaynaklarını ebeveyn veya vasiler gözetmelidir.
5. ÜÇÜNCÜ TARAF İÇERİKLER VE HİZMETLER
Harici medya kaynaklarının içeriği, erişilebilirliği, kalitesi, doğruluğu, sürekliliği ve hukuka uygunluğu ilgili sağlayıcıların sorumluluğundadır. Geliştirici bu kaynakları kontrol etmez, işletmez veya onaylamaz. Üçüncü taraf hizmetleri kendi kullanım koşullarına ve gizlilik politikalarına tabi olabilir. Kullanıcı, bu hizmetleri kullanmadan önce ilgili koşulları incelemelidir.

6. KABUL EDİLEMEZ KULLANIM
Uygulama; hukuka aykırı faaliyet, başkalarının haklarını ihlal etme, zararlı yazılım yayma, uygulamanın veya ağların güvenliğini bozma, yetkisiz erişim sağlama ya da hizmeti aşırı yükleme amacıyla kullanılamaz. Kullanıcı, uygulamanın normal çalışmasını veya diğer kullanıcıların haklarını olumsuz etkileyecek davranışlardan kaçınmalıdır.

6.1 TELİF HAKKI VE FİKRÎ MÜLKİYET BİLDİRİMLERİ
POFRA, kullanıcıların eklediği medya dosyalarını, URL'leri veya oynatma listelerini barındırmaz, seçmez, doğrulamaz, onaylamaz ya da dağıtmaz ve bu içerikler için lisans veya yayın hakkı vermez. Uygulama, DRM veya başka teknik erişim ya da koruma önlemlerini aşmak amacıyla tasarlanmamıştır. Uygulama; yetkisiz erişim, korumaların aşılması, izinsiz çoğaltma, kayıt, yeniden iletim veya paylaşım amacıyla kullanılamaz. Bir içeriğin veya kullanımın telif ya da başka fikrî mülkiyet haklarınızı ihlal ettiğini düşünüyorsanız n3wroz.dev@gmail.com adresine hak sahipliğinizi ve iddianıza konu içeriğin bağlantısını veya yeterli ayrıntılarını içeren bir bildirim gönderin. Bildirimler makul şekilde incelenir; geliştiricinin kontrolündeki materyal veya işlevlerle ilgili uygun işlem yapılır. Harici medya kaynakları ve bunların içerikleri geliştiricinin kontrolünde değildir.

7. GÜNCELLEMELER VE ERİŞİLEBİLİRLİK
Uygulama özellikleri, uyumluluk ve bu koşullar zaman içinde güncellenebilir. Harici yayınlar, internet bağlantısı, cihaz özellikleri veya üçüncü taraf hizmetler nedeniyle kesinti, gecikme ya da uyumsuzluk yaşanabilir. Geliştirici belirli bir harici yayının veya dosyanın her cihazda çalışacağını garanti etmez. Güncellemeler, uygulama mağazasının ve cihazın sunduğu yöntemlerle dağıtılabilir.

8. SORUMLULUK VE TÜKETİCİ HAKLARI
Uygulama, yürürlükteki emredici mevzuat ve tüketicinin vazgeçilemeyen hakları saklı kalmak üzere, mevcut hâliyle ve erişilebilir olduğu ölçüde sunulur. Geliştirici, kontrolü dışındaki üçüncü taraf içeriklerin, bağlantıların veya hizmetlerin kesintisizliği, doğruluğu ya da güvenliği konusunda garanti vermez.
Hiçbir hüküm, kanunen sınırlandırılamayan sorumluluğu, kasıt veya ağır kusurdan doğan sorumluluğu ya da tüketicinin emredici haklarını ortadan kaldıracak şekilde yorumlanamaz. Uygulanabilir mevzuatın izin verdiği ölçüde, kullanıcı uygulamayı kullanma ve eklediği kaynakları seçme sorumluluğunu taşır.

9. SÖZLEŞMENİN SONA ERMESİ
Kullanıcı uygulamayı cihazından kaldırarak kullanımını sona erdirebilir. Kullanıcı bu koşulları ihlal ederse geliştirici, yürürlükteki mevzuata uygun olarak uygulamaya erişimi veya dağıtımı kısıtlayabilir. Uygulamada kullanıcı hesabı bulunmadığından hesap kapatma süreci uygulanmaz.

10. GİZLİLİK
Kişisel verilerin ve cihaz bilgilerinin işlenmesi, uygulama içindeki ve yayıncının belirlediği web sayfasındaki Gizlilik Politikası'nda açıklanır. Kullanıcı, uygulamayı kullanmadan önce bu metni incelemelidir.

11. DEĞİŞİKLİKLER VE UYGULANACAK HUKUK
Bu koşullar uygulama, hizmetler veya mevzuat değiştiğinde güncellenebilir. Güncel metin uygulama içinde sunulur. Bu koşullar, uygulanabilir emredici hukuk kuralları ve tüketicinin zorunlu hakları saklı kalmak üzere değerlendirilir; uyuşmazlıklarda yetkili merciler ve mahkemeler ilgili mevzuata göre belirlenir.

12. GELİŞTİRİCİ VE İLETİŞİM
Geliştirici: Harun Evik
Geliştirici markası: N3WROZ Interactive
E-posta: n3wroz.dev@gmail.com
Resmî web sitesi: https://n3wroz.com.tr/
POFRA ürün sayfası: https://n3wroz.com.tr/pofra-media-player/

Bu sözleşme bilgilendirme ve kullanım koşulları metnidir. Dağıtım yapılacak ülkelerdeki zorunlu tüketici ve sözleşme mevzuatına göre hukuki inceleme gerekebilir.""".trimIndent()
    }

    private fun privacyPolicyText(): String = when (activeLanguage()) {
        "en" -> """POFRA IPTV MEDIA PLAYER – PRIVACY POLICY
Last updated: 28 November 2026

1. SCOPE AND APP FUNCTION
POFRA IPTV Media Player plays media files selected by the user on their device and media, M3U, or M3U8 links supplied by the user. The app does not itself provide TV channels, films, series, broadcasts, subscriptions, or media content. This policy describes the data practices of the current version of POFRA IPTV Media Player.

2. INFORMATION STORED ON THE DEVICE
The app stores user-saved playlist sources and links, favorites, playback history, and app preferences such as language in Android app-specific storage. A playlist URL supplied by a user may contain a username, password, access token, or other sensitive URL parameters. Users should add only trusted sources and take care when sharing playlist links.
POFRA does not provide user accounts, developer-operated cloud synchronization, or developer-hosted playlist storage. Android app backup is disabled in the project manifest. Local information can be removed by deleting the relevant entries in the app, clearing the app's storage in Android settings, or uninstalling the app.

3. MEDIA LINKS AND FILE ACCESS
When a user opens an internet link or playlist, the device sends a request to the server specified in that link. That server and relevant network providers may receive the device IP address, request time, requested address, and technical connection information. If credentials or access tokens are embedded in the URL, they may also be sent to that destination server. These third-party servers are not controlled by the developer.
The app supports HTTP and HTTPS for compatibility. HTTP is not encrypted; third parties on the same network or along the network path may be able to view or modify traffic. Use HTTPS whenever possible and do not put passwords or sensitive information in untrusted HTTP links.
Local media files are accessed only after the user selects a file through Android's system file picker. The source manifest does not request broad storage or location permission.

4. ADVERTISING AND GOOGLE SERVICES
The phone and tablet experience uses Google Mobile Ads SDK (Legacy) 25.5.0 for banner and native ads and Google User Messaging Platform (UMP) 4.0.0 for privacy choices. UMP consent information is refreshed at app launch and required regional forms are shown. Users classified as under 18 are tagged as under the age of consent in UMP; Google's UMP documentation says this prevents UMP from requesting consent directly from that user. This does not remove parental/guardian permission requirements or other local-law obligations.
Google's Play data disclosure for Google Mobile Ads SDK (Legacy) 25.5.0 says the SDK may automatically collect and share IP address, app interactions (app launches, taps, and video views), diagnostic information, and device/account identifiers (such as advertising ID and app set ID) for advertising, analytics, and fraud prevention. Google states that SDK data is encrypted in transit using TLS. Advertising ID collection depends on SDK and app configuration. The final Google Play Data safety declaration must be based on the actual release AAB and all included SDKs.
Google resources:
https://developers.google.com/admob/android/privacy/play-data-disclosure
https://policies.google.com/privacy
https://policies.google.com/technologies/ads
The current Android TV configuration does not initialize mobile ads or UMP. Ad placements, child-directed ad protections, and regional UMP messages must be tested on real devices and in AdMob before release.
5. PERMISSIONS AND DATA SHARING
The QR scanner uses the camera only to read a POFRA Connect code selected by the user; the app does not upload or store a camera photo for this scan.
POFRA Connect allows an Android phone, tablet, or Android TV device to act as either sender or receiver. When receiver mode is started, the device opens a temporary local-network receiver and displays a device-specific QR code containing its local IP address, temporary port, and six-digit PIN. The QR/PIN session is valid for up to 10 minutes; the user can refresh the QR code to create a new PIN. The receiver accepts a media URL and title while the PIN is valid. The media file is not uploaded to or stored by the app; the receiver requests the stream directly from the source URL. The sender device sends the URL, title, and PIN to the receiver over the local network. The sender's local network address is processed to establish the connection. This local connection uses unencrypted HTTP; devices or people on the same Wi-Fi network may be able to observe the QR/PIN or media URL. Use a trusted private network and do not share the code publicly. Local file URIs are not sent. When Google Cast is selected, Google Play services discovers compatible receivers; the selected receiver may process the media URL, title, playback commands, and technical session data. Google's published Cast Sender SDK disclosure states that the SDK may send anonymous generic discovery and session events, mobile-device information, and Cast app metadata to Google for aggregate product improvement. Google states that this telemetry is encrypted in transit and is not used to model an individual user's behavior. This telemetry is separate from the media URL and title sent to the selected receiver. Exact practices depend on the Cast SDK version included in the release. Google Cast/Google Play services may process device, network, session, and diagnostic data under their own terms and privacy disclosures. The external receiver may connect directly to the media source. POFRA Connect transfers media links; it is not full-device screen mirroring.
The app uses internet access to open media sources selected by the user. It does not directly request location or broad storage permission; local files are opened after the user selects them through Android's system file picker. Third-party components such as advertising SDKs may process data or use permissions as described in their own documentation.
The app does not provide a synchronization service that sends local playlists, favorites, or history to a developer-operated server. When a user connects to a media source, connection information is shared with the relevant media provider. Advertising-related data may be processed by Google as part of its services.

6. RETENTION, DELETION, AND USER CHOICES
Local app records remain on the device until the user deletes them, clears app storage, or uninstalls the app. Users can manage favorites and saved playlists in the app and clear playback history. Data processed by Google's advertising SDK is subject to Google's retention, deletion, and advertising privacy practices; the developer does not directly control data stored in Google's systems. Users can manage advertising ID and ad-personalization preferences through the privacy settings offered by their device and Google account. The app presents UMP privacy options in regions where UMP indicates that an entry point is required.

7. SECURITY
App data is stored in Android app-specific storage, and Android backup is disabled in the project configuration. The app does not claim to apply separate end-to-end or file-level encryption to local records. HTTP media links are not encrypted; HTTPS should be preferred. No internet transmission or device can be guaranteed to be completely secure. Keep your device updated and do not enter access credentials into untrusted links.

8. AGE SCREENING, CHILDREN, AND ACCOUNTS
On first launch, the app asks for a date of birth using day, month, and year fields. The date is processed temporarily on the device only to calculate the age category; POFRA does not store the date itself or send it to its servers or the ad provider. Only “under 18” or “18 and over” is stored locally so the screen is not shown on every launch and ad requests can be configured. This category may qualify as personal data under applicable law and is removed when app data is cleared or the app is uninstalled.
For users under 18, mobile ad requests use CHILD age-restricted treatment and a maximum G ad content rating; personalized ads and remarketing are disabled. For users aged 18 and over, the maximum ad content rating is T; MA ads are not requested. The Android TV app shows the age screen but does not initialize mobile ads or UMP.
The age category does not filter or review user-added IPTV/media sources and does not guarantee that external streams are suitable for children. POFRA does not provide or curate a channel, film, or broadcast catalogue. If children are included in the app's declared target audience, the publisher must separately satisfy Google Play Families content-suitability and data-protection requirements. The app does not provide user accounts or account-based synchronization.
9. YOUR PRIVACY RIGHTS AND INTERNATIONAL PROCESSING
Depending on your location and the law that applies, you may have rights to request access to personal data, correction, deletion, restriction of processing, data portability, and objection to certain processing. Where consent is the applicable legal basis, you may withdraw it at any time; withdrawal does not affect processing that took place before withdrawal. You may also complain to your local data protection or privacy regulator. For local records stored only on your device, the developer cannot remotely access or erase them: use the app's deletion controls, clear the app's storage in Android settings, or uninstall the app. For data processed by Google advertising services, use Google's privacy controls and request channels as well as any rights available under applicable law.

To contact the developer, email n3wroz.dev@gmail.com with the subject “POFRA Privacy Request”. State your country or region and describe the right you wish to exercise. Do not email passwords, access tokens, or full playlist URLs. We may request proportionate information to verify a request and will respond within the period required by applicable law.

The app is published by Harun Evik, an individual developer using the independent developer brand N3WROZ Interactive; the brand is not a separate company. The developer does not operate an account, playlist-upload, or synchronization server for the local records described above. Google advertising services and user-selected media destination servers may process information under their own terms and privacy notices and may act in different legal roles. The developer does not independently sell local playlists or playback history. Whether a particular advertising transfer is treated as a “sale” or “sharing” under a regional law depends on the applicable law and the actual advertising configuration.

Where GDPR or UK GDPR applies, the legal basis for local app functions is generally the user's request to use those functions and the steps needed to provide them. Security and service-operation processing may rely on legitimate interests where that basis is available and a balancing assessment supports it. Advertising consent is requested through UMP where consent is legally required; UMP does not by itself establish the legal basis for every third-party processing activity. Google and media-source providers determine and disclose their own processing roles and legal bases.

Google and other service providers may process information in countries other than the country where you live. International transfers are governed by the relevant provider terms and applicable transfer mechanisms. Consult the linked provider privacy and data-processing information for details. If an EU or UK representative is legally required for the publisher, the representative's verified contact details must be added to this notice before distribution in the relevant territory; no representative details are asserted by this notice.


10. POLICY CHANGES AND CONTACT
This policy may be updated when app features, SDKs, or applicable requirements change. Where material changes occur, the current text should be made available in the app and on a public webpage designated by the publisher.
Developer: Harun Evik
Developer brand: N3WROZ Interactive
Privacy contact: n3wroz.dev@gmail.com
Official website: https://n3wroz.com.tr/
POFRA product page: https://n3wroz.com.tr/pofra-media-player/

This policy describes the stated data practices of POFRA IPTV Media Player. It does not remove or limit any rights you may have under applicable law.""".trimIndent()
        "es" -> """POFRA IPTV MEDIA PLAYER – POLÍTICA DE PRIVACIDAD
Última actualización: 28 de noviembre de 2026

1. ALCANCE Y FUNCIONES
POFRA IPTV Media Player reproduce archivos multimedia seleccionados por el usuario en su dispositivo y enlaces multimedia o listas M3U/M3U8 proporcionados por él. La aplicación no ofrece canales de televisión, películas, series, emisiones, suscripciones ni contenido multimedia propio. Esta política describe las prácticas de tratamiento de datos de la versión actual de POFRA IPTV Media Player.

2. INFORMACIÓN ALMACENADA EN EL DISPOSITIVO
La aplicación guarda en el almacenamiento privado de Android las fuentes y enlaces de listas guardadas por el usuario, los favoritos, el historial de reproducción y preferencias como el idioma. Una URL de lista puede contener un nombre de usuario, contraseña, token de acceso u otros parámetros sensibles. El usuario debe añadir únicamente fuentes de confianza y tener cuidado al compartir enlaces.
POFRA no ofrece cuentas de usuario, sincronización en la nube gestionada por el desarrollador ni almacenamiento de listas en un servidor propio. La copia de seguridad de la aplicación Android está desactivada en el manifiesto del proyecto. La información local puede eliminarse borrando las entradas correspondientes en la aplicación, limpiando el almacenamiento de la aplicación en los ajustes de Android o desinstalándola.

3. ENLACES MULTIMEDIA Y ACCESO A ARCHIVOS
Al abrir un enlace o una lista de Internet, el dispositivo envía una solicitud al servidor indicado en el enlace. Ese servidor y los proveedores de red pertinentes pueden recibir la dirección IP del dispositivo, la hora de la solicitud, la dirección solicitada y datos técnicos de conexión. Si la URL incluye credenciales o tokens, también pueden enviarse al servidor de destino. El desarrollador no controla esos servidores externos.
La aplicación admite HTTP y HTTPS por compatibilidad. HTTP no está cifrado; terceros en la misma red o en la ruta de conexión podrían ver o modificar el tráfico. Utilice HTTPS siempre que sea posible y no incluya contraseñas ni información sensible en enlaces HTTP que no sean de confianza.
Los archivos locales solo se abren después de que el usuario seleccione un archivo mediante el selector de archivos del sistema Android. El manifiesto fuente no solicita permisos amplios de almacenamiento ni de ubicación.

4. PUBLICIDAD Y SERVICIOS DE GOOGLE
La versión para teléfonos y tabletas utiliza Google Mobile Ads SDK (Legacy) 25.5.0 para anuncios de banner y nativos, y Google User Messaging Platform (UMP) 4.0.0 para las opciones de privacidad. La información de consentimiento de UMP se actualiza al iniciar la aplicación y se muestran los formularios regionales necesarios. Los usuarios clasificados como menores de 18 años se etiquetan en UMP como menores de la edad de consentimiento; la documentación de Google indica que esto impide que UMP solicite directamente el consentimiento a ese usuario. Esto no elimina los requisitos de autorización parental ni otras obligaciones de la legislación local.
La divulgación de datos de Google Play para Google Mobile Ads SDK (Legacy) 25.5.0 indica que el SDK puede recopilar y compartir automáticamente la dirección IP, interacciones con la aplicación (aperturas, toques y visualizaciones de vídeo), información de diagnóstico e identificadores del dispositivo o de la cuenta (como el ID de publicidad y el ID del conjunto de aplicaciones) para publicidad, análisis y prevención del fraude. Google indica que los datos del SDK se cifran durante la transmisión mediante TLS. La recopilación del ID de publicidad depende de la configuración del SDK y de la aplicación. La declaración final de Seguridad de los datos de Google Play debe basarse en el AAB real de publicación y en todos los SDK incluidos.
Recursos de Google:
https://developers.google.com/admob/android/privacy/play-data-disclosure
https://policies.google.com/privacy
https://policies.google.com/technologies/ads
La configuración actual de Android TV no inicializa anuncios móviles ni UMP. Antes de publicar, deben probarse en dispositivos reales y en AdMob los espacios publicitarios, las protecciones para anuncios dirigidos a menores y los mensajes regionales de UMP.
5. PERMISOS Y COMUNICACIÓN DE DATOS
El escáner QR utiliza la cámara únicamente para leer el código de conexión POFRA que el usuario elija; la aplicación no carga ni almacena una foto de la cámara para este escaneo.
POFRA Connect permite que un teléfono, tableta o dispositivo Android TV actúe como emisor o receptor. Al iniciar el modo receptor, el dispositivo abre un receptor temporal en la red local y muestra un código QR propio con su dirección IP local, puerto temporal y PIN de seis dígitos. La sesión QR/PIN dura hasta 10 minutos; el usuario puede actualizar el código QR para generar un PIN nuevo. El receptor acepta una URL y un título multimedia mientras el PIN sea válido. El archivo multimedia no se carga ni se almacena en la aplicación; el receptor solicita la emisión directamente desde la URL de origen. El dispositivo emisor envía la URL, el título y el PIN al receptor por la red local. Se procesa la dirección de red local del emisor para establecer la conexión. Esta conexión utiliza HTTP sin cifrar; los dispositivos o personas de la misma red Wi-Fi podrían observar el QR/PIN o la URL. Utilice una red privada de confianza y no comparta el código públicamente. No se envían URI de archivos locales. Al seleccionar Google Cast, Google Play services descubre receptores compatibles; el receptor puede procesar la URL, el título, los comandos de reproducción y datos técnicos de sesión. La divulgación publicada por Google para Cast Sender SDK indica que el SDK puede enviar a Google eventos anónimos y genéricos de descubrimiento y sesión, información del dispositivo móvil y metadatos de la aplicación Cast para mejorar el producto de forma agregada. Google indica que esta telemetría está cifrada durante la transmisión y no se utiliza para crear perfiles de usuarios individuales. Esta telemetría es independiente de la URL y el título enviados al receptor. Las prácticas exactas dependen de la versión del SDK incluida. Google Cast/Google Play services puede procesar datos del dispositivo, red, sesión y diagnóstico conforme a sus propias condiciones y avisos de privacidad. El receptor externo puede conectarse directamente a la fuente. POFRA Connect transfiere enlaces multimedia; no duplica toda la pantalla.
La aplicación utiliza acceso a Internet para abrir las fuentes multimedia elegidas por el usuario. No solicita directamente permiso de ubicación ni acceso amplio al almacenamiento; los archivos locales se abren después de que el usuario los seleccione mediante el selector del sistema Android. Los componentes de terceros, como los SDK publicitarios, pueden tratar datos o utilizar permisos según su propia documentación.
La aplicación no ofrece un servicio de sincronización que envíe listas locales, favoritos o historial a un servidor del desarrollador. Cuando el usuario se conecta a una fuente multimedia, la información de conexión se comparte con el proveedor correspondiente. Google puede tratar datos relacionados con la publicidad como parte de sus servicios.

6. CONSERVACIÓN, ELIMINACIÓN Y OPCIONES
Los registros locales permanecen en el dispositivo hasta que el usuario los elimina, borra el almacenamiento de la aplicación o la desinstala. El usuario puede administrar favoritos y listas guardadas y borrar el historial. Los datos tratados por el SDK publicitario de Google están sujetos a las prácticas de conservación, eliminación y privacidad publicitaria de Google; el desarrollador no controla directamente los datos almacenados en los sistemas de Google. El usuario puede administrar el ID de publicidad y la personalización de anuncios mediante los ajustes de privacidad del dispositivo y de su cuenta de Google. La aplicación muestra las opciones UMP en las regiones donde UMP indica que se requiere un punto de acceso.

7. SEGURIDAD
Los datos de la aplicación se guardan en el almacenamiento específico de Android y la copia de seguridad está desactivada en la configuración del proyecto. La aplicación no afirma aplicar cifrado independiente de extremo a extremo o cifrado de archivos a los registros locales. Los enlaces HTTP no están cifrados; se recomienda HTTPS. No se puede garantizar la seguridad absoluta de ningún dispositivo o transmisión por Internet. Mantenga el dispositivo actualizado y no introduzca credenciales en enlaces que no sean de confianza.

8. VERIFICACIÓN DE EDAD, MENORES Y CUENTAS
En el primer inicio, la aplicación solicita la fecha de nacimiento mediante campos de día, mes y año. La fecha se procesa temporalmente solo en el dispositivo para calcular la categoría de edad; POFRA no guarda la fecha ni la envía a sus servidores o al proveedor de anuncios. Solo se guarda localmente la categoría «menor de 18 años» o «18 años o más» para no mostrar la pantalla en cada inicio y configurar las solicitudes publicitarias. Esta categoría puede constituir un dato personal según la legislación aplicable y se elimina al borrar los datos de la aplicación o desinstalarla.
Para los usuarios menores de 18 años, las solicitudes móviles utilizan el tratamiento de edad CHILD y una clasificación máxima de anuncios G; se desactivan los anuncios personalizados y el remarketing. Para los usuarios de 18 años o más, la clasificación máxima es T; no se solicitan anuncios MA. La aplicación Android TV muestra la pantalla de edad, pero no inicializa anuncios móviles ni UMP.
La categoría de edad no filtra ni revisa las fuentes IPTV o multimedia añadidas por el usuario y no garantiza que las emisiones externas sean adecuadas para menores. POFRA no ofrece ni selecciona un catálogo de canales, películas o emisiones. Si se incluyen menores en el público objetivo declarado, el editor debe cumplir por separado los requisitos de idoneidad de contenido y protección de datos de Google Play Families. La aplicación no ofrece cuentas ni sincronización mediante cuentas.
9. SUS DERECHOS DE PRIVACIDAD Y EL TRATAMIENTO INTERNACIONAL
Según su ubicación y la legislación aplicable, puede tener derecho a solicitar acceso a sus datos personales, su rectificación o eliminación, la limitación del tratamiento, la portabilidad y oponerse a determinados tratamientos. Cuando el consentimiento sea la base jurídica aplicable, puede retirarlo en cualquier momento; la retirada no afecta al tratamiento realizado antes de ella. También puede presentar una reclamación ante la autoridad local de protección de datos o privacidad. En cuanto a los registros locales almacenados únicamente en su dispositivo, el desarrollador no puede acceder a ellos ni eliminarlos a distancia: utilice los controles de eliminación de la aplicación, borre los datos de la aplicación en los ajustes de Android o desinstálela. Para los datos tratados por los servicios publicitarios de Google, utilice también los controles y canales de solicitud de privacidad de Google y los derechos que le reconozca la legislación aplicable.

Para contactar con el desarrollador, escriba a n3wroz.dev@gmail.com con el asunto “Solicitud de privacidad POFRA”. Indique su país o región y el derecho que desea ejercer. No envíe contraseñas, tokens de acceso ni URL completas de listas de reproducción. Podemos solicitar información proporcionada para verificar la solicitud y responderemos dentro del plazo exigido por la legislación aplicable.

La aplicación es publicada por Harun Evik, desarrollador individual que utiliza la marca independiente N3WROZ Interactive; la marca no es una empresa separada. El desarrollador no opera un sistema de cuentas, carga de listas ni sincronización para los registros locales descritos anteriormente. Los servicios publicitarios de Google y los servidores de los medios elegidos por el usuario pueden tratar información conforme a sus propios términos y avisos de privacidad y pueden desempeñar distintos roles jurídicos. El desarrollador no vende de forma independiente las listas locales ni el historial de reproducción. La calificación de una transferencia publicitaria como “venta” o “compartición” según una ley regional depende de la legislación aplicable y de la configuración publicitaria real.

Cuando se aplique el RGPD o el UK GDPR, la base jurídica de las funciones locales suele ser la solicitud del usuario de utilizar esas funciones y los pasos necesarios para prestarlas. El tratamiento para la seguridad y el funcionamiento del servicio puede basarse en intereses legítimos cuando esa base esté disponible y una evaluación de ponderación la respalde. El consentimiento publicitario se solicita mediante UMP cuando la ley lo exige; la mera integración de UMP no establece por sí sola la base jurídica de todas las actividades de terceros. Google y los proveedores de fuentes multimedia determinan y describen sus propios roles y bases jurídicas.

Google y otros proveedores pueden tratar información en países distintos de aquel en el que usted reside. Las transferencias internacionales se rigen por las condiciones del proveedor y los mecanismos de transferencia aplicables. Consulte la información de privacidad y tratamiento de datos del proveedor. Si la ley exige que el editor designe un representante en la UE o el Reino Unido, sus datos de contacto verificados deben añadirse a este aviso antes de distribuir la aplicación en el territorio correspondiente; este aviso no afirma que ya se haya designado un representante.


10. CAMBIOS Y CONTACTO
Esta política puede actualizarse si cambian las funciones, los SDK o los requisitos aplicables. Si hay cambios importantes, el texto vigente debe estar disponible en la aplicación y en una página web pública designada por el editor.
Desarrollador: Harun Evik
Marca del desarrollador: N3WROZ Interactive
Contacto de privacidad: n3wroz.dev@gmail.com
Sitio web oficial: https://n3wroz.com.tr/
Página de POFRA: https://n3wroz.com.tr/pofra-media-player/

Esta política describe las prácticas de tratamiento de datos declaradas de POFRA IPTV Media Player. No elimina ni limita los derechos que pueda tener conforme a la legislación aplicable.""".trimIndent()
        "ar" -> """POFRA IPTV MEDIA PLAYER – سياسة الخصوصية
آخر تحديث: 28 نوفمبر 2026

1. النطاق ووظيفة التطبيق
يشغّل POFRA IPTV Media Player ملفات الوسائط التي يختارها المستخدم على جهازه والروابط أو قوائم M3U/M3U8 التي يقدّمها. لا يوفّر التطبيق قنوات تلفزيونية أو أفلامًا أو مسلسلات أو بثًا أو اشتراكات أو محتوى وسائط خاصًا به. توضّح هذه السياسة ممارسات البيانات في إصدار المشروع الذي تمت مراجعته.

2. المعلومات المخزنة على الجهاز
يحفظ التطبيق مصادر وروابط قوائم التشغيل التي يحفظها المستخدم، والمفضلة، وسجل التشغيل، والتفضيلات مثل اللغة في مساحة التخزين الخاصة بالتطبيق على Android. قد يحتوي رابط قائمة التشغيل على اسم مستخدم أو كلمة مرور أو رمز وصول أو معاملات URL حساسة أخرى. ينبغي للمستخدم إضافة المصادر الموثوقة فقط وتوخي الحذر عند مشاركة الروابط.
لا يوفر POFRA حسابات للمستخدمين أو مزامنة سحابية يديرها المطور أو تخزين قوائم التشغيل على خادم تابع للمطور. تم تعطيل النسخ الاحتياطي للتطبيق في ملف Manifest الخاص بالمشروع. يمكن حذف المعلومات المحلية بحذف العناصر المعنية داخل التطبيق أو مسح مساحة تخزين التطبيق من إعدادات Android أو إلغاء تثبيته.

3. روابط الوسائط والوصول إلى الملفات
عندما يفتح المستخدم رابطًا أو قائمة من الإنترنت، يرسل الجهاز طلبًا إلى الخادم المحدد في الرابط. وقد يتلقى هذا الخادم ومزودو الشبكة المعنيون عنوان IP للجهاز ووقت الطلب والعنوان المطلوب ومعلومات الاتصال التقنية. وإذا احتوى الرابط على بيانات اعتماد أو رموز وصول، فقد تُرسل أيضًا إلى خادم الوجهة. لا يتحكم المطور في هذه الخوادم الخارجية.
يدعم التطبيق HTTP وHTTPS لأسباب تتعلق بالتوافق. بروتوكول HTTP غير مشفر؛ وقد تتمكن أطراف ثالثة على الشبكة نفسها أو على مسار الاتصال من رؤية حركة البيانات أو تعديلها. استخدم HTTPS متى أمكن، ولا تضع كلمات مرور أو معلومات حساسة في روابط HTTP غير الموثوقة.
لا يتم الوصول إلى ملفات الوسائط المحلية إلا بعد أن يختار المستخدم ملفًا عبر منتقي الملفات الخاص بنظام Android. لا يطلب ملف Manifest المصدر إذن تخزين واسعًا أو إذن الموقع.

4. الإعلانات وخدمات Google
يستخدم إصدار الهواتف والأجهزة اللوحية Google Mobile Ads SDK (Legacy) 25.5.0 لإعلانات البانر والإعلانات الأصلية، وGoogle User Messaging Platform (UMP) 4.0.0 لخيارات الخصوصية. يتم تحديث معلومات الموافقة في UMP عند تشغيل التطبيق وتُعرض النماذج الإقليمية المطلوبة. ويُوسم المستخدمون المصنفون دون 18 عامًا في UMP بأنهم دون سن الموافقة؛ وتوضح وثائق Google أن ذلك يمنع UMP من طلب الموافقة مباشرة من ذلك المستخدم. ولا يلغي هذا متطلبات موافقة الوالدين أو الأوصياء أو الالتزامات الأخرى بموجب القانون المحلي.
وفقًا لإفصاح بيانات Google Play الخاص بـ Google Mobile Ads SDK (Legacy) 25.5.0، قد يجمع SDK تلقائيًا عنوان IP وتفاعلات التطبيق (مثل فتح التطبيق والنقرات ومشاهدات الفيديو) ومعلومات التشخيص ومعرّفات الجهاز أو الحساب (مثل معرّف الإعلانات ومعرّف مجموعة التطبيقات) ويشاركها لأغراض الإعلان والتحليلات ومنع الاحتيال. وتذكر Google أن بيانات SDK مشفرة أثناء النقل باستخدام TLS. ويعتمد جمع معرّف الإعلانات على إعدادات SDK والتطبيق. ويجب أن يستند بيان أمان البيانات النهائي في Google Play إلى ملف AAB الفعلي وجميع SDK المضمنة.
مصادر Google:
https://developers.google.com/admob/android/privacy/play-data-disclosure
https://policies.google.com/privacy
https://policies.google.com/technologies/ads
لا يقوم إعداد Android TV الحالي بتهيئة إعلانات الهاتف أو UMP. ويجب اختبار مواضع الإعلانات وحمايات الإعلانات الموجهة للأطفال ورسائل UMP الإقليمية على أجهزة فعلية وفي AdMob قبل النشر.
5. الأذونات ومشاركة البيانات
يستخدم ماسح QR الكاميرا فقط لقراءة رمز اتصال POFRA الذي يختاره المستخدم؛ ولا يرفع التطبيق صورة الكاميرا أو يخزنها لهذا المسح.
يتيح POFRA Connect لهاتف Android أو جهاز لوحي أو Android TV العمل كمرسل أو مستقبل. عند بدء وضع المستقبل، يفتح الجهاز مستقبلاً مؤقتاً على الشبكة المحلية ويعرض رمز QR خاصاً بالجهاز يتضمن عنوان IP المحلي والمنفذ المؤقت ورمز PIN من ستة أرقام. تستمر جلسة QR/PIN لمدة تصل إلى 10 دقائق، ويمكن للمستخدم تحديث الرمز لإنشاء PIN جديد. يقبل المستقبل رابط الوسائط وعنوانها أثناء صلاحية PIN. لا يتم رفع ملف الوسائط إلى التطبيق أو تخزينه فيه؛ بل يطلب المستقبل البث مباشرة من رابط المصدر. يرسل جهاز الإرسال الرابط والعنوان ورمز PIN إلى المستقبل عبر الشبكة المحلية. تتم معالجة عنوان الشبكة المحلية للمرسل لإنشاء الاتصال. يستخدم الاتصال HTTP غير المشفر؛ وقد تتمكن الأجهزة أو الأشخاص على شبكة Wi-Fi نفسها من رؤية رمز QR/PIN أو رابط الوسائط. استخدم شبكة خاصة موثوقة ولا تشارك الرمز علناً. لا يتم إرسال معرّفات الملفات المحلية. عند اختيار Google Cast، تكتشف خدمات Google Play أجهزة استقبال متوافقة؛ وقد يعالج المستقبل الرابط والعنوان وأوامر التشغيل وبيانات الجلسة الفنية. يوضح إفصاح Google المنشور عن Cast Sender SDK أن SDK قد يرسل إلى Google أحداثاً عامة ومجهولة لاكتشاف الأجهزة والجلسات، ومعلومات الجهاز المحمول، وبيانات وصفية عن تطبيق Cast، بهدف تحسين المنتج بصورة إجمالية. وتذكر Google أن بيانات القياس هذه مشفرة أثناء النقل ولا تُستخدم لإنشاء ملفات سلوكية لمستخدم بعينه. وتختلف هذه البيانات عن رابط الوسائط وعنوانها اللذين يرسلهما التطبيق إلى جهاز الاستقبال. وتعتمد الممارسات الدقيقة على إصدار SDK المضمّن. قد تعالج Google Cast/Google Play بيانات الجهاز والشبكة والجلسة والتشخيص وفقاً لشروطها وإشعارات الخصوصية. وقد يتصل المستقبل الخارجي بمصدر الوسائط مباشرة. ينقل POFRA Connect روابط الوسائط ولا يعكس الشاشة بالكامل.
يستخدم التطبيق الاتصال بالإنترنت لفتح مصادر الوسائط التي يختارها المستخدم. ولا يطلب مباشرة إذن الموقع أو إذن تخزين واسعًا؛ إذ تُفتح الملفات المحلية بعد اختيار المستخدم لها عبر منتقي ملفات نظام Android. وقد تعالج مكونات الجهات الخارجية، مثل مكتبات الإعلانات، البيانات أو تستخدم الأذونات وفقًا لوثائقها الخاصة.
لا يوفّر التطبيق خدمة مزامنة ترسل قوائم التشغيل المحلية أو المفضلة أو السجل إلى خادم يديره المطور. وعندما يتصل المستخدم بمصدر وسائط، تتم مشاركة معلومات الاتصال مع مزود الوسائط المعني. وقد تعالج Google البيانات المرتبطة بالإعلانات ضمن خدماتها.

6. الاحتفاظ والحذف وخيارات المستخدم
تبقى سجلات التطبيق المحلية على الجهاز إلى أن يحذفها المستخدم أو يمسح مساحة تخزين التطبيق أو يلغي تثبيته. ويمكن للمستخدم إدارة المفضلة والقوائم المحفوظة ومسح سجل التشغيل. وتخضع البيانات التي تعالجها مكتبة إعلانات Google لممارسات Google المتعلقة بالاحتفاظ والحذف وخصوصية الإعلانات؛ ولا يتحكم المطور مباشرة في البيانات المخزنة في أنظمة Google. ويمكن للمستخدم إدارة معرّف الإعلانات وتفضيلات تخصيص الإعلانات من إعدادات الخصوصية التي يوفرها الجهاز وحساب Google. ويعرض التطبيق خيارات خصوصية UMP في المناطق التي تشير فيها UMP إلى ضرورة وجود نقطة دخول لهذه الخيارات.

7. الأمان
تُخزّن بيانات التطبيق في مساحة التخزين الخاصة بالتطبيق على Android، كما تم تعطيل النسخ الاحتياطي في إعدادات المشروع. ولا يدّعي التطبيق تطبيق تشفير مستقل شامل أو تشفير ملفات للسجلات المحلية. روابط HTTP غير مشفرة، ويُفضّل استخدام HTTPS. لا يمكن ضمان الأمان المطلق لأي جهاز أو نقل عبر الإنترنت. حافظ على تحديث جهازك ولا تدخل بيانات الاعتماد في روابط غير موثوقة.

8. التحقق من العمر والأطفال والحسابات
عند التشغيل الأول، يطلب التطبيق إدخال تاريخ الميلاد باستخدام حقول اليوم والشهر والسنة. تتم معالجة التاريخ مؤقتًا على الجهاز فقط لحساب الفئة العمرية؛ ولا يحفظ POFRA التاريخ نفسه ولا يرسله إلى خوادمه أو إلى مزود الإعلانات. ويتم حفظ فئة «أقل من 18 عامًا» أو «18 عامًا فأكثر» محليًا فقط حتى لا تظهر الشاشة عند كل تشغيل ولضبط طلبات الإعلانات. وقد تُعد هذه الفئة بيانات شخصية بموجب القانون المعمول به، وتُحذف عند مسح بيانات التطبيق أو إلغاء تثبيته.
بالنسبة إلى المستخدمين دون 18 عامًا، تستخدم طلبات الإعلانات على الهاتف معالجة العمر CHILD والحد الأقصى لتصنيف الإعلان G؛ ويتم تعطيل الإعلانات المخصصة وإعادة التسويق. وبالنسبة إلى المستخدمين بعمر 18 عامًا فأكثر، يكون الحد الأقصى للتصنيف T؛ ولا تُطلب إعلانات MA. تعرض نسخة Android TV شاشة العمر، لكنها لا تهيئ إعلانات الهاتف أو UMP.
لا تقوم فئة العمر بتصفية مصادر IPTV أو الوسائط التي يضيفها المستخدم أو مراجعتها، ولا تضمن ملاءمة البث الخارجي للأطفال. لا يوفر POFRA كتالوجًا خاصًا بالقنوات أو الأفلام أو البث ولا يختار محتواه. وإذا أُدرج الأطفال ضمن الجمهور المستهدف المعلن للتطبيق، فعلى الناشر استيفاء متطلبات ملاءمة المحتوى وحماية البيانات في Google Play Families بشكل مستقل. لا يوفر التطبيق حسابات للمستخدمين أو مزامنة عبر الحسابات.
9. حقوق الخصوصية والمعالجة الدولية
وفقًا لموقعك والقانون المعمول به، قد يحق لك طلب الوصول إلى بياناتك الشخصية أو تصحيحها أو حذفها أو تقييد معالجتها أو نقلها، والاعتراض على بعض أنواع المعالجة. وإذا كانت الموافقة هي الأساس القانوني المعمول به، يمكنك سحبها في أي وقت؛ ولا يؤثر السحب في المعالجة التي تمت قبل ذلك. ويمكنك أيضًا تقديم شكوى إلى سلطة حماية البيانات أو الخصوصية المحلية. أما السجلات المحلية المخزنة على جهازك فقط، فلا يستطيع المطور الوصول إليها أو حذفها عن بُعد؛ استخدم أدوات الحذف داخل التطبيق أو امسح بيانات التطبيق من إعدادات Android أو أزل تثبيته. وبالنسبة إلى البيانات التي تعالجها خدمات Google الإعلانية، استخدم أيضًا أدوات الخصوصية وقنوات الطلب لدى Google وأي حقوق يمنحها القانون المعمول به.

للتواصل مع المطور، أرسل بريدًا إلى n3wroz.dev@gmail.com بعنوان “طلب خصوصية POFRA”. اذكر بلدك أو منطقتك والحق الذي ترغب في ممارسته. لا ترسل كلمات مرور أو رموز وصول أو روابط قوائم تشغيل كاملة. قد نطلب معلومات متناسبة للتحقق من الطلب، وسنرد خلال المدة التي يحددها القانون المعمول به.

ينشر التطبيق Harun Evik، وهو مطور فردي يستخدم العلامة المستقلة N3WROZ Interactive؛ والعلامة ليست شركة منفصلة. لا يدير المطور خادم حسابات أو رفع قوائم تشغيل أو مزامنة للسجلات المحلية المذكورة أعلاه. وقد تعالج خدمات Google الإعلانية وخوادم مصادر الوسائط التي يختارها المستخدم المعلومات وفق شروطها وإشعارات الخصوصية الخاصة بها، وقد تؤدي أدوارًا قانونية مختلفة. لا يبيع المطور بصورة مستقلة قوائم التشغيل المحلية أو سجل المشاهدة. ويتوقف اعتبار نقل إعلاني معين “بيعًا” أو “مشاركة” بموجب قانون إقليمي على القانون المعمول به والإعداد الفعلي للإعلانات.

عند انطباق GDPR أو UK GDPR، يكون الأساس القانوني لوظائف التطبيق المحلية عمومًا هو طلب المستخدم استخدام هذه الوظائف والخطوات اللازمة لتقديمها. وقد تستند معالجة الأمن وتشغيل الخدمة إلى المصالح المشروعة عندما يكون ذلك متاحًا وتدعمه موازنة المصالح. ويُطلب الإذن الإعلاني عبر UMP عندما يفرض القانون ذلك؛ ولا يعني وجود UMP وحده أنه يشكل الأساس القانوني لكل معالجة يجريها طرف ثالث. وتحدد Google ومزودو مصادر الوسائط أدوارهم وأسسهم القانونية الخاصة ويشرحونها.

قد تعالج Google ومقدمو الخدمات الآخرون المعلومات في بلدان غير بلد إقامتك. وتخضع عمليات النقل الدولية لشروط مقدم الخدمة وآليات النقل المعمول بها. راجع معلومات الخصوصية ومعالجة البيانات لدى مقدم الخدمة. إذا كان القانون يوجب على الناشر تعيين ممثل في الاتحاد الأوروبي أو المملكة المتحدة، فيجب إضافة بيانات اتصاله المؤكدة إلى هذا الإشعار قبل التوزيع في المنطقة المعنية؛ ولا يفيد هذا الإشعار بأنه تم تعيين ممثل بالفعل.


10. التغييرات والتواصل
قد يتم تحديث هذه السياسة عند تغيير ميزات التطبيق أو SDK أو المتطلبات المعمول بها. وعند حدوث تغييرات جوهرية، يجب إتاحة النص الحالي داخل التطبيق وعلى صفحة ويب عامة يحددها الناشر.
المطور: Harun Evik
علامة المطور: N3WROZ Interactive
للتواصل بشأن الخصوصية: n3wroz.dev@gmail.com
الموقع الإلكتروني الرسمي: https://n3wroz.com.tr/
صفحة POFRA: https://n3wroz.com.tr/pofra-media-player/

توضح هذه السياسة ممارسات معالجة البيانات المعلنة في POFRA IPTV Media Player، ولا تلغي أو تحد من أي حقوق قد تكون لك بموجب القانون المعمول به.""".trimIndent()
        else -> """POFRA IPTV MEDIA PLAYER – GİZLİLİK POLİTİKASI
Son güncelleme: 28 Kasım 2026

1. KAPSAM VE UYGULAMANIN İŞLEVİ
POFRA IPTV Media Player, kullanıcının cihazında seçtiği medya dosyalarını ve kendi sağladığı medya, M3U veya M3U8 bağlantılarını oynatır. Uygulama kendi başına televizyon kanalı, film, dizi, yayın, abonelik veya medya içeriği sağlamaz. Bu politika, POFRA IPTV Media Player'ın mevcut sürümündeki veri işleme biçimini açıklar.

2. CİHAZDA SAKLANAN BİLGİLER
Uygulama; kullanıcının kaydettiği oynatma listesi kaynaklarını ve bağlantılarını, favorileri, oynatma geçmişini ve dil gibi uygulama tercihlerini Android'in uygulamaya özel depolama alanında saklar. Kullanıcının eklediği bir oynatma listesi adresi kullanıcı adı, parola, erişim anahtarı veya başka hassas URL parametreleri içerebilir. Bu nedenle kullanıcı yalnızca güvendiği kaynakları eklemeli ve bağlantılarını başkalarıyla paylaşırken dikkatli olmalıdır.
POFRA kullanıcı hesabı, geliştiriciye ait bulut senkronizasyonu veya geliştirici sunucusunda oynatma listesi saklama hizmeti sunmaz. Android uygulama yedeklemesi proje manifestinde kapalıdır. Yerel bilgiler, uygulama içindeki ilgili kayıtlar silinerek, Android ayarlarından uygulama verileri temizlenerek veya uygulama kaldırılarak silinebilir.

3. MEDYA BAĞLANTILARI VE DOSYA ERİŞİMİ
Kullanıcı bir internet bağlantısı veya oynatma listesi açtığında cihaz, bağlantıda belirtilen sunucuya istek gönderir. Bu sunucu ve ilgili ağ sağlayıcıları cihazın IP adresini, istek zamanını, istenen adresi ve bağlantı için gerekli teknik bilgileri görebilir. Bağlantı adresinin içinde kimlik bilgileri veya erişim belirteçleri varsa bunlar da ilgili sunucuya gönderilebilir. Bu üçüncü taraf sunucular geliştiricinin kontrolünde değildir.
Uygulama uyumluluk amacıyla HTTP ve HTTPS bağlantılarını destekler. HTTP şifrelenmez; aynı ağdaki veya ağ yolundaki üçüncü taraflar trafiği görebilir ya da değiştirebilir. Mümkün olduğunda HTTPS kullanın ve güvenmediğiniz HTTP bağlantılarına parola veya hassas bilgi eklemeyin.
Yerel medya dosyalarına yalnızca kullanıcı Android sistem dosya seçicisinden bir dosya seçtiğinde erişilir. Uygulama kaynak manifestinde geniş depolama veya konum izni istemez.

4. REKLAMLAR VE GOOGLE HİZMETLERİ
Telefon ve tablet sürümünde banner ve native reklamlar için Google Mobile Ads SDK (Legacy) 25.5.0, gizlilik tercihleri için Google User Messaging Platform (UMP) 4.0.0 kullanılır. UMP izin bilgileri uygulama açılışında güncellenir ve gerekli bölgesel formlar gösterilir. 18 yaş altı olarak sınıflandırılan kullanıcılar UMP'ye “rıza yaşının altında” etiketiyle bildirilir; Google'ın UMP belgelerine göre bu etiket UMP'nin kullanıcıdan doğrudan rıza istemesini engeller. Bu durum ebeveyn/veli izni veya yerel hukuktan doğan diğer yükümlülükleri ortadan kaldırmaz.
Google'ın Google Mobile Ads SDK (Legacy) 25.5.0 için yayımladığı Play veri açıklamasına göre SDK; IP adresi, uygulama etkileşimleri (uygulama açılışları, dokunmalar ve video görüntülemeleri), tanılama bilgileri ve cihaz/hesap tanımlayıcıları (reklam kimliği ve uygulama kümesi kimliği gibi) verilerini reklam, analiz ve dolandırıcılığı önleme amaçlarıyla otomatik olarak toplayıp paylaşabilir. Google, SDK verilerinin aktarım sırasında TLS ile şifrelendiğini belirtir. Reklam kimliği toplama SDK ve uygulama yapılandırmasına bağlıdır. Nihai Google Play Veri güvenliği beyanı gerçek yayın AAB'si ve projedeki tüm SDK'lar esas alınarak tamamlanmalıdır.
Google kaynakları:
https://developers.google.com/admob/android/privacy/play-data-disclosure
https://policies.google.com/privacy
https://policies.google.com/technologies/ads
Mevcut Android TV yapılandırmasında mobil reklamlar ve UMP başlatılmaz. Reklam yerleşimleri, çocuklara yönelik reklam korumaları ve UMP bölgesel mesajları yayın öncesinde gerçek cihazlarda ve AdMob hesabında test edilmelidir.
5. İZİNLER VE VERİ PAYLAŞIMI
QR tarayıcısı kamerayı yalnızca kullanıcının seçtiği POFRA Connect bağlantı QR kodunu okumak için kullanır; uygulama bu tarama için kamera fotoğrafını yüklemez veya saklamaz.
POFRA Connect'te Android telefon, tablet veya Android TV alıcı ya da gönderici olarak kullanılabilir. Alıcı modunda kullanıcı özelliği başlattığında cihaz geçici bir yerel ağ alıcısı açar ve cihazın yerel IP adresini, geçici portunu ve altı haneli PIN kodunu içeren cihaza özel bir QR kodu gösterir. QR/PIN oturumu en fazla 10 dakika geçerlidir; kullanıcı QR kodunu yenileyerek yeni bir PIN oluşturabilir. Alıcı, PIN geçerliyken medya URL'sini ve başlık bilgisini kabul eder. Medya dosyası uygulamaya yüklenmez veya uygulamada saklanmaz; alıcı yayını doğrudan kaynak URL'den alır. Gönderici cihaz URL'yi, başlığı ve PIN'i aynı yerel ağ üzerinden alıcıya gönderir. Bağlantı kurulurken gönderen cihazın yerel ağ adresi işlenir. Bu bağlantı şifrelenmemiş HTTP kullanır; aynı Wi-Fi ağındaki cihazlar veya kişiler QR/PIN kodunu ya da medya URL'sini görebilir. Güvendiğiniz özel bir ağ kullanın ve kodu herkese açık paylaşmayın. Yerel dosya URI'leri gönderilmez. Google Cast seçildiğinde Google Play hizmetleri uyumlu alıcıları keşfeder; seçilen alıcı medya URL'sini, başlığı, oynatma komutlarını ve teknik oturum verilerini işleyebilir. Google'ın yayımladığı Cast Sender SDK açıklamasına göre SDK; toplu ürün iyileştirmesi amacıyla anonim genel cihaz keşif ve oturum olaylarını, mobil cihaz bilgilerini ve Cast uygulaması üst verilerini Google'a gönderebilir. Google bu SDK telemetrisinin aktarım sırasında şifrelendiğini ve tek tek kullanıcıların davranış profillerini oluşturmak için kullanılmadığını belirtir. Bu telemetri, seçilen alıcıya gönderilen medya URL'si ve başlık bilgisinden ayrıdır. Kesin veri uygulamaya alınan Cast SDK sürümüne bağlıdır. Google Cast/Google Play hizmetleri cihaz, ağ, oturum ve tanılama verilerini kendi koşul ve gizlilik açıklamalarına göre işleyebilir. Harici alıcı medya kaynağına doğrudan bağlanabilir. POFRA Connect medya bağlantılarını aktarır; tüm cihaz ekranını yansıtmaz.
Uygulama, kullanıcının seçtiği internet medya kaynaklarını açmak için internet erişimi kullanır. Uygulama doğrudan konum veya geniş depolama izni istemez; yerel dosyalar Android sistem dosya seçicisiyle kullanıcının seçimi üzerine açılır. Reklam SDK'sı gibi üçüncü taraf bileşenlerin izinleri, kullanılan sürüme ve dağıtım yapılandırmasına bağlı olabilir.
Uygulama, yerel oynatma listelerini, favorileri veya geçmişi geliştiricinin sunucusuna gönderen bir senkronizasyon hizmeti sunmaz. Kullanıcı bir medya kaynağına bağlandığında bağlantı bilgileri ilgili medya sağlayıcısıyla paylaşılır. Reklamla ilgili veriler Google tarafından kendi hizmetleri kapsamında işlenebilir.

6. SAKLAMA, SİLME VE KULLANICI SEÇENEKLERİ
Uygulamanın yerel kayıtları kullanıcı silene, uygulama verilerini temizleyene veya uygulamayı kaldırana kadar cihazda tutulur. Kullanıcı favorileri ve kayıtlı listeleri uygulama içinden yönetebilir, oynatma geçmişini temizleyebilir. Google reklam SDK'sı tarafından işlenen veriler Google'ın saklama, silme ve reklam gizliliği uygulamalarına tabidir; geliştirici Google'ın sistemlerinde saklanan verileri doğrudan yönetmez. Kullanıcı reklam kimliği ve reklam kişiselleştirme tercihlerini cihazının ve Google hesabının sunduğu gizlilik ayarlarından yönetebilir. UMP'nin gerekli gördüğü bölgelerde uygulama menüsünde gizlilik seçenekleri sunulur.

7. GÜVENLİK
Uygulama verileri Android'in uygulamaya özel alanında tutulur ve proje yapılandırmasında Android yedeklemesi kapalıdır. Uygulama, yerel kayıtlar için ayrıca uçtan uca veya bağımsız bir dosya şifrelemesi uyguladığı iddiasında bulunmaz. HTTP medya bağlantıları şifreli değildir; HTTPS tercih edilmelidir. Hiçbir internet aktarımının veya cihazın mutlak güvenli olduğu garanti edilemez. Cihazınızı güncel ve güvenli tutun; güvenilmeyen bağlantılara erişim bilgisi girmeyin.

8. YAŞ EKRANI, ÇOCUKLAR VE HESAPLAR
Uygulama ilk açılışta gün, ay ve yıl alanlarıyla doğum tarihi girilmesini ister. Tarih yalnızca yaş kategorisini hesaplamak için cihaz üzerinde geçici olarak işlenir; POFRA tarihi saklamaz ve kendi sunucularına veya reklam sağlayıcısına göndermez. Ekranın her açılışta gösterilmemesi ve reklam isteklerinin yapılandırılması için yalnızca “18 yaş altı” veya “18 yaş ve üzeri” kategorisi cihazda saklanır. Bu kategori uygulanabilir mevzuata göre kişisel veri sayılabilir; uygulama verileri temizlendiğinde veya uygulama kaldırıldığında silinir.
18 yaş altındaki kullanıcılar için mobil reklam istekleri CHILD yaş kısıtlamalı işlem ve G azami reklam derecelendirmesiyle gönderilir; kişiselleştirilmiş reklamlar ve yeniden pazarlama devre dışıdır. 18 yaş ve üzeri kullanıcılar için azami reklam derecelendirmesi T'dir; MA reklamlar istenmez. Android TV sürümü yaş ekranını gösterir ancak mobil reklamları ve UMP'yi başlatmaz.
Yaş kategorisi, kullanıcının eklediği IPTV/medya kaynaklarını filtrelemez veya incelemez ve harici yayınların çocuklara uygun olduğunu garanti etmez. POFRA kanal, film veya yayın kataloğu sağlamaz ya da içerik seçmez. Çocuklar uygulamanın Play Console'da beyan edilen hedef kitlesine dahil edilecekse yayıncı Google Play Families içerik uygunluğu ve veri koruma şartlarını ayrıca karşılamalıdır. Uygulamada kullanıcı hesabı veya hesap üzerinden senkronizasyon bulunmaz.
9. GİZLİLİK HAKLARINIZ VE ULUSLARARASI VERİ İŞLEME
Bulunduğunuz yere ve uygulanabilir mevzuata bağlı olarak kişisel verilerinize erişme, bunları düzeltme veya sildirme, işlemenin kısıtlanmasını isteme, veri taşınabilirliği ve belirli işlemlere itiraz etme haklarına sahip olabilirsiniz. Hukuki dayanak rıza olduğunda rızanızı dilediğiniz zaman geri çekebilirsiniz; bu, geri çekme öncesindeki işlemleri geriye dönük olarak geçersiz kılmaz. Ayrıca yerel veri koruma veya gizlilik otoritesine şikâyette bulunabilirsiniz. Yalnızca cihazınızda tutulan yerel kayıtlar için geliştiricinin uzaktan erişimi veya silme imkânı yoktur: uygulamadaki silme kontrollerini kullanın, Android ayarlarından uygulama verilerini temizleyin veya uygulamayı kaldırın. Google reklam hizmetlerinin işlediği veriler için Google'ın gizlilik kontrollerini ve başvuru kanallarını ve uygulanabilir mevzuattaki haklarınızı kullanın.

Geliştiriciye başvurmak için n3wroz.dev@gmail.com adresine konu satırına “POFRA Gizlilik Başvurusu” yazarak e-posta gönderin. Ülkenizi/bölgenizi ve kullanmak istediğiniz hakkı belirtin. Parola, erişim belirteci veya tam oynatma listesi URL'si göndermeyin. Başvuruyu doğrulamak için ölçülü bilgiler istenebilir ve yürürlükteki mevzuatın öngördüğü süre içinde yanıt verilir.

Uygulama, N3WROZ Interactive bağımsız geliştirici markasını kullanan bireysel geliştirici Harun Evik tarafından yayınlanır; marka ayrı bir şirket değildir. Geliştirici, yukarıda açıklanan yerel kayıtlar için kullanıcı hesabı, oynatma listesi yükleme veya senkronizasyon sunucusu işletmez. Google reklam hizmetleri ve kullanıcının seçtiği medya kaynaklarının sunucuları kendi koşulları ve gizlilik bildirimleri kapsamında veri işleyebilir ve farklı hukuki rollere sahip olabilir. Geliştirici yerel oynatma listelerini veya izleme geçmişini bağımsız olarak satmaz. Belirli bir reklam aktarımının bölgesel mevzuatta “satış” veya “paylaşım” sayılıp sayılmayacağı, uygulanabilir hukuka ve gerçek reklam yapılandırmasına bağlıdır.

GDPR veya UK GDPR'nin uygulandığı durumlarda yerel uygulama işlevleri için hukuki dayanak genel olarak kullanıcının bu işlevleri kullanma talebi ve bunları sunmak için gereken işlemlerdir. Güvenlik ve hizmetin işletilmesine ilişkin işlemler, uygun olduğu ve dengeleme değerlendirmesi desteklediği ölçüde meşru menfaate dayanabilir. Hukuken gerekli olduğunda reklam rızası UMP üzerinden istenir; UMP'nin bulunması her üçüncü taraf işlemi için tek başına hukuki dayanak oluşturmaz. Google ve medya kaynağı sağlayıcıları kendi işlem rollerini ve hukuki dayanaklarını kendileri belirler ve açıklar.

Google ve diğer hizmet sağlayıcıları bilgileri yaşadığınız ülke dışındaki ülkelerde işleyebilir. Uluslararası aktarımlar ilgili sağlayıcının koşullarına ve uygulanabilir aktarım mekanizmalarına tabidir. Ayrıntılar için ilgili sağlayıcının gizlilik ve veri işleme belgelerine bakın. Yayıncı için AB veya Birleşik Krallık temsilcisi atanması hukuken gerekliyse, ilgili bölgede dağıtımdan önce temsilcinin doğrulanmış iletişim bilgileri bu bildirime eklenmelidir; bu metin hâlihazırda atanmış bir temsilci bulunduğunu ileri sürmez.


10. POLİTİKA DEĞİŞİKLİKLERİ VE İLETİŞİM
Uygulama özellikleri, SDK'lar veya mevzuat değiştiğinde bu politika güncellenebilir. Önemli değişikliklerde güncel metin uygulama içinde ve yayıncı tarafından belirlenen herkese açık web sayfasında sunulmalıdır.
Geliştirici: Harun Evik
Geliştirici markası: N3WROZ Interactive
Gizlilik iletişimi: n3wroz.dev@gmail.com
Resmî web sitesi: https://n3wroz.com.tr/
POFRA ürün sayfası: https://n3wroz.com.tr/pofra-media-player/

Bu politika, POFRA IPTV Media Player'ın açıklanan veri işleme uygulamalarını tanımlar. Yürürlükteki mevzuat kapsamında sahip olduğunuz hakları ortadan kaldırmaz veya sınırlandırmaz.""".trimIndent()
    }

    private fun showContact() {
        val contactTitle = when (activeLanguage()) { "en" -> "Contact N3WROZ Interactive"; "es" -> "Contactar con N3WROZ Interactive"; "ar" -> "تواصل مع N3WROZ"; else -> "Bize Ulaşın – N3WROZ Interactive" }
        val contactMessage = when (activeLanguage()) {
            "en" -> "Developer: Harun Evik\nEmail: n3wroz.dev@gmail.com\nOfficial website: $CORPORATE_WEBSITE_URL\nPOFRA product page: $POFRA_WEBSITE_URL\nGitHub: https://github.com/n3wroz"
            "es" -> "Desarrollador: Harun Evik\nCorreo: n3wroz.dev@gmail.com\nSitio web oficial: $CORPORATE_WEBSITE_URL\nPágina de POFRA: $POFRA_WEBSITE_URL\nGitHub: https://github.com/n3wroz"
            "ar" -> "المطور: Harun Evik\nالبريد: n3wroz.dev@gmail.com\nالموقع الإلكتروني الرسمي: $CORPORATE_WEBSITE_URL\nصفحة POFRA: $POFRA_WEBSITE_URL\nGitHub: https://github.com/n3wroz"
            else -> "Geliştirici: Harun Evik\nE-posta: n3wroz.dev@gmail.com\nResmî web sitesi: $CORPORATE_WEBSITE_URL\nPOFRA ürün sayfası: $POFRA_WEBSITE_URL\nGitHub: https://github.com/n3wroz"
        }
        val emailButton = when (activeLanguage()) { "en" -> "Send email"; "es" -> "Enviar correo"; "ar" -> "إرسال بريد"; else -> "E-posta gönder" }
        AlertDialog.Builder(this)
            .setTitle(contactTitle)
            .setMessage(contactMessage)
            .setPositiveButton(emailButton) { _, _ ->
                val intent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:n3wroz.dev@gmail.com")
                    putExtra(Intent.EXTRA_SUBJECT, "POFRA IPTV Media Player")
                }
                try { startActivity(intent) } catch (_: Exception) {
                    showMessage(when (activeLanguage()) { "en" -> "No email app found on this device"; "es" -> "No se encontró una aplicación de correo"; "ar" -> "لم يتم العثور على تطبيق بريد"; else -> "Cihazda e-posta uygulaması bulunamadı" })
                }
            }
            .setNeutralButton(words("website")) { _, _ -> openExternalUrl(POFRA_WEBSITE_URL) }
            .setNegativeButton("GitHub") { _, _ -> openExternalUrl("https://github.com/n3wroz") }
            .show()
    }

    private fun openExternalUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            showMessage(when (activeLanguage()) { "en" -> "Could not open link"; "es" -> "No se pudo abrir el enlace"; "ar" -> "تعذر فتح الرابط"; else -> "Bağlantı açılamadı" })
        }
    }

    private fun resolveThemeColor(attribute: Int, fallback: Int): Int {
        val value = TypedValue()
        return if (theme.resolveAttribute(attribute, value, true)) {
            if (value.resourceId != 0) androidx.core.content.ContextCompat.getColor(this, value.resourceId) else value.data
        } else fallback
    }

    private fun showScrollableInfoDialog(
        title: String,
        message: String,
        onPositive: (() -> Unit)?,
        positiveButtonLabel: String? = null
    ) {
        val textView = TextView(this).apply {
            text = message
            textSize = 14f
            setTextColor(resolveThemeColor(com.google.android.material.R.attr.colorOnSurface, Color.WHITE))
            setPadding(22, 18, 22, 18)
            textDirection = if (activeLanguage() == "ar") View.TEXT_DIRECTION_RTL else View.TEXT_DIRECTION_FIRST_STRONG
            textAlignment = if (activeLanguage() == "ar") View.TEXT_ALIGNMENT_VIEW_END else View.TEXT_ALIGNMENT_VIEW_START
        }
        val scrollView = ScrollView(this).apply {
            setBackgroundColor(resolveThemeColor(com.google.android.material.R.attr.colorSurface, Color.TRANSPARENT))
            addView(textView)
            setPadding(4, 0, 4, 0)
            layoutDirection = if (activeLanguage() == "ar") View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        }
        val builder = AlertDialog.Builder(this)
            .setTitle(title)
            .setView(scrollView)
            .setNegativeButton(words("close"), null)
        if (onPositive != null) builder.setPositiveButton(positiveButtonLabel ?: when (activeLanguage()) { "en" -> "Contact"; "es" -> "Contacto"; "ar" -> "اتصال"; else -> "İletişim" }, null)
        val dialog = builder.create()
        if (onPositive != null) {
            dialog.setOnShowListener {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                    dialog.dismiss()
                    onPositive()
                }
            }
        }
        dialog.show()
        if (activeLanguage() == "ar") dialog.window?.decorView?.layoutDirection = View.LAYOUT_DIRECTION_RTL
    }

    // ------------------------------------------------
    // SETTINGS
    // ------------------------------------------------

    private fun showSettings() {

        val options = arrayOf(
            words("brightness"), words("orientation"), words("text_size"), words("language"), words("clear_cache"), words("clear_history")
        )

        AlertDialog.Builder(this)
            .setTitle(words("settings"))
            .setItems(options) { _, which ->

                when (which) {

                    0 -> showBrightnessSetting()

                    1 -> showOrientationSetting()

                    2 -> showTextSizeSetting()

                    3 -> showLanguageSetting()

                    4 -> clearAppCache()

                    5 -> clearHistory()
                }
            }
            .show()
    }

    private fun showBrightnessSetting() {

        val seekBar = SeekBar(this)

        seekBar.max = 100

        val current =
            window.attributes.screenBrightness

        val saved = preferences.getInt(
            "brightness",
            if (current in 0f..1f) {
                (current * 100).toInt()
            } else {
                70
            }
        )

        seekBar.progress = saved

        val container = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            setPadding(
                dp(24),
                dp(12),
                dp(24),
                dp(8)
            )

            addView(seekBar)
        }

        var applied = false

        val dialog = AlertDialog.Builder(this)
            .setTitle(words("brightness_title"))
            .setView(container)
            .setPositiveButton(words("apply")) { _, _ ->

                val value = seekBar.progress

                preferences.edit()
                    .putInt("brightness", value)
                    .apply()

                setAppBrightness(value)

                applied = true
            }
            .setNegativeButton(words("cancel"), null)
            .create()

        seekBar.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {

                override fun onProgressChanged(
                    seekBar: SeekBar?,
                    progress: Int,
                    fromUser: Boolean
                ) {

                    setAppBrightness(progress)
                }

                override fun onStartTrackingTouch(
                    seekBar: SeekBar?
                ) {
                }

                override fun onStopTrackingTouch(
                    seekBar: SeekBar?
                ) {
                }
            }
        )

        dialog.setOnDismissListener {

            if (!applied) {

                if (preferences.contains("brightness")) {

                    setAppBrightness(
                        preferences.getInt("brightness", 70)
                    )

                } else {

                    window.attributes =
                        window.attributes.apply {

                            screenBrightness =
                                WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                        }
                }
            }
        }

        dialog.show()
    }

    private fun setAppBrightness(value: Int) {

        val params = window.attributes

        params.screenBrightness =
            (value / 100f).coerceIn(0.01f, 1f)

        window.attributes = params
    }

    private fun showOrientationSetting() {

        val options = if (isTelevisionDevice) {
            when (activeLanguage()) {
                "en" -> arrayOf("Landscape")
                "es" -> arrayOf("Horizontal")
                "ar" -> arrayOf("أفقي")
                else -> arrayOf("Yatay")
            }
        } else when (activeLanguage()) {
            "en" -> arrayOf("Automatic", "Portrait", "Landscape")
            "es" -> arrayOf("Automático", "Vertical", "Horizontal")
            "ar" -> arrayOf("تلقائي", "عمودي", "أفقي")
            else -> arrayOf("Otomatik", "Dikey", "Yatay")
        }

        val current = if (isTelevisionDevice) 0 else
            preferences.getInt("orientation", 0)

        AlertDialog.Builder(this)
            .setTitle(words("orientation_title"))
            .setSingleChoiceItems(
                options,
                current
            ) { dialog, which ->

                val selectedOrientation = if (isTelevisionDevice) 2 else which
                preferences.edit()
                    .putInt("orientation", selectedOrientation)
                    .apply()

                applyOrientation(selectedOrientation)

                dialog.dismiss()
            }
            .setNegativeButton(words("close"), null)
            .show()
    }

    private fun applyOrientation(value: Int) {

        requestedOrientation = when (value) {

            1 -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT

            2 -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

            else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    private fun showTextSizeSetting() {

        val seekBar = SeekBar(this)

        seekBar.max = 10

        val currentSize =
            preferences.getFloat("text_size", if (isTelevisionDevice) 19f else 14f)

        seekBar.progress =
            (currentSize - 12f).toInt().coerceIn(0, 10)

        val preview = TextView(this).apply {

            text = "Kanal yazısı örneği"

            textSize = currentSize

            setTextColor(Color.WHITE)

            setPadding(
                dp(8),
                dp(12),
                dp(8),
                dp(12)
            )
        }

        val container = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            setPadding(
                dp(24),
                dp(8),
                dp(24),
                dp(8)
            )

            addView(preview)

            addView(seekBar)
        }

        seekBar.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {

                override fun onProgressChanged(
                    seekBar: SeekBar?,
                    progress: Int,
                    fromUser: Boolean
                ) {

                    preview.textSize =
                        (12 + progress).toFloat()
                }

                override fun onStartTrackingTouch(
                    seekBar: SeekBar?
                ) {
                }

                override fun onStopTrackingTouch(
                    seekBar: SeekBar?
                ) {
                }
            }
        )

        AlertDialog.Builder(this)
            .setTitle(words("text_size_title"))
            .setView(container)
            .setPositiveButton(words("save")) { _, _ ->

                val size =
                    (12 + seekBar.progress).toFloat()

                preferences.edit()
                    .putFloat("text_size", size)
                    .apply()

                applySavedTextSize()
            }
            .setNegativeButton(words("cancel"), null)
            .show()
    }

    private fun applySavedTextSize() {

        val size =
            preferences.getFloat("text_size", if (isTelevisionDevice) 19f else 14f)

        mediaAdapter.notifyDataSetChanged()

        favoritesAdapter.notifyDataSetChanged()

        findViewById<TextView>(
            R.id.nowPlayingText
        ).textSize = size

        findViewById<EditText>(
            R.id.mediaUrlInput
        ).textSize = size

        findViewById<EditText>(
            R.id.searchInput
        ).textSize = size
    }

    // ------------------------------------------------
    // LANGUAGE
    // ------------------------------------------------

    private fun showLanguageSetting() {
        val languages = arrayOf(
            words("auto_language"), "Türkçe", "English", "Español", "العربية"
        )
        val codes = arrayOf("", "tr", "en", "es", "ar")
        val current = preferences.getString("language", "") ?: ""
        val selected = codes.indexOf(current).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle(words("language"))
            .setSingleChoiceItems(languages, selected) { dialog, which ->
                preferences.edit().putString("language", codes[which]).apply()
                dialog.dismiss()
                recreate()
            }
            .setNegativeButton(words("close"), null)
            .show()
    }

    // ------------------------------------------------
    // CACHE AND HISTORY
    // ------------------------------------------------

    private fun clearAppCache() {

        AlertDialog.Builder(this)
            .setTitle(words("clear_cache_title"))
            .setMessage(
                words("cache_clear_message")
            )
            .setPositiveButton(words("clear")) { _, _ ->

                try {

                    cacheDir.listFiles()?.forEach {
                        it.deleteRecursively()
                    }

                    logoCache.clear()

                    loadingLogos.clear()

                    mediaAdapter.notifyDataSetChanged()

                    favoritesAdapter.notifyDataSetChanged()

                    showMessage(words("cache_cleared"))

                } catch (e: Exception) {

                    showMessage(words("cache_clear_failed"))

                    Log.e(
                        "POFRA",
                        "Cache temizleme hatası",
                        e
                    )
                }
            }
            .setNegativeButton(words("cancel"), null)
            .show()
    }

    private fun clearHistory() {

        AlertDialog.Builder(this)
            .setTitle(words("clear_history_title"))
            .setMessage(
                words("clear_history_message")
            )
            .setPositiveButton(words("delete")) { _, _ ->

                history.clear()

                saveEntries("history", history)

                showMessage(words("history_cleared"))
            }
            .setNegativeButton(words("cancel"), null)
            .show()
    }

    private fun applySavedSettings() {

        applyOrientation(
            preferences.getInt("orientation", 0)
        )

        if (preferences.contains("brightness")) {

            setAppBrightness(
                preferences.getInt("brightness", 70)
            )
        }
    }

    // ------------------------------------------------
    // STORAGE
    // ------------------------------------------------

    private fun loadStoredData() {

        favorites.clear()

        favorites.addAll(
            loadEntries("favorites")
        )

        history.clear()

        history.addAll(
            loadEntries("history")
        )

        savedPlaylists.clear()

        savedPlaylists.addAll(
            loadPlaylists()
        )

        refreshFavorites()

        mediaAdapter.notifyDataSetChanged()
    }

    private fun saveEntries(
        key: String,
        entries: List<MediaEntry>
    ) {

        val array = JSONArray()

        entries.forEach {

            array.put(
                JSONObject()
                    .put("title", it.title)
                    .put("url", it.url)
                    .put("logoUrl", it.logoUrl)
            )
        }

        preferences.edit()
            .putString(key, array.toString())
            .apply()
    }

    private fun loadEntries(
        key: String
    ): MutableList<MediaEntry> {

        val result = mutableListOf<MediaEntry>()

        try {

            val array = JSONArray(
                preferences.getString(key, "[]")
            )

            for (i in 0 until array.length()) {

                val item = array.getJSONObject(i)

                result.add(
                    MediaEntry(
                        title = item.getString("title"),
                        url = item.getString("url"),
                        logoUrl = item.optString("logoUrl", "")
                    )
                )
            }

        } catch (_: Exception) {
        }

        return result
    }

    private fun savePlaylists() {

        val array = JSONArray()

        savedPlaylists.forEach {

            array.put(
                JSONObject()
                    .put("title", it.title)
                    .put("source", it.source)
            )
        }

        preferences.edit()
            .putString("playlists", array.toString())
            .apply()
    }

    private fun loadPlaylists(): MutableList<SavedPlaylist> {

        val result = mutableListOf<SavedPlaylist>()

        try {

            val array = JSONArray(
                preferences.getString("playlists", "[]")
            )

            for (i in 0 until array.length()) {

                val item = array.getJSONObject(i)

                result.add(
                    SavedPlaylist(
                        item.getString("title"),
                        item.getString("source")
                    )
                )
            }

        } catch (_: Exception) {
        }

        return result
    }

    // ------------------------------------------------
    // VOLUME
    // ------------------------------------------------

    private fun updateMuteButton(button: ImageButton?) {

        button?.setImageResource(

            if (isMuted) {

                R.drawable.ic_player_volume_mute

            } else {

                R.drawable.ic_player_volume
            }
        )
    }

    // ------------------------------------------------
    // FULLSCREEN
    // ------------------------------------------------

    private fun setupFullscreenResizeButton() {

        if (fullscreenResizeButton != null) return

        val button = TextView(this).apply {
            text = "FIT"
            setTextColor(Color.WHITE)
            textSize = 13f
            setPadding(dp(14), dp(9), dp(14), dp(9))
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#CC211A2B"))
                cornerRadius = dp(8).toFloat()
                setStroke(dp(1), Color.parseColor("#A879E0"))
            }
            elevation = dp(8).toFloat()
            visibility = View.GONE
            isClickable = true
            isFocusable = true
            contentDescription = "Video display mode"
            setOnClickListener {
                showFullscreenResizeOptions()
            }
        }

        val params = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.END
        ).apply {
            setMargins(dp(12), dp(12), dp(12), dp(12))
        }

        button.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus && isFullscreen) showFullscreenResizeControl()
        }
        playerView.addView(button, params)
        fullscreenResizeButton = button
        updateFullscreenResizeButton()
    }

    private fun showFullscreenResizeControl() {
        if (!isFullscreen) return
        fullscreenControlsHandler.removeCallbacks(hideFullscreenControlsRunnable)
        fullscreenResizeButton?.visibility = View.VISIBLE
        fullscreenResizeButton?.bringToFront()
        fullscreenControlsHandler.postDelayed(hideFullscreenControlsRunnable, 3_000L)
    }

    private fun hideFullscreenResizeControl() {
        fullscreenControlsHandler.removeCallbacks(hideFullscreenControlsRunnable)
        fullscreenResizeButton?.visibility = View.GONE
    }

    private fun updateFullscreenResizeButton() {
        val label = when (fullscreenResizeMode) {
            AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> "ZOOM"
            AspectRatioFrameLayout.RESIZE_MODE_FILL -> "FILL"
            else -> "FIT"
        }
        fullscreenResizeButton?.text = "$label  ▾"
    }

    private fun showFullscreenResizeOptions() {

        val labels = when (activeLanguage()) {
            "en" -> arrayOf(
                "Fit — show the full picture",
                "Zoom — crop the edges",
                "Fill — stretch to the screen"
            )
            "es" -> arrayOf(
                "Fit — mostrar imagen completa",
                "Zoom — recortar los bordes",
                "Fill — estirar a la pantalla"
            )
            "ar" -> arrayOf(
                "Fit — عرض الصورة كاملة",
                "Zoom — قص الأطراف",
                "Fill — تمديد الصورة للشاشة"
            )
            else -> arrayOf(
                "Fit — görüntünün tamamı",
                "Zoom — kenarlardan kırpar",
                "Fill — ekranı esneterek doldurur"
            )
        }

        val modes = intArrayOf(
            AspectRatioFrameLayout.RESIZE_MODE_FIT,
            AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
            AspectRatioFrameLayout.RESIZE_MODE_FILL
        )

        val selectedIndex = modes.indexOf(fullscreenResizeMode)
            .coerceAtLeast(0)

        val title = when (activeLanguage()) {
            "en" -> "Video display"
            "es" -> "Visualización de vídeo"
            "ar" -> "عرض الفيديو"
            else -> "Görüntü boyutu"
        }

        val cancel = when (activeLanguage()) {
            "en" -> "Cancel"
            "es" -> "Cancelar"
            "ar" -> "إلغاء"
            else -> "İptal"
        }

        AlertDialog.Builder(this)
            .setTitle(title)
            .setSingleChoiceItems(labels, selectedIndex) { dialog, which ->
                fullscreenResizeMode = modes[which]
                preferences.edit().putInt("video_resize_mode", fullscreenResizeMode).apply()
                playerView.setResizeMode(fullscreenResizeMode)
                playerView.requestLayout()
                playerView.invalidate()
                updateFullscreenResizeButton()
                dialog.dismiss()
            }
            .setNegativeButton(cancel, null)
            .show()
    }

    private fun enterFullscreen() {

        if (isFullscreen) return

        isFullscreen = true

        originalChildVisibility.clear()

        for (i in 0 until mainContent.childCount) {

            val child = mainContent.getChildAt(i)

            originalChildVisibility.add(
                Pair(child, child.visibility)
            )

            if (child != playerView) {
                child.visibility = View.GONE
            }
        }

        mainContent.setPadding(0, 0, 0, 0)

        mainContent.layoutParams =
            mainContent.layoutParams.apply {

                height = ViewGroup.LayoutParams.MATCH_PARENT
            }

        playerView.layoutParams =
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )

        // Fit/Zoom/Fill is available only in fullscreen and auto-hides after inactivity.
        playerView.setResizeMode(fullscreenResizeMode)
        playerView.isFocusable = true
        playerView.isFocusableInTouchMode = true
        playerView.setOnKeyListener { _, keyCode, event ->
            if (event.action == KeyEvent.ACTION_DOWN) {
                showFullscreenResizeControl()
                if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER) {
                    showFullscreenResizeOptions()
                    true
                } else false
            } else false
        }
        showFullscreenResizeControl()
        playerView.requestFocus()

        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )

        window.decorView.systemUiVisibility = (

                View.SYSTEM_UI_FLAG_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                        View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                        View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                        View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                )

        requestedOrientation =
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

        playerView.requestLayout()
    }

    private fun exitFullscreen() {

        if (!isFullscreen) return

        isFullscreen = false

        originalChildVisibility.forEach { (view, visibility) ->

            view.visibility = visibility
        }

        originalPlayerParams?.let {

            playerView.layoutParams =
                LinearLayout.LayoutParams(it)
        }

        mainContent.layoutParams =
            mainContent.layoutParams.apply {

                height = originalContentHeight
            }

        mainContent.setPadding(
            originalContentPadding[0],
            originalContentPadding[1],
            originalContentPadding[2],
            originalContentPadding[3]
        )

        window.decorView.systemUiVisibility =
            originalSystemUiVisibility

        window.clearFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )

        requestedOrientation = originalOrientation

        hideFullscreenResizeControl()
        playerView.isFocusable = false
        playerView.isFocusableInTouchMode = false
        playerView.setOnKeyListener(null)
        playerView.setResizeMode(fullscreenResizeMode)

        playerView.requestLayout()

        mainContent.requestLayout()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (isFullscreen && event.action == KeyEvent.ACTION_DOWN) {
            showFullscreenResizeControl()
            if (event.keyCode == KeyEvent.KEYCODE_BACK || event.keyCode == KeyEvent.KEYCODE_ESCAPE) {
                exitFullscreen()
                return true
            }
        }

        if (isTelevisionDevice && event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            if (event.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
                val focusedEntry = channelEntryForFocusedView(currentFocus)
                if (focusedEntry != null) {
                    val now = event.eventTime
                    val isSecondTap = focusedEntry.url == lastFavoriteDpadTargetUrl &&
                        now - lastFavoriteDpadRightAt in 1..550
                    lastFavoriteDpadRightAt = now
                    lastFavoriteDpadTargetUrl = focusedEntry.url
                    if (isSecondTap) {
                        val focusToRestore = currentFocus
                        lastFavoriteDpadRightAt = 0L
                        lastFavoriteDpadTargetUrl = null
                        toggleFavorite(focusedEntry)
                        focusToRestore?.post {
                            if (focusToRestore.isAttachedToWindow) focusToRestore.requestFocus()
                        }
                        return true
                    }
                } else {
                    lastFavoriteDpadRightAt = 0L
                    lastFavoriteDpadTargetUrl = null
                }
            } else {
                lastFavoriteDpadRightAt = 0L
                lastFavoriteDpadTargetUrl = null
            }
        }
        return super.dispatchKeyEvent(event)
    }

    // ------------------------------------------------
    // BACK BUTTON
    // ------------------------------------------------

    private fun setupBackButton() {

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {

                override fun handleOnBackPressed() {

                    if (isFullscreen) {

                        exitFullscreen()

                    } else {

                        isEnabled = false

                        onBackPressedDispatcher.onBackPressed()
                    }
                }
            }
        )
    }

    // ------------------------------------------------
    // MESSAGES AND LIFECYCLE
    // ------------------------------------------------

    private fun showMessage(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }

    override fun onResume() {
        super.onResume()
        bannerAdView?.resume()
        playerAreaBannerAdView?.resume()
    }

    override fun onPause() {
        bannerAdView?.pause()
        playerAreaBannerAdView?.pause()
        super.onPause()
    }

    override fun onStop() {

        super.onStop()

        player?.pause()
    }

    override fun onDestroy() {
        fullscreenControlsHandler.removeCallbacks(hideFullscreenControlsRunnable)
        stopPofraConnectServer()
        try { castContext?.sessionManager?.removeSessionManagerListener(castSessionListener, CastSession::class.java) } catch (_: Exception) { }

        bannerAdView?.destroy()
        bannerAdView = null
        playerAreaBannerAdView?.destroy()
        playerAreaBannerAdView = null
        menuNativeAd?.destroy()
        menuNativeAd = null

        super.onDestroy()

        playerView.player = null

        player?.release()

        player = null

        executor.shutdown()
    }
}
