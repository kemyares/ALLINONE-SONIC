package com.omegascan.pacsopener;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.DownloadManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.URLUtil;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import com.google.mlkit.vision.barcode.BarcodeScanner;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {

    private static final String DEFAULT_PACS_HOST = "https://pacs.omegascaneg.com/viewer/";
    private static final String GITHUB_RELEASES_API =
            "https://api.github.com/repos/kemyares/ALLINONE-SONIC/releases/latest";

    public static final String PREFS_NAME        = "pacs_fast_pro_prefs";
    public static final String KEY_LAST_LINK     = "last_share_link";
    private static final String KEY_LAST_NAME    = "last_patient_name";
    private static final String KEY_LAST_ID      = "last_patient_id";
    private static final String KEY_LAST_OPENED_URL = "last_opened_url";
    private static final String KEY_LAST_OPENED_TITLE = "last_opened_title";
    private static final String KEY_HISTORY      = "unified_history_json";
    private static final String KEY_USE_INTERNAL = "use_internal_browser";
    private static final String KEY_KNOWN_IDS    = "known_today_ids";

    // Actions & Channels
    private static final String ACTION_PASTE_VIEWER = "com.omegascan.pacsopener.ACTION_PASTE_VIEWER";
    private static final String ACTION_PASTE_SHARE  = "com.omegascan.pacsopener.ACTION_PASTE_SHARE";
    private static final String ACTION_TODAY_LIST   = "com.omegascan.pacsopener.ACTION_TODAY_LIST";
    private static final String PERSIST_CHANNEL_ID  = "sonic_kem_quick_bar";
    private static final String MONITOR_CHANNEL_ID  = "sonic_kem_monitor";
    private static final int PERSIST_NOTIF_ID       = 7701;

    // Request Codes
    private static final int REQ_EXPORT_JSON  = 103;
    private static final int REQ_IMPORT_JSON  = 104;
    private static final int REQ_CAMERA_SCAN  = 105;
    private static final int REQ_GALLERY_OCR  = 106;
    private static final int REQ_CAMERA_PERM  = 201;

    // Settings Keys
    private static final String SET_SMART_CACHE     = "set_smart_cache";
    private static final String SET_EXT_AUTO_SHARE  = "set_ext_auto_share";
    private static final String SET_ARABIC_DIGITS   = "set_arabic_digits";
    private static final String SET_SOUND_VIBRATE   = "set_sound_vibrate";
    private static final String SET_HAPTIC          = "set_haptic";
    private static final String SET_LITE_MODE       = "set_lite_mode";
    private static final String SET_KEEP_SCREEN_ON  = "set_keep_screen_on";
    private static final String SET_PERSIST_NOTIF   = "set_persist_notif";
    private static final String SET_TRANSLITERATE   = "set_transliterate";
    private static final String SET_OCR_SMART_FIX   = "set_ocr_smart_fix";
    private static final String SET_THUMB_BAR       = "set_thumb_bar";
    private static final String SET_HIDE_FILTERS    = "set_hide_filters";
    private static final String SET_MINI_SHARE_BAR  = "set_mini_share_bar";
    private static final String SET_ID_VALIDATION   = "set_id_validation";
    private static final String SET_AUTO_FULLSCREEN = "set_auto_fullscreen";
    private static final String SET_SCROLL_PAD      = "set_scroll_pad";
    private static final String SET_ANNOTATED_SNAP  = "set_annotated_snap";
    private static final String SET_FOCUS_BOX_OCR   = "set_focus_box_ocr";
    private static final String SET_MODALITY_BAR    = "set_modality_bar";
    private static final String SET_AUTO_CHECK_NEW  = "set_auto_check_new";
    private static final String SET_AUTO_SHARE_NEW  = "set_auto_share_new";
    private static final String SET_MSG_TEMPLATE    = "set_msg_template";
    private static final String SET_SERVER_URL      = "set_server_url";
    private static final String SET_THEME_MODE      = "set_theme_mode";

    private static final int MAX_HISTORY = 60;

    private SharedPreferences prefs;
    private float d;
    private final Handler handler = new Handler(Looper.getMainLooper());

    // Theme Palette (5 Glassmorphic Themes incl. True AMOLED)
    private String colBg = "#05070D";
    private String colCard = "#1CFFFFFF";
    private String colCardTop = "#30FFFFFF";
    private String colCardBot = "#12FFFFFF";
    private String colSurface = "#22FFFFFF";
    private String colBorder = "#2EFFFFFF";
    private String colAccent = "#38BDF8";
    private String colAccentSoft = "#2838BDF8";
    private String colDialogBg = "#E80A0E18";
    private String colOrb1 = "#5506B6D4";
    private String colOrb2 = "#4D7C3AED";
    private String colOrb3 = "#3A10B981";
    private String colGradStart = "#0B1633";
    private String colGradEnd = "#13112E";
    private boolean isAmoledTheme = false;
    private String activeThemeMode = "glass";

    private boolean useInternalBrowser = true;
    private TextView btnModeInternal;
    private TextView btnModeExternal;

    // Server Ping & Session
    private View serverDot;
    private TextView tvSessionBadge;

    // Mini Top Share Progress Bar
    private LinearLayout miniShareBar;
    private TextView tvMiniShareText;

    // Quick Paste Banner
    private LinearLayout quickPasteBanner;
    private TextView tvQuickPasteText;
    private String pendingClipboardCode = "";

    // Last Opened Chip
    private LinearLayout lastOpenedChip;
    private TextView tvLastOpened;

    // Update Tracking
    private long activeUpdateDownloadId = -1L;
    private BroadcastReceiver updateDownloadReceiver;

    // Internal Browser Overlay (Advanced v4.6)
    private LinearLayout webOverlay;
    private LinearLayout webTopBar;
    private LinearLayout multiTabBar;
    private LinearLayout viewerModalityBar;
    private HorizontalScrollView webBottomScroll;
    private LinearLayout webBottomBar;
    private LinearLayout floatingScrollPad;
    private LinearLayout liveFilterPanel;
    private TextView tvWebTitle;
    private LinearLayout tab1Wrap, tab2Wrap;
    private TextView btnTab1, btnTab2;
    private TextView btnTab1Close, btnTab2Close;
    private ProgressBar webProgressBar;
    private WebView internalWebView1;
    private WebView internalWebView2;
    private int activeTabIndex = 1;
    private boolean isLandscape = false;
    private boolean isFullscreen = false;
    private boolean isDesktopMode = false;
    private boolean isAutoRefreshOn = false;
    private boolean isCinePlaying = false;
    private Runnable autoRefreshRunnable;
    private Runnable cineRunnable;
    private int brightnessLevel = 0; // 0=auto, 1=high, 2=low
    private int liveBrightness = 100;
    private int liveContrast = 100;
    private int liveGrayscale = 0;
    private boolean liveInvert = false;
    private String tab1Title = "تبويب 1", tab2Title = "تبويب 2";
    private String tab1Url = "", tab2Url = "";
    private String tab1Id = "", tab2Id = "";
    private String currentWebUrl = "";
    private String currentWebTitle = "";
    private String currentWebId = "";
    private String pendingFallbackQuery = "";
    private String pendingFallbackField = "";

    // Batch Scan & Live Monitor
    private final List<String> batchQueue = new ArrayList<>();
    private boolean isBatchRunning = false;
    private boolean isAutoCheckRunning = false;
    private Runnable autoCheckRunnable;
    private WebView monitorWebView;

    // Background Share WebView
    private LinearLayout bgOverlay;
    private TextView tvBgStatus;
    private WebView bgWebView;
    private boolean isExtracting = false;
    private String currentTargetUrl = "";
    private String currentPatientId = "";
    private String currentPatientName = "";

    // Timer
    private long extractionStartMs = 0L;
    private Runnable timerRunnable;
    private String lastProgressMsg = "جاري الاستخراج...";

    // Share UI on Search Page
    private Button btnShareViewer;
    private LinearLayout progressCard;
    private TextView tvProgressStatus;
    private LinearLayout lastLinkCard;
    private TextView tvPatientInfo;
    private TextView tvLastLink;
    private LinearLayout bottomThumbBar;

    // Tabs & Pages
    private TextView tabSearch;
    private TextView tabHistory;
    private ScrollView searchScroll;
    private LinearLayout historyPage;
    private EditText etHistorySearch;
    private TextView chipHistAll;
    private TextView chipHistShare;
    private TextView chipHistCT;
    private TextView chipHistMR;
    private TextView chipHistCR;
    private String historyFilterMode = "ALL";
    private LinearLayout historyListLayout;
    private boolean isHistoryDirty = true;

    // Inputs & Filters
    private EditText etPatientId;
    private TextView tvIdValidation;
    private EditText etPatientName;
    private EditText etAccession;
    private EditText etStudyDesc;
    private EditText etBodyPart;
    private EditText etStudyId;
    private EditText etBirthDate;
    private EditText etComments;

    private LinearLayout advancedFiltersBody;
    private TextView btnToggleFiltersCard;

    private LinearLayout dateRangeRow;
    private Button btnDateFrom;
    private Button btnDateTo;
    private String customDateFrom = "";
    private String customDateTo = "";
    private Calendar quickJumpCal = Calendar.getInstance();

    private LinearLayout extraFiltersBox;
    private TextView btnToggleExtra;

    private String selectedDate = "";
    private String selectedSex = "";
    private final Set<String> selectedModalities = new LinkedHashSet<>();
    private final List<TextView> dateChips = new ArrayList<>();
    private final List<TextView> sexChips = new ArrayList<>();
    private final List<TextView> modalityChips = new ArrayList<>();

    private static final String[][] DATE_OPTIONS = {
            {"الكل", ""}, {"اليوم", "today"}, {"أمس", "yesterday"},
            {"أسبوع", "pastweek"}, {"شهر", "pastmonth"}, {"نطاق مخصص", "range"}
    };
    private static final String[][] SEX_OPTIONS = {
            {"الكل", ""}, {"ذكر (M)", "m"}, {"أنثى (F)", "f"}
    };
    private static final String[] MODALITY_ROW1 = {"CT", "MR", "CR"};
    private static final String[] MODALITY_ROW2 = {"DX", "US", "MG"};

    private String getPacHost() {
        String s = prefs.getString(SET_SERVER_URL, DEFAULT_PACS_HOST).trim();
        if (s.isEmpty()) return DEFAULT_PACS_HOST;
        if (!s.startsWith("http")) s = "https://" + s;
        if (!s.endsWith("/")) s += "/";
        return s;
    }

    private String getBaseList() { return getPacHost() + "#/list"; }
    private String getBaseViewer() { return getPacHost() + "#/viewer"; }

    private static final String[] THEME_KEYS = {"glass", "amoled", "ocean", "aurora", "slate"};
    private static final String[] THEME_NAMES = {
            "زجاجي ليلي (iOS Glass)",
            "أسود كامل (AMOLED)",
            "محيط زجاجي (Ocean)",
            "أرورا بنفسجي (Aurora)",
            "تيتانيوم طبي (Slate)"
    };
    private static final String[] THEME_SWATCHES = {"#38BDF8", "#000000", "#2DD4BF", "#A78BFA", "#CBD5E1"};

    private void loadThemePalette() {
        String mode = prefs.getString(SET_THEME_MODE, "glass");
        if ("navy".equals(mode)) mode = "glass"; // backwards-compat with legacy value
        activeThemeMode = mode;
        isAmoledTheme = "amoled".equals(mode);

        if ("amoled".equals(mode)) {
            colBg = "#000000";
            colGradStart = "#000000";
            colGradEnd = "#000000";
            colCard = "#14FFFFFF";
            colCardTop = "#1EFFFFFF";
            colCardBot = "#0DFFFFFF";
            colSurface = "#1CFFFFFF";
            colBorder = "#2BFFFFFF";
            colAccent = "#E2E8F0";
            colAccentSoft = "#26FFFFFF";
            colDialogBg = "#F2060608";
            colOrb1 = "#00000000";
            colOrb2 = "#00000000";
            colOrb3 = "#00000000";
        } else if ("ocean".equals(mode)) {
            colBg = "#030B14";
            colGradStart = "#041A2C";
            colGradEnd = "#03121E";
            colCard = "#1AFFFFFF";
            colCardTop = "#2AFFFFFF";
            colCardBot = "#10FFFFFF";
            colSurface = "#20FFFFFF";
            colBorder = "#2B5EEAD4";
            colAccent = "#2DD4BF";
            colAccentSoft = "#282DD4BF";
            colDialogBg = "#EC061320";
            colOrb1 = "#4A0EA5E9";
            colOrb2 = "#4A14B8A6";
            colOrb3 = "#3306B6D4";
        } else if ("aurora".equals(mode)) {
            colBg = "#080512";
            colGradStart = "#160A2E";
            colGradEnd = "#0D0920";
            colCard = "#1CFFFFFF";
            colCardTop = "#2EFFFFFF";
            colCardBot = "#12FFFFFF";
            colSurface = "#22FFFFFF";
            colBorder = "#33A78BFA";
            colAccent = "#A78BFA";
            colAccentSoft = "#28A78BFA";
            colDialogBg = "#EC0D081A";
            colOrb1 = "#557C3AED";
            colOrb2 = "#44EC4899";
            colOrb3 = "#3A3B82F6";
        } else if ("slate".equals(mode)) {
            colBg = "#0A0C10";
            colGradStart = "#141820";
            colGradEnd = "#0C0E13";
            colCard = "#1DFFFFFF";
            colCardTop = "#2EFFFFFF";
            colCardBot = "#12FFFFFF";
            colSurface = "#24FFFFFF";
            colBorder = "#2EFFFFFF";
            colAccent = "#CBD5E1";
            colAccentSoft = "#26CBD5E1";
            colDialogBg = "#EE101319";
            colOrb1 = "#2E94A3B8";
            colOrb2 = "#2664748B";
            colOrb3 = "#1E475569";
        } else {
            activeThemeMode = "glass";
            colBg = "#05070D";
            colGradStart = "#0B1633";
            colGradEnd = "#13112E";
            colCard = "#1CFFFFFF";
            colCardTop = "#30FFFFFF";
            colCardBot = "#12FFFFFF";
            colSurface = "#22FFFFFF";
            colBorder = "#2EFFFFFF";
            colAccent = "#38BDF8";
            colAccentSoft = "#2838BDF8";
            colDialogBg = "#EB0A0F1B";
            colOrb1 = "#5506B6D4";
            colOrb2 = "#4D7C3AED";
            colOrb3 = "#3A10B981";
        }
    }

    private void applySystemBarTheme() {
        try {
            if (Build.VERSION.SDK_INT >= 21) {
                int barColor = Color.parseColor(isAmoledTheme ? "#000000" : colBg);
                getWindow().setStatusBarColor(barColor);
                getWindow().setNavigationBarColor(barColor);
            }
        } catch (Exception ignored) {}
    }

    private String getActiveThemeLabel() {
        for (int i = 0; i < THEME_KEYS.length; i++) {
            if (THEME_KEYS[i].equals(activeThemeMode)) return THEME_NAMES[i];
        }
        return THEME_NAMES[0];
    }

    private void applyThemeAndRestart(String themeKey) {
        prefs.edit().putString(SET_THEME_MODE, themeKey).apply();
        SonicWidgetProvider.refreshAllWidgets(this);
        recreate();
    }

    private WebView getActiveInternalWebView() {
        return activeTabIndex == 2 ? internalWebView2 : internalWebView1;
    }

    private static final String EXTRACT_ID_FOR_SHARE_JS =
            "(function(){try{function isVis(el){if(!el)return false;var r=el.getBoundingClientRect();return r.width>0&&r.height>0;}function idFromRow(row){var tds=Array.from(row.querySelectorAll('td'));if(tds.length<2)return '';var table=row.closest('table');if(table){var ths=Array.from(table.querySelectorAll('thead th, tr th'));for(var i=0;i<ths.length;i++){var h=(ths[i].innerText||'').trim().toLowerCase();if((h==='id'||h.indexOf('patient id')!==-1||h.indexOf('patientid')!==-1)&&tds[i]){var v=(tds[i].innerText||'').trim();if(v)return v;}}}var v1=(tds[1].innerText||'').trim();if(v1)return v1;return (tds[0].innerText||'').trim();}var trs=Array.from(document.querySelectorAll('tbody tr, table tr')).filter(function(tr){return isVis(tr)&&tr.querySelectorAll('td').length>=3&&(tr.innerText||'').trim().length>5;});for(var i=0;i<trs.length;i++){var cb=trs[i].querySelector('input[type=checkbox]');if((cb&&cb.checked)||(trs[i].className&&trs[i].className.toLowerCase().indexOf('select')!==-1)){var pid=idFromRow(trs[i]);if(pid){AndroidFastBridge.onShareFromInternalBrowser(pid);return;}}}if(trs.length>0){var pid0=idFromRow(trs[0]);if(pid0){AndroidFastBridge.onShareFromInternalBrowser(pid0);return;}}var m=window.location.href.match(/patientid=([^&]+)/i);if(m&&m[1]){AndroidFastBridge.onShareFromInternalBrowser(decodeURIComponent(m[1]));return;}AndroidFastBridge.onShareFromInternalBrowser('');}catch(e){AndroidFastBridge.onShareFromInternalBrowser('');}})();";

    private static final String EXTRACT_NAME_JS_TEMPLATE =
            "(function(){if(window.__fastNameTimer)clearInterval(window.__fastNameTimer);var tries=0,fallbackDone=false,fbQuery='__FB_QUERY__',fbField='__FB_FIELD__';function isVisible(el){if(!el)return false;var r=el.getBoundingClientRect();return r.width>0&&r.height>0;}function setInputVal(el,val){el.focus();var desc=Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype,'value');if(desc&&desc.set)desc.set.call(el,val);else el.value=val;el.dispatchEvent(new Event('input',{bubbles:true}));el.dispatchEvent(new Event('change',{bubbles:true}));}function tryUiSearchFallback(){if(fallbackDone||!fbQuery)return false;fallbackDone=true;try{var inputs=Array.from(document.querySelectorAll('input[type=text],input:not([type])')).filter(function(i){if(!isVisible(i))return false;var ph=(i.placeholder||'').toLowerCase();return ph.indexOf('date')===-1&&ph.indexOf('start')===-1&&ph.indexOf('end')===-1;});if(inputs.length>0){var target=inputs[0],sel=document.querySelector('select');if(sel&&fbField){var match=Array.from(sel.options).find(function(o){return(o.text+' '+o.value).toLowerCase().indexOf(fbField)!==-1;});if(match){sel.value=match.value;sel.dispatchEvent(new Event('change',{bubbles:true}));}}setInputVal(target,fbQuery);var btns=Array.from(document.querySelectorAll('button,a,div')).filter(function(b){if(!isVisible(b))return false;var r=b.getBoundingClientRect();return r.top<260&&r.width<90&&((b.title||'').toLowerCase().indexOf('search')!==-1||(b.innerText||'').trim().toLowerCase()==='search'||b.querySelector('.fa-search,.glyphicon-search,svg'));});if(btns.length>0)btns[btns.length-1].click();target.dispatchEvent(new KeyboardEvent('keydown',{key:'Enter',keyCode:13,which:13,bubbles:true}));return true;}}catch(e){}return false;}function findName(){try{var bodyTxt=document.body?document.body.innerText:'';if(bodyTxt.indexOf('No items found')!==-1){if(!fallbackDone&&fbQuery){tryUiSearchFallback();return '';}return '__EMPTY__';}var trs=document.querySelectorAll('tbody tr, table tr');for(var j=0;j<trs.length;j++){var row=trs[j];if(!isVisible(row))continue;var tds=row.querySelectorAll('td');if(tds.length<3||(row.innerText||'').trim().length<=5)continue;var table=row.closest('table');if(table){var ths=table.querySelectorAll('thead th, tr th');for(var k=0;k<ths.length;k++){if((ths[k].innerText||'').trim().toLowerCase().indexOf('name')!==-1&&tds[k]){var v=(tds[k].innerText||'').trim();if(v.length>1)return v;}}}var fb=(tds[2].innerText||'').trim();if(fb.length>1)return fb;}}catch(e){}return '';}window.__fastNameTimer=setInterval(function(){tries++;var name=findName();if(name==='__EMPTY__'){clearInterval(window.__fastNameTimer);try{AndroidFastBridge.onNoItemsFound();}catch(e){}}else if(name){clearInterval(window.__fastNameTimer);try{AndroidFastBridge.onPatientNameFound(name);}catch(e){}}else if(tries>=22){clearInterval(window.__fastNameTimer);}},500);})();";

    // STABLE SHARE JS (UNTOUCHED)
    private static final String BG_SHARE_JS_TEMPLATE =
            "(function(){if(window.__sonicShareRunning)return;window.__sonicShareRunning=true;const PACS_HOST='pacs.omegascaneg.com',TARGET_URL='__TARGET_URL__',sleep=ms=>new Promise(r=>setTimeout(r,ms));function sendStatus(m){try{AndroidBgBridge.onStatus(m);}catch(e){}}function isVisible(el){if(!el)return false;const r=el.getBoundingClientRect(),s=window.getComputedStyle(el);return r.width>0&&r.height>0&&s.visibility!=='hidden'&&s.display!=='none';}function realClick(el){if(!el)return;['mousedown','mouseup','click'].forEach(t=>el.dispatchEvent(new MouseEvent(t,{bubbles:true,cancelable:true,view:window})));}function setInputVal(el,val){if(!el)return;el.focus();const d=Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype,'value');if(d&&d.set)d.set.call(el,val);else el.value=val;el.dispatchEvent(new Event('input',{bubbles:true}));el.dispatchEvent(new Event('change',{bubbles:true}));}function isValidViewerUrl(u){if(!u||u.length<25)return false;const l=u.toLowerCase();return(l.includes(PACS_HOST)||l.includes(window.location.host.toLowerCase()))&&l.includes('viewer')&&!l.includes('#/list');}function findViewerUrl(){const lbl=Array.from(document.querySelectorAll('div,tr,li,label,span')).find(el=>el.children.length===0&&(el.innerText||'').trim()==='Viewer');if(lbl){let p=lbl.parentElement;for(let i=0;i<4&&p;i++){const inp=p.querySelector('input[type=text],input:not([type=checkbox]):not([type=radio]),textarea');if(inp&&inp.value&&inp.value.trim().startsWith('http'))return inp.value.trim();const a=p.querySelector('a[href^=\"http\"]');if(a&&a.href)return a.href.trim();const c=p.querySelector('[data-clipboard-text]');if(c&&c.getAttribute('data-clipboard-text').startsWith('http'))return c.getAttribute('data-clipboard-text').trim();p=p.parentElement;}}const inps=Array.from(document.querySelectorAll('input,textarea')).filter(i=>i.value&&i.value.trim().startsWith('http')),vIn=inps.find(i=>isValidViewerUrl(i.value));if(vIn)return vIn.value.trim();if(inps.length>=2)return inps[1].value.trim();const ls=Array.from(document.querySelectorAll('a[href^=\"http\"]')).filter(a=>a.href.includes(PACS_HOST)),vL=ls.find(a=>isValidViewerUrl(a.href));if(vL)return vL.href.trim();if(ls.length>=2)return ls[1].href.trim();return null;}function extractPatientName(row){try{const tds=Array.from(row.querySelectorAll('td')),t=row.closest('table');if(t){const ths=Array.from(t.querySelectorAll('thead th, tr th')),idx=ths.findIndex(th=>(th.innerText||'').trim().toLowerCase().includes('name'));if(idx>=0&&tds[idx]){const v=(tds[idx].innerText||'').trim();if(v.length>1)return v;}}if(tds.length>=3){const fb=(tds[2].innerText||'').trim();if(fb.length>1)return fb;}}catch(e){}return '';}function findShareButton(){const all=Array.from(document.querySelectorAll('button,a,div,span,i,li'));let b=all.find(el=>isVisible(el)&&el.innerText&&el.innerText.trim()==='Share'&&el.children.length===0);if(b)return b;b=all.find(el=>{if(!isVisible(el))return false;const r=el.getBoundingClientRect();if(r.top>350||r.width>120||r.height>120)return false;const a=[el.getAttribute('title'),el.getAttribute('aria-label'),el.getAttribute('data-original-title'),el.getAttribute('ng-click'),el.getAttribute('uib-tooltip'),el.getAttribute('tooltip'),typeof el.className==='string'?el.className:'',el.id].join(' ').toLowerCase();return a.includes('share')&&!a.includes('unshare');});if(b)return b.closest('button,a,li')||b;b=Array.from(document.querySelectorAll('button,a,li')).find(el=>isVisible(el)&&el.getBoundingClientRect().top<350&&(el.textContent||'').trim().toLowerCase()==='share');if(b)return b;const icons=Array.from(document.querySelectorAll('button,a,i,span,svg')).filter(el=>{if(!isVisible(el))return false;const r=el.getBoundingClientRect();return r.top>40&&r.top<260&&r.width>=16&&r.width<=60&&r.height>=16&&r.height<=60&&(el.innerText||'').trim()==='';}),u=[];for(const el of icons){const r=el.getBoundingClientRect();if(!u.some(x=>Math.abs(x.r.left-r.left)<12&&Math.abs(x.r.top-r.top)<12))u.push({el,r});}u.sort((a,b)=>Math.abs(a.r.top-b.r.top)>15?a.r.top-b.r.top:a.r.left-b.r.left);if(u.length>=7){const t=u[6].el;return t.closest('button,a,li')||t;}return null;}function selectFirstStudyRow(){const trs=Array.from(document.querySelectorAll('tbody tr, table tr')).filter(tr=>isVisible(tr)&&tr.querySelectorAll('td').length>=3&&(tr.innerText||'').trim().length>5);if(trs.length>0){const r=trs[0],pn=extractPatientName(r);if(pn){try{AndroidBgBridge.onPatientNameFound(pn);}catch(e){}}const tds=r.querySelectorAll('td');const target=tds.length>1?tds[1]:r;target.click();return true;}return false;}async function run(){try{sendStatus('جاري البحث عن الفحص في الخلفية...');let asked=false;for(let i=0;i<180;i++){if(!window.__sonicShareRunning)return;const pw=Array.from(document.querySelectorAll('input[type=password]')).find(isVisible);if(pw){if(!asked){asked=true;const ins=Array.from(document.querySelectorAll('input')).filter(el=>isVisible(el)&&el!==pw&&(el.type==='text'||el.type==='email'||!el.type));if(ins.length>0&&!ins[0].value)setInputVal(ins[0],'tech');if(!pw.value)setInputVal(pw,'tech');AndroidBgBridge.onLoginRequired();}await sleep(500);continue;}if(asked){asked=false;AndroidBgBridge.onLoginSuccess();if(TARGET_URL&&!window.location.href.includes('patientid=')){window.location.href=TARGET_URL;await sleep(1500);continue;}}const bt=document.body?document.body.innerText:'';if(bt.includes('Share Study/Patient')||bt.includes('Information of Share'))break;if(selectFirstStudyRow()){await sleep(500);break;}await sleep(400);}if(!window.__sonicShareRunning)return;const bn=document.body?document.body.innerText:'';if(!bn.includes('Share Study/Patient')&&!bn.includes('Information of Share')){sendStatus('جاري الضغط على أيقونة Share...');let sb=null;for(let i=0;i<15;i++){if(!window.__sonicShareRunning)return;sb=findShareButton();if(sb)break;await sleep(300);}if(!sb){AndroidBgBridge.onError('لم يتم العثور على الفحص أو زر Share');return;}realClick(sb);for(let i=0;i<25;i++){await sleep(250);if(document.body.innerText.includes('Share Study/Patient'))break;}}if(!window.__sonicShareRunning)return;if(document.body.innerText.includes('Share Study/Patient')){sendStatus('جاري إنشاء رابط Viewer (90 يوم)...');const g=Array.from(document.querySelectorAll('label,span,div')).find(el=>isVisible(el)&&el.innerText&&el.innerText.trim()==='Guest');if(g){realClick(g);const rad=g.querySelector('input[type=radio]')||g.previousElementSibling;if(rad)realClick(rad);}await sleep(200);const dy=Array.from(document.querySelectorAll('button,span,div,label')).find(el=>isVisible(el)&&el.innerText&&el.innerText.trim()==='90 days');if(dy)realClick(dy);await sleep(200);const cf=Array.from(document.querySelectorAll('button')).filter(el=>isVisible(el)&&el.innerText&&el.innerText.trim()==='Share').sort((a,b)=>b.getBoundingClientRect().top-a.getBoundingClientRect().top);if(cf.length>0)realClick(cf[0]);}let f=null;for(let a=0;a<480;a++){if(!window.__sonicShareRunning)return;await sleep(500);const tx=document.body?document.body.innerText:'',pr=tx.match(/Sharing\\s+\\d+%/i);if(pr){sendStatus('الموقع يجهز الرابط: '+pr[0]);continue;}if(!tx.includes('Information of Share'))continue;f=findViewerUrl();if(f)break;}if(f&&window.__sonicShareRunning)AndroidBgBridge.onShareUrlFound(f);else if(window.__sonicShareRunning)AndroidBgBridge.onError('لم يتم العثور على رابط Viewer — تأكد من رقم المريض');}catch(e){if(window.__sonicShareRunning)AndroidBgBridge.onError('حدث خطأ أثناء الاستخراج، حاول مرة أخرى');}finally{window.__sonicShareRunning=false;}}run();})();";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        useInternalBrowser = prefs.getBoolean(KEY_USE_INTERNAL, true);
        d = getResources().getDisplayMetrics().density;
        loadThemePalette();
        applySystemBarTheme();

        buildProUI();
        setupInternalBrowserOverlay();
        setupBackgroundWebView();
        setupMonitorWebView();
        registerUpdateDownloadReceiver();
        refreshBrowserToggleStyles();
        refreshLastLink();
        refreshLastOpenedChip();
        updateHistoryCountOnly();
        switchTab(true);
        pingPacsServer();
        checkForGitHubUpdate(false);
        updatePersistentNotification();
        startOrStopAutoCheck();
        handleIncomingIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIncomingIntent(intent);
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (!isSettingEnabled(SET_AUTO_FULLSCREEN, true) || webOverlay == null || webOverlay.getVisibility() != View.VISIBLE) return;
        View decor = getWindow().getDecorView();
        if (newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            isFullscreen = true;
            decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
            if (webTopBar != null) webTopBar.setVisibility(View.GONE);
            if (multiTabBar != null) multiTabBar.setVisibility(View.GONE);
            if (viewerModalityBar != null) viewerModalityBar.setVisibility(View.GONE);
            if (webBottomScroll != null) webBottomScroll.setVisibility(View.GONE);
        } else if (newConfig.orientation == Configuration.ORIENTATION_PORTRAIT) {
            isFullscreen = false;
            decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
            if (webTopBar != null) webTopBar.setVisibility(View.VISIBLE);
            if (multiTabBar != null) multiTabBar.setVisibility(View.VISIBLE);
            if (viewerModalityBar != null && isSettingEnabled(SET_MODALITY_BAR, true)) viewerModalityBar.setVisibility(View.VISIBLE);
            if (webBottomScroll != null) webBottomScroll.setVisibility(View.VISIBLE);
        }
    }

    private void vibrateShort(View v) {
        if (!isSettingEnabled(SET_HAPTIC, true)) return;
        if (v != null) v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
    }

    private void notifyExtractionComplete() {
        if (!isSettingEnabled(SET_SOUND_VIBRATE, true)) return;
        try {
            Vibrator vib = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vib != null && vib.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= 26) vib.vibrate(VibrationEffect.createOneShot(180, VibrationEffect.DEFAULT_AMPLITUDE));
                else vib.vibrate(180);
            }
            Uri notifUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            RingtoneManager.getRingtone(getApplicationContext(), notifUri).play();
        } catch (Exception ignored) {}
    }

    // ==================== LIVE MONITOR FOR NEW CASES ====================

    @SuppressLint({"SetJavaScriptEnabled", "JavascriptInterface"})
    private void setupMonitorWebView() {
        monitorWebView = new WebView(this);
        monitorWebView.setVisibility(View.GONE);
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            cm.setAcceptThirdPartyCookies(monitorWebView, true);
        }
        WebSettings ws = monitorWebView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setDatabaseEnabled(true);
        ws.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        monitorWebView.addJavascriptInterface(new MonitorBridge(), "AndroidMonitorBridge");
        monitorWebView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                if (url == null || url.equals("about:blank")) return;
                handler.postDelayed(() -> injectMonitorScript(), 2500);
            }
        });
    }

    private void injectMonitorScript() {
        if (monitorWebView == null) return;
        String js = "(function(){" +
                "try{" +
                "var trs=Array.from(document.querySelectorAll('tbody tr, table tr')).filter(function(tr){return tr.querySelectorAll('td').length>=3;});" +
                "var list=[];" +
                "trs.forEach(function(row){" +
                "var tds=Array.from(row.querySelectorAll('td'));" +
                "var id=(tds[1]?tds[1].innerText:'').trim();" +
                "var name=(tds[2]?tds[2].innerText:'').trim();" +
                "if(id && id.length>=2){list.push(id+'|||'+name);}" +
                "});" +
                "AndroidMonitorBridge.onCasesScanned(list.join(';;'));" +
                "}catch(e){}" +
                "})();";
        monitorWebView.evaluateJavascript(js, null);
    }

    private class MonitorBridge {
        @JavascriptInterface
        public void onCasesScanned(String raw) {
            runOnUiThread(() -> handleMonitoredCases(raw));
        }
    }

    private void handleMonitoredCases(String raw) {
        if (raw == null || raw.trim().isEmpty()) return;
        Set<String> known = new LinkedHashSet<>();
        String saved = prefs.getString(KEY_KNOWN_IDS, "");
        if (!saved.isEmpty()) {
            for (String s : saved.split(",")) {
                if (!s.trim().isEmpty()) known.add(s.trim());
            }
        }

        boolean firstRun = known.isEmpty();
        List<String> newIds = new ArrayList<>();
        List<String> newNames = new ArrayList<>();

        String[] items = raw.split(";;");
        for (String item : items) {
            if (!item.contains("|||")) continue;
            String[] parts = item.split("\\|\\|\\|", 2);
            String id = parts[0].trim();
            String name = parts.length > 1 ? parts[1].trim() : "";
            if (id.isEmpty()) continue;

            if (!known.contains(id)) {
                known.add(id);
                if (!firstRun) {
                    newIds.add(id);
                    newNames.add(name);
                }
            }
        }

        prefs.edit().putString(KEY_KNOWN_IDS, TextUtils.join(",", known)).apply();

        if (firstRun) {
            Toast.makeText(this, "تم تسجيل " + known.size() + " حالة حالية — سيراقب التطبيق أي حالة جديدة", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!newIds.isEmpty()) {
            String title = newIds.size() == 1
                    ? "حالة جديدة: " + (!newNames.get(0).isEmpty() ? newNames.get(0) : newIds.get(0))
                    : "تم رصد " + newIds.size() + " حالات جديدة!";
            String body = "ID: " + TextUtils.join(", ", newIds);
            showNewCaseNotification(title, body);

            if (isSettingEnabled(SET_AUTO_SHARE_NEW, false)) {
                for (String nid : newIds) {
                    if (!batchQueue.contains(nid) && findExistingShareInHistory(nid) == null) {
                        batchQueue.add(nid);
                    }
                }
                if (!isExtracting && !batchQueue.isEmpty()) {
                    isBatchRunning = true;
                    runNextInBatch();
                }
            }
        }
    }

    private void showNewCaseNotification(String title, String body) {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(
                    MONITOR_CHANNEL_ID, "تنبيهات الحالات الجديدة", NotificationManager.IMPORTANCE_HIGH));
        }
        int flags = Build.VERSION.SDK_INT >= 23
                ? PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
                : PendingIntent.FLAG_UPDATE_CURRENT;
        PendingIntent pi = PendingIntent.getActivity(this, 99, new Intent(this, MainActivity.class), flags);

        Notification.Builder nb = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, MONITOR_CHANNEL_ID)
                : new Notification.Builder(this);
        nb.setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setAutoCancel(true)
                .setContentIntent(pi);
        nm.notify((int) System.currentTimeMillis(), nb.build());
    }

    private void startOrStopAutoCheck() {
        if (autoCheckRunnable != null) handler.removeCallbacks(autoCheckRunnable);
        if (!isSettingEnabled(SET_AUTO_CHECK_NEW, false)) {
            isAutoCheckRunning = false;
            return;
        }
        isAutoCheckRunning = true;
        autoCheckRunnable = new Runnable() {
            @Override
            public void run() {
                if (!isSettingEnabled(SET_AUTO_CHECK_NEW, false)) {
                    isAutoCheckRunning = false;
                    return;
                }
                if (!isExtracting && monitorWebView != null) {
                    monitorWebView.loadUrl(getBaseList() + "?studydate=today");
                }
                handler.postDelayed(this, 180000); // يفحص كل 3 دقائق
            }
        };
        handler.postDelayed(autoCheckRunnable, 10000);
    }

    // ==================== OCR + BARCODE + FOCUS BOX ====================

    private void launchCameraOcr() {
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA_PERM);
            return;
        }
        try {
            startActivityForResult(new Intent(MediaStore.ACTION_IMAGE_CAPTURE), REQ_CAMERA_SCAN);
        } catch (Exception e) {
            Toast.makeText(this, "تعذر فتح الكاميرا على هذا الجهاز", Toast.LENGTH_SHORT).show();
        }
    }

    private void launchGalleryOcr() {
        try {
            Intent i = new Intent(Intent.ACTION_GET_CONTENT);
            i.setType("image/*");
            startActivityForResult(Intent.createChooser(i, "اختر صورة الريكويست"), REQ_GALLERY_OCR);
        } catch (Exception e) {
            Toast.makeText(this, "تعذر فتح المعرض", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_CAMERA_PERM) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) launchCameraOcr();
            else Toast.makeText(this, "يرجى السماح بإذن الكاميرا لقراءة الكود", Toast.LENGTH_LONG).show();
        }
    }

    private String smartFixOcrDigits(String input) {
        if (input == null) return "";
        String s = normalizeDigits(input);
        if (isSettingEnabled(SET_OCR_SMART_FIX, true)) {
            s = s.replace('O', '0').replace('o', '0')
                 .replace('I', '1').replace('l', '1').replace('|', '1')
                 .replace('S', '5').replace('B', '8');
        }
        return s;
    }

    private void processImageForOcrAndBarcode(Bitmap bmp) {
        if (bmp == null) { Toast.makeText(this, "تعذر قراءة الصورة", Toast.LENGTH_SHORT).show(); return; }
        Toast.makeText(this, "جاري فحص الباركود والنص...", Toast.LENGTH_SHORT).show();

        Bitmap targetBmp = bmp;
        if (isSettingEnabled(SET_FOCUS_BOX_OCR, true) && bmp.getWidth() > 200 && bmp.getHeight() > 200) {
            int cw = (int) (bmp.getWidth() * 0.8);
            int ch = (int) (bmp.getHeight() * 0.5);
            int cx = (bmp.getWidth() - cw) / 2;
            int cy = (bmp.getHeight() - ch) / 2;
            try { targetBmp = Bitmap.createBitmap(bmp, cx, cy, cw, ch); } catch (Exception ignored) {}
        }

        InputImage image = InputImage.fromBitmap(targetBmp, 0);
        BarcodeScanner scanner = BarcodeScanning.getClient();
        scanner.process(image)
                .addOnSuccessListener(barcodes -> {
                    if (barcodes != null && !barcodes.isEmpty()) {
                        String val = barcodes.get(0).getRawValue();
                        if (val != null && !val.trim().isEmpty()) {
                            String fixed = smartFixOcrDigits(val.trim()).replaceAll("[^0-9A-Za-z]", "");
                            etPatientId.setText(fixed); etPatientId.setSelection(fixed.length());
                            Toast.makeText(this, "تم قراءة الباركود: " + fixed, Toast.LENGTH_SHORT).show();
                            return;
                        }
                    }
                    runMlKitTextOcr(image);
                })
                .addOnFailureListener(e -> runMlKitTextOcr(image));
    }

    private void runMlKitTextOcr(InputImage image) {
        TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        recognizer.process(image)
                .addOnSuccessListener(visionText -> {
                    String raw = smartFixOcrDigits(visionText.getText());
                    Set<String> foundNumbers = new LinkedHashSet<>();
                    Matcher m = Pattern.compile("\\d{3,15}").matcher(raw);
                    while (m.find()) foundNumbers.add(m.group());
                    if (foundNumbers.isEmpty()) {
                        Toast.makeText(this, "لم يتم العثور على أرقام واضحة في الصورة", Toast.LENGTH_LONG).show();
                    } else if (foundNumbers.size() == 1) {
                        String code = foundNumbers.iterator().next();
                        etPatientId.setText(code); etPatientId.setSelection(code.length());
                        Toast.makeText(this, "تم قراءة الكود: " + code, Toast.LENGTH_SHORT).show();
                    } else {
                        String[] arr = foundNumbers.toArray(new String[0]);
                        new AlertDialog.Builder(this).setTitle("اختر كود المريض (Patient ID)")
                                .setItems(arr, (d1, which) -> { etPatientId.setText(arr[which]); etPatientId.setSelection(arr[which].length()); })
                                .setNegativeButton("إلغاء", null).show();
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(this, "فشل قراءة النص من الصورة", Toast.LENGTH_SHORT).show());
    }

    // ==================== PERSISTENT QUICK NOTIFICATION ====================

    private void updatePersistentNotification() {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (!isSettingEnabled(SET_PERSIST_NOTIF, false)) { nm.cancel(PERSIST_NOTIF_ID); return; }
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(
                    PERSIST_CHANNEL_ID, "شريط الوصول السريع", NotificationManager.IMPORTANCE_LOW));
        }
        int flags = Build.VERSION.SDK_INT >= 23
                ? PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
                : PendingIntent.FLAG_UPDATE_CURRENT;
        PendingIntent piView = PendingIntent.getActivity(this, 1,
                new Intent(this, MainActivity.class).setAction(ACTION_PASTE_VIEWER), flags);
        PendingIntent piShare = PendingIntent.getActivity(this, 2,
                new Intent(this, MainActivity.class).setAction(ACTION_PASTE_SHARE), flags);
        Notification.Builder nb = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, PERSIST_CHANNEL_ID)
                : new Notification.Builder(this);
        nb.setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("SONIC KEM — وصول سريع")
                .setContentText("اضغط لفتح الكود المنسوخ أو استخراج رابط Share")
                .setOngoing(true)
                .addAction(0, "لصق وفتح", piView)
                .addAction(0, "لصق وShare", piShare);
        nm.notify(PERSIST_NOTIF_ID, nb.build());
    }

    // ==================== INCOMING INTENTS ====================

    private void handleIncomingIntent(Intent intent) {
        if (intent == null) return;
        String widgetAction = intent.getStringExtra("widget_action");
        if (widgetAction != null && !widgetAction.isEmpty()) {
            intent.removeExtra("widget_action");
            if ("focus_search".equals(widgetAction)) {
                switchTab(true);
                if (etPatientId != null) { etPatientId.requestFocus(); }
            } else if ("open_today".equals(widgetAction)) {
                launchUrl(getBaseList() + "?studydate=today", "فحوصات اليوم", "List", "", "", "", "");
            } else if ("open_ct".equals(widgetAction)) {
                launchUrl(getBaseList() + "?studydate=today&modality=ct", "فحوصات CT اليوم", "List", "", "", "", "");
            } else if ("open_mr".equals(widgetAction)) {
                launchUrl(getBaseList() + "?studydate=today&modality=mr", "فحوصات MR اليوم", "List", "", "", "", "");
            } else if ("open_cr".equals(widgetAction)) {
                launchUrl(getBaseList() + "?studydate=today&modality=cr", "فحوصات CR اليوم", "List", "", "", "", "");
            } else if ("paste_viewer".equals(widgetAction)) {
                switchTab(true); pasteFromClipboard(true); handler.postDelayed(this::openViewer, 250);
            } else if ("paste_share".equals(widgetAction)) {
                switchTab(true); pasteFromClipboard(true); handler.postDelayed(this::startBackgroundExtraction, 250);
            } else if ("camera_ocr".equals(widgetAction)) {
                switchTab(true); handler.postDelayed(this::launchCameraOcr, 200);
            } else if ("open_history".equals(widgetAction)) {
                switchTab(false);
            } else if ("open_last".equals(widgetAction)) {
                String u = prefs.getString(KEY_LAST_OPENED_URL, "");
                String t = prefs.getString(KEY_LAST_OPENED_TITLE, "آخر فحص");
                if (!u.isEmpty()) launchUrl(u, t, "Viewer", "", "", "", "");
                else switchTab(true);
            }
            return;
        }
        String action = intent.getAction();
        String type = intent.getType();

        if (Intent.ACTION_SEND.equals(action) && type != null && type.startsWith("image/")) {
            Uri imgUri = intent.getParcelableExtra(Intent.EXTRA_STREAM);
            if (imgUri != null) {
                try (InputStream is = getContentResolver().openInputStream(imgUri)) {
                    Bitmap bmp = BitmapFactory.decodeStream(is);
                    switchTab(true); processImageForOcrAndBarcode(bmp);
                } catch (Exception e) { Toast.makeText(this, "تعذر قراءة الصورة المشاركة", Toast.LENGTH_SHORT).show(); }
            }
            return;
        }

        if (ACTION_PASTE_VIEWER.equals(action)) {
            pasteFromClipboard(true); handler.postDelayed(this::openViewer, 250); return;
        } else if (ACTION_PASTE_SHARE.equals(action)) {
            pasteFromClipboard(true); handler.postDelayed(this::startBackgroundExtraction, 250); return;
        } else if (ACTION_TODAY_LIST.equals(action)) {
            launchUrl(getBaseList() + "?studydate=today", "فحوصات اليوم", "List", "", "", "", ""); return;
        }

        String sharedText = null;
        if (Intent.ACTION_SEND.equals(action) && "text/plain".equals(type)) sharedText = intent.getStringExtra(Intent.EXTRA_TEXT);
        else if ("android.intent.action.PROCESS_TEXT".equals(action)) {
            CharSequence cs = intent.getCharSequenceExtra("android.intent.extra.PROCESS_TEXT");
            if (cs != null) sharedText = cs.toString();
        } else if (Intent.ACTION_VIEW.equals(action) && intent.getData() != null) {
            String url = intent.getData().toString();
            if (url.contains("pacs.omegascaneg.com") || url.startsWith(getPacHost())) {
                launchUrl(url, "رابط PACS مباشر", "Viewer", "", "", "", ""); return;
            }
        }

        if (sharedText != null && !sharedText.trim().isEmpty()) {
            String cleaned = normalizeDigits(sharedText.trim());
            if (cleaned.startsWith("http")) launchUrl(cleaned, "رابط PACS مشترك", "Viewer", "", "", "", "");
            else {
                switchTab(true); etPatientId.setText(cleaned); etPatientId.setSelection(cleaned.length());
                if (isSettingEnabled(SET_EXT_AUTO_SHARE, false)) handler.postDelayed(this::startBackgroundExtraction, 300);
                else handler.postDelayed(this::openViewer, 300);
            }
        }
    }

    // ==================== BATCH SHARE ====================

    private void showBatchScanDialog() {
        EditText etBatch = new EditText(this);
        etBatch.setHint("اكتب الأكواد (كل كود في سطر أو بمسافة)\nمثال:\n22114\n22115\n22116");
        etBatch.setTextColor(Color.parseColor("#F8FAFC"));
        etBatch.setHintTextColor(Color.parseColor("#64748B"));
        etBatch.setBackground(roundedBg(Color.parseColor(colBg), 10, Color.parseColor("#334155"), 1));
        etBatch.setPadding(dp(12), dp(10), dp(12), dp(10));
        etBatch.setMinLines(4);

        new AlertDialog.Builder(this)
                .setTitle("استخراج مجمّع (Batch Share)")
                .setView(etBatch)
                .setPositiveButton("ابدأ الاستخراج بالترتيب", (d1, w) -> {
                    String raw = normalizeDigits(etBatch.getText().toString());
                    String[] tokens = raw.split("[\\s,;\\n]+");
                    batchQueue.clear();
                    for (String t : tokens) {
                        if (t != null && t.trim().length() >= 3) batchQueue.add(t.trim());
                    }
                    if (batchQueue.isEmpty()) {
                        Toast.makeText(this, "لم يتم إدخال أكواد صالحة", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    isBatchRunning = true;
                    runNextInBatch();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void runNextInBatch() {
        if (batchQueue.isEmpty()) {
            isBatchRunning = false;
            Toast.makeText(this, "تم الانتهاء من استخراج جميع الحالات!", Toast.LENGTH_LONG).show();
            return;
        }
        String nextId = batchQueue.remove(0);
        etPatientId.setText(nextId);
        beginBackgroundExtraction(nextId);
    }

    // ==================== TRANSLITERATION ====================

    private String transliterateArabicToEnglish(String input) {
        if (input == null || input.isEmpty()) return "";
        if (!isSettingEnabled(SET_TRANSLITERATE, true)) return input;
        if (!input.matches(".*[\\u0600-\\u06FF].*")) return input;
        Map<String, String> common = new LinkedHashMap<>();
        common.put("احمد", "AHMED"); common.put("أحمد", "AHMED"); common.put("محمد", "MOHAMED");
        common.put("محمود", "MAHMOUD"); common.put("مصطفي", "MOSTAFA"); common.put("مصطفى", "MOSTAFA");
        common.put("علي", "ALI"); common.put("على", "ALI"); common.put("حسن", "HASSAN");
        common.put("حسين", "HUSSEIN"); common.put("ابراهيم", "IBRAHIM"); common.put("إبراهيم", "IBRAHIM");
        common.put("يوسف", "YOUSSEF"); common.put("خالد", "KHALED"); common.put("عمر", "OMAR");
        common.put("عمرو", "AMR"); common.put("طارق", "TAREK"); common.put("سعيد", "SAID");
        common.put("سعد", "SAAD"); common.put("السيد", "ELSAYED"); common.put("سيد", "SAYED");
        common.put("كريم", "KARIM"); common.put("جمال", "GAMAL"); common.put("كمال", "KAMAL");
        common.put("فاطمة", "FATMA"); common.put("فاطمه", "FATMA"); common.put("مريم", "MARIAM");
        common.put("سارة", "SARA"); common.put("نور", "NOUR"); common.put("منى", "MONA");
        String[] parts = input.trim().replaceAll("\\s+", " ").split(" ");
        StringBuilder out = new StringBuilder();
        for (String p : parts) {
            if (out.length() > 0) out.append(" ");
            out.append(common.containsKey(p) ? common.get(p) : fallbackCharTranslit(p));
        }
        return out.toString();
    }

    private String fallbackCharTranslit(String word) {
        StringBuilder sb = new StringBuilder();
        for (char c : word.toCharArray()) {
            switch (c) {
                case 'ا': case 'أ': case 'إ': case 'آ': sb.append('A'); break;
                case 'ب': sb.append('B'); break;
                case 'ت': case 'ة': sb.append('T'); break;
                case 'ث': sb.append("TH"); break;
                case 'ج': sb.append('G'); break;
                case 'ح': case 'ه': sb.append('H'); break;
                case 'خ': sb.append("KH"); break;
                case 'د': sb.append('D'); break;
                case 'ذ': case 'ز': case 'ظ': sb.append('Z'); break;
                case 'ر': sb.append('R'); break;
                case 'س': case 'ص': sb.append('S'); break;
                case 'ش': sb.append("SH"); break;
                case 'ض': sb.append('D'); break;
                case 'ط': sb.append('T'); break;
                case 'ع': sb.append('A'); break;
                case 'غ': sb.append("GH"); break;
                case 'ف': sb.append('F'); break;
                case 'ق': sb.append('Q'); break;
                case 'ك': sb.append('K'); break;
                case 'ل': sb.append('L'); break;
                case 'م': sb.append('M'); break;
                case 'ن': sb.append('N'); break;
                case 'و': sb.append('W'); break;
                case 'ي': case 'ى': sb.append('Y'); break;
                default: sb.append(Character.toUpperCase(c)); break;
            }
        }
        return sb.toString();
    }
    // ==================== REMINDER ====================

    private void showReminderDialog() {
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.setBackground(roundedBg(Color.parseColor(colDialogBg), 22, Color.parseColor(colBorder), 1));
        box.setPadding(dp(18), dp(16), dp(18), dp(14));

        TextView tvTitle = new TextView(this); tvTitle.setText("مؤقت وتذكير سريع");
        tvTitle.setTextColor(Color.parseColor("#F8FAFC")); tvTitle.setTextSize(15.5f); tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setPadding(0, 0, 0, dp(10)); box.addView(tvTitle);

        EditText etNote = makeInput("السبب (مثلاً: متابعة صبغة / رفع PACS)", InputType.TYPE_CLASS_TEXT);
        etNote.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(44)));
        box.addView(etNote);
        String[] labels = {"5 دقائق", "10 دقائق", "20 دقيقة", "ساعة"};
        int[] mins = {5, 10, 20, 60};
        LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rLp.topMargin = dp(10); row.setLayoutParams(rLp);
        AlertDialog dlg = new AlertDialog.Builder(this).setView(box).create();
        for (int i = 0; i < mins.length; i++) {
            final int m = mins[i];
            Button b = new Button(this); b.setText(labels[i]); b.setAllCaps(false); b.setTextColor(Color.WHITE); b.setTextSize(11f); b.setTypeface(null, Typeface.BOLD);
            b.setBackground(roundedBg(Color.parseColor(colAccentSoft), 10, Color.parseColor(colAccent), 1));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, dp(38), 1f);
            if (i > 0) blp.setMarginStart(dp(5));
            b.setLayoutParams(blp);
            b.setOnClickListener(v -> { vibrateShort(v); scheduleReminder(m, etNote.getText().toString().trim()); dlg.dismiss(); });
            row.addView(b);
        }
        box.addView(row);
        Button btnCancel = makeSmallActionBtn("إغلاق", colSurface, dlg::dismiss);
        box.addView(btnCancel);
        attachSpringToButtons(box);
        dlg.show();
        styleGlassDialog(dlg);
    }

    private void scheduleReminder(int minutes, String note) {
        try {
            AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            Intent intent = new Intent(this, ReminderReceiver.class);
            intent.putExtra("note", note.isEmpty() ? "إعادة فحص الحالة (" + minutes + " د)" : note);
            PendingIntent pi = PendingIntent.getBroadcast(this, (int) System.currentTimeMillis(), intent,
                    Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT : PendingIntent.FLAG_UPDATE_CURRENT);
            am.set(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + (minutes * 60L * 1000L), pi);
            Toast.makeText(this, "تم ضبط التذكير بعد " + minutes + " دقيقة", Toast.LENGTH_SHORT).show();
        } catch (Exception e) { Toast.makeText(this, "تعذر ضبط التذكير", Toast.LENGTH_SHORT).show(); }
    }

    // ==================== BACKUP EXPORT / IMPORT ====================

    private void exportHistoryBackup() {
        try {
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/json");
            intent.putExtra(Intent.EXTRA_TITLE, "sonic_kem_backup.json");
            startActivityForResult(intent, REQ_EXPORT_JSON);
        } catch (Exception e) { Toast.makeText(this, "تعذر فتح مدير الملفات للتصدير", Toast.LENGTH_SHORT).show(); }
    }

    private void importHistoryBackup() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            startActivityForResult(intent, REQ_IMPORT_JSON);
        } catch (Exception e) { Toast.makeText(this, "تعذر فتح مدير الملفات للاستيراد", Toast.LENGTH_SHORT).show(); }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) return;

        if (requestCode == REQ_EXPORT_JSON && data.getData() != null) {
            try (OutputStream os = getContentResolver().openOutputStream(data.getData())) {
                if (os != null) { os.write(prefs.getString(KEY_HISTORY, "[]").getBytes(StandardCharsets.UTF_8)); Toast.makeText(this, "تم حفظ النسخة الاحتياطية!", Toast.LENGTH_SHORT).show(); }
            } catch (Exception e) { Toast.makeText(this, "فشل حفظ الملف", Toast.LENGTH_SHORT).show(); }
        } else if (requestCode == REQ_IMPORT_JSON && data.getData() != null) {
            try (InputStream is = getContentResolver().openInputStream(data.getData());
                 BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder(); String line; while ((line = br.readLine()) != null) sb.append(line);
                JSONArray arr = new JSONArray(sb.toString());
                prefs.edit().putString(KEY_HISTORY, arr.toString()).apply(); isHistoryDirty = true; updateHistoryCountOnly();
                Toast.makeText(this, "تم استيراد " + arr.length() + " حالة!", Toast.LENGTH_SHORT).show();
            } catch (Exception e) { Toast.makeText(this, "ملف غير صالح", Toast.LENGTH_SHORT).show(); }
        } else if (requestCode == REQ_CAMERA_SCAN) {
            Bundle extras = data.getExtras();
            processImageForOcrAndBarcode(extras != null ? (Bitmap) extras.get("data") : null);
        } else if (requestCode == REQ_GALLERY_OCR && data.getData() != null) {
            try (InputStream is = getContentResolver().openInputStream(data.getData())) {
                processImageForOcrAndBarcode(BitmapFactory.decodeStream(is));
            } catch (Exception e) { Toast.makeText(this, "تعذر قراءة الصورة من المعرض", Toast.LENGTH_SHORT).show(); }
        }
    }

    // ==================== GLASS DIALOG & MENU HELPERS ====================

    private void styleGlassDialog(AlertDialog dlg) {
        if (dlg == null || dlg.getWindow() == null) return;
        dlg.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        WindowManager.LayoutParams lp = dlg.getWindow().getAttributes();
        if (lp != null) {
            lp.dimAmount = isAmoledTheme ? 0.72f : 0.58f;
            dlg.getWindow().setAttributes(lp);
            dlg.getWindow().addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }
    }

    private void showGlassMenuDialog(String title, String subtitle, String[] items, IntCallback onSelect) {
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        outer.setBackground(roundedBg(Color.parseColor(colDialogBg), 22, Color.parseColor(colBorder), 1));
        outer.setPadding(dp(14), dp(16), dp(14), dp(12));

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextColor(Color.parseColor(colAccent));
        tvTitle.setTextSize(15.5f);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setPadding(dp(4), 0, dp(4), dp(subtitle != null && !subtitle.isEmpty() ? 2 : 10));
        outer.addView(tvTitle);

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView tvSub = new TextView(this);
            tvSub.setText(subtitle);
            tvSub.setTextColor(Color.parseColor("#94A3B8"));
            tvSub.setTextSize(11f);
            tvSub.setPadding(dp(4), 0, dp(4), dp(10));
            outer.addView(tvSub);
        }

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);

        AlertDialog dlg = new AlertDialog.Builder(this).setView(outer).create();

        for (int i = 0; i < items.length; i++) {
            final int idx = i;
            TextView row = new TextView(this);
            row.setText(items[i]);
            row.setTextColor(Color.parseColor("#F1F5F9"));
            row.setTextSize(13f);
            row.setPadding(dp(14), dp(11), dp(14), dp(11));
            row.setBackground(roundedBg(Color.parseColor(colCard), 12, Color.parseColor(colBorder), 1));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = dp(6);
            row.setLayoutParams(rlp);
            row.setClickable(true);
            row.setOnClickListener(v -> {
                vibrateShort(v);
                dlg.dismiss();
                onSelect.onChanged(idx);
            });
            list.addView(row);
        }

        sv.addView(list);
        LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        outer.addView(sv, svLp);

        Button btnClose = makeSmallActionBtn("إغلاق", colSurface, dlg::dismiss);
        outer.addView(btnClose);

        attachSpringToButtons(outer);
        dlg.show();
        styleGlassDialog(dlg);
    }

    private void showThemePickerDialog() {
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        outer.setBackground(roundedBg(Color.parseColor(colDialogBg), 22, Color.parseColor(colBorder), 1));
        outer.setPadding(dp(16), dp(16), dp(16), dp(14));

        TextView tvTitle = new TextView(this);
        tvTitle.setText("اختر ثيم التطبيق والويدجت");
        tvTitle.setTextColor(Color.parseColor(colAccent));
        tvTitle.setTextSize(15.5f);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setPadding(dp(2), 0, dp(2), dp(4));
        outer.addView(tvTitle);

        TextView tvSub = new TextView(this);
        tvSub.setText("يتطبق فوراً على التطبيق والمتصفح والقوائم والويدجت");
        tvSub.setTextColor(Color.parseColor("#94A3B8"));
        tvSub.setTextSize(11f);
        tvSub.setPadding(dp(2), 0, dp(2), dp(12));
        outer.addView(tvSub);

        AlertDialog dlg = new AlertDialog.Builder(this).setView(outer).create();

        for (int i = 0; i < THEME_KEYS.length; i++) {
            final String key = THEME_KEYS[i];
            final boolean isCurrent = key.equals(activeThemeMode);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(11), dp(12), dp(11));
            row.setBackground(roundedBg(
                    Color.parseColor(isCurrent ? colAccentSoft : colCard),
                    14,
                    Color.parseColor(isCurrent ? colAccent : colBorder),
                    isCurrent ? 2 : 1));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = dp(8);
            row.setLayoutParams(rlp);
            row.setClickable(true);

            View swatch = new View(this);
            swatch.setBackground(roundedBg(Color.parseColor(THEME_SWATCHES[i]), 12, Color.parseColor("#66FFFFFF"), 1));
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(dp(22), dp(22));
            slp.setMarginEnd(dp(10));
            swatch.setLayoutParams(slp);

            TextView name = new TextView(this);
            name.setText(THEME_NAMES[i]);
            name.setTextColor(Color.parseColor("#F8FAFC"));
            name.setTextSize(13f);
            name.setTypeface(null, isCurrent ? Typeface.BOLD : Typeface.NORMAL);
            name.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView badge = new TextView(this);
            badge.setText(isCurrent ? "نشط ✓" : "تطبيق");
            badge.setTextColor(Color.parseColor(isCurrent ? colAccent : "#94A3B8"));
            badge.setTextSize(11f);
            badge.setTypeface(null, Typeface.BOLD);

            row.addView(swatch);
            row.addView(name);
            row.addView(badge);
            row.setOnClickListener(v -> {
                vibrateShort(v);
                dlg.dismiss();
                if (!key.equals(activeThemeMode)) applyThemeAndRestart(key);
            });
            outer.addView(row);
        }

        outer.addView(makeSmallActionBtn("إغلاق", colSurface, dlg::dismiss));
        attachSpringToButtons(outer);
        dlg.show();
        styleGlassDialog(dlg);
    }

    // ==================== SETTINGS DIALOG ====================

    private boolean isSettingEnabled(String key, boolean def) { return prefs.getBoolean(key, def); }

    private void showSettingsDialog() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        container.setBackground(roundedBg(Color.parseColor(colDialogBg), 24, Color.parseColor(colBorder), 1));
        container.setPadding(dp(14), dp(16), dp(14), dp(12));

        // Header
        LinearLayout headRow = new LinearLayout(this);
        headRow.setOrientation(LinearLayout.HORIZONTAL);
        headRow.setGravity(Gravity.CENTER_VERTICAL);
        headRow.setPadding(dp(2), 0, dp(2), dp(4));
        TextView tvHead = new TextView(this);
        tvHead.setText("إعدادات SONIC KEM");
        tvHead.setTextColor(Color.parseColor("#F8FAFC"));
        tvHead.setTextSize(17f); tvHead.setTypeface(null, Typeface.BOLD);
        tvHead.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView tvVerBadge = new TextView(this);
        tvVerBadge.setText("v" + getAppVersionName());
        tvVerBadge.setTextColor(Color.parseColor(colAccent));
        tvVerBadge.setTextSize(10.5f); tvVerBadge.setTypeface(null, Typeface.BOLD);
        tvVerBadge.setBackground(roundedBg(Color.parseColor(colAccentSoft), 10, Color.parseColor(colAccent), 1));
        tvVerBadge.setPadding(dp(8), dp(3), dp(8), dp(3));
        headRow.addView(tvHead); headRow.addView(tvVerBadge);
        container.addView(headRow);

        TextView tvSub = new TextView(this);
        tvSub.setText("تحكم كامل في الثيمات، المتصفح الداخلي، الفلاتر، والويدجت");
        tvSub.setTextColor(Color.parseColor("#94A3B8")); tvSub.setTextSize(11f);
        tvSub.setPadding(dp(2), 0, dp(2), dp(10));
        container.addView(tvSub);

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);

        AlertDialog dlg = new AlertDialog.Builder(this).setView(container).create();

        // Inline visual Theme selector bar
        box.addView(makeSectionTitle("المظهر والثيمات (5 ثيمات زجاجية)"));
        HorizontalScrollView themeHsv = new HorizontalScrollView(this);
        themeHsv.setHorizontalScrollBarEnabled(false);
        LinearLayout themeStrip = new LinearLayout(this);
        themeStrip.setOrientation(LinearLayout.HORIZONTAL);
        themeStrip.setPadding(0, dp(2), 0, dp(6));
        String[] shortNames = {"زجاجي", "AMOLED", "محيط", "أرورا", "تيتانيوم"};
        for (int i = 0; i < THEME_KEYS.length; i++) {
            final String key = THEME_KEYS[i];
            final boolean isCur = key.equals(activeThemeMode);
            LinearLayout chip = new LinearLayout(this);
            chip.setOrientation(LinearLayout.HORIZONTAL);
            chip.setGravity(Gravity.CENTER_VERTICAL);
            chip.setPadding(dp(10), dp(8), dp(10), dp(8));
            chip.setBackground(roundedBg(
                    Color.parseColor(isCur ? colAccentSoft : colCard),
                    12,
                    Color.parseColor(isCur ? colAccent : colBorder),
                    isCur ? 2 : 1));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.setMarginEnd(dp(6));
            chip.setLayoutParams(clp);
            chip.setClickable(true);
            View dot = new View(this);
            dot.setBackground(roundedBg(Color.parseColor(THEME_SWATCHES[i]), 8, Color.parseColor("#66FFFFFF"), 1));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(12), dp(12));
            dlp.setMarginEnd(dp(6));
            dot.setLayoutParams(dlp);
            TextView lbl = new TextView(this);
            lbl.setText(shortNames[i]);
            lbl.setTextColor(Color.parseColor(isCur ? "#FFFFFF" : "#CBD5E1"));
            lbl.setTextSize(11.5f); lbl.setTypeface(null, Typeface.BOLD);
            chip.addView(dot); chip.addView(lbl);
            chip.setOnClickListener(v -> {
                vibrateShort(v);
                if (!key.equals(activeThemeMode)) { dlg.dismiss(); applyThemeAndRestart(key); }
            });
            themeStrip.addView(chip);
        }
        themeHsv.addView(themeStrip);
        box.addView(themeHsv);

        box.addView(makeSmallActionBtn("معاينة واختيار الثيم: " + getActiveThemeLabel(), colSurface, () -> {
            dlg.dismiss();
            showThemePickerDialog();
        }));
        box.addView(makeSmallActionBtn("تحديث الويدجت الزجاجية على الشاشة الرئيسية", colAccentSoft, () -> {
            SonicWidgetProvider.refreshAllWidgets(this);
            Toast.makeText(this, "تم تحديث جميع الويدجت بالثيم الحالي", Toast.LENGTH_SHORT).show();
        }));

        box.addView(makeSectionTitle("الميزات المتقدمة"));
        box.addView(makeSettingSwitch("لقطة شاشة + شريط بيانات المريض", "يضيف الاسم والـ ID والتاريخ تحت الصورة", SET_ANNOTATED_SNAP, true));
        box.addView(makeSettingSwitch("Focus Box في الكاميرا (OCR)", "يركّز على كود المريض بالمنتصف فقط", SET_FOCUS_BOX_OCR, true));
        LinearLayout mbRow = makeSettingSwitch("شريط الموداليتي داخل المتصفح", "أزرار CT / MR / CR / DX لنفس المريض", SET_MODALITY_BAR, true);
        ((Switch) mbRow.getChildAt(1)).setOnCheckedChangeListener((bv, c) -> {
            prefs.edit().putBoolean(SET_MODALITY_BAR, c).apply();
            if (viewerModalityBar != null) viewerModalityBar.setVisibility(c ? View.VISIBLE : View.GONE);
        });
        box.addView(mbRow);
        LinearLayout acRow = makeSettingSwitch("فحص الحالات الجديدة تلقائياً", "يراقب قائمة اليوم كل 3 دقائق", SET_AUTO_CHECK_NEW, false);
        ((Switch) acRow.getChildAt(1)).setOnCheckedChangeListener((bv, c) -> {
            prefs.edit().putBoolean(SET_AUTO_CHECK_NEW, c).apply();
            startOrStopAutoCheck();
        });
        box.addView(acRow);
        box.addView(makeSettingSwitch("إنشاء رابط Share تلقائياً للجديد", "يحفظ رابط كل حالة جديدة في السجل", SET_AUTO_SHARE_NEW, false));
        box.addView(makeSmallActionBtn("استخراج مجمّع لعدة أكواد (Batch Share)", "#334338CA", this::showBatchScanDialog));

        box.addView(makeSectionTitle("الكاميرا والبحث الذكي"));
        box.addView(makeSettingSwitch("تصحيح أرقام OCR تلقائياً", "O←0 / l←1 / S←5 / B←8", SET_OCR_SMART_FIX, true));
        box.addView(makeSettingSwitch("تحويل الأرقام العربية لإنجليزي", "٢٣١٠٠ ← 23100", SET_ARABIC_DIGITS, true));
        box.addView(makeSettingSwitch("تحويل الاسم العربي لإنجليزي", "احمد حسن ← AHMED HASSAN", SET_TRANSLITERATE, true));
        box.addView(makeSettingSwitch("كشف أخطاء كود المريض", "تنبيه فوري لو الكود أقل من 4 أرقام", SET_ID_VALIDATION, true));

        box.addView(makeSectionTitle("المشاركة والأتمتة"));
        box.addView(makeSettingSwitch("تنبيه الرابط المكرر (Smart Cache)", "ينبهك لو الكود له رابط محفوظ", SET_SMART_CACHE, true));
        box.addView(makeSettingSwitch("المشاركة الخارجية: استخراج Share", "بدلاً من فتح الفحص مباشرة", SET_EXT_AUTO_SHARE, false));
        box.addView(makeSettingSwitch("شريط تقدم مصغّر للـ Share", "تصفح السجل والبحث أثناء الاستخراج", SET_MINI_SHARE_BAR, true));
        box.addView(makeSettingSwitch("صوت واهتزاز عند انتهاء Share", "تنبيه فور جاهزية الرابط", SET_SOUND_VIBRATE, true));

        LinearLayout notifRow = makeSettingSwitch("إشعار ثابت للوصول السريع", "أزرار لصق وفتح / Share في الستارة", SET_PERSIST_NOTIF, false);
        ((Switch) notifRow.getChildAt(1)).setOnCheckedChangeListener((bv, c) -> {
            prefs.edit().putBoolean(SET_PERSIST_NOTIF, c).apply(); updatePersistentNotification();
        });
        box.addView(notifRow);

        box.addView(makeSectionTitle("المتصفح الداخلي والأشعة"));
        box.addView(makeSettingSwitch("ملء الشاشة الذكي عند التدوير", "يخفي الأشرطة تلقائياً بالعرض (Landscape)", SET_AUTO_FULLSCREEN, true));
        LinearLayout spRow = makeSettingSwitch("أزرار التنقل العائمة (▲ ▶ ▼)", "للتقليب السريع بين الـ Slices بيد واحدة", SET_SCROLL_PAD, true);
        ((Switch) spRow.getChildAt(1)).setOnCheckedChangeListener((bv, c) -> {
            prefs.edit().putBoolean(SET_SCROLL_PAD, c).apply();
            if (floatingScrollPad != null) floatingScrollPad.setVisibility(c ? View.VISIBLE : View.GONE);
        });
        box.addView(spRow);
        box.addView(makeSettingSwitch("وضع التوفير (Lite Mode)", "يوقف صور WebView لتسريع التحميل", SET_LITE_MODE, false));
        box.addView(makeSettingSwitch("إبقاء الشاشة مضاءة (Viewer)", "عدم إغلاق الشاشة أثناء عرض الأشعة", SET_KEEP_SCREEN_ON, true));
        LinearLayout thumbRow = makeSettingSwitch("شريط أزرار سفلي (يد واحدة)", "لصق / كاميرا / مجمّع / Share أسفل الشاشة", SET_THUMB_BAR, true);
        ((Switch) thumbRow.getChildAt(1)).setOnCheckedChangeListener((bv, c) -> {
            prefs.edit().putBoolean(SET_THUMB_BAR, c).apply();
            if (bottomThumbBar != null) bottomThumbBar.setVisibility(c ? View.VISIBLE : View.GONE);
        });
        box.addView(thumbRow);
        box.addView(makeSettingSwitch("إخفاء الفلاتر المتقدمة افتراضياً", "واجهة أقصر وأسرع", SET_HIDE_FILTERS, true));
        box.addView(makeSettingSwitch("الاهتزاز الخفيف (Haptic)", "عند الضغط على الأزرار", SET_HAPTIC, true));

        box.addView(makeSectionTitle("القوالب والسيرفر والبيانات"));
        box.addView(makeSmallActionBtn("قالب واتساب: " + getTemplateLabel(), colSurface, () -> {
            String[] names = {"قياسي (الاسم + الكود + الرابط)", "رسمي للطبيب", "مبسّط للمريض", "جاهز للاستلام / إعادة تصوير"};
            String[] vals = {"standard", "doctor", "patient", "ready"};
            showGlassMenuDialog("اختر قالب رسالة واتساب", "", names, w -> {
                prefs.edit().putString(SET_MSG_TEMPLATE, vals[w]).apply();
                Toast.makeText(this, "تم حفظ القالب", Toast.LENGTH_SHORT).show();
            });
        }));
        box.addView(makeSmallActionBtn("رابط السيرفر (خارجي / LAN محلي)", colSurface, () -> {
            EditText etUrl = makeInput(DEFAULT_PACS_HOST, InputType.TYPE_TEXT_VARIATION_URI);
            etUrl.setText(getPacHost());
            new AlertDialog.Builder(this).setTitle("رابط سيرفر SonicDICOM").setView(etUrl)
                    .setPositiveButton("حفظ", (d1, w) -> { prefs.edit().putString(SET_SERVER_URL, etUrl.getText().toString().trim()).apply(); pingPacsServer(); })
                    .setNeutralButton("الافتراضي", (d1, w) -> { prefs.edit().putString(SET_SERVER_URL, DEFAULT_PACS_HOST).apply(); pingPacsServer(); }).show();
        }));
        box.addView(makeSmallActionBtn("مسح كاش المتصفح الداخلي فقط", "#447C2D12", () -> {
            if (internalWebView1 != null) internalWebView1.clearCache(true);
            if (internalWebView2 != null) internalWebView2.clearCache(true);
            Toast.makeText(this, "تم تنظيف الكاش بنجاح", Toast.LENGTH_SHORT).show();
        }));

        LinearLayout bkRow = new LinearLayout(this); bkRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams bkLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bkLp.topMargin = dp(6); bkRow.setLayoutParams(bkLp);
        Button bExp = makeQuickBtn("تصدير JSON", "#330F766E", this::exportHistoryBackup);
        Button bImp = makeQuickBtn("استيراد JSON", "#330369A1", this::importHistoryBackup);
        ((LinearLayout.LayoutParams) bImp.getLayoutParams()).setMarginStart(dp(6));
        bkRow.addView(bExp); bkRow.addView(bImp); box.addView(bkRow);

        box.addView(makeSmallActionBtn("فتح شاشة الخلفية (تسجيل الدخول اليدوي)", colSurface, () -> { dlg.dismiss(); showBackgroundOverlay(); }));

        sv.addView(box);
        LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        container.addView(sv, svLp);

        Button btnCloseDlg = makeSmallActionBtn("إغلاق", colAccentSoft, dlg::dismiss);
        container.addView(btnCloseDlg);

        attachSpringToButtons(container);
        dlg.show();
        styleGlassDialog(dlg);
    }

    private TextView makeSectionTitle(String txt) {
        TextView tv = new TextView(this);
        tv.setText(txt); tv.setTextColor(Color.parseColor(colAccent)); tv.setTextSize(11.5f); tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(dp(2), dp(12), dp(2), dp(5));
        return tv;
    }

    private Button makeSmallActionBtn(String text, String hex, Runnable r) {
        Button b = new Button(this); b.setText(text); b.setAllCaps(false); b.setTextColor(Color.WHITE); b.setTextSize(12f); b.setTypeface(null, Typeface.BOLD);
        b.setBackground(roundedBg(Color.parseColor(hex), 12, Color.parseColor(colBorder), 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(42));
        lp.topMargin = dp(6); b.setLayoutParams(lp);
        b.setOnClickListener(v -> { vibrateShort(v); r.run(); });
        return b;
    }

    private String getTemplateLabel() {
        String t = prefs.getString(SET_MSG_TEMPLATE, "standard");
        if ("doctor".equals(t)) return "طبيب";
        if ("patient".equals(t)) return "مريض";
        if ("ready".equals(t)) return "جاهز للاستلام";
        return "قياسي";
    }

    private LinearLayout makeSettingSwitch(String title, String subtitle, String prefKey, boolean defVal) {
        LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(roundedBg(Color.parseColor(colCard), 12, Color.parseColor(colBorder), 1));
        row.setPadding(dp(12), dp(9), dp(12), dp(9));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(6); row.setLayoutParams(lp);
        LinearLayout txtCol = new LinearLayout(this); txtCol.setOrientation(LinearLayout.VERTICAL);
        txtCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView tvT = new TextView(this); tvT.setText(title); tvT.setTextColor(Color.parseColor("#F8FAFC")); tvT.setTextSize(12f); tvT.setTypeface(null, Typeface.BOLD);
        TextView tvS = new TextView(this); tvS.setText(subtitle); tvS.setTextColor(Color.parseColor("#94A3B8")); tvS.setTextSize(10f);
        txtCol.addView(tvT); txtCol.addView(tvS);
        Switch sw = new Switch(this); sw.setChecked(isSettingEnabled(prefKey, defVal));
        sw.setOnCheckedChangeListener((bv, isChecked) -> prefs.edit().putBoolean(prefKey, isChecked).apply());
        row.addView(txtCol); row.addView(sw); return row;
    }

    private String normalizeDigits(String input) {
        if (input == null) return "";
        if (!isSettingEnabled(SET_ARABIC_DIGITS, true)) return input.trim();
        char[] chars = input.toCharArray();
        for (int i = 0; i < chars.length; i++) {
            char c = chars[i];
            if (c >= '\u0660' && c <= '\u0669') chars[i] = (char) ('0' + (c - '\u0660'));
            else if (c >= '\u06F0' && c <= '\u06F9') chars[i] = (char) ('0' + (c - '\u06F0'));
        }
        return new String(chars).replace('\u00A0', ' ').replaceAll("\\s+", " ").trim();
    }

    // ==================== SERVER PING ====================

    private void pingPacsServer() {
        final String host = getPacHost();
        new Thread(() -> {
            HttpURLConnection conn = null; boolean online = false;
            try {
                conn = (HttpURLConnection) new URL(host).openConnection();
                conn.setRequestMethod("HEAD"); conn.setConnectTimeout(5000); conn.setReadTimeout(5000);
                int code = conn.getResponseCode(); online = (code >= 200 && code < 500);
            } catch (Exception ignored) {} finally { if (conn != null) conn.disconnect(); }
            final boolean isOnline = online;
            runOnUiThread(() -> {
                if (serverDot != null) serverDot.setBackground(roundedBg(Color.parseColor(isOnline ? "#10B981" : "#EF4444"), 10, 0, 0));
                updateSessionBadge(isOnline);
            });
        }).start();
    }

    private void updateSessionBadge(boolean serverOnline) {
        if (tvSessionBadge == null) return;
        String cookies = CookieManager.getInstance().getCookie(getPacHost());
        boolean hasSession = cookies != null && !cookies.trim().isEmpty();
        if (!serverOnline) { tvSessionBadge.setText("السيرفر غير متصل"); tvSessionBadge.setTextColor(Color.parseColor("#FCA5A5")); }
        else if (hasSession) { tvSessionBadge.setText("جلسة نشطة"); tvSessionBadge.setTextColor(Color.parseColor("#6EE7B7")); }
        else { tvSessionBadge.setText("سجّل دخولك"); tvSessionBadge.setTextColor(Color.parseColor("#FDE68A")); }
    }

    // ==================== SMART CACHE & LINK HEALTH CHECK ====================

    private JSONObject findExistingShareInHistory(String patientId) {
        if (patientId == null || patientId.isEmpty()) return null;
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_HISTORY, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.optJSONObject(i);
                if (obj != null && patientId.equalsIgnoreCase(obj.optString("id", "").trim()) && !obj.optString("share_link", "").isEmpty()) return obj;
            }
        } catch (Exception ignored) {}
        return null;
    }

    private void checkLinkHealth(String url) {
        Toast.makeText(this, "جاري فحص صلاحية الرابط...", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            boolean ok = false; int code = 0;
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(url).openConnection();
                conn.setRequestMethod("HEAD"); conn.setConnectTimeout(5000); conn.setReadTimeout(5000);
                code = conn.getResponseCode(); ok = (code >= 200 && code < 400);
            } catch (Exception ignored) {} finally { if (conn != null) conn.disconnect(); }
            final boolean fOk = ok; final int fCode = code;
            runOnUiThread(() -> Toast.makeText(this, fOk ? "الرابط شغّال وسليم (" + fCode + ")" : "تحذير: الرابط لا يستجيب أو منتهي", Toast.LENGTH_LONG).show());
        }).start();
    }

    // ==================== UPDATE CHECKER ====================

    private String getAppVersionName() {
        try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception e) { return "5.0"; }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private void registerUpdateDownloadReceiver() {
        updateDownloadReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                long id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L);
                if (id == activeUpdateDownloadId && id != -1L) { activeUpdateDownloadId = -1L; installDownloadedApk(id); }
            }
        };
        try {
            IntentFilter filter = new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(updateDownloadReceiver, filter, Context.RECEIVER_EXPORTED);
            else registerReceiver(updateDownloadReceiver, filter);
        } catch (Exception ignored) {}
    }

    private void installDownloadedApk(long downloadId) {
        try {
            if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
                Toast.makeText(this, "فعّل خيار السماح بتثبيت التطبيقات لـ SONIC KEM", Toast.LENGTH_LONG).show();
                startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName())));
                return;
            }
            DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) return;
            Uri apkUri = dm.getUriForDownloadedFile(downloadId);
            if (apkUri == null) return;
            Intent installIntent = new Intent(Intent.ACTION_VIEW);
            installIntent.setDataAndType(apkUri, "application/vnd.android.package-archive");
            installIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(installIntent);
        } catch (Exception e) { Toast.makeText(this, "افتح الإشعار لتثبيت التحديث", Toast.LENGTH_LONG).show(); }
    }

    private void downloadUpdateApk(String apkUrl, String versionName) {
        if (apkUrl == null || !apkUrl.toLowerCase(Locale.US).endsWith(".apk")) { openExternalBrowser(apkUrl); return; }
        try {
            DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) { openExternalBrowser(apkUrl); return; }
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(apkUrl));
            req.setTitle("تحديث SONIC KEM v" + versionName).setDescription("جاري تحميل الإصدار الجديد...")
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setMimeType("application/vnd.android.package-archive")
                    .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "SONIC-KEM-v" + versionName + ".apk");
            activeUpdateDownloadId = dm.enqueue(req);
            Toast.makeText(this, "جاري تحميل التحديث...", Toast.LENGTH_LONG).show();
        } catch (Exception e) { openExternalBrowser(apkUrl); }
    }

    private void checkForGitHubUpdate(boolean showUpToDateToast) {
        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                String currentVersion = getAppVersionName();
                conn = (HttpURLConnection) new URL(GITHUB_RELEASES_API).openConnection();
                conn.setRequestMethod("GET"); conn.setConnectTimeout(7000); conn.setReadTimeout(7000);
                conn.setRequestProperty("Accept", "application/vnd.github+json"); conn.setRequestProperty("User-Agent", "SONIC-KEM-App");
                if (conn.getResponseCode() != 200) return;
                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder(); String line; while ((line = br.readLine()) != null) sb.append(line); br.close();
                JSONObject json = new JSONObject(sb.toString());
                String latestVersion = json.optString("tag_name", "").trim().replaceFirst("^[vV]", "");
                String releaseNotes = json.optString("body", "تحديث جديد متاح للتطبيق.");
                String downloadUrl = json.optString("html_url", "");
                JSONArray assets = json.optJSONArray("assets");
                if (assets != null) for (int i = 0; i < assets.length(); i++) {
                    JSONObject asset = assets.optJSONObject(i);
                    if (asset != null && asset.optString("name", "").endsWith(".apk")) { downloadUrl = asset.optString("browser_download_url", downloadUrl); break; }
                }
                if (!latestVersion.isEmpty() && !latestVersion.equals(currentVersion)) {
                    final String fUrl = downloadUrl, fVer = latestVersion, fNotes = releaseNotes;
                    runOnUiThread(() -> new AlertDialog.Builder(MainActivity.this).setTitle("تحديث جديد متاح (v" + fVer + ")")
                            .setMessage(fNotes).setPositiveButton("تحميل وتثبيت", (dlg, w) -> downloadUpdateApk(fUrl, fVer)).setNegativeButton("لاحقاً", null).show());
                } else if (showUpToDateToast) runOnUiThread(() -> Toast.makeText(MainActivity.this, "التطبيق محدّث (v" + currentVersion + ")", Toast.LENGTH_SHORT).show());
            } catch (Exception ignored) {} finally { if (conn != null) conn.disconnect(); }
        }).start();
    }

    private int dp(int val) { return (int) (val * d); }

    private GradientDrawable roundedBg(int color, int radiusDp, int strokeColor, int strokeDp) {
        GradientDrawable gd;
        if (color == Color.parseColor(colCard)) {
            gd = new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{Color.parseColor(colCardTop), Color.parseColor(colCardBot)}
            );
        } else {
            gd = new GradientDrawable();
            gd.setColor(color);
        }
        gd.setCornerRadius(dp(radiusDp));
        if (strokeDp > 0) gd.setStroke(dp(strokeDp), strokeColor);
        return gd;
    }

    private GradientDrawable gradientBg(int startColor, int endColor, int radiusDp) {
        GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{startColor, endColor});
        gd.setCornerRadius(dp(radiusDp)); return gd;
    }

    private android.graphics.drawable.Drawable glassBackdrop() {
        if (isAmoledTheme) {
            return new android.graphics.drawable.ColorDrawable(Color.BLACK);
        }
        GradientDrawable base = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{
                        Color.parseColor(colGradStart),
                        Color.parseColor(colBg),
                        Color.parseColor(colGradEnd)
                }
        );
        GradientDrawable orb1 = new GradientDrawable();
        orb1.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        orb1.setGradientRadius(dp(260));
        orb1.setGradientCenter(0.85f, 0.12f);
        orb1.setColors(new int[]{Color.parseColor(colOrb1), Color.TRANSPARENT});

        GradientDrawable orb2 = new GradientDrawable();
        orb2.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        orb2.setGradientRadius(dp(280));
        orb2.setGradientCenter(0.15f, 0.48f);
        orb2.setColors(new int[]{Color.parseColor(colOrb2), Color.TRANSPARENT});

        GradientDrawable orb3 = new GradientDrawable();
        orb3.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        orb3.setGradientRadius(dp(240));
        orb3.setGradientCenter(0.75f, 0.85f);
        orb3.setColors(new int[]{Color.parseColor(colOrb3), Color.TRANSPARENT});

        return new android.graphics.drawable.LayerDrawable(
                new android.graphics.drawable.Drawable[]{base, orb1, orb2, orb3}
        );
    }

    @android.annotation.SuppressLint("ClickableViewAccessibility")
    private void applySpringPress(View v) {
        if (v == null || v instanceof EditText || v instanceof Switch || v instanceof SeekBar) return;
        v.setOnTouchListener((view, event) -> {
            int action = event.getActionMasked();
            if (action == android.view.MotionEvent.ACTION_DOWN) {
                view.animate().cancel();
                view.animate()
                        .scaleX(0.94f)
                        .scaleY(0.94f)
                        .alpha(0.86f)
                        .setDuration(75)
                        .setInterpolator(new android.view.animation.DecelerateInterpolator())
                        .start();
            } else if (action == android.view.MotionEvent.ACTION_UP
                    || action == android.view.MotionEvent.ACTION_CANCEL) {
                view.animate().cancel();
                view.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .alpha(1f)
                        .setDuration(270)
                        .setInterpolator(new android.view.animation.OvershootInterpolator(2.0f))
                        .start();
            }
            return false;
        });
    }

    private void attachSpringToButtons(View v) {
        if (v == null || v instanceof EditText || v instanceof Switch || v instanceof SeekBar || v instanceof WebView) return;
        if (v instanceof Button || v instanceof android.widget.ImageButton) {
            applySpringPress(v);
            return;
        }
        if ((v instanceof TextView || v instanceof LinearLayout) && v.isClickable() && v.hasOnClickListeners()) {
            applySpringPress(v);
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup vg = (android.view.ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                attachSpringToButtons(vg.getChildAt(i));
            }
        }
    }

    // ==================== MAIN UI ====================

    private void buildProUI() {
        FrameLayout rootFrame = new FrameLayout(this); rootFrame.setBackground(glassBackdrop());
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setLayoutParams(new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        miniShareBar = new LinearLayout(this); miniShareBar.setOrientation(LinearLayout.HORIZONTAL); miniShareBar.setGravity(Gravity.CENTER_VERTICAL);
        miniShareBar.setBackground(roundedBg(Color.parseColor("#E6121418"), 12, Color.parseColor("#33FFFFFF"), 1));
        miniShareBar.setPadding(dp(12), dp(6), dp(12), dp(6)); miniShareBar.setVisibility(View.GONE);
        LinearLayout.LayoutParams msLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        msLp.setMargins(dp(8), dp(6), dp(8), 0);
        miniShareBar.setLayoutParams(msLp);
        tvMiniShareText = new TextView(this); tvMiniShareText.setText("جاري استخراج رابط Share في الخلفية..."); tvMiniShareText.setTextColor(Color.WHITE); tvMiniShareText.setTextSize(11f);
        tvMiniShareText.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView btnMiniStop = new TextView(this); btnMiniStop.setText("إيقاف"); btnMiniStop.setTextColor(Color.parseColor("#FCA5A5")); btnMiniStop.setTextSize(11f); btnMiniStop.setTypeface(null, Typeface.BOLD);
        btnMiniStop.setOnClickListener(v -> cancelBackgroundExtraction());
        miniShareBar.addView(tvMiniShareText); miniShareBar.addView(btnMiniStop); root.addView(miniShareBar);

        LinearLayout header = new LinearLayout(this); header.setOrientation(LinearLayout.HORIZONTAL); header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackground(roundedBg(Color.parseColor(colCard), 20, Color.parseColor(colBorder), 1));
        header.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams headerLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        headerLp.setMargins(dp(8), dp(8), dp(8), dp(4));
        header.setLayoutParams(headerLp);
        if (Build.VERSION.SDK_INT >= 21) header.setElevation(dp(8));
        ImageView logo = new ImageView(this); logo.setImageResource(R.mipmap.ic_launcher);
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(dp(34), dp(34)); logoLp.setMarginEnd(dp(8)); logo.setLayoutParams(logoLp);
        LinearLayout titleCol = new LinearLayout(this); titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        titleCol.setOnClickListener(v -> { pingPacsServer(); checkForGitHubUpdate(true); });
        LinearLayout titleRow = new LinearLayout(this); titleRow.setOrientation(LinearLayout.HORIZONTAL); titleRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView tvTitle = new TextView(this); tvTitle.setText("SONIC KEM"); tvTitle.setTextColor(Color.parseColor("#F8FAFC")); tvTitle.setTextSize(15.5f); tvTitle.setTypeface(null, Typeface.BOLD); tvTitle.setSingleLine(true);
        TextView tvVer = new TextView(this); tvVer.setText("v" + getAppVersionName()); tvVer.setTextColor(Color.parseColor(colAccent)); tvVer.setTextSize(9.5f); tvVer.setTypeface(null, Typeface.BOLD);
        tvVer.setBackground(roundedBg(Color.parseColor("#2238BDF8"), 8, Color.parseColor("#5538BDF8"), 1)); tvVer.setPadding(dp(5), dp(2), dp(5), dp(2));
        LinearLayout.LayoutParams verLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT); verLp.setMarginStart(dp(5)); tvVer.setLayoutParams(verLp);
        serverDot = new View(this); serverDot.setBackground(roundedBg(Color.parseColor("#F59E0B"), 10, 0, 0));
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(9), dp(9)); dotLp.setMarginStart(dp(5)); serverDot.setLayoutParams(dotLp);
        titleRow.addView(tvTitle); titleRow.addView(tvVer); titleRow.addView(serverDot);
        tvSessionBadge = new TextView(this); tvSessionBadge.setText("جاري فحص السيرفر..."); tvSessionBadge.setTextColor(Color.parseColor("#94A3B8")); tvSessionBadge.setTextSize(10f); tvSessionBadge.setSingleLine(true);
        titleCol.addView(titleRow); titleCol.addView(tvSessionBadge);

        Button btnRemind = new Button(this); btnRemind.setText("⏱"); btnRemind.setTextColor(Color.parseColor("#FDE68A")); btnRemind.setTextSize(14f);
        btnRemind.setBackground(roundedBg(Color.parseColor("#22FFFFFF"), 12, Color.parseColor(colBorder), 1)); btnRemind.setPadding(0, 0, 0, 0);
        LinearLayout.LayoutParams rmLp = new LinearLayout.LayoutParams(dp(34), dp(34)); rmLp.setMarginEnd(dp(6)); btnRemind.setLayoutParams(rmLp);
        btnRemind.setOnClickListener(v -> showReminderDialog());

        Button btnSettings = new Button(this); btnSettings.setText("⚙"); btnSettings.setTextColor(Color.parseColor(colAccent)); btnSettings.setTextSize(15f);
        btnSettings.setBackground(roundedBg(Color.parseColor("#22FFFFFF"), 12, Color.parseColor(colBorder), 1)); btnSettings.setPadding(0, 0, 0, 0);
        LinearLayout.LayoutParams bgBtnLp = new LinearLayout.LayoutParams(dp(34), dp(34)); bgBtnLp.setMarginEnd(dp(6)); btnSettings.setLayoutParams(bgBtnLp);
        btnSettings.setOnClickListener(v -> showSettingsDialog());

        LinearLayout modeToggle = new LinearLayout(this); modeToggle.setOrientation(LinearLayout.HORIZONTAL);
        modeToggle.setBackground(roundedBg(Color.parseColor(colBg), 10, Color.parseColor("#334155"), 1)); modeToggle.setPadding(dp(2), dp(2), dp(2), dp(2));
        btnModeInternal = new TextView(this); btnModeInternal.setText("داخلي"); btnModeInternal.setTextSize(10.5f); btnModeInternal.setTypeface(null, Typeface.BOLD); btnModeInternal.setGravity(Gravity.CENTER); btnModeInternal.setPadding(dp(7), dp(4), dp(7), dp(4)); btnModeInternal.setOnClickListener(v -> setBrowserMode(true));
        btnModeExternal = new TextView(this); btnModeExternal.setText("خارجي"); btnModeExternal.setTextSize(10.5f); btnModeExternal.setTypeface(null, Typeface.BOLD); btnModeExternal.setGravity(Gravity.CENTER); btnModeExternal.setPadding(dp(7), dp(4), dp(7), dp(4)); btnModeExternal.setOnClickListener(v -> setBrowserMode(false));
        modeToggle.addView(btnModeInternal); modeToggle.addView(btnModeExternal);
        header.addView(logo); header.addView(titleCol); header.addView(btnRemind); header.addView(btnSettings); header.addView(modeToggle); root.addView(header);

        quickPasteBanner = new LinearLayout(this); quickPasteBanner.setOrientation(LinearLayout.HORIZONTAL); quickPasteBanner.setGravity(Gravity.CENTER_VERTICAL);
        quickPasteBanner.setBackgroundColor(Color.parseColor("#0C4A6E")); quickPasteBanner.setPadding(dp(12), dp(6), dp(12), dp(6)); quickPasteBanner.setVisibility(View.GONE);
        tvQuickPasteText = new TextView(this); tvQuickPasteText.setTextColor(Color.WHITE); tvQuickPasteText.setTextSize(12f);
        tvQuickPasteText.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Button bQpOpen = new Button(this); bQpOpen.setText("فتح"); bQpOpen.setAllCaps(false); bQpOpen.setTextColor(Color.WHITE); bQpOpen.setTextSize(11f);
        bQpOpen.setBackground(roundedBg(Color.parseColor("#059669"), 8, 0, 0)); bQpOpen.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(30)));
        bQpOpen.setOnClickListener(v -> { etPatientId.setText(pendingClipboardCode); quickPasteBanner.setVisibility(View.GONE); openViewer(); });
        Button bQpShare = new Button(this); bQpShare.setText("Share"); bQpShare.setAllCaps(false); bQpShare.setTextColor(Color.WHITE); bQpShare.setTextSize(11f);
        bQpShare.setBackground(roundedBg(Color.parseColor("#7C3AED"), 8, 0, 0));
        LinearLayout.LayoutParams qpsLp = new LinearLayout.LayoutParams(dp(54), dp(30)); qpsLp.setMarginStart(dp(6)); bQpShare.setLayoutParams(qpsLp);
        bQpShare.setOnClickListener(v -> { etPatientId.setText(pendingClipboardCode); quickPasteBanner.setVisibility(View.GONE); startBackgroundExtraction(); });
        quickPasteBanner.addView(tvQuickPasteText); quickPasteBanner.addView(bQpOpen); quickPasteBanner.addView(bQpShare); root.addView(quickPasteBanner);

        LinearLayout tabWrap = new LinearLayout(this); tabWrap.setBackgroundColor(Color.parseColor(colCard)); tabWrap.setPadding(dp(16), dp(4), dp(16), dp(10));
        LinearLayout tabBar = new LinearLayout(this); tabBar.setOrientation(LinearLayout.HORIZONTAL);
        tabBar.setBackground(roundedBg(Color.parseColor(colBg), 12, Color.parseColor(colBorder), 1)); tabBar.setPadding(dp(4), dp(4), dp(4), dp(4));
        tabBar.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(42)));
        tabSearch = new TextView(this); tabSearch.setText("البحث والمشاركة"); tabSearch.setGravity(Gravity.CENTER); tabSearch.setTextSize(13.5f); tabSearch.setTypeface(null, Typeface.BOLD);
        tabSearch.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)); tabSearch.setOnClickListener(v -> switchTab(true));
        tabHistory = new TextView(this); tabHistory.setText("السجل (0)"); tabHistory.setGravity(Gravity.CENTER); tabHistory.setTextSize(13.5f); tabHistory.setTypeface(null, Typeface.BOLD);
        tabHistory.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)); tabHistory.setOnClickListener(v -> switchTab(false));
        tabBar.addView(tabSearch); tabBar.addView(tabHistory); tabWrap.addView(tabBar); root.addView(tabWrap);

        FrameLayout contentFrame = new FrameLayout(this); contentFrame.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        buildSearchPage(contentFrame); buildHistoryPage(contentFrame); root.addView(contentFrame);

        bottomThumbBar = new LinearLayout(this); bottomThumbBar.setOrientation(LinearLayout.HORIZONTAL); bottomThumbBar.setBackgroundColor(Color.parseColor(colCard));
        bottomThumbBar.setPadding(dp(10), dp(8), dp(10), dp(8)); bottomThumbBar.setVisibility(isSettingEnabled(SET_THUMB_BAR, true) ? View.VISIBLE : View.GONE);
        Button tbPaste = makeQuickBtn("لصق وفتح", "#059669", () -> { pasteFromClipboard(true); handler.postDelayed(this::openViewer, 150); });
        Button tbCam = makeQuickBtn("كاميرا OCR", "#0369A1", this::launchCameraOcr);
        Button tbBatch = makeQuickBtn("مجمّع", "#4338CA", this::showBatchScanDialog);
        Button tbShare = makeQuickBtn("Share", "#7C3AED", this::startBackgroundExtraction);
        ((LinearLayout.LayoutParams) tbCam.getLayoutParams()).setMarginStart(dp(5));
        ((LinearLayout.LayoutParams) tbBatch.getLayoutParams()).setMarginStart(dp(5));
        ((LinearLayout.LayoutParams) tbShare.getLayoutParams()).setMarginStart(dp(5));
        bottomThumbBar.addView(tbPaste); bottomThumbBar.addView(tbCam); bottomThumbBar.addView(tbBatch); bottomThumbBar.addView(tbShare);
        root.addView(bottomThumbBar);

        rootFrame.addView(root);
        attachSpringToButtons(rootFrame);
        setContentView(rootFrame);
    }

    private void setBrowserMode(boolean internal) {
        useInternalBrowser = internal; prefs.edit().putBoolean(KEY_USE_INTERNAL, internal).apply(); refreshBrowserToggleStyles();
        Toast.makeText(this, internal ? "المتصفح الداخلي" : "المتصفح الخارجي", Toast.LENGTH_SHORT).show();
    }

    private void refreshBrowserToggleStyles() {
        if (btnModeInternal == null || btnModeExternal == null) return;
        if (useInternalBrowser) { btnModeInternal.setBackground(roundedBg(Color.parseColor("#059669"), 8, 0, 0)); btnModeInternal.setTextColor(Color.WHITE); btnModeExternal.setBackground(null); btnModeExternal.setTextColor(Color.parseColor("#94A3B8")); }
        else { btnModeExternal.setBackground(roundedBg(Color.parseColor("#2563EB"), 8, 0, 0)); btnModeExternal.setTextColor(Color.WHITE); btnModeInternal.setBackground(null); btnModeInternal.setTextColor(Color.parseColor("#94A3B8")); }
    }

    // ==================== ADVANCED INTERNAL BROWSER v4.6 ====================

    @SuppressLint({"SetJavaScriptEnabled", "JavascriptInterface"})
    private WebView createConfiguredWebView() {
        WebView wv = new WebView(this);
        wv.setBackgroundColor(Color.parseColor(colBg));
        wv.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        wv.setLayoutParams(new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        CookieManager cm = CookieManager.getInstance(); cm.setAcceptCookie(true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) cm.setAcceptThirdPartyCookies(wv, true);
        WebSettings ws = wv.getSettings();
        ws.setJavaScriptEnabled(true); ws.setDomStorageEnabled(true); ws.setDatabaseEnabled(true);
        ws.setCacheMode(WebSettings.LOAD_DEFAULT); ws.setBuiltInZoomControls(true); ws.setDisplayZoomControls(false);
        ws.setUseWideViewPort(true); ws.setLoadWithOverviewMode(true); ws.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        ws.setSaveFormData(false); ws.setGeolocationEnabled(false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) ws.setOffscreenPreRaster(true);
        ws.setLoadsImagesAutomatically(!isSettingEnabled(SET_LITE_MODE, false));
        wv.setDownloadListener((url, ua, cd, mime, len) -> downloadPdfOrFile(url, ua, cd, mime));
        wv.addJavascriptInterface(new FastJsBridge(), "AndroidFastBridge");
        wv.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView view, int newProgress) {
                if (webProgressBar == null || view != getActiveInternalWebView()) return;
                if (newProgress < 100 && webOverlay.getVisibility() == View.VISIBLE) { webProgressBar.setVisibility(View.VISIBLE); webProgressBar.setProgress(newProgress); }
                else webProgressBar.setVisibility(View.GONE);
            }
        });
        wv.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url); if (url == null || url.equals("about:blank")) return;
                CookieManager.getInstance().flush(); updateSessionBadge(true);
                handler.postDelayed(() -> {
                    if (view == getActiveInternalWebView() && webOverlay.getVisibility() == View.VISIBLE) {
                        String js = EXTRACT_NAME_JS_TEMPLATE.replace("__FB_QUERY__", pendingFallbackQuery.replace("'", "")).replace("__FB_FIELD__", pendingFallbackField.replace("'", ""));
                        view.evaluateJavascript(js, null);
                    }
                }, 500);
            }
        });
        return wv;
    }

    private LinearLayout createViewerModalityBar() {
        viewerModalityBar = new LinearLayout(this);
        viewerModalityBar.setOrientation(LinearLayout.HORIZONTAL);
        viewerModalityBar.setGravity(Gravity.CENTER);
        viewerModalityBar.setBackgroundColor(Color.parseColor(isAmoledTheme ? "#000000" : colBg));
        viewerModalityBar.setPadding(dp(6), dp(4), dp(6), dp(4));
        viewerModalityBar.setVisibility(isSettingEnabled(SET_MODALITY_BAR, true) ? View.VISIBLE : View.GONE);

        String[] mods = {"الكل", "CT", "MR", "CR", "DX"};
        for (int i = 0; i < mods.length; i++) {
            final String m = mods[i];
            TextView tv = new TextView(this);
            tv.setText(m); tv.setTextColor(Color.parseColor("#F1F5F9")); tv.setTextSize(10.5f); tv.setTypeface(null, Typeface.BOLD);
            tv.setGravity(Gravity.CENTER);
            tv.setBackground(roundedBg(Color.parseColor(colCard), 8, Color.parseColor(colBorder), 1));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(28), 1f);
            if (i > 0) lp.setMarginStart(dp(4));
            tv.setLayoutParams(lp);
            tv.setClickable(true);
            tv.setOnClickListener(v -> {
                vibrateShort(v);
                if (currentWebId.isEmpty()) { Toast.makeText(this, "لا يوجد كود مريض نشط", Toast.LENGTH_SHORT).show(); return; }
                String url = getBaseList() + "?patientid=" + encode(currentWebId) +
                        ("الكل".equals(m) ? "" : "&modality=" + m.toLowerCase(Locale.US));
                getActiveInternalWebView().loadUrl(url);
                Toast.makeText(this, "فلترة المريض: " + m, Toast.LENGTH_SHORT).show();
            });
            viewerModalityBar.addView(tv);
        }
        return viewerModalityBar;
    }

    private void applyLiveCssFilters() {
        WebView wv = getActiveInternalWebView();
        if (wv == null) return;
        StringBuilder css = new StringBuilder();
        css.append("brightness(").append(liveBrightness).append("%) ");
        css.append("contrast(").append(liveContrast).append("%) ");
        if (liveGrayscale > 0) css.append("grayscale(").append(liveGrayscale).append("%) ");
        if (liveInvert) css.append("invert(1) hue-rotate(180deg)");
        wv.evaluateJavascript("document.documentElement.style.filter='" + css.toString().trim() + "';", null);
    }

    private interface IntCallback { void onChanged(int val); }

    private LinearLayout makeSliderRow(String label, int min, int max, int initial, IntCallback cb) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(4); row.setLayoutParams(lp);

        TextView tv = new TextView(this);
        tv.setText(label); tv.setTextColor(Color.parseColor("#CBD5E1")); tv.setTextSize(10.5f);
        tv.setLayoutParams(new LinearLayout.LayoutParams(dp(92), LinearLayout.LayoutParams.WRAP_CONTENT));

        SeekBar sb = new SeekBar(this);
        sb.setMax(max - min);
        sb.setProgress(Math.max(0, Math.min(max - min, initial - min)));
        sb.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) { cb.onChanged(min + progress); }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        row.addView(tv); row.addView(sb);
        return row;
    }

    private View createLiveFilterControlPanel() {
        liveFilterPanel = new LinearLayout(this);
        liveFilterPanel.setOrientation(LinearLayout.VERTICAL);
        liveFilterPanel.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        liveFilterPanel.setPadding(dp(12), dp(10), dp(12), dp(10));
        liveFilterPanel.setBackground(roundedBg(Color.parseColor(colDialogBg), 18, Color.parseColor(colAccent), 1));
        liveFilterPanel.setVisibility(View.GONE);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("تحكم الأشعة (إضاءة / تباين)");
        title.setTextColor(Color.parseColor(colAccent));
        title.setTextSize(12f); title.setTypeface(null, Typeface.BOLD);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView btnReset = new TextView(this);
        btnReset.setText("إعادة ضبط"); btnReset.setTextColor(Color.parseColor("#FDE68A"));
        btnReset.setTextSize(11f); btnReset.setPadding(dp(6), dp(2), dp(6), dp(2));
        btnReset.setClickable(true);
        btnReset.setOnClickListener(v -> {
            liveBrightness = 100; liveContrast = 100; liveGrayscale = 0; liveInvert = false;
            applyLiveCssFilters(); Toast.makeText(this, "تمت إعادة الضبط", Toast.LENGTH_SHORT).show();
        });

        TextView btnClose = new TextView(this);
        btnClose.setText("  ✕"); btnClose.setTextColor(Color.parseColor("#FCA5A5"));
        btnClose.setTextSize(14f); btnClose.setTypeface(null, Typeface.BOLD);
        btnClose.setClickable(true);
        btnClose.setOnClickListener(v -> liveFilterPanel.setVisibility(View.GONE));

        head.addView(title); head.addView(btnReset); head.addView(btnClose);
        liveFilterPanel.addView(head);
        liveFilterPanel.addView(makeSliderRow("السطوع", 50, 200, liveBrightness, val -> { liveBrightness = val; applyLiveCssFilters(); }));
        liveFilterPanel.addView(makeSliderRow("التباين (Contrast)", 50, 250, liveContrast, val -> { liveContrast = val; applyLiveCssFilters(); }));
        liveFilterPanel.addView(makeSliderRow("أبيض وأسود", 0, 100, liveGrayscale, val -> { liveGrayscale = val; applyLiveCssFilters(); }));

        HorizontalScrollView hsv = new HorizontalScrollView(this); hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout presets = new LinearLayout(this); presets.setOrientation(LinearLayout.HORIZONTAL); presets.setPadding(0, dp(6), 0, 0);
        presets.addView(makeToolBtn("عظام", colSurface, () -> { liveBrightness = 105; liveContrast = 165; liveGrayscale = 100; liveInvert = false; applyLiveCssFilters(); }));
        presets.addView(makeToolBtn("رئة/صدر", colSurface, () -> { liveBrightness = 95; liveContrast = 140; liveGrayscale = 100; liveInvert = false; applyLiveCssFilters(); }));
        presets.addView(makeToolBtn("مخ", colSurface, () -> { liveBrightness = 100; liveContrast = 155; liveGrayscale = 100; liveInvert = false; applyLiveCssFilters(); }));
        presets.addView(makeToolBtn("أنسجة", colSurface, () -> { liveBrightness = 95; liveContrast = 125; liveGrayscale = 0; liveInvert = false; applyLiveCssFilters(); }));
        presets.addView(makeToolBtn("Invert", colAccentSoft, () -> { liveInvert = !liveInvert; applyLiveCssFilters(); }));
        hsv.addView(presets); liveFilterPanel.addView(hsv);
        return liveFilterPanel;
    }

    private View createFloatingScrollPad() {
        floatingScrollPad = new LinearLayout(this);
        floatingScrollPad.setOrientation(LinearLayout.VERTICAL);
        floatingScrollPad.setGravity(Gravity.CENTER);
        floatingScrollPad.setPadding(dp(4), dp(6), dp(4), dp(6));
        floatingScrollPad.setBackground(roundedBg(Color.parseColor(colDialogBg), 18, Color.parseColor(colBorder), 1));
        floatingScrollPad.setVisibility(isSettingEnabled(SET_SCROLL_PAD, true) ? View.VISIBLE : View.GONE);

        Button btnUp = new Button(this); btnUp.setText("▲"); btnUp.setTextColor(Color.WHITE); btnUp.setTextSize(14f);
        btnUp.setBackground(roundedBg(Color.parseColor(colSurface), 11, Color.parseColor(colBorder), 1));
        btnUp.setLayoutParams(new LinearLayout.LayoutParams(dp(38), dp(42)));
        btnUp.setOnClickListener(v -> { vibrateShort(v); sendViewerSliceStep(-1); });

        Button btnPlay = new Button(this); btnPlay.setText("▶"); btnPlay.setTextColor(Color.parseColor(colAccent)); btnPlay.setTextSize(12f);
        btnPlay.setBackground(roundedBg(Color.parseColor(colAccentSoft), 11, Color.parseColor(colAccent), 1));
        LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(dp(38), dp(34)); pLp.topMargin = dp(4); pLp.bottomMargin = dp(4); btnPlay.setLayoutParams(pLp);
        btnPlay.setOnClickListener(v -> toggleCinePlay(btnPlay));

        Button btnDown = new Button(this); btnDown.setText("▼"); btnDown.setTextColor(Color.WHITE); btnDown.setTextSize(14f);
        btnDown.setBackground(roundedBg(Color.parseColor(colSurface), 11, Color.parseColor(colBorder), 1));
        btnDown.setLayoutParams(new LinearLayout.LayoutParams(dp(38), dp(42)));
        btnDown.setOnClickListener(v -> { vibrateShort(v); sendViewerSliceStep(1); });

        floatingScrollPad.addView(btnUp); floatingScrollPad.addView(btnPlay); floatingScrollPad.addView(btnDown);
        return floatingScrollPad;
    }

    private void sendViewerSliceStep(int direction) {
        WebView wv = getActiveInternalWebView(); if (wv == null) return;
        String key = direction > 0 ? "ArrowDown" : "ArrowUp";
        int keyCode = direction > 0 ? 40 : 38;
        int deltaY = direction > 0 ? 120 : -120;
        String js = "(function(){document.dispatchEvent(new KeyboardEvent('keydown',{key:'" + key + "',keyCode:" + keyCode + ",which:" + keyCode + ",bubbles:true}));var c=document.querySelector('canvas');if(c){c.dispatchEvent(new WheelEvent('wheel',{deltaY:" + deltaY + ",bubbles:true,cancelable:true}));}})();";
        wv.evaluateJavascript(js, null);
    }

    private void toggleCinePlay(Button btn) {
        isCinePlaying = !isCinePlaying;
        btn.setText(isCinePlaying ? "❚❚" : "▶");
        btn.setTextColor(Color.parseColor(isCinePlaying ? "#FCA5A5" : "#38BDF8"));
        if (cineRunnable != null) handler.removeCallbacks(cineRunnable);
        if (isCinePlaying) {
            cineRunnable = new Runnable() {
                @Override public void run() {
                    if (!isCinePlaying || webOverlay.getVisibility() != View.VISIBLE) { isCinePlaying = false; return; }
                    sendViewerSliceStep(1); handler.postDelayed(this, 180);
                }
            };
            handler.post(cineRunnable);
        }
    }

    private void toggleLiveFilterPanel() {
        if (liveFilterPanel == null) return;
        liveFilterPanel.setVisibility(liveFilterPanel.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
    }

    private void captureWebViewSnapshot() {
        WebView wv = getActiveInternalWebView();
        if (wv == null || wv.getWidth() <= 0 || wv.getHeight() <= 0) {
            Toast.makeText(this, "لا توجد صورة لالتقاطها", Toast.LENGTH_SHORT).show(); return;
        }
        try {
            int w = wv.getWidth(), h = wv.getHeight();
            boolean addBanner = isSettingEnabled(SET_ANNOTATED_SNAP, true);
            int bannerH = addBanner ? dp(58) : 0;

            Bitmap bmp = Bitmap.createBitmap(w, h + bannerH, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp); canvas.drawColor(Color.BLACK); wv.draw(canvas);

            if (addBanner) {
                Paint bgPaint = new Paint(); bgPaint.setColor(Color.parseColor("#0F172A"));
                canvas.drawRect(0, h, w, h + bannerH, bgPaint);
                Paint linePaint = new Paint(); linePaint.setColor(Color.parseColor("#38BDF8")); linePaint.setStrokeWidth(dp(2));
                canvas.drawLine(0, h, w, h, linePaint);
                Paint textPaint = new Paint(); textPaint.setAntiAlias(true); textPaint.setColor(Color.WHITE); textPaint.setTextSize(dp(13)); textPaint.setTypeface(Typeface.DEFAULT_BOLD);
                String pName = !currentWebTitle.isEmpty() ? currentWebTitle : "مريض PACS";
                String dateStr = new SimpleDateFormat("yyyy/MM/dd hh:mm a", Locale.US).format(new Date());
                canvas.drawText(pName + (!currentWebId.isEmpty() ? "   |   ID: " + currentWebId : ""), dp(12), h + dp(24), textPaint);
                textPaint.setColor(Color.parseColor("#94A3B8")); textPaint.setTextSize(dp(11)); textPaint.setTypeface(Typeface.DEFAULT);
                canvas.drawText("SONIC KEM  •  " + dateStr, dp(12), h + dp(44), textPaint);
            }

            final Bitmap finalBmp = bmp;
            String fileName = "SONIC_SNAP_" + (!currentWebId.isEmpty() ? currentWebId : System.currentTimeMillis());
            new AlertDialog.Builder(this).setTitle("لقطة الشاشة جاهزة").setMessage("اختر الإجراء المطلوب:")
                    .setPositiveButton("مشاركة واتساب", (d1, which) -> shareBitmapToWhatsApp(finalBmp, fileName))
                    .setNeutralButton("حفظ في المعرض", (d1, which) -> saveBitmapToGallery(finalBmp, fileName))
                    .setNegativeButton("إلغاء", null).show();
        } catch (Exception e) { Toast.makeText(this, "تعذر التقاط الشاشة", Toast.LENGTH_SHORT).show(); }
    }

    private void shareBitmapToWhatsApp(Bitmap bmp, String fileName) {
        try {
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.Images.Media.DISPLAY_NAME, fileName + ".png");
            cv.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
            if (uri == null) return;
            try (OutputStream os = getContentResolver().openOutputStream(uri)) { if (os != null) bmp.compress(Bitmap.CompressFormat.PNG, 100, os); }
            Intent share = new Intent(Intent.ACTION_SEND); share.setType("image/png");
            share.putExtra(Intent.EXTRA_STREAM, uri);
            share.putExtra(Intent.EXTRA_TEXT, (!currentWebTitle.isEmpty() ? currentWebTitle + "\n" : "") + (!currentWebId.isEmpty() ? "ID: " + currentWebId : ""));
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            try { share.setPackage("com.whatsapp"); startActivity(share); }
            catch (Exception e) { startActivity(Intent.createChooser(share, "مشاركة لقطة الأشعة")); }
        } catch (Exception e) { Toast.makeText(this, "تعذر مشاركة الصورة", Toast.LENGTH_SHORT).show(); }
    }

    private void downloadPdfOrFile(String url, String ua, String cd, String mime) {
        try {
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
            String fileName = URLUtil.guessFileName(url, cd, mime);
            req.setMimeType(mime).setTitle(fileName).setDescription("جاري تحميل الملف...")
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName);
            DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm != null) { dm.enqueue(req); Toast.makeText(this, "جاري تحميل: " + fileName, Toast.LENGTH_SHORT).show(); }
        } catch (Exception e) { openExternalBrowser(url); }
    }

    private void toggleFullscreen() {
        isFullscreen = !isFullscreen;
        View decor = getWindow().getDecorView();
        if (isFullscreen) {
            decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
            webTopBar.setVisibility(View.GONE); multiTabBar.setVisibility(View.GONE); if (viewerModalityBar != null) viewerModalityBar.setVisibility(View.GONE);
        } else {
            decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
            webTopBar.setVisibility(View.VISIBLE); multiTabBar.setVisibility(View.VISIBLE);
            if (viewerModalityBar != null && isSettingEnabled(SET_MODALITY_BAR, true)) viewerModalityBar.setVisibility(View.VISIBLE);
        }
    }

    private void cycleBrightness() {
        brightnessLevel = (brightnessLevel + 1) % 3;
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        if (brightnessLevel == 1) { lp.screenBrightness = 1.0f; Toast.makeText(this, "سطوع عالي", Toast.LENGTH_SHORT).show(); }
        else if (brightnessLevel == 2) { lp.screenBrightness = 0.25f; Toast.makeText(this, "وضع ليلي هادئ", Toast.LENGTH_SHORT).show(); }
        else { lp.screenBrightness = -1f; Toast.makeText(this, "سطوع تلقائي", Toast.LENGTH_SHORT).show(); }
        getWindow().setAttributes(lp);
    }

    private void clearInternalTab(int idx) {
        WebView wv = (idx == 2) ? internalWebView2 : internalWebView1;
        if (wv != null) {
            wv.evaluateJavascript("if(window.__fastNameTimer) clearInterval(window.__fastNameTimer);", null);
            wv.stopLoading(); wv.clearHistory(); wv.loadUrl("about:blank");
        }
        if (idx == 1) { tab1Title = "تبويب 1"; tab1Url = ""; tab1Id = ""; if (btnTab1 != null) btnTab1.setText(tab1Title); }
        else { tab2Title = "تبويب 2"; tab2Url = ""; tab2Id = ""; if (btnTab2 != null) btnTab2.setText(tab2Title); }
        if (activeTabIndex == idx) { currentWebUrl = ""; currentWebId = ""; if (tvWebTitle != null) tvWebTitle.setText("تبويب فارغ"); }
        Toast.makeText(this, "تم مسح تبويب " + idx, Toast.LENGTH_SHORT).show();
    }

    private void switchInternalTab(int idx) {
        activeTabIndex = idx;
        internalWebView1.setVisibility(idx == 1 ? View.VISIBLE : View.GONE);
        internalWebView2.setVisibility(idx == 2 ? View.VISIBLE : View.GONE);
        if (tab1Wrap != null) tab1Wrap.setBackground(roundedBg(Color.parseColor(idx == 1 ? colAccentSoft : colCard), 10, Color.parseColor(idx == 1 ? colAccent : colBorder), 1));
        if (tab2Wrap != null) tab2Wrap.setBackground(roundedBg(Color.parseColor(idx == 2 ? colAccentSoft : colCard), 10, Color.parseColor(idx == 2 ? colAccent : colBorder), 1));
        currentWebTitle = (idx == 2) ? tab2Title : tab1Title;
        currentWebUrl = (idx == 2) ? tab2Url : tab1Url;
        currentWebId = (idx == 2) ? tab2Id : tab1Id;
        if (tvWebTitle != null) tvWebTitle.setText(currentWebTitle);
    }

    private void toggleDesktopMode() {
        isDesktopMode = !isDesktopMode;
        WebView wv = getActiveInternalWebView();
        if (wv != null) {
            WebSettings ws = wv.getSettings();
            String url = (wv.getUrl() != null && !wv.getUrl().equals("about:blank")) ? wv.getUrl() : currentWebUrl;
            if (isDesktopMode) {
                ws.setUserAgentString("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36");
                ws.setUseWideViewPort(true); ws.setLoadWithOverviewMode(true); wv.setInitialScale(50);
            } else {
                ws.setUserAgentString(null); ws.setUseWideViewPort(true); ws.setLoadWithOverviewMode(true); wv.setInitialScale(0);
            }
            if (!url.isEmpty()) wv.loadUrl(url); else wv.reload();
            handler.postDelayed(() -> {
                if (isDesktopMode && wv != null) {
                    wv.evaluateJavascript("(function(){var m=document.querySelector('meta[name=viewport]');if(!m){m=document.createElement('meta');m.name='viewport';document.head.appendChild(m);}m.content='width=1280, initial-scale=0.5, user-scalable=yes';})();", null);
                }
            }, 900);
        }
        Toast.makeText(this, isDesktopMode ? "وضع الكمبيوتر (1280px)" : "وضع الموبايل", Toast.LENGTH_SHORT).show();
    }

    private void toggleAutoRefresh() {
        isAutoRefreshOn = !isAutoRefreshOn;
        if (autoRefreshRunnable != null) handler.removeCallbacks(autoRefreshRunnable);
        if (isAutoRefreshOn) {
            autoRefreshRunnable = new Runnable() {
                @Override public void run() {
                    if (!isAutoRefreshOn || webOverlay.getVisibility() != View.VISIBLE) { isAutoRefreshOn = false; return; }
                    WebView wv = getActiveInternalWebView(); if (wv != null) wv.reload();
                    handler.postDelayed(this, 30000);
                }
            };
            handler.postDelayed(autoRefreshRunnable, 30000);
            Toast.makeText(this, "تم تفعيل التحديث التلقائي كل 30 ثانية", Toast.LENGTH_SHORT).show();
        } else Toast.makeText(this, "تم إيقاف التحديث التلقائي", Toast.LENGTH_SHORT).show();
    }

    private void moveCurrentUrlToOtherTab() {
        WebView src = getActiveInternalWebView(); if (src == null) return;
        String url = (src.getUrl() != null && !src.getUrl().equals("about:blank")) ? src.getUrl() : currentWebUrl;
        if (url == null || url.isEmpty()) { Toast.makeText(this, "التبويب فارغ", Toast.LENGTH_SHORT).show(); return; }
        int target = (activeTabIndex == 1) ? 2 : 1;
        switchInternalTab(target);
        if (target == 1) { tab1Url = url; tab1Title = currentWebTitle; btnTab1.setText(tab1Title); }
        else { tab2Url = url; tab2Title = currentWebTitle; btnTab2.setText(tab2Title); }
        getActiveInternalWebView().loadUrl(url);
        Toast.makeText(this, "تم نقل الصفحة إلى تبويب " + target, Toast.LENGTH_SHORT).show();
    }

    private void showFindInPageDialog() {
        WebView wv = getActiveInternalWebView(); if (wv == null) return;
        EditText et = makeInput("اكتب كلمة أو كود للبحث داخل الصفحة...", InputType.TYPE_CLASS_TEXT);
        new AlertDialog.Builder(this).setTitle("بحث داخل الصفحة (Find)").setView(et)
                .setPositiveButton("بحث", (d1, w) -> { String q = et.getText().toString().trim(); if (!q.isEmpty()) wv.findAllAsync(q); })
                .setNeutralButton("التالي", (d1, w) -> wv.findNext(true))
                .setNegativeButton("مسح التظليل", (d1, w) -> wv.clearMatches()).show();
    }

    private void showBrowserMoreMenu() {
        String[] items = {
                "🎨 لوحة تحكم الأشعة (إضاءة / تباين / Invert)",
                isDesktopMode ? "📱 الرجوع لوضع الموبايل" : "💻 وضع الكمبيوتر (Desktop 1280px)",
                "📸 لقطة شاشة + بيانات المريض",
                "🔍 بحث داخل الصفحة (Find)",
                "🔎 ضبط الزووم (50% / 75% / 100% / 125%)",
                isAutoRefreshOn ? "⏹ إيقاف التحديث التلقائي" : "⏱ تحديث تلقائي كل 30 ثانية",
                "⇄ نقل الصفحة للتبويب الآخر",
                "🔄 تبديل سريع (List ↔ Viewer)",
                "🖨 طباعة الصفحة / حفظ PDF",
                "📋 نسخ رابط الصفحة الحالية",
                "📤 مشاركة الرابط الحالي",
                "🌐 فتح في متصفح خارجي",
                "🗑 مسح التبويب الحالي",
                "🧹 مسح التبويبين معاً",
                "⚡ مسح كاش المتصفح الداخلي",
                "🔐 إعادة ضبط الجلسة (تسجيل خروج)"
        };
        showGlassMenuDialog("خيارات المتصفح المتقدم", "أدوات سريعة للعرض والتحكم والطباعة", items, w -> {
            WebView wv = getActiveInternalWebView();
            String url = (wv != null && wv.getUrl() != null && !wv.getUrl().equals("about:blank")) ? wv.getUrl() : currentWebUrl;
            switch (w) {
                case 0: toggleLiveFilterPanel(); break;
                case 1: toggleDesktopMode(); break;
                case 2: captureWebViewSnapshot(); break;
                case 3: showFindInPageDialog(); break;
                case 4:
                    if (wv != null) {
                        String[] zs = {"50% (عرض كامل)", "75%", "100% (افتراضي)", "125% (مكبّر)"};
                        int[] vals = {50, 75, 100, 125};
                        showGlassMenuDialog("نسبة الزووم", "", zs, i -> { wv.getSettings().setTextZoom(vals[i]); wv.setInitialScale(vals[i]); });
                    }
                    break;
                case 5: toggleAutoRefresh(); break;
                case 6: moveCurrentUrlToOtherTab(); break;
                case 7:
                    if (wv != null && !currentWebId.isEmpty()) {
                        boolean inViewer = url.toLowerCase(Locale.US).contains("#/viewer");
                        wv.loadUrl((inViewer ? getBaseList() : getBaseViewer()) + "?patientid=" + encode(currentWebId));
                    } else Toast.makeText(this, "لا يوجد كود مريض نشط", Toast.LENGTH_SHORT).show();
                    break;
                case 8:
                    if (wv != null && Build.VERSION.SDK_INT >= 19) {
                        try {
                            android.print.PrintManager pm = (android.print.PrintManager) getSystemService(Context.PRINT_SERVICE);
                            if (pm != null) pm.print("SONIC_KEM_Page", wv.createPrintDocumentAdapter("SONIC_KEM"), null);
                        } catch (Exception e) { Toast.makeText(this, "تعذر فتح الطباعة", Toast.LENGTH_SHORT).show(); }
                    }
                    break;
                case 9: if (!url.isEmpty()) copyToClipboard(url); break;
                case 10: if (!url.isEmpty()) shareText(url); break;
                case 11: if (!url.isEmpty()) openExternalBrowser(url); break;
                case 12: clearInternalTab(activeTabIndex); break;
                case 13: clearInternalTab(1); clearInternalTab(2); break;
                case 14:
                    if (internalWebView1 != null) internalWebView1.clearCache(true);
                    if (internalWebView2 != null) internalWebView2.clearCache(true);
                    Toast.makeText(this, "تم مسح كاش المتصفح بنجاح", Toast.LENGTH_SHORT).show();
                    break;
                case 15:
                    CookieManager.getInstance().removeAllCookies(null); CookieManager.getInstance().flush();
                    updateSessionBadge(true); Toast.makeText(this, "تم مسح الجلسة — سجّل الدخول من جديد", Toast.LENGTH_LONG).show();
                    break;
            }
        });
    }

    private Button makeToolBtn(String label, String bgHex, Runnable action) {
        Button b = new Button(this);
        b.setText(label); b.setAllCaps(false); b.setTextColor(Color.WHITE); b.setTextSize(11f); b.setTypeface(null, Typeface.BOLD);
        b.setBackground(roundedBg(Color.parseColor(bgHex), 10, Color.parseColor(colBorder), 1));
        b.setPadding(dp(10), 0, dp(10), 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(36));
        lp.setMarginEnd(dp(5)); b.setLayoutParams(lp);
        b.setOnClickListener(v -> { vibrateShort(v); action.run(); });
        return b;
    }

    @SuppressLint({"SetJavaScriptEnabled", "JavascriptInterface"})
    private void setupInternalBrowserOverlay() {
        webOverlay = new LinearLayout(this); webOverlay.setOrientation(LinearLayout.VERTICAL); webOverlay.setBackground(glassBackdrop()); webOverlay.setLayoutDirection(View.LAYOUT_DIRECTION_RTL); webOverlay.setVisibility(View.GONE);

        webTopBar = new LinearLayout(this); webTopBar.setOrientation(LinearLayout.HORIZONTAL); webTopBar.setBackgroundColor(Color.parseColor(isAmoledTheme ? "#000000" : colBg)); webTopBar.setGravity(Gravity.CENTER_VERTICAL); webTopBar.setPadding(dp(8), dp(6), dp(8), dp(6));
        Button btnCloseWeb = new Button(this); btnCloseWeb.setText("رجوع"); btnCloseWeb.setAllCaps(false); btnCloseWeb.setTextColor(Color.parseColor("#F8FAFC")); btnCloseWeb.setTextSize(11.5f);
        btnCloseWeb.setBackground(roundedBg(Color.parseColor(colSurface), 10, Color.parseColor(colBorder), 1)); btnCloseWeb.setPadding(dp(10), 0, dp(10), 0);
        btnCloseWeb.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(34))); btnCloseWeb.setOnClickListener(v -> { vibrateShort(v); closeInternalBrowser(); });

        tvWebTitle = new TextView(this); tvWebTitle.setText("SONIC KEM"); tvWebTitle.setTextColor(Color.parseColor(colAccent)); tvWebTitle.setTextSize(12.5f); tvWebTitle.setTypeface(null, Typeface.BOLD);
        tvWebTitle.setGravity(Gravity.CENTER); tvWebTitle.setMaxLines(1); tvWebTitle.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f); tLp.setMargins(dp(6), 0, dp(6), 0); tvWebTitle.setLayoutParams(tLp);

        Button btnShareFromWeb = new Button(this); btnShareFromWeb.setText("مشاركة"); btnShareFromWeb.setAllCaps(false); btnShareFromWeb.setTextColor(Color.WHITE); btnShareFromWeb.setTextSize(11f); btnShareFromWeb.setTypeface(null, Typeface.BOLD);
        btnShareFromWeb.setBackground(roundedBg(Color.parseColor("#557C3AED"), 10, Color.parseColor("#88A78BFA"), 1)); btnShareFromWeb.setPadding(dp(10), 0, dp(10), 0);
        LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(34)); swLp.setMarginEnd(dp(4)); btnShareFromWeb.setLayoutParams(swLp);
        btnShareFromWeb.setOnClickListener(v -> { vibrateShort(v); WebView wv = getActiveInternalWebView(); if (wv != null) wv.evaluateJavascript(EXTRACT_ID_FOR_SHARE_JS, null); });

        Button btnMoreWeb = new Button(this); btnMoreWeb.setText("⋮"); btnMoreWeb.setTextColor(Color.parseColor(colAccent)); btnMoreWeb.setTextSize(16f); btnMoreWeb.setTypeface(null, Typeface.BOLD);
        btnMoreWeb.setBackground(roundedBg(Color.parseColor(colSurface), 10, Color.parseColor(colBorder), 1)); btnMoreWeb.setPadding(0, 0, 0, 0);
        btnMoreWeb.setLayoutParams(new LinearLayout.LayoutParams(dp(34), dp(34)));
        btnMoreWeb.setOnClickListener(v -> { vibrateShort(v); showBrowserMoreMenu(); });

        webTopBar.addView(btnCloseWeb); webTopBar.addView(tvWebTitle); webTopBar.addView(btnShareFromWeb); webTopBar.addView(btnMoreWeb);

        multiTabBar = new LinearLayout(this); multiTabBar.setOrientation(LinearLayout.HORIZONTAL); multiTabBar.setBackgroundColor(Color.parseColor(isAmoledTheme ? "#000000" : colBg)); multiTabBar.setPadding(dp(6), dp(3), dp(6), dp(4));

        tab1Wrap = new LinearLayout(this); tab1Wrap.setOrientation(LinearLayout.HORIZONTAL); tab1Wrap.setGravity(Gravity.CENTER_VERTICAL);
        tab1Wrap.setLayoutParams(new LinearLayout.LayoutParams(0, dp(34), 1f));
        btnTab1 = new TextView(this); btnTab1.setText(tab1Title); btnTab1.setTextColor(Color.WHITE); btnTab1.setTextSize(11f); btnTab1.setMaxLines(1); btnTab1.setEllipsize(TextUtils.TruncateAt.END);
        btnTab1.setGravity(Gravity.CENTER); btnTab1.setPadding(dp(6), 0, dp(2), 0);
        btnTab1.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        btnTab1.setClickable(true);
        btnTab1.setOnClickListener(v -> { vibrateShort(v); switchInternalTab(1); });
        btnTab1Close = new TextView(this); btnTab1Close.setText("✕"); btnTab1Close.setTextColor(Color.parseColor("#FCA5A5")); btnTab1Close.setTextSize(12f); btnTab1Close.setTypeface(null, Typeface.BOLD);
        btnTab1Close.setGravity(Gravity.CENTER); btnTab1Close.setPadding(dp(8), 0, dp(8), 0);
        btnTab1Close.setClickable(true);
        btnTab1Close.setOnClickListener(v -> { vibrateShort(v); clearInternalTab(1); });
        tab1Wrap.addView(btnTab1); tab1Wrap.addView(btnTab1Close);

        tab2Wrap = new LinearLayout(this); tab2Wrap.setOrientation(LinearLayout.HORIZONTAL); tab2Wrap.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams t2Lp = new LinearLayout.LayoutParams(0, dp(34), 1f); t2Lp.setMarginStart(dp(6)); tab2Wrap.setLayoutParams(t2Lp);
        btnTab2 = new TextView(this); btnTab2.setText(tab2Title); btnTab2.setTextColor(Color.WHITE); btnTab2.setTextSize(11f); btnTab2.setMaxLines(1); btnTab2.setEllipsize(TextUtils.TruncateAt.END);
        btnTab2.setGravity(Gravity.CENTER); btnTab2.setPadding(dp(6), 0, dp(2), 0);
        btnTab2.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        btnTab2.setClickable(true);
        btnTab2.setOnClickListener(v -> { vibrateShort(v); switchInternalTab(2); });
        btnTab2Close = new TextView(this); btnTab2Close.setText("✕"); btnTab2Close.setTextColor(Color.parseColor("#FCA5A5")); btnTab2Close.setTextSize(12f); btnTab2Close.setTypeface(null, Typeface.BOLD);
        btnTab2Close.setGravity(Gravity.CENTER); btnTab2Close.setPadding(dp(8), 0, dp(8), 0);
        btnTab2Close.setClickable(true);
        btnTab2Close.setOnClickListener(v -> { vibrateShort(v); clearInternalTab(2); });
        tab2Wrap.addView(btnTab2); tab2Wrap.addView(btnTab2Close);

        multiTabBar.addView(tab1Wrap); multiTabBar.addView(tab2Wrap);

        webProgressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal); webProgressBar.setMax(100);
        if (Build.VERSION.SDK_INT >= 21) webProgressBar.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.parseColor(colAccent)));
        webProgressBar.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(3))); webProgressBar.setVisibility(View.GONE);

        FrameLayout webFrame = new FrameLayout(this);
        webFrame.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        internalWebView1 = createConfiguredWebView();
        internalWebView2 = createConfiguredWebView();
        internalWebView2.setVisibility(View.GONE);
        webFrame.addView(internalWebView1);
        webFrame.addView(internalWebView2);

        FrameLayout.LayoutParams padLp = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        padLp.gravity = Gravity.END | Gravity.CENTER_VERTICAL; padLp.setMarginEnd(dp(8));
        webFrame.addView(createFloatingScrollPad(), padLp);

        FrameLayout.LayoutParams fpLp = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        fpLp.gravity = Gravity.BOTTOM; fpLp.setMargins(dp(10), 0, dp(10), dp(10));
        webFrame.addView(createLiveFilterControlPanel(), fpLp);

        webBottomScroll = new HorizontalScrollView(this); webBottomScroll.setHorizontalScrollBarEnabled(false); webBottomScroll.setBackgroundColor(Color.parseColor(isAmoledTheme ? "#000000" : colBg));
        webBottomBar = new LinearLayout(this); webBottomBar.setOrientation(LinearLayout.HORIZONTAL); webBottomBar.setPadding(dp(6), dp(6), dp(6), dp(6));

        webBottomBar.addView(makeToolBtn("‹ رجوع", colSurface, () -> { WebView wv = getActiveInternalWebView(); if (wv != null && wv.canGoBack()) wv.goBack(); }));
        webBottomBar.addView(makeToolBtn("تقدم ›", colSurface, () -> { WebView wv = getActiveInternalWebView(); if (wv != null && wv.canGoForward()) wv.goForward(); }));
        webBottomBar.addView(makeToolBtn("🎨 تحكم/فلاتر", colAccentSoft, this::toggleLiveFilterPanel));
        webBottomBar.addView(makeToolBtn("📸 لقطة", "#330F766E", this::captureWebViewSnapshot));
        webBottomBar.addView(makeToolBtn("↻ تحديث", colSurface, () -> { WebView wv = getActiveInternalWebView(); if (wv != null) { CookieManager.getInstance().flush(); wv.reload(); } }));
        webBottomBar.addView(makeToolBtn("■ إيقاف", "#3A7C2D12", () -> { WebView wv = getActiveInternalWebView(); if (wv != null) wv.stopLoading(); }));
        webBottomBar.addView(makeToolBtn("مقارنة", "#330369A1", () -> {
            if (!currentWebId.isEmpty()) {
                switchInternalTab(2);
                String u = getBaseList() + "?patientid=" + encode(currentWebId);
                tab2Url = u; tab2Id = currentWebId; tab2Title = "مقارنة " + currentWebId;
                btnTab2.setText(tab2Title); internalWebView2.loadUrl(u);
            } else Toast.makeText(this, "لا يوجد كود مريض نشط", Toast.LENGTH_SHORT).show();
        }));
        webBottomBar.addView(makeToolBtn("List اليوم", "#330F766E", () -> { WebView wv = getActiveInternalWebView(); if (wv != null) wv.loadUrl(getBaseList() + "?studydate=today"); }));
        webBottomBar.addView(makeToolBtn("مسح التبويب", "#44991B1B", () -> clearInternalTab(activeTabIndex)));
        webBottomBar.addView(makeToolBtn("Desktop", colSurface, this::toggleDesktopMode));
        webBottomBar.addView(makeToolBtn("ملء الشاشة", colSurface, this::toggleFullscreen));
        webBottomBar.addView(makeToolBtn("سطوع", colSurface, this::cycleBrightness));
        webBottomBar.addView(makeToolBtn("تدوير", colSurface, () -> {
            isLandscape = !isLandscape;
            setRequestedOrientation(isLandscape ? ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE : ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        }));
        webBottomBar.addView(makeToolBtn("نسخ الرابط", colSurface, () -> { WebView wv = getActiveInternalWebView(); if (wv != null && wv.getUrl() != null && !wv.getUrl().equals("about:blank")) copyToClipboard(wv.getUrl()); }));
        webBottomBar.addView(makeToolBtn("+ تكبير", colSurface, () -> { WebView wv = getActiveInternalWebView(); if (wv != null) wv.zoomIn(); }));
        webBottomBar.addView(makeToolBtn("− تصغير", colSurface, () -> { WebView wv = getActiveInternalWebView(); if (wv != null) wv.zoomOut(); }));

        webBottomScroll.addView(webBottomBar);

        webOverlay.addView(webTopBar, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        webOverlay.addView(multiTabBar);
        webOverlay.addView(createViewerModalityBar());
        webOverlay.addView(webProgressBar);
        webOverlay.addView(webFrame);
        webOverlay.addView(webBottomScroll, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        switchInternalTab(1);
        attachSpringToButtons(webOverlay);
        addContentView(webOverlay, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
    }

    @SuppressLint({"SetJavaScriptEnabled", "JavascriptInterface"})
    private void setupBackgroundWebView() {
        bgOverlay = new LinearLayout(this); bgOverlay.setOrientation(LinearLayout.VERTICAL); bgOverlay.setBackgroundColor(Color.parseColor(colBg)); bgOverlay.setLayoutDirection(View.LAYOUT_DIRECTION_RTL); bgOverlay.setVisibility(View.INVISIBLE);
        LinearLayout topBar = new LinearLayout(this); topBar.setOrientation(LinearLayout.HORIZONTAL); topBar.setBackgroundColor(Color.parseColor(isAmoledTheme ? "#000000" : colBg)); topBar.setGravity(Gravity.CENTER_VERTICAL); topBar.setPadding(dp(10), dp(10), dp(10), dp(10));
        Button btnHideBg = new Button(this); btnHideBg.setText("إخفاء"); btnHideBg.setAllCaps(false); btnHideBg.setTextColor(Color.parseColor("#F8FAFC")); btnHideBg.setTextSize(13f);
        btnHideBg.setBackground(roundedBg(Color.parseColor(colSurface), 10, Color.parseColor(colBorder), 1)); btnHideBg.setPadding(dp(14), 0, dp(14), 0);
        btnHideBg.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(38))); btnHideBg.setOnClickListener(v -> { vibrateShort(v); bgOverlay.setVisibility(View.INVISIBLE); });
        tvBgStatus = new TextView(this); tvBgStatus.setText("شاشة الخلفية"); tvBgStatus.setTextColor(Color.parseColor(colAccent)); tvBgStatus.setTextSize(12f); tvBgStatus.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f); statusLp.setMargins(dp(6), 0, dp(6), 0); tvBgStatus.setLayoutParams(statusLp);
        Button btnRetryBg = new Button(this); btnRetryBg.setText("استخراج الآن"); btnRetryBg.setAllCaps(false); btnRetryBg.setTextColor(Color.WHITE); btnRetryBg.setTextSize(13f); btnRetryBg.setTypeface(null, Typeface.BOLD);
        btnRetryBg.setBackground(roundedBg(Color.parseColor("#4410B981"), 10, Color.parseColor("#8834D399"), 1)); btnRetryBg.setPadding(dp(12), 0, dp(12), 0);
        btnRetryBg.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(38))); btnRetryBg.setOnClickListener(v -> { vibrateShort(v); isExtracting = true; injectBgScript(); });
        topBar.addView(btnHideBg); topBar.addView(tvBgStatus); topBar.addView(btnRetryBg);
        bgWebView = new WebView(this); bgWebView.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        bgOverlay.addView(topBar, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)); bgOverlay.addView(bgWebView);
        attachSpringToButtons(bgOverlay);
        addContentView(bgOverlay, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        CookieManager cookieManager = CookieManager.getInstance(); cookieManager.setAcceptCookie(true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) cookieManager.setAcceptThirdPartyCookies(bgWebView, true);
        WebSettings settings = bgWebView.getSettings(); settings.setJavaScriptEnabled(true); settings.setDomStorageEnabled(true); settings.setDatabaseEnabled(true);
        settings.setBuiltInZoomControls(true); settings.setDisplayZoomControls(false); settings.setUseWideViewPort(true); settings.setLoadWithOverviewMode(true); settings.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        bgWebView.addJavascriptInterface(new BgBridge(), "AndroidBgBridge"); bgWebView.setWebChromeClient(new WebChromeClient());
        bgWebView.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url); CookieManager.getInstance().flush(); updateSessionBadge(true);
                if (isExtracting) handler.postDelayed(() -> injectBgScript(), 1000);
            }
        });
    }

    private void showBackgroundOverlay() {
        bgOverlay.setVisibility(View.VISIBLE);
        if (bgWebView.getUrl() == null || bgWebView.getUrl().equals("about:blank")) bgWebView.loadUrl(getPacHost());
    }

    private void startExtractionTimer() {
        stopExtractionTimer(); extractionStartMs = System.currentTimeMillis();
        timerRunnable = new Runnable() {
            @Override public void run() {
                if (!isExtracting) return;
                long sec = (System.currentTimeMillis() - extractionStartMs) / 1000L;
                String msg = lastProgressMsg + " (" + sec + "ث)";
                if (tvProgressStatus != null) tvProgressStatus.setText(msg);
                if (tvMiniShareText != null && isSettingEnabled(SET_MINI_SHARE_BAR, true)) tvMiniShareText.setText(msg);
                handler.postDelayed(this, 1000);
            }
        };
        handler.post(timerRunnable);
    }

    private void stopExtractionTimer() { if (timerRunnable != null) { handler.removeCallbacks(timerRunnable); timerRunnable = null; } }

    private void startBackgroundExtraction() {
        vibrateShort(btnShareViewer);
        if (isExtracting) { Toast.makeText(this, "جاري الاستخراج — يمكنك إيقافه من الشريط العلوي", Toast.LENGTH_SHORT).show(); return; }
        String rawId = normalizeDigits(etPatientId.getText().toString());
        if (rawId.isEmpty()) { Toast.makeText(this, "من فضلك أدخل رقم المريض أولاً", Toast.LENGTH_SHORT).show(); etPatientId.requestFocus(); return; }
        etPatientId.setText(rawId);
        String patientId = rawId.split("[\\s,]+")[0].trim();

        if (isSettingEnabled(SET_SMART_CACHE, true)) {
            JSONObject cached = findExistingShareInHistory(patientId);
            if (cached != null) {
                String cLink = cached.optString("share_link", ""), cName = cached.optString("name", "");
                new AlertDialog.Builder(this).setTitle("الرابط موجود بالفعل في السجل")
                        .setMessage("تم استخراج رابط للمريض " + (!cName.isEmpty() ? cName : patientId) + " مسبقاً.")
                        .setPositiveButton("نسخ الرابط", (d1, w) -> copyToClipboard(cLink))
                        .setNeutralButton("واتساب", (d1, w) -> shareToWhatsApp(buildShareMessage(cName, patientId, cLink)))
                        .setNegativeButton("إعادة استخراج", (d1, w) -> beginBackgroundExtraction(patientId)).show();
                return;
            }
        }
        beginBackgroundExtraction(patientId);
    }

    private void beginBackgroundExtraction(String patientId) {
        currentPatientId = patientId; currentPatientName = "";
        try {
            currentTargetUrl = getBaseList() + "?patientid=" + URLEncoder.encode(patientId, StandardCharsets.UTF_8.name());
            isExtracting = true; btnShareViewer.setEnabled(false); btnShareViewer.setAlpha(0.6f);
            progressCard.setVisibility(View.VISIBLE);
            if (isSettingEnabled(SET_MINI_SHARE_BAR, true)) miniShareBar.setVisibility(View.VISIBLE);
            lastProgressMsg = "جاري فتح قائمة المريض " + patientId + "..."; tvBgStatus.setText(lastProgressMsg);
            startExtractionTimer();
            bgWebView.stopLoading(); bgWebView.loadUrl("about:blank");
            handler.postDelayed(() -> { if (isExtracting) bgWebView.loadUrl(currentTargetUrl); }, 150);
        } catch (Exception e) { resetExtractButton(); }
    }

    private void cancelBackgroundExtraction() {
        isExtracting = false; isBatchRunning = false; batchQueue.clear();
        stopExtractionTimer(); handler.removeCallbacksAndMessages(null);
        if (bgWebView != null) { bgWebView.evaluateJavascript("window.__sonicShareRunning = false;", null); bgWebView.stopLoading(); bgWebView.loadUrl("about:blank"); }
        bgOverlay.setVisibility(View.INVISIBLE); resetExtractButton(); Toast.makeText(this, "تم إيقاف الاستخراج", Toast.LENGTH_SHORT).show();
    }

    private void injectBgScript() {
        if (!isExtracting || bgWebView == null) return;
        bgWebView.evaluateJavascript("window.__sonicShareRunning = false; " + BG_SHARE_JS_TEMPLATE.replace("__TARGET_URL__", currentTargetUrl.replace("'", "")), null);
    }

    private void resetExtractButton() {
        isExtracting = false; stopExtractionTimer();
        if (btnShareViewer != null) { btnShareViewer.setEnabled(true); btnShareViewer.setAlpha(1f); }
        if (progressCard != null) progressCard.setVisibility(View.GONE);
        if (miniShareBar != null) miniShareBar.setVisibility(View.GONE);
    }

    private void closeInternalBrowser() {
        isCinePlaying = false; isAutoRefreshOn = false;
        if (liveFilterPanel != null) liveFilterPanel.setVisibility(View.GONE);
        handler.removeCallbacksAndMessages(null); webOverlay.setVisibility(View.GONE);
        isFullscreen = false;
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
        webTopBar.setVisibility(View.VISIBLE); multiTabBar.setVisibility(View.VISIBLE); webBottomScroll.setVisibility(View.VISIBLE);
        if (viewerModalityBar != null && isSettingEnabled(SET_MODALITY_BAR, true)) viewerModalityBar.setVisibility(View.VISIBLE);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (isLandscape) { isLandscape = false; setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT); }
        if (webProgressBar != null) webProgressBar.setVisibility(View.GONE);
    }

    private class FastJsBridge {
        @JavascriptInterface public void onPatientNameFound(String name) {
            if (name == null || name.trim().isEmpty()) return;
            final String cleanName = name.trim(), targetUrl = currentWebUrl;
            runOnUiThread(() -> {
                if (webOverlay.getVisibility() != View.VISIBLE) return;
                String display = !currentWebId.isEmpty() ? cleanName + " (ID: " + currentWebId + ")" : cleanName;
                tvWebTitle.setText(display);
                if (activeTabIndex == 1) { tab1Title = cleanName; btnTab1.setText(cleanName); }
                else { tab2Title = cleanName; btnTab2.setText(cleanName); }
                updateHistoryPatientName(targetUrl, cleanName);
            });
        }
        @JavascriptInterface public void onNoItemsFound() {
            runOnUiThread(() -> { if (webOverlay.getVisibility() == View.VISIBLE) tvWebTitle.setText("لا توجد نتائج — أعد الفحص بعد 5 دقائق"); });
        }
        @JavascriptInterface public void onShareFromInternalBrowser(String detectedId) {
            runOnUiThread(() -> {
                String pid = (detectedId != null && !detectedId.trim().isEmpty()) ? detectedId.trim() : currentWebId;
                if (pid == null || pid.isEmpty()) { Toast.makeText(MainActivity.this, "حدد فحصاً من القائمة أولاً", Toast.LENGTH_LONG).show(); return; }
                closeInternalBrowser(); switchTab(true); etPatientId.setText(pid); etPatientId.setSelection(pid.length()); startBackgroundExtraction();
            });
        }
    }

    private class BgBridge {
        @JavascriptInterface public void onStatus(String message) { runOnUiThread(() -> { if (!isExtracting) return; lastProgressMsg = message; tvBgStatus.setText(message); }); }
        @JavascriptInterface public void onPatientNameFound(String name) {
            runOnUiThread(() -> {
                if (!isExtracting || name == null || name.trim().isEmpty()) return;
                currentPatientName = name.trim();
                prefs.edit().putString(KEY_LAST_NAME, currentPatientName).putString(KEY_LAST_ID, currentPatientId).apply();
                lastProgressMsg = "جاري استخراج رابط: " + currentPatientName; tvBgStatus.setText("المريض: " + currentPatientName);
            });
        }
        @JavascriptInterface public void onLoginRequired() {
            runOnUiThread(() -> {
                if (!isExtracting) return;
                tvBgStatus.setText("سجّل الدخول ثم سيكمل التطبيق تلقائياً"); bgOverlay.setVisibility(View.VISIBLE);
                Toast.makeText(MainActivity.this, "يرجى تسجيل الدخول الآن، وسيكمل التطبيق تلقائياً", Toast.LENGTH_LONG).show();
            });
        }
        @JavascriptInterface public void onLoginSuccess() { runOnUiThread(() -> { bgOverlay.setVisibility(View.INVISIBLE); updateSessionBadge(true); if (isExtracting) lastProgressMsg = "تم تسجيل الدخول..."; }); }
        @JavascriptInterface public void onShareUrlFound(String url) {
            runOnUiThread(() -> {
                if (!isExtracting) return; resetExtractButton(); bgOverlay.setVisibility(View.INVISIBLE);
                prefs.edit().putString(KEY_LAST_LINK, url).putString(KEY_LAST_NAME, currentPatientName).putString(KEY_LAST_ID, currentPatientId).apply();
                saveToHistory("ID: " + currentPatientId, "Share", getBaseViewer() + "?patientid=" + encode(currentPatientId), currentPatientId, currentPatientName, url);
                refreshLastLink(); copyToClipboard(url); notifyExtractionComplete(); CookieManager.getInstance().flush();
                SonicWidgetProvider.refreshAllWidgets(MainActivity.this);
                if (isBatchRunning && !batchQueue.isEmpty()) handler.postDelayed(MainActivity.this::runNextInBatch, 1200);
            });
        }
        @JavascriptInterface public void onError(String message) {
            runOnUiThread(() -> {
                if (!isExtracting) return; resetExtractButton(); tvBgStatus.setText(message);
                Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();
                if (isBatchRunning && !batchQueue.isEmpty()) handler.postDelayed(MainActivity.this::runNextInBatch, 1200);
            });
        }
    }

    // ==================== SEARCH PAGE ====================

    private void buildSearchPage(FrameLayout parent) {
        searchScroll = new ScrollView(this); searchScroll.setFillViewport(true);
        searchScroll.setLayoutParams(new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL); col.setPadding(dp(16), dp(12), dp(16), dp(24));

        LinearLayout idCard = new LinearLayout(this); idCard.setOrientation(LinearLayout.VERTICAL);
        idCard.setBackground(roundedBg(Color.parseColor(colCard), 18, Color.parseColor(colBorder), 1)); idCard.setPadding(dp(14), dp(14), dp(14), dp(14));
        idCard.addView(makeLabel("كود المريض (Patient ID)"));

        LinearLayout idRow = new LinearLayout(this); idRow.setOrientation(LinearLayout.HORIZONTAL); idRow.setGravity(Gravity.CENTER_VERTICAL);
        etPatientId = makeInput("مثال: 22114 أو أكثر بمسافة", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        etPatientId.setGravity(Gravity.CENTER); etPatientId.setImeOptions(EditorInfo.IME_ACTION_GO);
        etPatientId.setLayoutParams(new LinearLayout.LayoutParams(0, dp(46), 1f));
        etPatientId.setOnEditorActionListener((v, a, e) -> { if (a == EditorInfo.IME_ACTION_GO || a == EditorInfo.IME_ACTION_DONE || (e != null && e.getKeyCode() == KeyEvent.KEYCODE_ENTER && e.getAction() == KeyEvent.ACTION_DOWN)) { openViewer(); return true; } return false; });
        etPatientId.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!isSettingEnabled(SET_ID_VALIDATION, true) || tvIdValidation == null) return;
                String t = s != null ? s.toString().trim() : "";
                if (!t.isEmpty() && t.length() < 4) { tvIdValidation.setText("تنبيه: الكود أقل من 4 أرقام — تأكد من الرقم"); tvIdValidation.setVisibility(View.VISIBLE); }
                else if (t.contains(" ")) { tvIdValidation.setText("تنبيه: توجد مسافة داخل الكود"); tvIdValidation.setVisibility(View.VISIBLE); }
                else tvIdValidation.setVisibility(View.GONE);
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        android.widget.ImageButton btnGalId = new android.widget.ImageButton(this);
        btnGalId.setImageResource(R.drawable.ic_gallery);
        btnGalId.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        btnGalId.setBackground(roundedBg(Color.parseColor("#1E222A"), 11, Color.parseColor("#2EFFFFFF"), 1));
        btnGalId.setPadding(dp(11), dp(11), dp(11), dp(11));
        LinearLayout.LayoutParams galLp = new LinearLayout.LayoutParams(dp(44), dp(46)); galLp.setMarginStart(dp(4)); btnGalId.setLayoutParams(galLp);
        btnGalId.setOnClickListener(v -> launchGalleryOcr());

        android.widget.ImageButton btnCamId = new android.widget.ImageButton(this);
        btnCamId.setImageResource(R.drawable.ic_camera);
        btnCamId.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        btnCamId.setBackground(roundedBg(Color.parseColor("#1E222A"), 11, Color.parseColor("#2EFFFFFF"), 1));
        btnCamId.setPadding(dp(11), dp(11), dp(11), dp(11));
        LinearLayout.LayoutParams camLp = new LinearLayout.LayoutParams(dp(44), dp(46)); camLp.setMarginStart(dp(4)); btnCamId.setLayoutParams(camLp);
        btnCamId.setOnClickListener(v -> launchCameraOcr());

        Button btnClearId = makeIconBtn("✕", () -> { etPatientId.setText(""); etPatientId.requestFocus(); });
        Button btnPaste = new Button(this); btnPaste.setText("لصق"); btnPaste.setAllCaps(false); btnPaste.setTextColor(Color.parseColor("#F8FAFC")); btnPaste.setTextSize(12f); btnPaste.setTypeface(null, Typeface.BOLD);
        btnPaste.setBackground(roundedBg(Color.parseColor("#1E222A"), 11, Color.parseColor("#2EFFFFFF"), 1));
        LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(dp(46), dp(46)); pLp.setMarginStart(dp(4)); btnPaste.setLayoutParams(pLp);
        btnPaste.setOnClickListener(v -> pasteFromClipboard(true));

        idRow.addView(etPatientId); idRow.addView(btnGalId); idRow.addView(btnCamId); idRow.addView(btnClearId); idRow.addView(btnPaste); idCard.addView(idRow);

        tvIdValidation = new TextView(this); tvIdValidation.setTextColor(Color.parseColor("#FDE68A")); tvIdValidation.setTextSize(10.5f); tvIdValidation.setPadding(0, dp(3), 0, 0); tvIdValidation.setVisibility(View.GONE);
        idCard.addView(tvIdValidation);

        LinearLayout nameRow = new LinearLayout(this); nameRow.setOrientation(LinearLayout.HORIZONTAL); nameRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams nrLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); nrLp.topMargin = dp(8); nameRow.setLayoutParams(nrLp);
        etPatientName = makeInput("الاسم (عربي أو إنجليزي — مثال: احمد حسن)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        etPatientName.setImeOptions(EditorInfo.IME_ACTION_SEARCH); etPatientName.setLayoutParams(new LinearLayout.LayoutParams(0, dp(46), 1f));
        etPatientName.setOnEditorActionListener((v, a, e) -> { if (a == EditorInfo.IME_ACTION_SEARCH || a == EditorInfo.IME_ACTION_DONE || (e != null && e.getKeyCode() == KeyEvent.KEYCODE_ENTER && e.getAction() == KeyEvent.ACTION_DOWN)) { openListWithFilters(); return true; } return false; });
        Button btnClearName = makeIconBtn("✕", () -> { etPatientName.setText(""); etPatientName.requestFocus(); });
        nameRow.addView(etPatientName); nameRow.addView(btnClearName); idCard.addView(nameRow);

        lastOpenedChip = new LinearLayout(this); lastOpenedChip.setOrientation(LinearLayout.HORIZONTAL); lastOpenedChip.setGravity(Gravity.CENTER_VERTICAL);
        lastOpenedChip.setBackground(roundedBg(Color.parseColor("#14161B"), 10, Color.parseColor("#28FFFFFF"), 1)); lastOpenedChip.setPadding(dp(10), dp(6), dp(10), dp(6));
        LinearLayout.LayoutParams loLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); loLp.topMargin = dp(8); lastOpenedChip.setLayoutParams(loLp);
        lastOpenedChip.setVisibility(View.GONE);
        tvLastOpened = new TextView(this); tvLastOpened.setTextColor(Color.parseColor(colAccent)); tvLastOpened.setTextSize(11.5f); tvLastOpened.setMaxLines(1); tvLastOpened.setEllipsize(TextUtils.TruncateAt.END);
        tvLastOpened.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView tvBackLbl = new TextView(this); tvBackLbl.setText("رجوع ↩"); tvBackLbl.setTextColor(Color.parseColor("#93C5FD")); tvBackLbl.setTextSize(11f); tvBackLbl.setTypeface(null, Typeface.BOLD);
        lastOpenedChip.addView(tvLastOpened); lastOpenedChip.addView(tvBackLbl);
        lastOpenedChip.setOnClickListener(v -> {
            String u = prefs.getString(KEY_LAST_OPENED_URL, ""), t = prefs.getString(KEY_LAST_OPENED_TITLE, "آخر فحص");
            if (!u.isEmpty()) launchUrl(u, t, "Viewer", "", "", "", "");
        });
        idCard.addView(lastOpenedChip);

        LinearLayout mainBtns = new LinearLayout(this); mainBtns.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams mbLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); mbLp.topMargin = dp(12); mainBtns.setLayoutParams(mbLp);
        Button btnOpenViewer = new Button(this); btnOpenViewer.setText("فتح الفحص (Viewer)"); btnOpenViewer.setAllCaps(false); btnOpenViewer.setTextColor(Color.parseColor("#09090D")); btnOpenViewer.setTextSize(13f); btnOpenViewer.setTypeface(null, Typeface.BOLD);
        btnOpenViewer.setBackground(roundedBg(Color.parseColor("#F1F5F9"), 12, Color.parseColor("#FFFFFFFF"), 1)); btnOpenViewer.setLayoutParams(new LinearLayout.LayoutParams(0, dp(44), 1f)); btnOpenViewer.setOnClickListener(v -> openViewer());
        Button btnOpenList = new Button(this); btnOpenList.setText("فتح القائمة (List)"); btnOpenList.setAllCaps(false); btnOpenList.setTextColor(Color.parseColor("#F1F5F9")); btnOpenList.setTextSize(13f); btnOpenList.setTypeface(null, Typeface.BOLD);
        btnOpenList.setBackground(roundedBg(Color.parseColor("#24FFFFFF"), 12, Color.parseColor("#38FFFFFF"), 1));
        LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(0, dp(44), 1f); lLp.setMarginStart(dp(8)); btnOpenList.setLayoutParams(lLp); btnOpenList.setOnClickListener(v -> openListWithFilters());
        mainBtns.addView(btnOpenViewer); mainBtns.addView(btnOpenList); idCard.addView(mainBtns);

        btnShareViewer = new Button(this); btnShareViewer.setText("استخراج رابط Share تلقائياً (في الخلفية)"); btnShareViewer.setAllCaps(false); btnShareViewer.setTextColor(Color.parseColor("#E2E8F0")); btnShareViewer.setTextSize(13f); btnShareViewer.setTypeface(null, Typeface.BOLD);
        btnShareViewer.setBackground(roundedBg(Color.parseColor("#18FFFFFF"), 12, Color.parseColor("#30FFFFFF"), 1));
        LinearLayout.LayoutParams shLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(44)); shLp.topMargin = dp(10); btnShareViewer.setLayoutParams(shLp);
        btnShareViewer.setOnClickListener(v -> startBackgroundExtraction()); idCard.addView(btnShareViewer);

        progressCard = new LinearLayout(this); progressCard.setOrientation(LinearLayout.VERTICAL); progressCard.setBackground(roundedBg(Color.parseColor("#16FFFFFF"), 14, Color.parseColor("#28FFFFFF"), 1)); progressCard.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams progLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); progLp.topMargin = dp(10); progressCard.setLayoutParams(progLp); progressCard.setVisibility(View.GONE);
        LinearLayout progRow = new LinearLayout(this); progRow.setOrientation(LinearLayout.HORIZONTAL); progRow.setGravity(Gravity.CENTER_VERTICAL);
        ProgressBar pb = new ProgressBar(this); LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(dp(22), dp(22)); pbLp.setMarginEnd(dp(10)); pb.setLayoutParams(pbLp);
        tvProgressStatus = new TextView(this); tvProgressStatus.setText("جاري الاستخراج..."); tvProgressStatus.setTextColor(Color.parseColor(colAccent)); tvProgressStatus.setTextSize(12.5f); tvProgressStatus.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        progRow.addView(pb); progRow.addView(tvProgressStatus); progressCard.addView(progRow);
        Button btnCancelShare = new Button(this); btnCancelShare.setText("إيقاف / تغيير الكود"); btnCancelShare.setAllCaps(false); btnCancelShare.setTextColor(Color.parseColor("#FCA5A5")); btnCancelShare.setTextSize(12.5f); btnCancelShare.setTypeface(null, Typeface.BOLD);
        btnCancelShare.setBackground(roundedBg(Color.parseColor("#33DC2626"), 10, Color.parseColor("#55DC2626"), 1)); LinearLayout.LayoutParams cancelLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(36)); cancelLp.topMargin = dp(8); btnCancelShare.setLayoutParams(cancelLp); btnCancelShare.setOnClickListener(v -> cancelBackgroundExtraction());
        progressCard.addView(btnCancelShare); idCard.addView(progressCard); col.addView(idCard);

        lastLinkCard = new LinearLayout(this); lastLinkCard.setOrientation(LinearLayout.VERTICAL); lastLinkCard.setBackground(roundedBg(Color.parseColor("#E60E1216"), 18, Color.parseColor("#4410B981"), 1)); lastLinkCard.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout.LayoutParams resLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); resLp.topMargin = dp(12); lastLinkCard.setLayoutParams(resLp); lastLinkCard.setVisibility(View.GONE);
        TextView tvResTitle = new TextView(this); tvResTitle.setText("آخر رابط Viewer جاهز"); tvResTitle.setTextColor(Color.parseColor("#6EE7B7")); tvResTitle.setTextSize(12f); tvResTitle.setTypeface(null, Typeface.BOLD); lastLinkCard.addView(tvResTitle);
        tvPatientInfo = new TextView(this); tvPatientInfo.setTextColor(Color.parseColor("#F8FAFC")); tvPatientInfo.setTextSize(14f); tvPatientInfo.setTypeface(null, Typeface.BOLD); tvPatientInfo.setPadding(0, dp(4), 0, dp(2)); lastLinkCard.addView(tvPatientInfo);
        tvLastLink = new TextView(this); tvLastLink.setTextColor(Color.parseColor("#94A3B8")); tvLastLink.setTextSize(11.5f); tvLastLink.setTextDirection(View.TEXT_DIRECTION_LTR); tvLastLink.setMaxLines(2); tvLastLink.setEllipsize(TextUtils.TruncateAt.END); tvLastLink.setPadding(0, dp(2), 0, dp(10)); lastLinkCard.addView(tvLastLink);
        LinearLayout resBtns = new LinearLayout(this); resBtns.setOrientation(LinearLayout.HORIZONTAL);
        Button btnCopyLast = makeQuickBtn("نسخ", "#1E242B", () -> { String l = prefs.getString(KEY_LAST_LINK, ""); if (!l.isEmpty()) copyToClipboard(l); });
        Button btnWaLast = makeQuickBtn("واتساب", "#123026", () -> { String l = prefs.getString(KEY_LAST_LINK, ""); if (!l.isEmpty()) shareToWhatsApp(buildShareMessage(prefs.getString(KEY_LAST_NAME, ""), prefs.getString(KEY_LAST_ID, ""), l)); });
        Button btnBothLast = makeQuickBtn("الرابط+ID", "#1E242B", () -> { String l = prefs.getString(KEY_LAST_LINK, ""), id = prefs.getString(KEY_LAST_ID, ""); if (!l.isEmpty()) copyToClipboard("ID: " + id + "\n" + l); });
        Button btnQrLast = new Button(this); btnQrLast.setText("QR"); btnQrLast.setAllCaps(false); btnQrLast.setTextColor(Color.parseColor("#F8FAFC")); btnQrLast.setTextSize(12f); btnQrLast.setTypeface(null, Typeface.BOLD);
        btnQrLast.setBackground(roundedBg(Color.parseColor("#24FFFFFF"), 10, Color.parseColor("#38FFFFFF"), 1)); LinearLayout.LayoutParams qrLp = new LinearLayout.LayoutParams(dp(46), dp(40)); qrLp.setMarginStart(dp(5)); btnQrLast.setLayoutParams(qrLp);
        btnQrLast.setOnClickListener(v -> { String l = prefs.getString(KEY_LAST_LINK, ""); if (!l.isEmpty()) showQrDialog(l, prefs.getString(KEY_LAST_NAME, ""), prefs.getString(KEY_LAST_ID, "")); });
        ((LinearLayout.LayoutParams) btnWaLast.getLayoutParams()).setMarginStart(dp(5));
        ((LinearLayout.LayoutParams) btnBothLast.getLayoutParams()).setMarginStart(dp(5));
        resBtns.addView(btnCopyLast); resBtns.addView(btnWaLast); resBtns.addView(btnBothLast); resBtns.addView(btnQrLast); lastLinkCard.addView(resBtns); col.addView(lastLinkCard);

        LinearLayout quickCard = new LinearLayout(this); quickCard.setOrientation(LinearLayout.VERTICAL); quickCard.setBackground(roundedBg(Color.parseColor(colCard), 18, Color.parseColor(colBorder), 1)); quickCard.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout.LayoutParams qcLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); qcLp.topMargin = dp(12); quickCard.setLayoutParams(qcLp);
        LinearLayout qHead = new LinearLayout(this); qHead.setOrientation(LinearLayout.HORIZONTAL); qHead.setGravity(Gravity.CENTER_VERTICAL);
        TextView qLbl = makeLabel("اختصارات فورية"); qLbl.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Button bPrevDay = makeMiniArrowBtn("‹ أمس", () -> jumpDay(-1));
        Button bNextDay = makeMiniArrowBtn("التالي ›", () -> jumpDay(1));
        ((LinearLayout.LayoutParams) bNextDay.getLayoutParams()).setMarginStart(dp(4));
        qHead.addView(qLbl); qHead.addView(bPrevDay); qHead.addView(bNextDay); quickCard.addView(qHead);

        LinearLayout quickRow1 = new LinearLayout(this); quickRow1.setOrientation(LinearLayout.HORIZONTAL);
        quickRow1.addView(makeQuickBtn("فحوصات اليوم", "#1E222A", () -> launchUrl(getBaseList() + "?studydate=today", "فحوصات اليوم", "List", "", "", "", "")));
        Button btnCtToday = makeQuickBtn("CT اليوم", "#1E222A", () -> launchUrl(getBaseList() + "?studydate=today&modality=ct", "فحوصات CT اليوم", "List", "", "", "", ""));
        ((LinearLayout.LayoutParams) btnCtToday.getLayoutParams()).setMarginStart(dp(6)); quickRow1.addView(btnCtToday);
        Button btnMrToday = makeQuickBtn("MR اليوم", "#1E222A", () -> launchUrl(getBaseList() + "?studydate=today&modality=mr", "فحوصات MR اليوم", "List", "", "", "", ""));
        ((LinearLayout.LayoutParams) btnMrToday.getLayoutParams()).setMarginStart(dp(6)); quickRow1.addView(btnMrToday); quickCard.addView(quickRow1);
        LinearLayout quickRow2 = new LinearLayout(this); quickRow2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams qr2Lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); qr2Lp.topMargin = dp(8); quickRow2.setLayoutParams(qr2Lp);
        quickRow2.addView(makeQuickBtn("DX اليوم", "#1E222A", () -> launchUrl(getBaseList() + "?studydate=today&modality=dx", "فحوصات DX اليوم", "List", "", "", "", "")));
        Button btnCrToday = makeQuickBtn("CR اليوم", "#1E222A", () -> launchUrl(getBaseList() + "?studydate=today&modality=cr", "فحوصات CR اليوم", "List", "", "", "", ""));
        ((LinearLayout.LayoutParams) btnCrToday.getLayoutParams()).setMarginStart(dp(6)); quickRow2.addView(btnCrToday); quickCard.addView(quickRow2); col.addView(quickCard);

        LinearLayout filterCard = new LinearLayout(this); filterCard.setOrientation(LinearLayout.VERTICAL); filterCard.setBackground(roundedBg(Color.parseColor(colCard), 18, Color.parseColor(colBorder), 1)); filterCard.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams fcLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); fcLp.topMargin = dp(12); filterCard.setLayoutParams(fcLp);
        LinearLayout filterHeader = new LinearLayout(this); filterHeader.setOrientation(LinearLayout.HORIZONTAL); filterHeader.setGravity(Gravity.CENTER_VERTICAL);
        btnToggleFiltersCard = new TextView(this);
        boolean startHidden = isSettingEnabled(SET_HIDE_FILTERS, true);
        btnToggleFiltersCard.setText(startHidden ? "▸ فلاتر البحث المتقدم (اضغط للفتح)" : "▾ فلاتر البحث المتقدم");
        btnToggleFiltersCard.setTextColor(Color.parseColor(colAccent)); btnToggleFiltersCard.setTextSize(13.5f); btnToggleFiltersCard.setTypeface(null, Typeface.BOLD);
        btnToggleFiltersCard.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView btnResetFilters = new TextView(this); btnResetFilters.setText("تصفير"); btnResetFilters.setTextColor(Color.parseColor("#94A3B8")); btnResetFilters.setTextSize(11.5f); btnResetFilters.setTypeface(null, Typeface.BOLD);
        btnResetFilters.setBackground(roundedBg(Color.parseColor("#1E293B"), 8, Color.parseColor("#334155"), 1)); btnResetFilters.setPadding(dp(10), dp(4), dp(10), dp(4)); btnResetFilters.setOnClickListener(v -> resetAllFilters());
        filterHeader.addView(btnToggleFiltersCard); filterHeader.addView(btnResetFilters); filterCard.addView(filterHeader);

        advancedFiltersBody = new LinearLayout(this); advancedFiltersBody.setOrientation(LinearLayout.VERTICAL);
        advancedFiltersBody.setVisibility(startHidden ? View.GONE : View.VISIBLE); advancedFiltersBody.setPadding(0, dp(10), 0, 0);
        btnToggleFiltersCard.setOnClickListener(v -> {
            boolean show = advancedFiltersBody.getVisibility() != View.VISIBLE;
            advancedFiltersBody.setVisibility(show ? View.VISIBLE : View.GONE);
            btnToggleFiltersCard.setText(show ? "▾ فلاتر البحث المتقدم" : "▸ فلاتر البحث المتقدم (اضغط للفتح)");
        });

        LinearLayout row1 = new LinearLayout(this); row1.setOrientation(LinearLayout.HORIZONTAL);
        etAccession = makeInput("Accession No.", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS); etAccession.setLayoutParams(new LinearLayout.LayoutParams(0, dp(44), 1f));
        etBodyPart = makeInput("العضو (Chest, Knee)", InputType.TYPE_CLASS_TEXT); LinearLayout.LayoutParams bpLp = new LinearLayout.LayoutParams(0, dp(44), 1f); bpLp.setMarginStart(dp(8)); etBodyPart.setLayoutParams(bpLp);
        row1.addView(etAccession); row1.addView(etBodyPart); advancedFiltersBody.addView(row1);
        etStudyDesc = makeInput("وصف الفحص (Brain, Chest, Spine...)", InputType.TYPE_CLASS_TEXT); LinearLayout.LayoutParams descLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(44)); descLp.topMargin = dp(8); etStudyDesc.setLayoutParams(descLp); advancedFiltersBody.addView(etStudyDesc);
        TextView lblSex = makeLabel("النوع (Patient Sex)"); lblSex.setPadding(0, dp(10), 0, dp(6)); advancedFiltersBody.addView(lblSex);
        LinearLayout sexRow = new LinearLayout(this); sexRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < SEX_OPTIONS.length; i++) {
            final String label = SEX_OPTIONS[i][0], val = SEX_OPTIONS[i][1]; TextView chip = makeGridChip(label); chip.setTag(val);
            if (i > 0) ((LinearLayout.LayoutParams) chip.getLayoutParams()).setMarginStart(dp(6));
            chip.setOnClickListener(v -> { selectedSex = val; refreshChipStyles(); }); sexChips.add(chip); sexRow.addView(chip);
        }
        advancedFiltersBody.addView(sexRow);
        TextView lblDate = makeLabel("التاريخ (Study Date)"); lblDate.setPadding(0, dp(12), 0, dp(6)); advancedFiltersBody.addView(lblDate);
        HorizontalScrollView dateScroll = new HorizontalScrollView(this); dateScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout dateRow = new LinearLayout(this); dateRow.setOrientation(LinearLayout.HORIZONTAL);
        for (String[] opt : DATE_OPTIONS) {
            final String label = opt[0], val = opt[1]; TextView chip = makeChip(label); chip.setTag(val);
            chip.setOnClickListener(v -> { selectedDate = val; dateRangeRow.setVisibility("range".equals(val) ? View.VISIBLE : View.GONE); refreshChipStyles(); });
            dateChips.add(chip); dateRow.addView(chip);
        }
        dateScroll.addView(dateRow); advancedFiltersBody.addView(dateScroll);
        dateRangeRow = new LinearLayout(this); dateRangeRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams drLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); drLp.topMargin = dp(8); dateRangeRow.setLayoutParams(drLp); dateRangeRow.setVisibility(View.GONE);
        btnDateFrom = new Button(this); btnDateFrom.setText("من تاريخ"); btnDateFrom.setAllCaps(false); btnDateFrom.setTextColor(Color.parseColor("#CBD5E1")); btnDateFrom.setTextSize(12.5f);
        btnDateFrom.setBackground(roundedBg(Color.parseColor(colBg), 10, Color.parseColor("#334155"), 1)); btnDateFrom.setLayoutParams(new LinearLayout.LayoutParams(0, dp(42), 1f)); btnDateFrom.setOnClickListener(v -> pickDate(true));
        btnDateTo = new Button(this); btnDateTo.setText("إلى تاريخ"); btnDateTo.setAllCaps(false); btnDateTo.setTextColor(Color.parseColor("#CBD5E1")); btnDateTo.setTextSize(12.5f);
        btnDateTo.setBackground(roundedBg(Color.parseColor(colBg), 10, Color.parseColor("#334155"), 1)); LinearLayout.LayoutParams dtLp = new LinearLayout.LayoutParams(0, dp(42), 1f); dtLp.setMarginStart(dp(8)); btnDateTo.setLayoutParams(dtLp); btnDateTo.setOnClickListener(v -> pickDate(false));
        dateRangeRow.addView(btnDateFrom); dateRangeRow.addView(btnDateTo); advancedFiltersBody.addView(dateRangeRow);
        TextView lblMod = makeLabel("نوع الجهاز (Modality)"); lblMod.setPadding(0, dp(12), 0, dp(6)); advancedFiltersBody.addView(lblMod);
        advancedFiltersBody.addView(makeModalityRow(MODALITY_ROW1, 0)); advancedFiltersBody.addView(makeModalityRow(MODALITY_ROW2, 6));
        btnToggleExtra = new TextView(this); btnToggleExtra.setText("+ خيارات إضافية (Study ID، الميلاد، ملاحظات)"); btnToggleExtra.setTextColor(Color.parseColor(colAccent)); btnToggleExtra.setTextSize(12f); btnToggleExtra.setTypeface(null, Typeface.BOLD); btnToggleExtra.setPadding(0, dp(12), 0, dp(4));
        btnToggleExtra.setOnClickListener(v -> { boolean show = extraFiltersBox.getVisibility() != View.VISIBLE; extraFiltersBox.setVisibility(show ? View.VISIBLE : View.GONE); btnToggleExtra.setText(show ? "− إخفاء الخيارات الإضافية" : "+ خيارات إضافية (Study ID، الميلاد، ملاحظات)"); });
        advancedFiltersBody.addView(btnToggleExtra);
        extraFiltersBox = new LinearLayout(this); extraFiltersBox.setOrientation(LinearLayout.VERTICAL); extraFiltersBox.setVisibility(View.GONE);
        LinearLayout.LayoutParams efLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); efLp.topMargin = dp(8); extraFiltersBox.setLayoutParams(efLp);
        LinearLayout extraRow1 = new LinearLayout(this); extraRow1.setOrientation(LinearLayout.HORIZONTAL);
        etStudyId = makeInput("Study ID", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS); etStudyId.setLayoutParams(new LinearLayout.LayoutParams(0, dp(44), 1f));
        etBirthDate = makeInput("الميلاد (1990/04/01)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS); LinearLayout.LayoutParams bdLp = new LinearLayout.LayoutParams(0, dp(44), 1f); bdLp.setMarginStart(dp(8)); etBirthDate.setLayoutParams(bdLp);
        extraRow1.addView(etStudyId); extraRow1.addView(etBirthDate); extraFiltersBox.addView(extraRow1);
        etComments = makeInput("ملاحظات المريض", InputType.TYPE_CLASS_TEXT); LinearLayout.LayoutParams cmLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(44)); cmLp.topMargin = dp(8); etComments.setLayoutParams(cmLp); extraFiltersBox.addView(etComments);
        advancedFiltersBody.addView(extraFiltersBox); filterCard.addView(advancedFiltersBody); col.addView(filterCard);
        refreshChipStyles(); searchScroll.addView(col); parent.addView(searchScroll);
    }

    private void jumpDay(int delta) {
        quickJumpCal.add(Calendar.DAY_OF_MONTH, delta);
        String dStr = new SimpleDateFormat("yyyy/MM/dd", Locale.US).format(quickJumpCal.getTime());
        launchUrl(getBaseList() + "?studydate=" + dStr + "-" + dStr, "فحوصات " + dStr, "List", "", "", "", "");
    }

    private Button makeMiniArrowBtn(String text, Runnable r) {
        Button b = new Button(this); b.setText(text); b.setAllCaps(false); b.setTextColor(Color.parseColor("#CBD5E1")); b.setTextSize(10.5f);
        b.setBackground(roundedBg(Color.parseColor("#1E293B"), 8, Color.parseColor("#334155"), 1));
        b.setPadding(dp(8), 0, dp(8), 0);
        b.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(28)));
        b.setOnClickListener(v -> r.run()); return b;
    }

    private Button makeIconBtn(String icon, Runnable r) {
        Button b = new Button(this); b.setText(icon); b.setTextColor(Color.parseColor("#CBD5E1")); b.setTextSize(13f);
        b.setBackground(roundedBg(Color.parseColor("#1E293B"), 10, Color.parseColor("#334155"), 1)); b.setPadding(0, 0, 0, 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(35), dp(46)); lp.setMarginStart(dp(4)); b.setLayoutParams(lp);
        b.setOnClickListener(v -> { vibrateShort(v); r.run(); }); return b;
    }

    private LinearLayout makeModalityRow(String[] mods, int topMarginDp) {
        LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
        if (topMarginDp > 0) { LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); lp.topMargin = dp(topMarginDp); row.setLayoutParams(lp); }
        for (int i = 0; i < mods.length; i++) {
            final String mLower = mods[i].toLowerCase(Locale.US); TextView chip = makeGridChip(mods[i]); chip.setTag(mLower);
            if (i > 0) ((LinearLayout.LayoutParams) chip.getLayoutParams()).setMarginStart(dp(6));
            chip.setOnClickListener(v -> { if (selectedModalities.contains(mLower)) selectedModalities.remove(mLower); else selectedModalities.add(mLower); refreshChipStyles(); });
            modalityChips.add(chip); row.addView(chip);
        }
        return row;
    }

    private void pickDate(boolean isFrom) {
        Calendar cal = Calendar.getInstance();
        new DatePickerDialog(this, (view, y, m, day) -> {
            String formatted = String.format(Locale.US, "%04d/%02d/%02d", y, m + 1, day);
            if (isFrom) { customDateFrom = formatted; btnDateFrom.setText("من: " + formatted); btnDateFrom.setTextColor(Color.parseColor(colAccent)); }
            else { customDateTo = formatted; btnDateTo.setText("إلى: " + formatted); btnDateTo.setTextColor(Color.parseColor(colAccent)); }
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    // ==================== HISTORY PAGE ====================

    private void buildHistoryPage(FrameLayout parent) {
        historyPage = new LinearLayout(this); historyPage.setOrientation(LinearLayout.VERTICAL); historyPage.setPadding(dp(14), dp(12), dp(14), dp(10));
        historyPage.setLayoutParams(new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)); historyPage.setVisibility(View.GONE);
        LinearLayout topRow = new LinearLayout(this); topRow.setOrientation(LinearLayout.HORIZONTAL); topRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams topLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); topLp.bottomMargin = dp(8); topRow.setLayoutParams(topLp);
        etHistorySearch = new EditText(this); etHistorySearch.setHint("بحث في السجل بالاسم أو الكود..."); etHistorySearch.setTextColor(Color.parseColor("#F8FAFC")); etHistorySearch.setHintTextColor(Color.parseColor("#64748B"));
        etHistorySearch.setTextSize(13f); etHistorySearch.setSingleLine(true); etHistorySearch.setBackground(roundedBg(Color.parseColor(colCard), 12, Color.parseColor("#334155"), 1));
        etHistorySearch.setPadding(dp(12), 0, dp(12), 0); etHistorySearch.setLayoutParams(new LinearLayout.LayoutParams(0, dp(42), 1f));
        etHistorySearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { loadHistory(s != null ? s.toString() : ""); }
            @Override public void afterTextChanged(Editable s) {}
        });
        Button btnClearHist = new Button(this); btnClearHist.setText("مسح الكل"); btnClearHist.setAllCaps(false); btnClearHist.setTextColor(Color.parseColor("#FCA5A5")); btnClearHist.setTextSize(12f); btnClearHist.setTypeface(null, Typeface.BOLD);
        btnClearHist.setBackground(roundedBg(Color.parseColor("#450A0A"), 10, Color.parseColor("#991B1B"), 1)); btnClearHist.setPadding(dp(10), 0, dp(10), 0);
        LinearLayout.LayoutParams clrLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(42)); clrLp.setMarginStart(dp(6)); btnClearHist.setLayoutParams(clrLp); btnClearHist.setOnClickListener(v -> confirmClearHistory());
        topRow.addView(etHistorySearch); topRow.addView(btnClearHist); historyPage.addView(topRow);

        LinearLayout histFilterRow = new LinearLayout(this); histFilterRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams hfLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); hfLp.bottomMargin = dp(8); histFilterRow.setLayoutParams(hfLp);
        chipHistAll = makeHistChip("الكل", "ALL"); chipHistShare = makeHistChip("Share", "SHARE");
        chipHistCT = makeHistChip("CT", "CT"); chipHistMR = makeHistChip("MR", "MR"); chipHistCR = makeHistChip("CR/DX", "CR");
        histFilterRow.addView(chipHistAll); histFilterRow.addView(chipHistShare); histFilterRow.addView(chipHistCT); histFilterRow.addView(chipHistMR); histFilterRow.addView(chipHistCR);
        historyPage.addView(histFilterRow); refreshHistoryFilterStyles();

        ScrollView histScroll = new ScrollView(this); histScroll.setFillViewport(true); histScroll.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        historyListLayout = new LinearLayout(this); historyListLayout.setOrientation(LinearLayout.VERTICAL); histScroll.addView(historyListLayout); historyPage.addView(histScroll); parent.addView(historyPage);
    }

    private TextView makeHistChip(String label, String mode) {
        TextView tv = makeGridChip(label); tv.setTextSize(11.5f); tv.setPadding(dp(4), dp(7), dp(4), dp(7));
        if (!"ALL".equals(mode)) ((LinearLayout.LayoutParams) tv.getLayoutParams()).setMarginStart(dp(4));
        tv.setOnClickListener(v -> { historyFilterMode = mode; refreshHistoryFilterStyles(); loadHistory(etHistorySearch.getText().toString()); });
        return tv;
    }

    private void refreshHistoryFilterStyles() {
        styleHistChip(chipHistAll, "ALL".equals(historyFilterMode), "#2563EB");
        styleHistChip(chipHistShare, "SHARE".equals(historyFilterMode), "#7C3AED");
        styleHistChip(chipHistCT, "CT".equals(historyFilterMode), "#0369A1");
        styleHistChip(chipHistMR, "MR".equals(historyFilterMode), "#6D28D9");
        styleHistChip(chipHistCR, "CR".equals(historyFilterMode), "#059669");
    }

    private void styleHistChip(TextView tv, boolean active, String hex) {
        if (tv == null) return;
        tv.setBackground(roundedBg(active ? Color.parseColor(hex) : Color.parseColor(colCard), 10, active ? Color.parseColor(hex) : Color.parseColor("#334155"), 1));
        tv.setTextColor(active ? Color.WHITE : Color.parseColor("#94A3B8"));
    }

    private TextView makeLabel(String text) { TextView tv = new TextView(this); tv.setText(text); tv.setTextColor(Color.parseColor("#94A3B8")); tv.setTextSize(12f); tv.setTypeface(null, Typeface.BOLD); tv.setPadding(0, 0, 0, dp(6)); return tv; }
    private EditText makeInput(String hint, int inputType) {
        EditText et = new EditText(this); et.setHint(hint); et.setTextColor(Color.parseColor("#F8FAFC")); et.setHintTextColor(Color.parseColor("#475569"));
        et.setTextSize(12.5f); et.setSingleLine(true); et.setInputType(inputType); et.setBackground(roundedBg(Color.parseColor(colBg), 10, Color.parseColor("#334155"), 1)); et.setPadding(dp(10), 0, dp(10), 0); return et;
    }
    private TextView makeChip(String text) {
        TextView tv = new TextView(this); tv.setText(text); tv.setTextSize(12f); tv.setTypeface(null, Typeface.BOLD); tv.setGravity(Gravity.CENTER); tv.setPadding(dp(12), dp(8), dp(12), dp(8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT); lp.setMarginEnd(dp(8)); tv.setLayoutParams(lp); return tv;
    }
    private TextView makeGridChip(String text) {
        TextView tv = new TextView(this); tv.setText(text); tv.setTextSize(12.5f); tv.setTypeface(null, Typeface.BOLD); tv.setGravity(Gravity.CENTER); tv.setPadding(dp(6), dp(8), dp(6), dp(8));
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)); return tv;
    }
    private Button makeQuickBtn(String text, String hexColor, Runnable action) {
        Button btn = new Button(this); btn.setText(text); btn.setAllCaps(false); btn.setTextColor(Color.WHITE); btn.setTextSize(11f); btn.setTypeface(null, Typeface.BOLD);
        btn.setBackground(roundedBg(Color.parseColor(hexColor), 10, 0, 0)); btn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(40), 1f));
        btn.setOnClickListener(v -> { vibrateShort(v); action.run(); }); return btn;
    }

    private void refreshChipStyles() {
        for (TextView chip : dateChips) { boolean a = selectedDate.equals(chip.getTag()); chip.setBackground(roundedBg(a ? Color.parseColor("#2563EB") : Color.parseColor(colBg), 10, a ? Color.parseColor("#3B82F6") : Color.parseColor("#334155"), 1)); chip.setTextColor(a ? Color.WHITE : Color.parseColor("#94A3B8")); }
        for (TextView chip : sexChips) { boolean a = selectedSex.equals(chip.getTag()); chip.setBackground(roundedBg(a ? Color.parseColor("#7C3AED") : Color.parseColor(colBg), 10, a ? Color.parseColor("#8B5CF6") : Color.parseColor("#334155"), 1)); chip.setTextColor(a ? Color.WHITE : Color.parseColor("#94A3B8")); }
        for (TextView chip : modalityChips) { boolean a = selectedModalities.contains(chip.getTag()); chip.setBackground(roundedBg(a ? Color.parseColor("#059669") : Color.parseColor(colBg), 10, a ? Color.parseColor("#10B981") : Color.parseColor("#334155"), 1)); chip.setTextColor(a ? Color.WHITE : Color.parseColor("#94A3B8")); }
    }

    private void switchTab(boolean showSearch) {
        if (showSearch) { searchScroll.setVisibility(View.VISIBLE); historyPage.setVisibility(View.GONE); tabSearch.setBackground(roundedBg(Color.parseColor(colBorder), 10, Color.parseColor("#334155"), 1)); tabSearch.setTextColor(Color.parseColor("#F8FAFC")); tabHistory.setBackground(null); tabHistory.setTextColor(Color.parseColor("#64748B")); }
        else { searchScroll.setVisibility(View.GONE); historyPage.setVisibility(View.VISIBLE); tabHistory.setBackground(roundedBg(Color.parseColor(colBorder), 10, Color.parseColor("#334155"), 1)); tabHistory.setTextColor(Color.parseColor("#F8FAFC")); tabSearch.setBackground(null); tabSearch.setTextColor(Color.parseColor("#64748B")); if (isHistoryDirty) loadHistory(etHistorySearch != null ? etHistorySearch.getText().toString() : ""); }
    }

    private void resetAllFilters() {
        etPatientId.setText(""); etPatientName.setText(""); etAccession.setText(""); etStudyDesc.setText(""); etBodyPart.setText(""); etStudyId.setText(""); etBirthDate.setText(""); etComments.setText("");
        selectedDate = ""; selectedSex = ""; customDateFrom = ""; customDateTo = "";
        btnDateFrom.setText("من تاريخ"); btnDateFrom.setTextColor(Color.parseColor("#CBD5E1")); btnDateTo.setText("إلى تاريخ"); btnDateTo.setTextColor(Color.parseColor("#CBD5E1"));
        dateRangeRow.setVisibility(View.GONE); selectedModalities.clear(); refreshChipStyles(); Toast.makeText(this, "تم تصفير جميع الخانات والفلاتر", Toast.LENGTH_SHORT).show();
    }

    private void openViewer() {
        String idRaw = normalizeDigits(etPatientId.getText().toString()), accRaw = normalizeDigits(etAccession.getText().toString());
        if (idRaw.isEmpty() && accRaw.isEmpty()) { Toast.makeText(this, "أدخل كود المريض أو Accession Number", Toast.LENGTH_SHORT).show(); etPatientId.requestFocus(); return; }
        etPatientId.setText(idRaw);
        List<String> params = new ArrayList<>(); StringBuilder title = new StringBuilder(); String firstId = "";
        if (!idRaw.isEmpty()) { firstId = idRaw.split("[\\s,]+")[0].trim(); params.add("patientid=" + encode(firstId)); title.append("ID: ").append(firstId); }
        if (!accRaw.isEmpty()) { params.add("accessionnumber=" + encode(accRaw)); if (title.length() > 0) title.append(" • "); title.append("Acc: ").append(accRaw); }
        launchUrl(getBaseViewer() + "?" + TextUtils.join("&", params), title.toString(), "Viewer", firstId, "", "", "");
    }

    private void openListWithFilters() {
        String idRaw = normalizeDigits(etPatientId.getText().toString());
        String nameRaw = transliterateArabicToEnglish(etPatientName.getText().toString().trim());
        String accRaw = normalizeDigits(etAccession.getText().toString()), descRaw = etStudyDesc.getText().toString().trim(), bodyRaw = etBodyPart.getText().toString().trim(), studyIdRaw = normalizeDigits(etStudyId.getText().toString()), birthRaw = normalizeDigits(etBirthDate.getText().toString()), commentsRaw = etComments.getText().toString().trim();
        List<String> params = new ArrayList<>(), summary = new ArrayList<>(); String fbQuery = "", fbField = "";
        if (!idRaw.isEmpty()) { for (String id : idRaw.split("[\\s,]+")) if (!id.trim().isEmpty()) params.add("patientid=" + encode(id.trim())); summary.add("ID: " + idRaw); }
        if (!nameRaw.isEmpty()) {
            String cleanName = nameRaw.replace("*", "").replace("%", "").replaceAll("\\s+", " ").trim();
            StringBuilder pattern = new StringBuilder("%2A%2A%25");
            for (String w : cleanName.split(" ")) if (!w.isEmpty()) pattern.append(encode(w)).append("%25");
            params.add("patientname=" + pattern.toString()); summary.add("الاسم: " + cleanName); fbQuery = cleanName; fbField = "name";
        }
        if (!accRaw.isEmpty()) { params.add("accessionnumber=" + encode(accRaw)); summary.add("Acc: " + accRaw); }
        if (!descRaw.isEmpty()) { String cd = descRaw.replace("*", "").replaceAll("\\s+", " ").trim(); params.add("studydescription=" + encode(cd)); summary.add(cd); if (fbQuery.isEmpty()) { fbQuery = cd; fbField = "description"; } }
        if (!bodyRaw.isEmpty()) { String cb = bodyRaw.replace("*", "").replaceAll("\\s+", " ").trim().toUpperCase(Locale.US); params.add("bodypartexamined=" + encode(cb)); summary.add(cb); if (fbQuery.isEmpty()) { fbQuery = cb; fbField = "body"; } }
        if (!selectedSex.isEmpty()) { params.add("patientsex=" + selectedSex); summary.add(selectedSex.toUpperCase(Locale.US)); }
        if (!studyIdRaw.isEmpty()) { params.add("studyid=" + encode(studyIdRaw)); summary.add("StudyID: " + studyIdRaw); }
        if (!birthRaw.isEmpty()) { params.add("patientbirthdate=" + encode(birthRaw)); summary.add("DOB: " + birthRaw); }
        if (!commentsRaw.isEmpty()) { params.add("patientcomments=" + encode(commentsRaw.replace("*", "").replaceAll("\\s+", " ").trim())); summary.add("ملاحظة"); }
        if ("range".equals(selectedDate)) { if (!customDateFrom.isEmpty() || !customDateTo.isEmpty()) { String rv = customDateFrom + "-" + customDateTo; params.add("studydate=" + rv); summary.add(rv); } }
        else if (!selectedDate.isEmpty()) { params.add("studydate=" + selectedDate); summary.add(selectedDate); }
        if (!selectedModalities.isEmpty()) { for (String mod : selectedModalities) params.add("modality=" + mod); summary.add(TextUtils.join("/", selectedModalities).toUpperCase(Locale.US)); }
        launchUrl(params.isEmpty() ? getBaseList() : getBaseList() + "?" + TextUtils.join("&", params), summary.isEmpty() ? "كل الفحوصات" : TextUtils.join(" • ", summary), "List", idRaw, nameRaw, fbQuery, fbField);
    }

    private String encode(String value) { try { return URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20"); } catch (Exception e) { return value; } }

    private void launchUrl(String url, String title, String mode, String patientId, String patientName, String fbQuery, String fbField) {
        saveToHistory(title, mode, url, patientId, patientName, "");
        prefs.edit().putString(KEY_LAST_OPENED_URL, url).putString(KEY_LAST_OPENED_TITLE, !patientName.isEmpty() ? patientName : title).apply();
        refreshLastOpenedChip();
        SonicWidgetProvider.refreshAllWidgets(this);
        if (useInternalBrowser) {
            handler.removeCallbacksAndMessages(null);
            currentWebUrl = url; currentWebTitle = title; currentWebId = patientId != null ? patientId : "";
            pendingFallbackQuery = fbQuery != null ? fbQuery : ""; pendingFallbackField = fbField != null ? fbField : "";
            String tabLabel = (patientName != null && !patientName.isEmpty()) ? patientName : title;
            if (activeTabIndex == 1) { tab1Title = tabLabel; tab1Url = url; tab1Id = currentWebId; if (btnTab1 != null) btnTab1.setText(tabLabel); }
            else { tab2Title = tabLabel; tab2Url = url; tab2Id = currentWebId; if (btnTab2 != null) btnTab2.setText(tabLabel); }
            tvWebTitle.setText((patientName != null && !patientName.isEmpty()) ? patientName + (!currentWebId.isEmpty() ? " (ID: " + currentWebId + ")" : "") : title);
            webOverlay.setVisibility(View.VISIBLE);
            if (isSettingEnabled(SET_KEEP_SCREEN_ON, true)) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            if (webProgressBar != null) { webProgressBar.setProgress(15); webProgressBar.setVisibility(View.VISIBLE); }
            WebView wv = getActiveInternalWebView(); wv.stopLoading(); wv.clearHistory(); wv.loadUrl(url);
        } else openExternalBrowser(url);
    }

    private void refreshLastOpenedChip() {
        if (lastOpenedChip == null || tvLastOpened == null) return;
        String t = prefs.getString(KEY_LAST_OPENED_TITLE, "");
        if (t.isEmpty()) lastOpenedChip.setVisibility(View.GONE);
        else { lastOpenedChip.setVisibility(View.VISIBLE); tvLastOpened.setText("آخر فحص: " + t); }
    }

    private void openExternalBrowser(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (Exception e) { Toast.makeText(this, "تعذر فتح الرابط", Toast.LENGTH_SHORT).show(); }
    }

    private String buildShareMessage(String patientName, String patientId, String link) {
        String tpl = prefs.getString(SET_MSG_TEMPLATE, "standard");
        StringBuilder sb = new StringBuilder();
        if ("doctor".equals(tpl)) {
            sb.append("تحية طيبة دكتور،\nمرفق رابط فحص الأشعة:\n");
            if (!TextUtils.isEmpty(patientName)) sb.append("المريض: ").append(patientName.trim()).append("\n");
            if (!TextUtils.isEmpty(patientId)) sb.append("ID: ").append(patientId.trim()).append("\n");
            sb.append(link);
        } else if ("patient".equals(tpl)) {
            sb.append("أهلاً بحضرتك، يمكنك الاطلاع على صور الأشعة عبر الرابط التالي (اضغط وانتظر ثوانٍ):\n");
            if (!TextUtils.isEmpty(patientName)) sb.append("الاسم: ").append(patientName.trim()).append("\n");
            sb.append(link);
        } else if ("ready".equals(tpl)) {
            sb.append("مرحباً، فحص الأشعة جاهز للاستلام الآن.\n");
            if (!TextUtils.isEmpty(patientName)) sb.append("الاسم: ").append(patientName.trim()).append("\n");
            if (!TextUtils.isEmpty(patientId)) sb.append("ID: ").append(patientId.trim()).append("\n");
            if (!TextUtils.isEmpty(link)) sb.append("رابط الصور: ").append(link);
        } else {
            sb.append("رابط فحص الأشعة (PACS):\n");
            if (!TextUtils.isEmpty(patientName)) sb.append("الاسم: ").append(patientName.trim()).append("\n");
            if (!TextUtils.isEmpty(patientId)) sb.append("الكود: ").append(patientId.trim()).append("\n");
            sb.append(link);
        }
        return sb.toString();
    }

    private void shareToWhatsApp(String text) {
        try { Intent i = new Intent(Intent.ACTION_SEND); i.setType("text/plain"); i.setPackage("com.whatsapp"); i.putExtra(Intent.EXTRA_TEXT, text); startActivity(i); }
        catch (Exception e) { try { Intent i = new Intent(Intent.ACTION_SEND); i.setType("text/plain"); i.setPackage("com.whatsapp.w4b"); i.putExtra(Intent.EXTRA_TEXT, text); startActivity(i); } catch (Exception e2) { shareText(text); } }
    }

    private void showQrDialog(String link, String patientName, String patientId) {
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setGravity(Gravity.CENTER_HORIZONTAL); box.setBackgroundColor(Color.parseColor(colCard)); box.setPadding(dp(20), dp(18), dp(20), dp(16));
        String info = !TextUtils.isEmpty(patientName) ? patientName + (!TextUtils.isEmpty(patientId) ? " (ID: " + patientId + ")" : "") : (!TextUtils.isEmpty(patientId) ? "ID: " + patientId : "رابط الفحص");
        TextView tvInfo = new TextView(this); tvInfo.setText(info); tvInfo.setTextColor(Color.parseColor("#FDE68A")); tvInfo.setTextSize(14.5f); tvInfo.setTypeface(null, Typeface.BOLD); tvInfo.setGravity(Gravity.CENTER); tvInfo.setPadding(0, 0, 0, dp(12)); box.addView(tvInfo);
        FrameLayout qrFrame = new FrameLayout(this); qrFrame.setBackground(roundedBg(Color.WHITE, 14, 0, 0)); qrFrame.setPadding(dp(12), dp(12), dp(12), dp(12)); qrFrame.setLayoutParams(new LinearLayout.LayoutParams(dp(240), dp(240)));
        ProgressBar pb = new ProgressBar(this); FrameLayout.LayoutParams pbLp = new FrameLayout.LayoutParams(dp(42), dp(42)); pbLp.gravity = Gravity.CENTER; pb.setLayoutParams(pbLp);
        ImageView ivQr = new ImageView(this); ivQr.setLayoutParams(new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)); ivQr.setScaleType(ImageView.ScaleType.FIT_CENTER);
        qrFrame.addView(ivQr); qrFrame.addView(pb); box.addView(qrFrame);
        TextView tvHint = new TextView(this); tvHint.setText("امسح الكود بكاميرا الموبايل لفتح الفحص"); tvHint.setTextColor(Color.parseColor("#94A3B8")); tvHint.setTextSize(12f); tvHint.setGravity(Gravity.CENTER); tvHint.setPadding(0, dp(12), 0, 0); box.addView(tvHint);
        final Bitmap[] loadedBmp = {null};
        new AlertDialog.Builder(this).setView(box)
                .setPositiveButton("إغلاق", null)
                .setNeutralButton("حفظ في المعرض", (d1, w) -> { if (loadedBmp[0] != null) saveBitmapToGallery(loadedBmp[0], "SONIC_QR_" + patientId); })
                .setNegativeButton("نسخ الرابط", (d1, w) -> copyToClipboard(link)).create().show();
        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL("https://api.qrserver.com/v1/create-qr-code/?size=480x480&margin=10&data=" + encode(link)).openConnection();
                conn.setConnectTimeout(8000); conn.setReadTimeout(8000); InputStream is = conn.getInputStream(); Bitmap bmp = BitmapFactory.decodeStream(is); is.close();
                if (bmp != null) { loadedBmp[0] = bmp; runOnUiThread(() -> { pb.setVisibility(View.GONE); ivQr.setImageBitmap(bmp); }); }
            } catch (Exception e) { runOnUiThread(() -> { pb.setVisibility(View.GONE); tvHint.setText("تعذر تحميل QR Code"); }); }
            finally { if (conn != null) conn.disconnect(); }
        }).start();
    }

    private void saveBitmapToGallery(Bitmap bmp, String fileName) {
        try {
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.Images.Media.DISPLAY_NAME, fileName + ".png");
            cv.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
            if (uri != null) {
                try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                    if (os != null) { bmp.compress(Bitmap.CompressFormat.PNG, 100, os); Toast.makeText(this, "تم الحفظ في المعرض بنجاح", Toast.LENGTH_SHORT).show(); }
                }
            }
        } catch (Exception e) { Toast.makeText(this, "تعذر حفظ الصورة", Toast.LENGTH_SHORT).show(); }
    }

    private void refreshLastLink() {
        String link = prefs.getString(KEY_LAST_LINK, ""), name = prefs.getString(KEY_LAST_NAME, ""), id = prefs.getString(KEY_LAST_ID, "");
        if (lastLinkCard == null) return;
        if (link.isEmpty()) lastLinkCard.setVisibility(View.GONE);
        else {
            lastLinkCard.setVisibility(View.VISIBLE);
            if (!name.isEmpty() || !id.isEmpty()) { tvPatientInfo.setText(!name.isEmpty() ? name + (!id.isEmpty() ? "  •  ID: " + id : "") : "ID: " + id); tvPatientInfo.setVisibility(View.VISIBLE); }
            else tvPatientInfo.setVisibility(View.GONE);
            tvLastLink.setText(link);
        }
    }

    private void updateHistoryCountOnly() {
        try { JSONArray arr = new JSONArray(prefs.getString(KEY_HISTORY, "[]")); if (tabHistory != null) tabHistory.setText("السجل (" + arr.length() + ")"); } catch (Exception ignored) {}
    }

    private void saveToHistory(String title, String mode, String url, String patientId, String patientName, String shareLink) {
        try {
            JSONArray oldArr = new JSONArray(prefs.getString(KEY_HISTORY, "[]")), newArr = new JSONArray();
            String eName = patientName != null ? patientName : "", eShare = shareLink != null ? shareLink : "", eAlias = "";
            boolean ePinned = false;
            for (int i = 0; i < oldArr.length(); i++) {
                JSONObject o = oldArr.optJSONObject(i);
                if (o != null && (url.equals(o.optString("url", "")) || (!patientId.isEmpty() && patientId.equals(o.optString("id", ""))))) {
                    if (eName.isEmpty()) eName = o.optString("name", "");
                    if (eShare.isEmpty()) eShare = o.optString("share_link", "");
                    eAlias = o.optString("alias", ""); ePinned = o.optBoolean("pinned", false); break;
                }
            }
            JSONObject entry = new JSONObject(); entry.put("title", title); entry.put("mode", mode); entry.put("url", url);
            entry.put("id", patientId != null ? patientId : ""); entry.put("name", eName); entry.put("alias", eAlias);
            entry.put("pinned", ePinned); entry.put("share_link", eShare); entry.put("ts", System.currentTimeMillis());
            entry.put("time", new SimpleDateFormat("dd/MM - hh:mm a", Locale.US).format(new Date()));
            newArr.put(entry);
            for (int i = 0; i < oldArr.length() && newArr.length() < MAX_HISTORY; i++) {
                JSONObject o = oldArr.optJSONObject(i); if (o == null) continue;
                if (url.equals(o.optString("url", "")) && !o.optBoolean("pinned", false)) continue;
                if (!patientId.isEmpty() && patientId.equals(o.optString("id", "")) && "Share".equals(mode) && !o.optBoolean("pinned", false)) continue;
                newArr.put(o);
            }
            prefs.edit().putString(KEY_HISTORY, newArr.toString()).apply(); isHistoryDirty = true;
            if (tabHistory != null) tabHistory.setText("السجل (" + newArr.length() + ")");
            if (historyPage != null && historyPage.getVisibility() == View.VISIBLE) loadHistory(etHistorySearch != null ? etHistorySearch.getText().toString() : "");
        } catch (Exception ignored) {}
    }

    private void updateHistoryPatientName(String url, String detectedName) {
        if (url == null || url.isEmpty() || detectedName == null || detectedName.isEmpty()) return;
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_HISTORY, "[]")); boolean changed = false;
            for (int i = 0; i < arr.length(); i++) { JSONObject o = arr.optJSONObject(i); if (o != null && url.equals(o.optString("url", ""))) { o.put("name", detectedName); changed = true; break; } }
            if (changed) { prefs.edit().putString(KEY_HISTORY, arr.toString()).apply(); isHistoryDirty = true; if (historyPage != null && historyPage.getVisibility() == View.VISIBLE) loadHistory(etHistorySearch != null ? etHistorySearch.getText().toString() : ""); }
        } catch (Exception ignored) {}
    }

    private void togglePinItem(int index) {
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_HISTORY, "[]"));
            JSONObject o = arr.optJSONObject(index);
            if (o != null) { o.put("pinned", !o.optBoolean("pinned", false)); prefs.edit().putString(KEY_HISTORY, arr.toString()).apply(); loadHistory(etHistorySearch.getText().toString()); }
        } catch (Exception ignored) {}
    }

    private void editAliasDialog(int index, String currentAlias) {
        EditText et = makeInput("اسم مختصر (مثال: غرفة 4 - صبغة)", InputType.TYPE_CLASS_TEXT);
        et.setText(currentAlias);
        new AlertDialog.Builder(this).setTitle("تسمية مختصرة للحالة").setView(et)
                .setPositiveButton("حفظ", (d1, w) -> {
                    try {
                        JSONArray arr = new JSONArray(prefs.getString(KEY_HISTORY, "[]"));
                        JSONObject o = arr.optJSONObject(index);
                        if (o != null) { o.put("alias", et.getText().toString().trim()); prefs.edit().putString(KEY_HISTORY, arr.toString()).apply(); loadHistory(etHistorySearch.getText().toString()); }
                    } catch (Exception ignored) {}
                }).setNegativeButton("إلغاء", null).show();
    }

    private void deleteHistoryItem(int index) {
        try {
            JSONArray oldArr = new JSONArray(prefs.getString(KEY_HISTORY, "[]")), newArr = new JSONArray();
            for (int i = 0; i < oldArr.length(); i++) if (i != index) newArr.put(oldArr.get(i));
            prefs.edit().putString(KEY_HISTORY, newArr.toString()).apply(); loadHistory(etHistorySearch != null ? etHistorySearch.getText().toString() : "");
        } catch (Exception ignored) {}
    }

    private void confirmClearHistory() {
        new AlertDialog.Builder(this).setTitle("مسح السجل").setMessage("هل تريد حذف جميع عمليات البحث والمشاركة السابقة؟")
                .setPositiveButton("مسح", (d1, w) -> { prefs.edit().remove(KEY_HISTORY).apply(); if (etHistorySearch != null) etHistorySearch.setText(""); loadHistory(""); }).setNegativeButton("إلغاء", null).show();
    }

    private String getModalityStripColor(String title, String url) {
        String s = (title + " " + url).toUpperCase(Locale.US);
        if (s.contains("CT")) return "#0284C7";
        if (s.contains("MR")) return "#7C3AED";
        if (s.contains("CR") || s.contains("DX")) return "#10B981";
        return "#334155";
    }

    private void loadHistory(String query) {
        if (historyListLayout == null) return; isHistoryDirty = false; historyListLayout.removeAllViews();
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_HISTORY, "[]"));
            if (tabHistory != null) tabHistory.setText("السجل (" + arr.length() + ")");
            if (arr.length() == 0) { TextView e = new TextView(this); e.setText("السجل فارغ حالياً"); e.setTextColor(Color.parseColor("#64748B")); e.setTextSize(14f); e.setGravity(Gravity.CENTER); e.setPadding(0, dp(40), 0, dp(20)); historyListLayout.addView(e); return; }
            String filter = query != null ? query.trim().toLowerCase() : "";
            List<Integer> order = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) { JSONObject o = arr.optJSONObject(i); if (o != null && o.optBoolean("pinned", false)) order.add(i); }
            for (int i = 0; i < arr.length(); i++) { JSONObject o = arr.optJSONObject(i); if (o != null && !o.optBoolean("pinned", false)) order.add(i); }

            int shown = 0;
            for (int idx : order) {
                JSONObject o = arr.optJSONObject(idx); if (o == null) continue;
                final String title = o.optString("title", ""), mode = o.optString("mode", "List"), url = o.optString("url", ""), id = o.optString("id", ""), name = o.optString("name", ""), alias = o.optString("alias", ""), shareLink = o.optString("share_link", ""), time = o.optString("time", "");
                final boolean pinned = o.optBoolean("pinned", false);
                final long ts = o.optLong("ts", System.currentTimeMillis());

                String comb = (title + " " + url).toUpperCase(Locale.US);
                if ("SHARE".equals(historyFilterMode) && shareLink.isEmpty()) continue;
                if ("CT".equals(historyFilterMode) && !comb.contains("CT")) continue;
                if ("MR".equals(historyFilterMode) && !comb.contains("MR")) continue;
                if ("CR".equals(historyFilterMode) && !comb.contains("CR") && !comb.contains("DX")) continue;
                if (!filter.isEmpty() && !title.toLowerCase().contains(filter) && !id.toLowerCase().contains(filter) && !name.toLowerCase().contains(filter) && !alias.toLowerCase().contains(filter)) continue;
                shown++;

                LinearLayout cardWrap = new LinearLayout(this); cardWrap.setOrientation(LinearLayout.HORIZONTAL);
                cardWrap.setBackground(roundedBg(Color.parseColor(colCard), 14, Color.parseColor(pinned ? "#F59E0B" : colBorder), 1));
                LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); cLp.bottomMargin = dp(10); cardWrap.setLayoutParams(cLp);

                View strip = new View(this); strip.setBackgroundColor(Color.parseColor(getModalityStripColor(title, url)));
                strip.setLayoutParams(new LinearLayout.LayoutParams(dp(4), LinearLayout.LayoutParams.MATCH_PARENT)); cardWrap.addView(strip);

                LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setPadding(dp(12), dp(10), dp(12), dp(10));
                card.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                LinearLayout topRow = new LinearLayout(this); topRow.setOrientation(LinearLayout.HORIZONTAL); topRow.setGravity(Gravity.CENTER_VERTICAL);
                String displayTitle = !alias.isEmpty() ? alias : (!name.isEmpty() ? name : title);
                TextView tvT = new TextView(this); tvT.setText((pinned ? "★ " : "") + displayTitle); tvT.setTextColor(Color.parseColor(pinned ? "#FDE68A" : (!name.isEmpty() ? "#FDE68A" : "#F8FAFC"))); tvT.setTextSize(14f); tvT.setTypeface(null, Typeface.BOLD); tvT.setMaxLines(1); tvT.setEllipsize(TextUtils.TruncateAt.END); tvT.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                tvT.setOnClickListener(v -> editAliasDialog(idx, alias));

                TextView btnPin = new TextView(this); btnPin.setText(pinned ? "★" : "☆"); btnPin.setTextColor(Color.parseColor(pinned ? "#FBBF24" : "#64748B")); btnPin.setTextSize(16f); btnPin.setPadding(dp(6), 0, dp(6), 0);
                btnPin.setOnClickListener(v -> togglePinItem(idx));

                TextView badge = new TextView(this); badge.setText(mode); badge.setTextColor(Color.WHITE); badge.setTextSize(10.5f); badge.setTypeface(null, Typeface.BOLD); badge.setBackground(roundedBg(Color.parseColor("Share".equals(mode) ? "#7C3AED" : ("Viewer".equals(mode) ? "#059669" : "#2563EB")), 8, 0, 0)); badge.setPadding(dp(7), dp(2), dp(7), dp(2));
                topRow.addView(tvT); topRow.addView(btnPin); topRow.addView(badge); card.addView(topRow);

                long daysPassed = (System.currentTimeMillis() - ts) / (1000L * 60 * 60 * 24);
                long daysLeft = Math.max(0, 90 - daysPassed);
                String expiryStr = !shareLink.isEmpty() ? "  •  متبقي " + daysLeft + " يوم" : "";
                TextView tvSubInfo = new TextView(this); tvSubInfo.setText((!id.isEmpty() ? "ID: " + id + "  •  " : "") + time + expiryStr);
                tvSubInfo.setTextColor(Color.parseColor(!shareLink.isEmpty() && daysLeft <= 7 ? "#FCA5A5" : colAccent)); tvSubInfo.setTextSize(11f); tvSubInfo.setPadding(0, dp(3), 0, dp(6)); card.addView(tvSubInfo);

                LinearLayout btnRow = new LinearLayout(this); btnRow.setOrientation(LinearLayout.HORIZONTAL);
                Button btnOpen = makeQuickBtn("فتح", "#1E293B", () -> launchUrl(url, title, mode, id, name, "", ""));
                btnRow.addView(btnOpen);
                if (!shareLink.isEmpty()) {
                    Button bC = makeQuickBtn("نسخ", "#059669", () -> copyToClipboard(shareLink)); ((LinearLayout.LayoutParams) bC.getLayoutParams()).setMarginStart(dp(4)); btnRow.addView(bC);
                    Button bW = makeQuickBtn("واتساب", "#16A34A", () -> shareToWhatsApp(buildShareMessage(name, id, shareLink))); ((LinearLayout.LayoutParams) bW.getLayoutParams()).setMarginStart(dp(4)); btnRow.addView(bW);
                    Button bChk = makeQuickBtn("فحص", "#0F766E", () -> checkLinkHealth(shareLink)); ((LinearLayout.LayoutParams) bChk.getLayoutParams()).setMarginStart(dp(4)); btnRow.addView(bChk);
                } else if (!id.isEmpty()) {
                    Button bU = makeQuickBtn("مقارنة", "#0369A1", () -> launchUrl(getBaseList() + "?patientid=" + encode(id), "فحوصات " + id, "List", id, name, "", ""));
                    ((LinearLayout.LayoutParams) bU.getLayoutParams()).setMarginStart(dp(4)); btnRow.addView(bU);
                }
                Button bD = new Button(this); bD.setText("✕"); bD.setTextColor(Color.parseColor("#FCA5A5")); bD.setTextSize(12f); bD.setBackground(roundedBg(Color.parseColor("#450A0A"), 10, Color.parseColor("#991B1B"), 1)); LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(dp(34), dp(40)); dLp.setMarginStart(dp(4)); bD.setLayoutParams(dLp); bD.setOnClickListener(v -> deleteHistoryItem(idx));
                btnRow.addView(bD); card.addView(btnRow); cardWrap.addView(card); historyListLayout.addView(cardWrap);
            }
            if (shown == 0) { TextView e = new TextView(this); e.setText("لا توجد نتائج مطابقة للبحث أو الفلتر"); e.setTextColor(Color.parseColor("#64748B")); e.setTextSize(13.5f); e.setGravity(Gravity.CENTER); e.setPadding(0, dp(24), 0, dp(12)); historyListLayout.addView(e); }
            attachSpringToButtons(historyListLayout);
        } catch (Exception ignored) {}
    }

    private void copyToClipboard(String text) {
        vibrateShort(btnShareViewer);
        ClipboardManager cb = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cb != null) { cb.setPrimaryClip(ClipData.newPlainText("SONIC KEM Share", text)); Toast.makeText(this, "تم النسخ بنجاح!", Toast.LENGTH_SHORT).show(); }
    }

    private void shareText(String text) {
        Intent i = new Intent(Intent.ACTION_SEND); i.setType("text/plain"); i.putExtra(Intent.EXTRA_TEXT, text); startActivity(Intent.createChooser(i, "مشاركة رابط الفحص"));
    }

    @Override protected void onResume() { super.onResume(); refreshLastLink(); pingPacsServer(); }
    @Override protected void onPause() { super.onPause(); CookieManager.getInstance().flush(); }
    @Override protected void onDestroy() {
        stopExtractionTimer(); handler.removeCallbacksAndMessages(null);
        if (updateDownloadReceiver != null) try { unregisterReceiver(updateDownloadReceiver); } catch (Exception ignored) {}
        if (internalWebView1 != null) internalWebView1.destroy();
        if (internalWebView2 != null) internalWebView2.destroy();
        if (bgWebView != null) bgWebView.destroy();
        if (monitorWebView != null) monitorWebView.destroy();
        super.onDestroy();
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && quickPasteBanner != null) checkClipboardForBanner();
    }

    private void checkClipboardForBanner() {
        ClipboardManager cb = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cb != null && cb.hasPrimaryClip() && cb.getPrimaryClip() != null && cb.getPrimaryClip().getItemCount() > 0) {
            CharSequence t = cb.getPrimaryClip().getItemAt(0).coerceToText(this);
            if (t != null) {
                String clean = normalizeDigits(t.toString());
                if (!clean.isEmpty() && clean.length() < 25 && !clean.startsWith("http") && clean.matches(".*\\d.*")) {
                    pendingClipboardCode = clean; tvQuickPasteText.setText("وجدنا كود: " + clean); quickPasteBanner.setVisibility(View.VISIBLE); return;
                }
            }
        }
        quickPasteBanner.setVisibility(View.GONE);
    }

    private void pasteFromClipboard(boolean showToastIfEmpty) {
        ClipboardManager cb = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cb != null && cb.hasPrimaryClip() && cb.getPrimaryClip() != null && cb.getPrimaryClip().getItemCount() > 0) {
            CharSequence t = cb.getPrimaryClip().getItemAt(0).coerceToText(this);
            if (t != null) {
                String clean = normalizeDigits(t.toString());
                if (!clean.isEmpty() && clean.length() < 30 && !clean.startsWith("http") && (showToastIfEmpty || clean.matches(".*\\d.*"))) { etPatientId.setText(clean); etPatientId.setSelection(clean.length()); return; }
            }
        }
        if (showToastIfEmpty) Toast.makeText(this, "لا يوجد كود مريض في الحافظة", Toast.LENGTH_SHORT).show();
    }

    @Override public void onBackPressed() {
        if (bgOverlay != null && bgOverlay.getVisibility() == View.VISIBLE) bgOverlay.setVisibility(View.INVISIBLE);
        else if (liveFilterPanel != null && liveFilterPanel.getVisibility() == View.VISIBLE) liveFilterPanel.setVisibility(View.GONE);
        else if (webOverlay != null && webOverlay.getVisibility() == View.VISIBLE) closeInternalBrowser();
        else if (historyPage != null && historyPage.getVisibility() == View.VISIBLE) switchTab(true);
        else super.onBackPressed();
    }
}
