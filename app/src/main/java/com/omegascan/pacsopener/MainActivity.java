package com.omegascan.pacsopener;

import android.annotation.SuppressLint;
import android.app.Activity;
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
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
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
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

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

public class MainActivity extends Activity {

    private static final String PACS_HOST   = "https://pacs.omegascaneg.com/viewer/";
    private static final String BASE_LIST   = "https://pacs.omegascaneg.com/viewer/#/list";
    private static final String BASE_VIEWER = "https://pacs.omegascaneg.com/viewer/#/viewer";
    private static final String GITHUB_RELEASES_API =
            "https://api.github.com/repos/kemyares/ALLINONE-SONIC/releases/latest";

    public static final String PREFS_NAME        = "pacs_fast_pro_prefs";
    public static final String KEY_LAST_LINK     = "last_share_link";
    private static final String KEY_LAST_NAME    = "last_patient_name";
    private static final String KEY_LAST_ID      = "last_patient_id";
    private static final String KEY_LAST_MOD     = "last_patient_mod";
    private static final String KEY_LAST_DATE    = "last_patient_date";
    private static final String KEY_HISTORY      = "unified_history_json";
    private static final String KEY_USE_INTERNAL = "use_internal_browser";

    // Settings Keys
    private static final String SET_SMART_CACHE    = "set_smart_cache";
    private static final String SET_ARABIC_NAME    = "set_arabic_name";
    private static final String SET_ARABIC_DIGITS  = "set_arabic_digits";
    private static final String SET_KEEP_ALIVE     = "set_keep_alive";
    private static final String SET_EXT_AUTO_SHARE = "set_ext_auto_share";
    private static final String SET_WATCHER_AUTO   = "set_watcher_auto_share";

    private static final int MAX_HISTORY = 100;
    private static final int REQ_EXPORT_BACKUP = 2001;
    private static final int REQ_IMPORT_BACKUP = 2002;
    private static final String WATCHER_CHANNEL_ID = "sonic_kem_watcher";

    private SharedPreferences prefs;
    private float d;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Handler keepAliveHandler = new Handler(Looper.getMainLooper());
    private final Handler watcherHandler = new Handler(Looper.getMainLooper());

    private boolean useInternalBrowser = true;
    private TextView btnModeInternal;
    private TextView btnModeExternal;
    private View serverDot;
    private TextView tvSessionBadge;

    // DownloadManager update tracking
    private long activeUpdateDownloadId = -1L;
    private BroadcastReceiver updateDownloadReceiver;

    // Internal Browser Overlay
    private LinearLayout webOverlay;
    private TextView tvWebTitle;
    private ProgressBar webProgressBar;
    private WebView internalWebView;
    private String currentWebUrl = "";
    private String currentWebTitle = "";
    private String currentWebId = "";
    private String pendingFallbackQuery = "";
    private String pendingFallbackField = "";

    // Background Share / Watcher WebView Overlay
    private LinearLayout bgOverlay;
    private TextView tvBgStatus;
    private WebView bgWebView;
    private boolean isExtracting = false;
    private String currentTargetUrl = "";
    private String currentPatientId = "";
    private String currentPatientName = "";
    private String currentStudyModality = "";
    private String currentStudyDate = "";

    // Batch Share Queue
    private final List<String> batchQueue = new ArrayList<>();
    private final List<String> batchResults = new ArrayList<>();
    private boolean isBatchMode = false;

    // Study Watcher State
    private boolean isWatching = false;
    private String watchingPatientId = "";
    private int watchAttempts = 0;

    // Share UI on Search Page
    private Button btnShareViewer;
    private Button btnWatchStudy;
    private LinearLayout progressCard;
    private TextView tvProgressStatus;
    private LinearLayout lastLinkCard;
    private TextView tvPatientInfo;
    private TextView tvLastLink;

    // Tabs & Pages
    private TextView tabSearch;
    private TextView tabHistory;
    private ScrollView searchScroll;
    private LinearLayout historyPage;
    private EditText etHistorySearch;
    private TextView chipHistAll;
    private TextView chipHistShare;
    private TextView chipHistPrivacy;
    private boolean historyShareOnly = false;
    private boolean privacyMode = false;
    private LinearLayout historyListLayout;
    private boolean isHistoryDirty = true;

    // Inputs & Filters
    private EditText etPatientId;
    private EditText etPatientName;
    private EditText etAccession;
    private EditText etStudyDesc;
    private EditText etBodyPart;
    private EditText etStudyId;
    private EditText etBirthDate;
    private EditText etComments;

    private LinearLayout dateRangeRow;
    private Button btnDateFrom;
    private Button btnDateTo;
    private String customDateFrom = "";
    private String customDateTo = "";

    private LinearLayout extraFiltersBox;
    private TextView btnToggleExtra;

    private String selectedDate = "";
    private String selectedSex = "";
    private final Set<String> selectedModalities = new LinkedHashSet<>();
    private final List<TextView> dateChips = new ArrayList<>();
    private final List<TextView> sexChips = new ArrayList<>();
    private final List<TextView> modalityChips = new ArrayList<>();

    private static final String[][] DATE_OPTIONS = {
            {"الكل", ""},
            {"اليوم", "today"},
            {"أمس", "yesterday"},
            {"أسبوع", "pastweek"},
            {"شهر", "pastmonth"},
            {"نطاق مخصص", "range"}
    };

    private static final String[][] SEX_OPTIONS = {
            {"الكل", ""},
            {"ذكر (M)", "m"},
            {"أنثى (F)", "f"}
    };

    private static final String[] MODALITY_ROW1 = {"CT", "MR", "CR"};
    private static final String[] MODALITY_ROW2 = {"DX", "US", "MG"};

    private static final String WATCHER_CHECK_JS =
            "(function() {" +
            "  try {" +
            "    var pass = document.querySelector('input[type=password]');" +
            "    if (pass && pass.offsetParent !== null) { AndroidBgBridge.onWatcherLoginNeeded(); return; }" +
            "    var bodyTxt = document.body ? document.body.innerText : '';" +
            "    if (bodyTxt.indexOf('No items found') !== -1) { AndroidBgBridge.onWatcherResult(false, ''); return; }" +
            "    var trs = Array.from(document.querySelectorAll('tbody tr, table tr')).filter(function(tr) {" +
            "      var r = tr.getBoundingClientRect();" +
            "      return r.width > 0 && r.height > 0 && tr.querySelectorAll('td').length >= 3 && (tr.innerText || '').trim().length > 5;" +
            "    });" +
            "    if (trs.length > 0) {" +
            "      var tds = trs[0].querySelectorAll('td');" +
            "      var name = tds.length >= 3 ? (tds[2].innerText || '').trim() : '';" +
            "      AndroidBgBridge.onWatcherResult(true, name);" +
            "    } else {" +
            "      AndroidBgBridge.onWatcherResult(false, '');" +
            "    }" +
            "  } catch (e) { AndroidBgBridge.onWatcherResult(false, ''); }" +
            "})();";

    private static final String EXTRACT_ID_FOR_SHARE_JS =
            "(function() {" +
            "  try {" +
            "    function isVis(el) { if (!el) return false; var r = el.getBoundingClientRect(); return r.width > 0 && r.height > 0; }" +
            "    function idFromRow(row) {" +
            "      var tds = Array.from(row.querySelectorAll('td'));" +
            "      if (tds.length < 2) return '';" +
            "      var table = row.closest('table');" +
            "      if (table) {" +
            "        var ths = Array.from(table.querySelectorAll('thead th, tr th'));" +
            "        for (var i = 0; i < ths.length; i++) {" +
            "          var h = (ths[i].innerText || '').trim().toLowerCase();" +
            "          if ((h === 'id' || h.indexOf('patient id') !== -1 || h.indexOf('patientid') !== -1) && tds[i]) {" +
            "            var v = (tds[i].innerText || '').trim();" +
            "            if (v) return v;" +
            "          }" +
            "        }" +
            "      }" +
            "      var v1 = (tds[1].innerText || '').trim();" +
            "      if (v1) return v1;" +
            "      return (tds[0].innerText || '').trim();" +
            "    }" +
            "    var trs = Array.from(document.querySelectorAll('tbody tr, table tr')).filter(function(tr) {" +
            "      return isVis(tr) && tr.querySelectorAll('td').length >= 3 && (tr.innerText || '').trim().length > 5;" +
            "    });" +
            "    for (var i = 0; i < trs.length; i++) {" +
            "      var cb = trs[i].querySelector('input[type=checkbox]');" +
            "      if ((cb && cb.checked) || (trs[i].className && trs[i].className.toLowerCase().indexOf('select') !== -1)) {" +
            "        var pid = idFromRow(trs[i]);" +
            "        if (pid) { AndroidFastBridge.onShareFromInternalBrowser(pid); return; }" +
            "      }" +
            "    }" +
            "    if (trs.length > 0) {" +
            "      var pid0 = idFromRow(trs[0]);" +
            "      if (pid0) { AndroidFastBridge.onShareFromInternalBrowser(pid0); return; }" +
            "    }" +
            "    var m = window.location.href.match(/patientid=([^&]+)/i);" +
            "    if (m && m[1]) { AndroidFastBridge.onShareFromInternalBrowser(decodeURIComponent(m[1])); return; }" +
            "    AndroidFastBridge.onShareFromInternalBrowser('');" +
            "  } catch (e) { AndroidFastBridge.onShareFromInternalBrowser(''); }" +
            "})();";

    private static final String EXTRACT_NAME_JS_TEMPLATE =
            "(function() {" +
            "  if (window.__fastNameTimer) clearInterval(window.__fastNameTimer);" +
            "  var tries = 0;" +
            "  var fallbackDone = false;" +
            "  var fbQuery = '__FB_QUERY__';" +
            "  var fbField = '__FB_FIELD__';" +
            "  function isVisible(el) { if (!el) return false; var r = el.getBoundingClientRect(); return r.width > 0 && r.height > 0; }" +
            "  function setInputVal(el, val) {" +
            "    el.focus();" +
            "    var desc = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value');" +
            "    if (desc && desc.set) desc.set.call(el, val); else el.value = val;" +
            "    el.dispatchEvent(new Event('input', { bubbles: true }));" +
            "    el.dispatchEvent(new Event('change', { bubbles: true }));" +
            "  }" +
            "  function tryUiSearchFallback() {" +
            "    if (fallbackDone || !fbQuery) return false;" +
            "    fallbackDone = true;" +
            "    try {" +
            "      var inputs = Array.from(document.querySelectorAll('input[type=text], input:not([type])')).filter(function(i) {" +
            "        if (!isVisible(i)) return false;" +
            "        var ph = (i.placeholder || '').toLowerCase();" +
            "        return ph.indexOf('date') === -1 && ph.indexOf('start') === -1 && ph.indexOf('end') === -1;" +
            "      });" +
            "      if (inputs.length > 0) {" +
            "        var target = inputs[0];" +
            "        var sel = document.querySelector('select');" +
            "        if (sel && fbField) {" +
            "          var opts = Array.from(sel.options);" +
            "          var match = opts.find(function(o) { return (o.text + ' ' + o.value).toLowerCase().indexOf(fbField) !== -1; });" +
            "          if (match) { sel.value = match.value; sel.dispatchEvent(new Event('change', { bubbles: true })); }" +
            "        }" +
            "        setInputVal(target, fbQuery);" +
            "        var btns = Array.from(document.querySelectorAll('button, a, div')).filter(function(b) {" +
            "          if (!isVisible(b)) return false;" +
            "          var r = b.getBoundingClientRect();" +
            "          return r.top < 260 && r.width < 90 && ((b.title || '').toLowerCase().indexOf('search') !== -1 || (b.innerText || '').trim().toLowerCase() === 'search' || b.querySelector('.fa-search, .glyphicon-search, svg'));" +
            "        });" +
            "        if (btns.length > 0) btns[btns.length - 1].click();" +
            "        target.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', keyCode: 13, which: 13, bubbles: true }));" +
            "        return true;" +
            "      }" +
            "    } catch (e) {}" +
            "    return false;" +
            "  }" +
            "  function findName() {" +
            "    try {" +
            "      var bodyTxt = document.body ? document.body.innerText : '';" +
            "      if (bodyTxt.indexOf('No items found') !== -1) {" +
            "        if (!fallbackDone && fbQuery) { tryUiSearchFallback(); return ''; }" +
            "        return '__EMPTY__';" +
            "      }" +
            "      var trs = document.querySelectorAll('tbody tr, table tr');" +
            "      for (var j = 0; j < trs.length; j++) {" +
            "        var row = trs[j];" +
            "        if (!isVisible(row)) continue;" +
            "        var tds = row.querySelectorAll('td');" +
            "        if (tds.length < 3 || (row.innerText || '').trim().length <= 5) continue;" +
            "        var table = row.closest('table');" +
            "        if (table) {" +
            "          var ths = table.querySelectorAll('thead th, tr th');" +
            "          for (var k = 0; k < ths.length; k++) {" +
            "            if ((ths[k].innerText || '').trim().toLowerCase().indexOf('name') !== -1 && tds[k]) {" +
            "              var v = (tds[k].innerText || '').trim();" +
            "              if (v.length > 1) return v;" +
            "            }" +
            "          }" +
            "        }" +
            "        var fb = (tds[2].innerText || '').trim();" +
            "        if (fb.length > 1) return fb;" +
            "      }" +
            "    } catch (e) {}" +
            "    return '';" +
            "  }" +
            "  window.__fastNameTimer = setInterval(function() {" +
            "    tries++;" +
            "    var name = findName();" +
            "    if (name === '__EMPTY__') {" +
            "      clearInterval(window.__fastNameTimer);" +
            "      try { AndroidFastBridge.onNoItemsFound(); } catch(e) {}" +
            "    } else if (name) {" +
            "      clearInterval(window.__fastNameTimer);" +
            "      try { AndroidFastBridge.onPatientNameFound(name); } catch(e) {}" +
            "    } else if (tries >= 22) {" +
            "      clearInterval(window.__fastNameTimer);" +
            "    }" +
            "  }, 500);" +
            "})();";

    private static final String BG_SHARE_JS_TEMPLATE =
            "(function() {" +
            "  if (window.__sonicShareRunning) return;" +
            "  window.__sonicShareRunning = true;" +
            "  const PACS_HOST = 'pacs.omegascaneg.com';" +
            "  const TARGET_URL = '__TARGET_URL__';" +
            "  const sleep = (ms) => new Promise(r => setTimeout(r, ms));" +
            "  function sendStatus(msg) { try { AndroidBgBridge.onStatus(msg); } catch(e) {} }" +
            "  function isVisible(el) {" +
            "    if (!el) return false;" +
            "    const r = el.getBoundingClientRect();" +
            "    const s = window.getComputedStyle(el);" +
            "    return r.width > 0 && r.height > 0 && s.visibility !== 'hidden' && s.display !== 'none';" +
            "  }" +
            "  function realClick(el) {" +
            "    if (!el) return;" +
            "    ['mousedown','mouseup','click'].forEach(t => {" +
            "      el.dispatchEvent(new MouseEvent(t, { bubbles: true, cancelable: true, view: window }));" +
            "    });" +
            "  }" +
            "  function setInputVal(el, val) {" +
            "    if (!el) return;" +
            "    el.focus();" +
            "    const desc = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value');" +
            "    if (desc && desc.set) desc.set.call(el, val); else el.value = val;" +
            "    el.dispatchEvent(new Event('input', { bubbles: true }));" +
            "    el.dispatchEvent(new Event('change', { bubbles: true }));" +
            "  }" +
            "  function isValidViewerUrl(url) {" +
            "    if (!url || url.length < 25) return false;" +
            "    const lower = url.toLowerCase();" +
            "    const hostOk = lower.includes(PACS_HOST) || lower.includes(window.location.host.toLowerCase());" +
            "    return hostOk && lower.includes('viewer') && !lower.includes('#/list');" +
            "  }" +
            "  function findViewerUrl() {" +
            "    const allEls = Array.from(document.querySelectorAll('div, tr, li, label, span'));" +
            "    const viewerLabel = allEls.find(el => el.children.length === 0 && (el.innerText || '').trim() === 'Viewer');" +
            "    if (viewerLabel) {" +
            "      let p = viewerLabel.parentElement;" +
            "      for (let depth = 0; depth < 4 && p; depth++) {" +
            "        const inp = p.querySelector('input[type=text], input:not([type=checkbox]):not([type=radio]), textarea');" +
            "        if (inp && inp.value && inp.value.trim().startsWith('http')) return inp.value.trim();" +
            "        const a = p.querySelector('a[href^=\"http\"]');" +
            "        if (a && a.href) return a.href.trim();" +
            "        const clip = p.querySelector('[data-clipboard-text]');" +
            "        if (clip && clip.getAttribute('data-clipboard-text').startsWith('http')) return clip.getAttribute('data-clipboard-text').trim();" +
            "        p = p.parentElement;" +
            "      }" +
            "    }" +
            "    const allInputs = Array.from(document.querySelectorAll('input, textarea')).filter(i => i.value && i.value.trim().startsWith('http'));" +
            "    const vIn = allInputs.find(i => isValidViewerUrl(i.value));" +
            "    if (vIn) return vIn.value.trim();" +
            "    if (allInputs.length >= 2) return allInputs[1].value.trim();" +
            "    const allLinks = Array.from(document.querySelectorAll('a[href^=\"http\"]')).filter(a => a.href.includes(PACS_HOST));" +
            "    const vLink = allLinks.find(a => isValidViewerUrl(a.href));" +
            "    if (vLink) return vLink.href.trim();" +
            "    if (allLinks.length >= 2) return allLinks[1].href.trim();" +
            "    return null;" +
            "  }" +
            "  function extractStudyMeta(row) {" +
            "    let name = '', mod = '', sdate = '';" +
            "    try {" +
            "      const tds = Array.from(row.querySelectorAll('td'));" +
            "      const table = row.closest('table');" +
            "      if (table) {" +
            "        const ths = Array.from(table.querySelectorAll('thead th, tr th'));" +
            "        ths.forEach((th, idx) => {" +
            "          if (!tds[idx]) return;" +
            "          const h = (th.innerText || '').trim().toLowerCase();" +
            "          const v = (tds[idx].innerText || '').trim();" +
            "          if (!name && h.includes('name') && v.length > 1) name = v;" +
            "          if (!mod && h.includes('mod') && v.length >= 2) mod = v;" +
            "          if (!sdate && h.includes('study') && h.includes('date') && v.length >= 6) sdate = v;" +
            "        });" +
            "      }" +
            "      if (!name && tds.length >= 3) name = (tds[2].innerText || '').trim();" +
            "      if (!mod) {" +
            "        const rowTxt = (row.innerText || '').toUpperCase();" +
            "        const m = rowTxt.match(/\\b(CT|MR|MRI|CR|DX|US|MG|XA|OT)\\b/);" +
            "        if (m) mod = m[1];" +
            "      }" +
            "      if (!sdate) {" +
            "        const dm = (row.innerText || '').match(/\\d{4}[\\/\\-]\\d{2}[\\/\\-]\\d{2}/);" +
            "        if (dm) sdate = dm[0];" +
            "      }" +
            "    } catch (e) {}" +
            "    return { name: name, mod: mod, sdate: sdate };" +
            "  }" +
            "  function findShareButton() {" +
            "    const all = Array.from(document.querySelectorAll('button, a, div, span, i, li'));" +
            "    let btn = all.find(el => isVisible(el) && el.innerText && el.innerText.trim() === 'Share' && el.children.length === 0);" +
            "    if (btn) return btn;" +
            "    btn = all.find(el => {" +
            "      if (!isVisible(el)) return false;" +
            "      const r = el.getBoundingClientRect();" +
            "      if (r.top > 350 || r.width > 120 || r.height > 120) return false;" +
            "      const attrs = [el.getAttribute('title'), el.getAttribute('aria-label'), el.getAttribute('data-original-title'), el.getAttribute('ng-click'), el.getAttribute('uib-tooltip'), el.getAttribute('tooltip'), typeof el.className === 'string' ? el.className : '', el.id].join(' ').toLowerCase();" +
            "      return attrs.includes('share') && !attrs.includes('unshare');" +
            "    });" +
            "    if (btn) return btn.closest('button, a, li') || btn;" +
            "    btn = Array.from(document.querySelectorAll('button, a, li')).find(el => isVisible(el) && el.getBoundingClientRect().top < 350 && (el.textContent || '').trim().toLowerCase() === 'share');" +
            "    if (btn) return btn;" +
            "    const icons = Array.from(document.querySelectorAll('button, a, i, span, svg')).filter(el => {" +
            "      if (!isVisible(el)) return false;" +
            "      const r = el.getBoundingClientRect();" +
            "      return r.top > 40 && r.top < 260 && r.width >= 16 && r.width <= 60 && r.height >= 16 && r.height <= 60 && (el.innerText || '').trim() === '';" +
            "    });" +
            "    const unique = [];" +
            "    for (const el of icons) {" +
            "      const r = el.getBoundingClientRect();" +
            "      if (!unique.some(u => Math.abs(u.r.left - r.left) < 12 && Math.abs(u.r.top - r.top) < 12)) unique.push({ el: el, r: r });" +
            "    }" +
            "    unique.sort((a, b) => (Math.abs(a.r.top - b.r.top) > 15 ? a.r.top - b.r.top : a.r.left - b.r.left));" +
            "    if (unique.length >= 7) { const target = unique[6].el; return target.closest('button, a, li') || target; }" +
            "    return null;" +
            "  }" +
            "  function selectFirstStudyRow(attempt) {" +
            "    const trs = Array.from(document.querySelectorAll('tbody tr, table tr')).filter(tr => isVisible(tr) && tr.querySelectorAll('td').length >= 3 && (tr.innerText || '').trim().length > 5);" +
            "    if (trs.length > 0) {" +
            "      const firstRow = trs[0];" +
            "      const meta = extractStudyMeta(firstRow);" +
            "      try { AndroidBgBridge.onStudyMetaFound(meta.name, meta.mod, meta.sdate); } catch(e) {}" +
            "      const cb = firstRow.querySelector('input[type=checkbox]');" +
            "      const tds = firstRow.querySelectorAll('td');" +
            "      if (cb && !cb.checked) {" +
            "        cb.click();" +
            "      } else if (attempt % 3 === 0) {" +
            "        (tds.length > 1 ? tds[1] : firstRow).click();" +
            "      } else if (attempt % 3 === 1) {" +
            "        firstRow.click();" +
            "      } else {" +
            "        realClick(tds.length > 2 ? tds[2] : firstRow);" +
            "      }" +
            "      return true;" +
            "    }" +
            "    return false;" +
            "  }" +
            "  async function run() {" +
            "    try {" +
            "      sendStatus('جاري البحث عن الفحص في الخلفية...');" +
            "      let askedLogin = false;" +
            "      for (let i = 0; i < 180; i++) {" +
            "        if (!window.__sonicShareRunning) return;" +
            "        const passInput = Array.from(document.querySelectorAll('input[type=password]')).find(el => isVisible(el));" +
            "        if (passInput) {" +
            "          if (!askedLogin) {" +
            "            askedLogin = true;" +
            "            const textInputs = Array.from(document.querySelectorAll('input')).filter(el => isVisible(el) && el !== passInput && (el.type === 'text' || el.type === 'email' || !el.type));" +
            "            if (textInputs.length > 0 && !textInputs[0].value) setInputVal(textInputs[0], 'tech');" +
            "            if (!passInput.value) setInputVal(passInput, 'tech');" +
            "            AndroidBgBridge.onLoginRequired();" +
            "          }" +
            "          await sleep(500);" +
            "          continue;" +
            "        }" +
            "        if (askedLogin) {" +
            "          askedLogin = false;" +
            "          AndroidBgBridge.onLoginSuccess();" +
            "          if (TARGET_URL && !window.location.href.includes('patientid=')) {" +
            "            window.location.href = TARGET_URL;" +
            "            await sleep(1500);" +
            "            continue;" +
            "          }" +
            "        }" +
            "        const bodyText = document.body ? document.body.innerText : '';" +
            "        if (bodyText.includes('Share Study/Patient') || bodyText.includes('Information of Share')) break;" +
            "        if (selectFirstStudyRow(0)) { await sleep(500); break; }" +
            "        await sleep(400);" +
            "      }" +
            "      if (!window.__sonicShareRunning) return;" +
            "      const bodyNow = document.body ? document.body.innerText : '';" +
            "      if (!bodyNow.includes('Share Study/Patient') && !bodyNow.includes('Information of Share')) {" +
            "        sendStatus('جاري تحديد الفحص والضغط على Share...');" +
            "        let opened = false;" +
            "        for (let tryNum = 0; tryNum < 10; tryNum++) {" +
            "          if (!window.__sonicShareRunning) return;" +
            "          selectFirstStudyRow(tryNum);" +
            "          await sleep(600);" +
            "          const shareBtn = findShareButton();" +
            "          if (shareBtn) {" +
            "            try { shareBtn.click(); } catch(e) {}" +
            "            realClick(shareBtn);" +
            "          }" +
            "          for (let w = 0; w < 6; w++) {" +
            "            await sleep(300);" +
            "            const txt = document.body ? document.body.innerText : '';" +
            "            if (txt.includes('Share Study/Patient') || txt.includes('Information of Share')) { opened = true; break; }" +
            "          }" +
            "          if (opened) break;" +
            "        }" +
            "        if (!opened) { AndroidBgBridge.onError('لم تفتح نافذة Share — افتح شاشة الخلفية للتأكد'); return; }" +
            "      }" +
            "      if (!window.__sonicShareRunning) return;" +
            "      if (document.body.innerText.includes('Share Study/Patient')) {" +
            "        sendStatus('جاري إنشاء رابط Viewer (90 يوم)...');" +
            "        const guest = Array.from(document.querySelectorAll('label, span, div')).find(el => isVisible(el) && el.innerText && el.innerText.trim() === 'Guest');" +
            "        if (guest) { realClick(guest); const radio = guest.querySelector('input[type=radio]') || guest.previousElementSibling; if (radio) realClick(radio); }" +
            "        await sleep(200);" +
            "        const days = Array.from(document.querySelectorAll('button, span, div, label')).find(el => isVisible(el) && el.innerText && el.innerText.trim() === '90 days');" +
            "        if (days) realClick(days);" +
            "        await sleep(200);" +
            "        const confirms = Array.from(document.querySelectorAll('button')).filter(el => isVisible(el) && el.innerText && el.innerText.trim() === 'Share').sort((a,b) => b.getBoundingClientRect().top - a.getBoundingClientRect().top);" +
            "        if (confirms.length > 0) realClick(confirms[0]);" +
            "      }" +
            "      let found = null;" +
            "      for (let attempt = 0; attempt < 480; attempt++) {" +
            "        if (!window.__sonicShareRunning) return;" +
            "        await sleep(500);" +
            "        const txt = document.body ? document.body.innerText : '';" +
            "        const prog = txt.match(/Sharing\\s+\\d+%/i);" +
            "        if (prog) { sendStatus('الموقع يجهز الرابط: ' + prog[0]); continue; }" +
            "        if (!txt.includes('Information of Share')) continue;" +
            "        found = findViewerUrl();" +
            "        if (found) break;" +
            "      }" +
            "      if (found && window.__sonicShareRunning) AndroidBgBridge.onShareUrlFound(found);" +
            "      else if (window.__sonicShareRunning) AndroidBgBridge.onError('لم يتم العثور على رابط Viewer — تأكد من رقم المريض');" +
            "    } catch (e) {" +
            "      if (window.__sonicShareRunning) AndroidBgBridge.onError('حدث خطأ أثناء الاستخراج، حاول مرة أخرى');" +
            "    } finally { window.__sonicShareRunning = false; }" +
            "  }" +
            "  run();" +
            "})();";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        useInternalBrowser = prefs.getBoolean(KEY_USE_INTERNAL, true);
        d = getResources().getDisplayMetrics().density;

        createNotificationChannel();
        buildProUI();
        setupInternalBrowserOverlay();
        setupBackgroundWebView();
        registerUpdateDownloadReceiver();
        refreshBrowserToggleStyles();
        refreshLastLink();
        updateHistoryCountOnly();
        switchTab(true);
        pingPacsServer();
        startSessionKeepAliveLoop();
        checkForGitHubUpdate(false);
        handleIncomingIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIncomingIntent(intent);
    }

    // ==================== INCOMING INTENTS (DEEP LINK / SHARE / WIDGET) ====================

    private void handleIncomingIntent(Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();

        // 1. Widget Actions
        String widgetAction = intent.getStringExtra("widget_action");
        if ("focus_search".equals(widgetAction)) {
            switchTab(true);
            etPatientId.requestFocus();
            handler.postDelayed(() -> {
                InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) imm.showSoftInput(etPatientId, InputMethodManager.SHOW_IMPLICIT);
            }, 250);
            return;
        } else if ("open_today".equals(widgetAction)) {
            launchUrl(BASE_LIST + "?studydate=today", "فحوصات اليوم", "List", "", "", "", "");
            return;
        }

        // 2. Deep Linking (pacs.omegascaneg.com)
        if (Intent.ACTION_VIEW.equals(action) && intent.getData() != null) {
            String url = intent.getData().toString();
            if (url.contains("pacs.omegascaneg.com")) {
                launchUrl(url, "رابط PACS مباشر", "Viewer", "", "", "", "");
                return;
            }
        }

        // 3. External Share / Text Selection
        String sharedText = null;
        if (Intent.ACTION_SEND.equals(action) && "text/plain".equals(intent.getType())) {
            sharedText = intent.getStringExtra(Intent.EXTRA_TEXT);
        } else if ("android.intent.action.PROCESS_TEXT".equals(action)) {
            CharSequence cs = intent.getCharSequenceExtra("android.intent.extra.PROCESS_TEXT");
            if (cs != null) sharedText = cs.toString();
        }

        if (sharedText != null && !sharedText.trim().isEmpty()) {
            String cleaned = normalizeDigits(sharedText.trim());
            if (cleaned.startsWith("http") && cleaned.contains("pacs.omegascaneg.com")) {
                launchUrl(cleaned, "رابط PACS مشترك", "Viewer", "", "", "", "");
            } else {
                switchTab(true);
                etPatientId.setText(cleaned);
                etPatientId.setSelection(cleaned.length());
                if (isSettingEnabled(SET_EXT_AUTO_SHARE, false)) {
                    handler.postDelayed(this::startBatchOrSingleShare, 300);
                } else {
                    handler.postDelayed(this::openViewer, 300);
                }
            }
        }
    }

    // ==================== SETTINGS & PREFERENCES ====================

    private boolean isSettingEnabled(String key, boolean def) {
        return prefs.getBoolean(key, def);
    }

    private void showSettingsDialog() {
        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.setBackgroundColor(Color.parseColor("#0F172A"));
        box.setPadding(dp(18), dp(16), dp(18), dp(16));

        TextView tvHead = new TextView(this);
        tvHead.setText("إعدادات ومميزات SONIC KEM");
        tvHead.setTextColor(Color.parseColor("#38BDF8"));
        tvHead.setTextSize(16f);
        tvHead.setTypeface(null, Typeface.BOLD);
        tvHead.setPadding(0, 0, 0, dp(12));
        box.addView(tvHead);

        box.addView(makeSettingSwitch("اكتشاف الروابط المكررة (Smart Cache)",
                "ينبهك لو الكود له رابط Share محفوظ بالفعل", SET_SMART_CACHE, true));
        box.addView(makeSettingSwitch("تحويل الاسم العربي لإنجليزي تلقائياً",
                "مثال: احمد محمد ← AHMED MOHAMED", SET_ARABIC_NAME, true));
        box.addView(makeSettingSwitch("تحويل الأرقام العربية لإنجليزي تلقائياً",
                "تحويل ٢٢١١٤ ← 22114 وتنظيف المسافات", SET_ARABIC_DIGITS, true));
        box.addView(makeSettingSwitch("حفظ جلسة الدخول (Session Keep-Alive)",
                "Ping خفيف كل 5 دقائق لمنع فصل الجلسة", SET_KEEP_ALIVE, true));
        box.addView(makeSettingSwitch("مراقب الفحص: استخراج تلقائي للرابط",
                "يستخرج رابط Share فوراً أول ما الفحص ينزل", SET_WATCHER_AUTO, true));
        box.addView(makeSettingSwitch("المشاركة الخارجية: استخراج رابط بدلاً من الفتح",
                "عند تحديد كود من واتساب يستخرج رابطه تلقائياً", SET_EXT_AUTO_SHARE, false));

        // Tools Section
        TextView tvTools = new TextView(this);
        tvTools.setText("أدوات الصيانة والنسخ الاحتياطي");
        tvTools.setTextColor(Color.parseColor("#94A3B8"));
        tvTools.setTextSize(12.5f);
        tvTools.setTypeface(null, Typeface.BOLD);
        tvTools.setPadding(0, dp(14), 0, dp(8));
        box.addView(tvTools);

        Button btnClearCache = makeDialogActionBtn("مسح الكاش السريع (بدون مسح تسجيل الدخول)", "#0369A1");
        btnClearCache.setOnClickListener(v -> quickClearCache());
        box.addView(btnClearCache);

        LinearLayout backupRow = new LinearLayout(this);
        backupRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams brLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        brLp.topMargin = dp(8);
        backupRow.setLayoutParams(brLp);

        Button btnExport = makeDialogActionBtn("تصدير السجل (Backup)", "#059669");
        btnExport.setLayoutParams(new LinearLayout.LayoutParams(0, dp(42), 1f));
        btnExport.setOnClickListener(v -> startExportHistory());

        Button btnImport = makeDialogActionBtn("استيراد السجل", "#7C3AED");
        LinearLayout.LayoutParams impLp = new LinearLayout.LayoutParams(0, dp(42), 1f);
        impLp.setMarginStart(dp(8));
        btnImport.setLayoutParams(impLp);
        btnImport.setOnClickListener(v -> startImportHistory());

        backupRow.addView(btnExport);
        backupRow.addView(btnImport);
        box.addView(backupRow);

        Button btnShowBg = makeDialogActionBtn("فتح شاشة الخلفية (تسجيل الدخول اليدوي)", "#1E293B");
        LinearLayout.LayoutParams bgLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(42));
        bgLp.topMargin = dp(8);
        btnShowBg.setLayoutParams(bgLp);

        AlertDialog dlg = new AlertDialog.Builder(this)
                .setView(sv)
                .setPositiveButton("إغلاق", null)
                .create();

        btnShowBg.setOnClickListener(v -> {
            dlg.dismiss();
            showBackgroundOverlay();
        });
        box.addView(btnShowBg);

        sv.addView(box);
        dlg.show();
    }

    private LinearLayout makeSettingSwitch(String title, String subtitle, String prefKey, boolean defVal) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(roundedBg(Color.parseColor("#111827"), 12, Color.parseColor("#1E293B"), 1));
        row.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        row.setLayoutParams(lp);

        LinearLayout txtCol = new LinearLayout(this);
        txtCol.setOrientation(LinearLayout.VERTICAL);
        txtCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvT = new TextView(this);
        tvT.setText(title);
        tvT.setTextColor(Color.parseColor("#F8FAFC"));
        tvT.setTextSize(13f);
        tvT.setTypeface(null, Typeface.BOLD);

        TextView tvS = new TextView(this);
        tvS.setText(subtitle);
        tvS.setTextColor(Color.parseColor("#64748B"));
        tvS.setTextSize(11f);

        txtCol.addView(tvT);
        txtCol.addView(tvS);

        Switch sw = new Switch(this);
        sw.setChecked(isSettingEnabled(prefKey, defVal));
        sw.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean(prefKey, isChecked).apply();
            if (SET_KEEP_ALIVE.equals(prefKey)) {
                if (isChecked) startSessionKeepAliveLoop();
                else keepAliveHandler.removeCallbacksAndMessages(null);
            }
        });

        row.addView(txtCol);
        row.addView(sw);
        return row;
    }

    private Button makeDialogActionBtn(String text, String hexColor) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setAllCaps(false);
        btn.setTextColor(Color.WHITE);
        btn.setTextSize(12.5f);
        btn.setTypeface(null, Typeface.BOLD);
        btn.setBackground(roundedBg(Color.parseColor(hexColor), 10, 0, 0));
        btn.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(42)));
        return btn;
    }

    private void quickClearCache() {
        try {
            if (internalWebView != null) internalWebView.clearCache(true);
            if (bgWebView != null) bgWebView.clearCache(true);
            Toast.makeText(this, "تم مسح الكاش بنجاح مع الاحتفاظ بتسجيل الدخول", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "تعذر مسح الكاش", Toast.LENGTH_SHORT).show();
        }
    }

    // ==================== BACKUP EXPORT / IMPORT ====================

    private void startExportHistory() {
        try {
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/json");
            String dateTag = new SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(new Date());
            intent.putExtra(Intent.EXTRA_TITLE, "SONIC_KEM_History_" + dateTag + ".json");
            startActivityForResult(intent, REQ_EXPORT_BACKUP);
        } catch (Exception e) {
            copyToClipboard(prefs.getString(KEY_HISTORY, "[]"));
            Toast.makeText(this, "تم نسخ السجل للحافظة كبديل للتصدير", Toast.LENGTH_LONG).show();
        }
    }

    private void startImportHistory() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            startActivityForResult(intent, REQ_IMPORT_BACKUP);
        } catch (Exception e) {
            Toast.makeText(this, "تعذر فتح متصفح الملفات", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();

        if (requestCode == REQ_EXPORT_BACKUP) {
            try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                if (os != null) {
                    String json = prefs.getString(KEY_HISTORY, "[]");
                    os.write(json.getBytes(StandardCharsets.UTF_8));
                    os.flush();
                    Toast.makeText(this, "تم حفظ النسخة الاحتياطية للسجل بنجاح!", Toast.LENGTH_LONG).show();
                }
            } catch (Exception e) {
                Toast.makeText(this, "فشل حفظ الملف", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == REQ_IMPORT_BACKUP) {
            try (InputStream is = getContentResolver().openInputStream(uri)) {
                if (is != null) {
                    BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line);
                    JSONArray imported = new JSONArray(sb.toString());
                    prefs.edit().putString(KEY_HISTORY, imported.toString()).apply();
                    isHistoryDirty = true;
                    updateHistoryCountOnly();
                    if (historyPage != null && historyPage.getVisibility() == View.VISIBLE) {
                        loadHistory(etHistorySearch != null ? etHistorySearch.getText().toString() : "");
                    }
                    Toast.makeText(this, "تم استيراد " + imported.length() + " عنصر بنجاح!", Toast.LENGTH_LONG).show();
                }
            } catch (Exception e) {
                Toast.makeText(this, "ملف النسخة الاحتياطية غير صالح", Toast.LENGTH_LONG).show();
            }
        }
    }

    // ==================== SERVER PING & SESSION KEEP-ALIVE ====================

    private void pingPacsServer() {
        new Thread(() -> {
            HttpURLConnection conn = null;
            boolean online = false;
            try {
                conn = (HttpURLConnection) new URL(PACS_HOST).openConnection();
                conn.setRequestMethod("HEAD");
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);
                int code = conn.getResponseCode();
                online = (code >= 200 && code < 500);
            } catch (Exception ignored) {
            } finally {
                if (conn != null) conn.disconnect();
            }
            final boolean isOnline = online;
            runOnUiThread(() -> {
                if (serverDot != null) {
                    serverDot.setBackground(roundedBg(
                            Color.parseColor(isOnline ? "#10B981" : "#EF4444"), 10, 0, 0));
                }
                updateSessionBadge(isOnline);
            });
        }).start();
    }

    private void updateSessionBadge(boolean serverOnline) {
        if (tvSessionBadge == null) return;
        String cookies = CookieManager.getInstance().getCookie(PACS_HOST);
        boolean hasSession = cookies != null && !cookies.trim().isEmpty();
        if (!serverOnline) {
            tvSessionBadge.setText("السيرفر غير متصل");
            tvSessionBadge.setTextColor(Color.parseColor("#FCA5A5"));
        } else if (hasSession) {
            tvSessionBadge.setText("جلسة نشطة");
            tvSessionBadge.setTextColor(Color.parseColor("#6EE7B7"));
        } else {
            tvSessionBadge.setText("سجّل دخولك");
            tvSessionBadge.setTextColor(Color.parseColor("#FDE68A"));
        }
    }

    private void startSessionKeepAliveLoop() {
        keepAliveHandler.removeCallbacksAndMessages(null);
        if (!isSettingEnabled(SET_KEEP_ALIVE, true)) return;
        keepAliveHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (isSettingEnabled(SET_KEEP_ALIVE, true)) {
                    pingPacsServer();
                    if (!isExtracting && !isWatching && bgWebView != null) {
                        String cookies = CookieManager.getInstance().getCookie(PACS_HOST);
                        if (cookies != null && !cookies.isEmpty()) {
                            bgWebView.evaluateJavascript("fetch('" + PACS_HOST + "').catch(()=>{});", null);
                        }
                    }
                    keepAliveHandler.postDelayed(this, 5 * 60 * 1000L);
                }
            }
        }, 5 * 60 * 1000L);
    }

    // ==================== ARABIC DIGITS & ARABIC NAME TRANSLITERATION ====================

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

    private String transliterateArabicName(String input) {
        if (input == null || input.trim().isEmpty()) return "";
        if (!isSettingEnabled(SET_ARABIC_NAME, true)) return input.trim();
        boolean hasArabic = false;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c >= 0x0600 && c <= 0x06FF) { hasArabic = true; break; }
        }
        if (!hasArabic) return input.trim();

        Map<String, String> commonNames = new LinkedHashMap<>();
        commonNames.put("محمد", "MOHAMED");
        commonNames.put("احمد", "AHMED");
        commonNames.put("أحمد", "AHMED");
        commonNames.put("محمود", "MAHMOUD");
        commonNames.put("مصطفى", "MOSTAFA");
        commonNames.put("مصطفي", "MOSTAFA");
        commonNames.put("يوسف", "YOUSSEF");
        commonNames.put("عبدالله", "ABDALLAH");
        commonNames.put("عبدالرحمن", "ABDELRAHMAN");
        commonNames.put("ابراهيم", "IBRAHIM");
        commonNames.put("إبراهيم", "IBRAHIM");
        commonNames.put("خالد", "KHALED");
        commonNames.put("عمر", "OMAR");
        commonNames.put("علي", "ALI");
        commonNames.put("على", "ALI");
        commonNames.put("حسن", "HASSAN");
        commonNames.put("حسين", "HUSSEIN");
        commonNames.put("طارق", "TAREK");
        commonNames.put("كريم", "KARIM");
        commonNames.put("سارة", "SARA");
        commonNames.put("ساره", "SARA");
        commonNames.put("فاطمة", "FATMA");
        commonNames.put("فاطمه", "FATMA");
        commonNames.put("مريم", "MARIAM");
        commonNames.put("نور", "NOUR");
        commonNames.put("منى", "MONA");
        commonNames.put("مني", "MONA");
        commonNames.put("هبة", "HEBA");
        commonNames.put("هبه", "HEBA");
        commonNames.put("آية", "AYA");
        commonNames.put("ايه", "AYA");
        commonNames.put("السيد", "ELSAYED");
        commonNames.put("سيد", "SAYED");

        String[] words = input.trim().split("\\s+");
        StringBuilder out = new StringBuilder();
        for (int w = 0; w < words.length; w++) {
            if (w > 0) out.append(" ");
            String word = words[w];
            if (commonNames.containsKey(word)) {
                out.append(commonNames.get(word));
            } else {
                for (int i = 0; i < word.length(); i++) {
                    char c = word.charAt(i);
                    switch (c) {
                        case 'ا': case 'أ': case 'إ': case 'آ': out.append("A"); break;
                        case 'ب': out.append("B"); break;
                        case 'ت': case 'ة': out.append("T"); break;
                        case 'ث': out.append("TH"); break;
                        case 'ج': out.append("G"); break;
                        case 'ح': case 'ه': out.append("H"); break;
                        case 'خ': out.append("KH"); break;
                        case 'د': out.append("D"); break;
                        case 'ذ': case 'ز': case 'ظ': out.append("Z"); break;
                        case 'ر': out.append("R"); break;
                        case 'س': case 'ص': out.append("S"); break;
                        case 'ش': out.append("SH"); break;
                        case 'ض': out.append("D"); break;
                        case 'ط': out.append("T"); break;
                        case 'ع': out.append("A"); break;
                        case 'غ': out.append("GH"); break;
                        case 'ف': out.append("F"); break;
                        case 'ق': out.append("Q"); break;
                        case 'ك': out.append("K"); break;
                        case 'ل': out.append("L"); break;
                        case 'م': out.append("M"); break;
                        case 'ن': out.append("N"); break;
                        case 'و': out.append("O"); break;
                        case 'ي': case 'ى': out.append("Y"); break;
                        default: out.append(c); break;
                    }
                }
            }
        }
        return out.toString().trim();
    }

    // ==================== STUDY WATCHER ====================

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    WATCHER_CHANNEL_ID, "مراقب نزول الفحوصات", NotificationManager.IMPORTANCE_HIGH);
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.createNotificationChannel(ch);
        }
    }

    private void sendWatcherNotification(String title, String body) {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            Intent intent = new Intent(this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pi = PendingIntent.getActivity(this, 303, intent, flags);

            Notification.Builder nb = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    ? new Notification.Builder(this, WATCHER_CHANNEL_ID)
                    : new Notification.Builder(this);
            nb.setContentTitle(title)
                    .setContentText(body)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setAutoCancel(true)
                    .setContentIntent(pi);
            nm.notify(303, nb.build());
        } catch (Exception ignored) {
        }
    }

    private void toggleStudyWatcher() {
        if (isWatching) {
            stopStudyWatcher();
            Toast.makeText(this, "تم إيقاف مراقبة الفحص", Toast.LENGTH_SHORT).show();
            return;
        }
        String rawId = normalizeDigits(etPatientId.getText().toString());
        if (rawId.isEmpty()) {
            Toast.makeText(this, "أدخل كود المريض أولاً لتشغيل المراقبة", Toast.LENGTH_SHORT).show();
            etPatientId.requestFocus();
            return;
        }
        if (isExtracting) {
            Toast.makeText(this, "أوقف الاستخراج الحالي أولاً", Toast.LENGTH_SHORT).show();
            return;
        }
        watchingPatientId = rawId.split("[\\s,]+")[0].trim();
        isWatching = true;
        watchAttempts = 0;
        btnWatchStudy.setText("إيقاف المراقبة (" + watchingPatientId + ")");
        btnWatchStudy.setBackground(roundedBg(Color.parseColor("#B91C1C"), 12, 0, 0));
        progressCard.setVisibility(View.VISIBLE);
        tvProgressStatus.setText("جاري مراقبة نزول الفحص " + watchingPatientId + "...");
        runWatcherCycle();
    }

    private void runWatcherCycle() {
        if (!isWatching) return;
        watchAttempts++;
        tvProgressStatus.setText("مراقبة الكود " + watchingPatientId + " (محاولة #" + watchAttempts + ")...");
        String watchUrl = BASE_LIST + "?patientid=" + encode(watchingPatientId);
        bgWebView.stopLoading();
        bgWebView.loadUrl("about:blank");
        watcherHandler.postDelayed(() -> {
            if (isWatching) bgWebView.loadUrl(watchUrl);
        }, 200);
    }

    private void stopStudyWatcher() {
        isWatching = false;
        watcherHandler.removeCallbacksAndMessages(null);
        if (btnWatchStudy != null) {
            btnWatchStudy.setText("مراقبة نزول الفحص");
            btnWatchStudy.setBackground(roundedBg(Color.parseColor("#0F766E"), 12, 0, 0));
        }
        if (!isExtracting && progressCard != null) {
            progressCard.setVisibility(View.GONE);
        }
    }

    // ==================== SMART CACHE & BATCH SHARE ====================

    private JSONObject findExistingShareInHistory(String patientId) {
        if (patientId == null || patientId.isEmpty()) return null;
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_HISTORY, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.optJSONObject(i);
                if (obj != null
                        && patientId.equalsIgnoreCase(obj.optString("id", "").trim())
                        && !obj.optString("share_link", "").isEmpty()) {
                    return obj;
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private void startBatchOrSingleShare() {
        if (isExtracting) {
            Toast.makeText(this, "جاري الاستخراج — يمكنك الضغط على إيقاف لتغيير الكود", Toast.LENGTH_SHORT).show();
            return;
        }
        if (isWatching) stopStudyWatcher();

        String rawId = normalizeDigits(etPatientId.getText().toString());
        if (rawId.isEmpty()) {
            Toast.makeText(this, "من فضلك أدخل رقم المريض أولاً", Toast.LENGTH_SHORT).show();
            etPatientId.requestFocus();
            return;
        }
        etPatientId.setText(rawId);

        String[] parts = rawId.split("[\\s,]+");
        List<String> validIds = new ArrayList<>();
        for (String p : parts) {
            if (!p.trim().isEmpty()) validIds.add(p.trim());
        }
        if (validIds.isEmpty()) return;

        // Single ID: check Smart Cache first
        if (validIds.size() == 1 && isSettingEnabled(SET_SMART_CACHE, true)) {
            JSONObject cached = findExistingShareInHistory(validIds.get(0));
            if (cached != null) {
                String cLink = cached.optString("share_link", "");
                String cName = cached.optString("name", "");
                String cMod = cached.optString("modality", "");
                String cDate = cached.optString("study_date", "");
                new AlertDialog.Builder(this)
                        .setTitle("الرابط موجود بالفعل في السجل")
                        .setMessage("تم استخراج رابط للمريض " + (!cName.isEmpty() ? cName : validIds.get(0)) + " مسبقاً.\nهل تريد نسخه الآن أم إعادة استخراجه؟")
                        .setPositiveButton("نسخ الرابط", (d1, w) -> copyToClipboard(cLink))
                        .setNeutralButton("واتساب", (d1, w) -> shareToWhatsApp(buildShareMessage(cName, validIds.get(0), cMod, cDate, cLink)))
                        .setNegativeButton("إعادة استخراج", (d1, w) -> beginSingleExtraction(validIds.get(0)))
                        .show();
                return;
            }
        }

        batchQueue.clear();
        batchResults.clear();
        if (validIds.size() > 1) {
            isBatchMode = true;
            batchQueue.addAll(validIds);
            Toast.makeText(this, "بدء الاستخراج الجماعي لـ " + validIds.size() + " فحوصات...", Toast.LENGTH_SHORT).show();
            processNextBatchItem();
        } else {
            isBatchMode = false;
            beginSingleExtraction(validIds.get(0));
        }
    }

    private void processNextBatchItem() {
        if (batchQueue.isEmpty()) {
            isBatchMode = false;
            resetExtractButton();
            if (!batchResults.isEmpty()) {
                String combined = TextUtils.join("\n\n", batchResults);
                copyToClipboard(combined);
                new AlertDialog.Builder(this)
                        .setTitle("اكتمل الاستخراج الجماعي (" + batchResults.size() + ")")
                        .setMessage("تم نسخ جميع الروابط في رسالة واحدة.")
                        .setPositiveButton("إرسال واتساب", (d1, w) -> shareToWhatsApp(combined))
                        .setNegativeButton("إغلاق", null)
                        .show();
            }
            return;
        }
        String nextId = batchQueue.remove(0);
        beginSingleExtraction(nextId);
    }

    private void beginSingleExtraction(String patientId) {
        currentPatientId = patientId;
        currentPatientName = "";
        currentStudyModality = "";
        currentStudyDate = "";

        try {
            String encoded = URLEncoder.encode(patientId, StandardCharsets.UTF_8.name());
            currentTargetUrl = BASE_LIST + "?patientid=" + encoded;
            isExtracting = true;
            btnShareViewer.setEnabled(false);
            btnShareViewer.setAlpha(0.6f);
            progressCard.setVisibility(View.VISIBLE);
            String prefix = isBatchMode ? "[جماعي] " : "";
            tvProgressStatus.setText(prefix + "جاري فتح قائمة المريض " + patientId + "...");
            tvBgStatus.setText(prefix + "جاري فتح قائمة المريض " + patientId + "...");

            bgWebView.stopLoading();
            bgWebView.loadUrl("about:blank");
            handler.postDelayed(() -> {
                if (isExtracting) bgWebView.loadUrl(currentTargetUrl);
            }, 150);
        } catch (Exception e) {
            resetExtractButton();
            Toast.makeText(this, "حدث خطأ أثناء بدء الاستخراج", Toast.LENGTH_SHORT).show();
        }
    }

    // ==================== UPDATE CHECKER & DIRECT APK INSTALL ====================

    private String getAppVersionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "3.5";
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private void registerUpdateDownloadReceiver() {
        updateDownloadReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                long id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L);
                if (id == activeUpdateDownloadId && id != -1L) {
                    activeUpdateDownloadId = -1L;
                    installDownloadedApk(id);
                }
            }
        };
        try {
            IntentFilter filter = new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(updateDownloadReceiver, filter, Context.RECEIVER_EXPORTED);
            } else {
                registerReceiver(updateDownloadReceiver, filter);
            }
        } catch (Exception ignored) {
        }
    }

    private void installDownloadedApk(long downloadId) {
        try {
            if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
                Toast.makeText(this, "فعّل خيار السماح بتثبيت التطبيقات لـ SONIC KEM", Toast.LENGTH_LONG).show();
                Intent permIntent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + getPackageName()));
                startActivity(permIntent);
                return;
            }
            DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) return;
            Uri apkUri = dm.getUriForDownloadedFile(downloadId);
            if (apkUri == null) {
                Toast.makeText(this, "تعذر العثور على ملف التحديث", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent installIntent = new Intent(Intent.ACTION_VIEW);
            installIntent.setDataAndType(apkUri, "application/vnd.android.package-archive");
            installIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(installIntent);
        } catch (Exception e) {
            Toast.makeText(this, "افتح الإشعار لتثبيت التحديث", Toast.LENGTH_LONG).show();
        }
    }

    private void downloadUpdateApk(String apkUrl, String versionName) {
        if (apkUrl == null || !apkUrl.toLowerCase(Locale.US).endsWith(".apk")) {
            openExternalBrowser(apkUrl);
            return;
        }
        try {
            DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) { openExternalBrowser(apkUrl); return; }
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(apkUrl));
            req.setTitle("تحديث SONIC KEM v" + versionName);
            req.setDescription("جاري تحميل الإصدار الجديد...");
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setMimeType("application/vnd.android.package-archive");
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,
                    "SONIC-KEM-v" + versionName + ".apk");
            activeUpdateDownloadId = dm.enqueue(req);
            Toast.makeText(this, "جاري تحميل التحديث... ستفتح شاشة التثبيت تلقائياً", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            openExternalBrowser(apkUrl);
        }
    }

    private void checkForGitHubUpdate(boolean showUpToDateToast) {
        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                String currentVersion = getAppVersionName();
                URL url = new URL(GITHUB_RELEASES_API);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(7000);
                conn.setReadTimeout(7000);
                conn.setRequestProperty("Accept", "application/vnd.github+json");
                conn.setRequestProperty("User-Agent", "SONIC-KEM-App");

                if (conn.getResponseCode() != 200) {
                    if (showUpToDateToast) {
                        runOnUiThread(() -> Toast.makeText(MainActivity.this,
                                "تعذر فحص التحديثات حالياً", Toast.LENGTH_SHORT).show());
                    }
                    return;
                }

                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                br.close();

                JSONObject json = new JSONObject(sb.toString());
                String tagName = json.optString("tag_name", "").trim();
                String latestVersion = tagName.replaceFirst("^[vV]", "");
                String releaseNotes = json.optString("body", "تحديث جديد متاح للتطبيق.");
                String downloadUrl = json.optString("html_url", "");

                JSONArray assets = json.optJSONArray("assets");
                if (assets != null) {
                    for (int i = 0; i < assets.length(); i++) {
                        JSONObject asset = assets.optJSONObject(i);
                        if (asset != null && asset.optString("name", "").endsWith(".apk")) {
                            downloadUrl = asset.optString("browser_download_url", downloadUrl);
                            break;
                        }
                    }
                }

                if (!latestVersion.isEmpty() && !latestVersion.equals(currentVersion)) {
                    final String finalUrl = downloadUrl;
                    final String finalVer = latestVersion;
                    final String finalNotes = releaseNotes;
                    runOnUiThread(() -> new AlertDialog.Builder(MainActivity.this)
                            .setTitle("تحديث جديد متاح (v" + finalVer + ")")
                            .setMessage(finalNotes)
                            .setPositiveButton("تحميل وتثبيت", (dialog, which) -> downloadUpdateApk(finalUrl, finalVer))
                            .setNegativeButton("لاحقاً", null)
                            .show());
                } else if (showUpToDateToast) {
                    runOnUiThread(() -> Toast.makeText(MainActivity.this,
                            "التطبيق محدّث على آخر إصدار (v" + currentVersion + ")", Toast.LENGTH_SHORT).show());
                }
            } catch (Exception ignored) {
                if (showUpToDateToast) {
                    runOnUiThread(() -> Toast.makeText(MainActivity.this,
                            "تعذر الاتصال بالإنترنت لفحص التحديثات", Toast.LENGTH_SHORT).show());
                }
            } finally {
                if (conn != null) conn.disconnect();
            }
        }).start();
    }

    // ==================== UI HELPERS & MAIN LAYOUT ====================

    private int dp(int val) { return (int) (val * d); }

    private GradientDrawable roundedBg(int color, int radiusDp, int strokeColor, int strokeDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(color);
        gd.setCornerRadius(dp(radiusDp));
        if (strokeDp > 0) gd.setStroke(dp(strokeDp), strokeColor);
        return gd;
    }

    private GradientDrawable gradientBg(int startColor, int endColor, int radiusDp) {
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT, new int[]{startColor, endColor});
        gd.setCornerRadius(dp(radiusDp));
        return gd;
    }

    private void buildProUI() {
        FrameLayout rootFrame = new FrameLayout(this);
        rootFrame.setBackgroundColor(Color.parseColor("#0B1120"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(Color.parseColor("#111827"));
        header.setPadding(dp(12), dp(10), dp(12), dp(10));

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(dp(36), dp(36));
        logoLp.setMarginEnd(dp(8));
        logo.setLayoutParams(logoLp);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        titleCol.setOnClickListener(v -> {
            Toast.makeText(this, "جاري فحص التحديثات والسيرفر...", Toast.LENGTH_SHORT).show();
            pingPacsServer();
            checkForGitHubUpdate(true);
        });

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvTitle = new TextView(this);
        tvTitle.setText("SONIC KEM");
        tvTitle.setTextColor(Color.parseColor("#F8FAFC"));
        tvTitle.setTextSize(15.5f);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setSingleLine(true);

        TextView tvVer = new TextView(this);
        tvVer.setText("v" + getAppVersionName());
        tvVer.setTextColor(Color.parseColor("#38BDF8"));
        tvVer.setTextSize(9.5f);
        tvVer.setTypeface(null, Typeface.BOLD);
        tvVer.setBackground(roundedBg(Color.parseColor("#0F172A"), 6, Color.parseColor("#1E3A8A"), 1));
        tvVer.setPadding(dp(5), dp(1), dp(5), dp(1));
        LinearLayout.LayoutParams verLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        verLp.setMarginStart(dp(5));
        tvVer.setLayoutParams(verLp);

        serverDot = new View(this);
        serverDot.setBackground(roundedBg(Color.parseColor("#F59E0B"), 10, 0, 0));
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(9), dp(9));
        dotLp.setMarginStart(dp(6));
        serverDot.setLayoutParams(dotLp);

        titleRow.addView(tvTitle);
        titleRow.addView(tvVer);
        titleRow.addView(serverDot);

        tvSessionBadge = new TextView(this);
        tvSessionBadge.setText("جاري فحص السيرفر...");
        tvSessionBadge.setTextColor(Color.parseColor("#64748B"));
        tvSessionBadge.setTextSize(10.5f);
        tvSessionBadge.setSingleLine(true);

        titleCol.addView(titleRow);
        titleCol.addView(tvSessionBadge);

        Button btnSettings = new Button(this);
        btnSettings.setText("⚙");
        btnSettings.setTextColor(Color.parseColor("#38BDF8"));
        btnSettings.setTextSize(16f);
        btnSettings.setBackground(roundedBg(Color.parseColor("#1E293B"), 10, Color.parseColor("#334155"), 1));
        btnSettings.setPadding(0, 0, 0, 0);
        LinearLayout.LayoutParams bgBtnLp = new LinearLayout.LayoutParams(dp(36), dp(34));
        bgBtnLp.setMarginEnd(dp(6));
        btnSettings.setLayoutParams(bgBtnLp);
        btnSettings.setOnClickListener(v -> showSettingsDialog());

        LinearLayout modeToggle = new LinearLayout(this);
        modeToggle.setOrientation(LinearLayout.HORIZONTAL);
        modeToggle.setBackground(roundedBg(Color.parseColor("#0B1120"), 10, Color.parseColor("#334155"), 1));
        modeToggle.setPadding(dp(3), dp(3), dp(3), dp(3));

        btnModeInternal = new TextView(this);
        btnModeInternal.setText("داخلي");
        btnModeInternal.setTextSize(11f);
        btnModeInternal.setTypeface(null, Typeface.BOLD);
        btnModeInternal.setGravity(Gravity.CENTER);
        btnModeInternal.setPadding(dp(8), dp(5), dp(8), dp(5));
        btnModeInternal.setOnClickListener(v -> setBrowserMode(true));

        btnModeExternal = new TextView(this);
        btnModeExternal.setText("خارجي");
        btnModeExternal.setTextSize(11f);
        btnModeExternal.setTypeface(null, Typeface.BOLD);
        btnModeExternal.setGravity(Gravity.CENTER);
        btnModeExternal.setPadding(dp(8), dp(5), dp(8), dp(5));
        btnModeExternal.setOnClickListener(v -> setBrowserMode(false));

        modeToggle.addView(btnModeInternal);
        modeToggle.addView(btnModeExternal);

        header.addView(logo);
        header.addView(titleCol);
        header.addView(btnSettings);
        header.addView(modeToggle);
        root.addView(header);

        // Tabs
        LinearLayout tabWrap = new LinearLayout(this);
        tabWrap.setBackgroundColor(Color.parseColor("#111827"));
        tabWrap.setPadding(dp(16), dp(4), dp(16), dp(14));

        LinearLayout tabBar = new LinearLayout(this);
        tabBar.setOrientation(LinearLayout.HORIZONTAL);
        tabBar.setBackground(roundedBg(Color.parseColor("#0B1120"), 12, Color.parseColor("#1E293B"), 1));
        tabBar.setPadding(dp(4), dp(4), dp(4), dp(4));
        tabBar.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(44)));

        tabSearch = new TextView(this);
        tabSearch.setText("البحث والمشاركة");
        tabSearch.setGravity(Gravity.CENTER);
        tabSearch.setTextSize(14f);
        tabSearch.setTypeface(null, Typeface.BOLD);
        tabSearch.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        tabSearch.setOnClickListener(v -> switchTab(true));

        tabHistory = new TextView(this);
        tabHistory.setText("السجل (0)");
        tabHistory.setGravity(Gravity.CENTER);
        tabHistory.setTextSize(14f);
        tabHistory.setTypeface(null, Typeface.BOLD);
        tabHistory.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        tabHistory.setOnClickListener(v -> switchTab(false));

        tabBar.addView(tabSearch);
        tabBar.addView(tabHistory);
        tabWrap.addView(tabBar);
        root.addView(tabWrap);

        FrameLayout contentFrame = new FrameLayout(this);
        contentFrame.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        buildSearchPage(contentFrame);
        buildHistoryPage(contentFrame);

        root.addView(contentFrame);
        rootFrame.addView(root);
        setContentView(rootFrame);
    }

    private void setBrowserMode(boolean internal) {
        useInternalBrowser = internal;
        prefs.edit().putBoolean(KEY_USE_INTERNAL, internal).apply();
        refreshBrowserToggleStyles();
        Toast.makeText(this, internal ? "تم التبديل إلى المتصفح الداخلي" : "تم التبديل إلى المتصفح الخارجي", Toast.LENGTH_SHORT).show();
    }

    private void refreshBrowserToggleStyles() {
        if (btnModeInternal == null || btnModeExternal == null) return;
        if (useInternalBrowser) {
            btnModeInternal.setBackground(roundedBg(Color.parseColor("#059669"), 8, 0, 0));
            btnModeInternal.setTextColor(Color.WHITE);
            btnModeExternal.setBackground(null);
            btnModeExternal.setTextColor(Color.parseColor("#94A3B8"));
        } else {
            btnModeExternal.setBackground(roundedBg(Color.parseColor("#2563EB"), 8, 0, 0));
            btnModeExternal.setTextColor(Color.WHITE);
            btnModeInternal.setBackground(null);
            btnModeInternal.setTextColor(Color.parseColor("#94A3B8"));
        }
    }

    @SuppressLint({"SetJavaScriptEnabled", "JavascriptInterface"})
    private void setupInternalBrowserOverlay() {
        webOverlay = new LinearLayout(this);
        webOverlay.setOrientation(LinearLayout.VERTICAL);
        webOverlay.setBackgroundColor(Color.parseColor("#0B1120"));
        webOverlay.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        webOverlay.setVisibility(View.GONE);

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setBackgroundColor(Color.parseColor("#111827"));
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(8), dp(10), dp(8), dp(10));

        Button btnCloseWeb = new Button(this);
        btnCloseWeb.setText("رجوع");
        btnCloseWeb.setAllCaps(false);
        btnCloseWeb.setTextColor(Color.parseColor("#F8FAFC"));
        btnCloseWeb.setTextSize(12f);
        btnCloseWeb.setBackground(roundedBg(Color.parseColor("#1E293B"), 10, Color.parseColor("#334155"), 1));
        btnCloseWeb.setPadding(dp(10), 0, dp(10), 0);
        btnCloseWeb.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(36)));
        btnCloseWeb.setOnClickListener(v -> closeInternalBrowser());

        tvWebTitle = new TextView(this);
        tvWebTitle.setText("SONIC KEM");
        tvWebTitle.setTextColor(Color.parseColor("#FDE68A"));
        tvWebTitle.setTextSize(12.5f);
        tvWebTitle.setTypeface(null, Typeface.BOLD);
        tvWebTitle.setGravity(Gravity.CENTER);
        tvWebTitle.setMaxLines(1);
        tvWebTitle.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tLp.setMargins(dp(5), 0, dp(5), 0);
        tvWebTitle.setLayoutParams(tLp);

        Button btnShareFromWeb = new Button(this);
        btnShareFromWeb.setText("مشاركة");
        btnShareFromWeb.setAllCaps(false);
        btnShareFromWeb.setTextColor(Color.WHITE);
        btnShareFromWeb.setTextSize(11.5f);
        btnShareFromWeb.setTypeface(null, Typeface.BOLD);
        btnShareFromWeb.setBackground(roundedBg(Color.parseColor("#7C3AED"), 10, 0, 0));
        btnShareFromWeb.setPadding(dp(9), 0, dp(9), 0);
        LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(36));
        swLp.setMarginEnd(dp(5));
        btnShareFromWeb.setLayoutParams(swLp);
        btnShareFromWeb.setOnClickListener(v -> {
            if (internalWebView != null) internalWebView.evaluateJavascript(EXTRACT_ID_FOR_SHARE_JS, null);
        });

        Button btnReloadWeb = new Button(this);
        btnReloadWeb.setText("↻");
        btnReloadWeb.setTextColor(Color.parseColor("#38BDF8"));
        btnReloadWeb.setTextSize(15f);
        btnReloadWeb.setBackground(roundedBg(Color.parseColor("#1E293B"), 10, Color.parseColor("#334155"), 1));
        btnReloadWeb.setPadding(0, 0, 0, 0);
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(dp(34), dp(36));
        rLp.setMarginEnd(dp(5));
        btnReloadWeb.setLayoutParams(rLp);
        btnReloadWeb.setOnClickListener(v -> { if (internalWebView != null) internalWebView.reload(); });

        Button btnOpenExt = new Button(this);
        btnOpenExt.setText("خارجي");
        btnOpenExt.setAllCaps(false);
        btnOpenExt.setTextColor(Color.WHITE);
        btnOpenExt.setTextSize(11.5f);
        btnOpenExt.setTypeface(null, Typeface.BOLD);
        btnOpenExt.setBackground(roundedBg(Color.parseColor("#2563EB"), 10, 0, 0));
        btnOpenExt.setPadding(dp(8), 0, dp(8), 0);
        btnOpenExt.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(36)));
        btnOpenExt.setOnClickListener(v -> {
            String urlToOpen = (internalWebView != null && internalWebView.getUrl() != null && !internalWebView.getUrl().equals("about:blank"))
                    ? internalWebView.getUrl() : currentWebUrl;
            openExternalBrowser(urlToOpen);
        });

        topBar.addView(btnCloseWeb);
        topBar.addView(tvWebTitle);
        topBar.addView(btnShareFromWeb);
        topBar.addView(btnReloadWeb);
        topBar.addView(btnOpenExt);

        webProgressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        webProgressBar.setMax(100);
        webProgressBar.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(3)));
        webProgressBar.setVisibility(View.GONE);

        internalWebView = new WebView(this);
        internalWebView.setBackgroundColor(Color.parseColor("#0B1120"));
        internalWebView.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        internalWebView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            cm.setAcceptThirdPartyCookies(internalWebView, true);
        }

        WebSettings ws = internalWebView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setDatabaseEnabled(true);
        ws.setCacheMode(WebSettings.LOAD_DEFAULT);
        ws.setBuiltInZoomControls(true);
        ws.setDisplayZoomControls(false);
        ws.setUseWideViewPort(true);
        ws.setLoadWithOverviewMode(true);
        ws.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);

        internalWebView.addJavascriptInterface(new FastJsBridge(), "AndroidFastBridge");
        internalWebView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (webProgressBar == null) return;
                if (newProgress < 100 && webOverlay.getVisibility() == View.VISIBLE) {
                    webProgressBar.setVisibility(View.VISIBLE);
                    webProgressBar.setProgress(newProgress);
                } else {
                    webProgressBar.setVisibility(View.GONE);
                }
            }
        });
        internalWebView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                if (url == null || url.equals("about:blank")) return;
                CookieManager.getInstance().flush();
                updateSessionBadge(true);
                handler.postDelayed(() -> {
                    if (internalWebView != null && webOverlay.getVisibility() == View.VISIBLE) {
                        String safeQ = pendingFallbackQuery.replace("'", "");
                        String safeF = pendingFallbackField.replace("'", "");
                        String js = EXTRACT_NAME_JS_TEMPLATE
                                .replace("__FB_QUERY__", safeQ)
                                .replace("__FB_FIELD__", safeF);
                        internalWebView.evaluateJavascript(js, null);
                    }
                }, 900);
            }
        });

        webOverlay.addView(topBar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        webOverlay.addView(webProgressBar);
        webOverlay.addView(internalWebView);

        addContentView(webOverlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
    }

    @SuppressLint({"SetJavaScriptEnabled", "JavascriptInterface"})
    private void setupBackgroundWebView() {
        bgOverlay = new LinearLayout(this);
        bgOverlay.setOrientation(LinearLayout.VERTICAL);
        bgOverlay.setBackgroundColor(Color.parseColor("#0B1120"));
        bgOverlay.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        bgOverlay.setVisibility(View.INVISIBLE);

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setBackgroundColor(Color.parseColor("#111827"));
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(10), dp(10), dp(10), dp(10));

        Button btnHideBg = new Button(this);
        btnHideBg.setText("إخفاء");
        btnHideBg.setAllCaps(false);
        btnHideBg.setTextColor(Color.parseColor("#F8FAFC"));
        btnHideBg.setTextSize(13f);
        btnHideBg.setBackground(roundedBg(Color.parseColor("#1E293B"), 10, Color.parseColor("#334155"), 1));
        btnHideBg.setPadding(dp(14), 0, dp(14), 0);
        btnHideBg.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(38)));
        btnHideBg.setOnClickListener(v -> bgOverlay.setVisibility(View.INVISIBLE));

        tvBgStatus = new TextView(this);
        tvBgStatus.setText("شاشة الخلفية");
        tvBgStatus.setTextColor(Color.parseColor("#38BDF8"));
        tvBgStatus.setTextSize(12f);
        tvBgStatus.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        statusLp.setMargins(dp(6), 0, dp(6), 0);
        tvBgStatus.setLayoutParams(statusLp);

        Button btnRetryBg = new Button(this);
        btnRetryBg.setText("استخراج الآن");
        btnRetryBg.setAllCaps(false);
        btnRetryBg.setTextColor(Color.WHITE);
        btnRetryBg.setTextSize(13f);
        btnRetryBg.setTypeface(null, Typeface.BOLD);
        btnRetryBg.setBackground(roundedBg(Color.parseColor("#10B981"), 10, 0, 0));
        btnRetryBg.setPadding(dp(12), 0, dp(12), 0);
        btnRetryBg.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(38)));
        btnRetryBg.setOnClickListener(v -> { isExtracting = true; injectBgScript(); });

        topBar.addView(btnHideBg);
        topBar.addView(tvBgStatus);
        topBar.addView(btnRetryBg);

        bgWebView = new WebView(this);
        bgWebView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        bgOverlay.addView(topBar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        bgOverlay.addView(bgWebView);

        addContentView(bgOverlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        CookieManager cookieManager = CookieManager.getInstance();
        cookieManager.setAcceptCookie(true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            cookieManager.setAcceptThirdPartyCookies(bgWebView, true);
        }

        WebSettings settings = bgWebView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);

        bgWebView.addJavascriptInterface(new BgBridge(), "AndroidBgBridge");
        bgWebView.setWebChromeClient(new WebChromeClient());
        bgWebView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                if (url == null || url.equals("about:blank")) return;
                CookieManager.getInstance().flush();
                updateSessionBadge(true);
                if (isExtracting) {
                    handler.postDelayed(() -> injectBgScript(), 1000);
                } else if (isWatching) {
                    watcherHandler.postDelayed(() -> {
                        if (isWatching && bgWebView != null) {
                            bgWebView.evaluateJavascript(WATCHER_CHECK_JS, null);
                        }
                    }, 2200);
                }
            }
        });
    }

    private void showBackgroundOverlay() {
        bgOverlay.setVisibility(View.VISIBLE);
        if (bgWebView.getUrl() == null || bgWebView.getUrl().equals("about:blank")) {
            bgWebView.loadUrl(PACS_HOST);
        }
    }

    private void cancelBackgroundExtraction() {
        isExtracting = false;
        isBatchMode = false;
        batchQueue.clear();
        stopStudyWatcher();
        handler.removeCallbacksAndMessages(null);
        if (bgWebView != null) {
            bgWebView.evaluateJavascript("window.__sonicShareRunning = false;", null);
            bgWebView.stopLoading();
            bgWebView.loadUrl("about:blank");
        }
        bgOverlay.setVisibility(View.INVISIBLE);
        resetExtractButton();
        Toast.makeText(this, "تم إيقاف العملية", Toast.LENGTH_SHORT).show();
    }

    private void injectBgScript() {
        if (!isExtracting || bgWebView == null) return;
        String safeUrl = currentTargetUrl.replace("'", "");
        String js = "window.__sonicShareRunning = false; " + BG_SHARE_JS_TEMPLATE.replace("__TARGET_URL__", safeUrl);
        bgWebView.evaluateJavascript(js, null);
    }

    private void resetExtractButton() {
        isExtracting = false;
        if (btnShareViewer != null) {
            btnShareViewer.setEnabled(true);
            btnShareViewer.setAlpha(1f);
        }
        if (!isWatching && progressCard != null) {
            progressCard.setVisibility(View.GONE);
        }
    }

    private void closeInternalBrowser() {
        handler.removeCallbacksAndMessages(null);
        webOverlay.setVisibility(View.GONE);
        if (webProgressBar != null) webProgressBar.setVisibility(View.GONE);
        if (internalWebView != null) {
            internalWebView.evaluateJavascript("if(window.__fastNameTimer) clearInterval(window.__fastNameTimer);", null);
            internalWebView.stopLoading();
            internalWebView.clearHistory();
            internalWebView.loadUrl("about:blank");
        }
    }

    // ==================== JS BRIDGES ====================

    private class FastJsBridge {
        @JavascriptInterface
        public void onPatientNameFound(String name) {
            if (name == null || name.trim().isEmpty()) return;
            final String cleanName = name.trim();
            final String targetUrl = currentWebUrl;
            runOnUiThread(() -> {
                if (webOverlay.getVisibility() != View.VISIBLE) return;
                String headerText = !currentWebId.isEmpty()
                        ? cleanName + " (ID: " + currentWebId + ")"
                        : cleanName + " • " + currentWebTitle;
                tvWebTitle.setText(headerText);
                updateHistoryPatientName(targetUrl, cleanName);
            });
        }

        @JavascriptInterface
        public void onNoItemsFound() {
            runOnUiThread(() -> {
                if (webOverlay.getVisibility() != View.VISIBLE) return;
                tvWebTitle.setText("لا توجد نتائج: " + currentWebTitle);
            });
        }

        @JavascriptInterface
        public void onShareFromInternalBrowser(String detectedId) {
            runOnUiThread(() -> {
                String pid = (detectedId != null && !detectedId.trim().isEmpty())
                        ? detectedId.trim() : currentWebId;
                if (pid == null || pid.isEmpty()) {
                    Toast.makeText(MainActivity.this,
                            "حدد فحصاً من القائمة أولاً أو افتح صفحة تحتوي على كود المريض", Toast.LENGTH_LONG).show();
                    return;
                }
                closeInternalBrowser();
                switchTab(true);
                etPatientId.setText(pid);
                etPatientId.setSelection(pid.length());
                startBatchOrSingleShare();
            });
        }
    }

    private class BgBridge {
        @JavascriptInterface
        public void onStatus(String message) {
            runOnUiThread(() -> {
                if (!isExtracting) return;
                String prefix = isBatchMode ? "[جماعي] " : "";
                tvBgStatus.setText(prefix + message);
                tvProgressStatus.setText(prefix + message);
            });
        }

        @JavascriptInterface
        public void onStudyMetaFound(String name, String mod, String sdate) {
            runOnUiThread(() -> {
                if (!isExtracting) return;
                if (name != null && !name.trim().isEmpty()) currentPatientName = name.trim();
                if (mod != null && !mod.trim().isEmpty()) currentStudyModality = mod.trim();
                if (sdate != null && !sdate.trim().isEmpty()) currentStudyDate = sdate.trim();
                prefs.edit()
                        .putString(KEY_LAST_NAME, currentPatientName)
                        .putString(KEY_LAST_ID, currentPatientId)
                        .putString(KEY_LAST_MOD, currentStudyModality)
                        .putString(KEY_LAST_DATE, currentStudyDate)
                        .apply();
                if (!currentPatientName.isEmpty()) {
                    tvProgressStatus.setText("جاري استخراج رابط: " + currentPatientName);
                }
            });
        }

        @JavascriptInterface
        public void onLoginRequired() {
            runOnUiThread(() -> {
                if (!isExtracting) return;
                tvBgStatus.setText("سجّل الدخول ثم سيكمل التطبيق في الخلفية تلقائياً");
                bgOverlay.setVisibility(View.VISIBLE);
                Toast.makeText(MainActivity.this, "يرجى تسجيل الدخول الآن، وسيكمل التطبيق تلقائياً", Toast.LENGTH_LONG).show();
            });
        }

        @JavascriptInterface
        public void onLoginSuccess() {
            runOnUiThread(() -> {
                bgOverlay.setVisibility(View.INVISIBLE);
                updateSessionBadge(true);
                if (isExtracting) tvProgressStatus.setText("تم تسجيل الدخول، جاري الاستخراج...");
            });
        }

        @JavascriptInterface
        public void onShareUrlFound(String url) {
            runOnUiThread(() -> {
                if (!isExtracting) return;
                bgOverlay.setVisibility(View.INVISIBLE);
                prefs.edit()
                        .putString(KEY_LAST_LINK, url)
                        .putString(KEY_LAST_NAME, currentPatientName)
                        .putString(KEY_LAST_ID, currentPatientId)
                        .putString(KEY_LAST_MOD, currentStudyModality)
                        .putString(KEY_LAST_DATE, currentStudyDate)
                        .apply();
                String viewerUrl = BASE_VIEWER + "?patientid=" + encode(currentPatientId);
                saveToHistory("ID: " + currentPatientId, "Share", viewerUrl,
                        currentPatientId, currentPatientName, url, currentStudyModality, currentStudyDate);
                refreshLastLink();
                CookieManager.getInstance().flush();

                if (isBatchMode) {
                    batchResults.add(buildShareMessage(currentPatientName, currentPatientId,
                            currentStudyModality, currentStudyDate, url));
                    isExtracting = false;
                    handler.postDelayed(MainActivity.this::processNextBatchItem, 500);
                } else {
                    resetExtractButton();
                    copyToClipboard(url);
                }
            });
        }

        @JavascriptInterface
        public void onError(String message) {
            runOnUiThread(() -> {
                if (!isExtracting) return;
                if (isBatchMode) {
                    batchResults.add("ID: " + currentPatientId + " — فشل الاستخراج");
                    isExtracting = false;
                    handler.postDelayed(MainActivity.this::processNextBatchItem, 500);
                } else {
                    resetExtractButton();
                    tvBgStatus.setText(message);
                    Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();
                }
            });
        }

        @JavascriptInterface
        public void onWatcherLoginNeeded() {
            runOnUiThread(() -> {
                if (!isWatching) return;
                bgOverlay.setVisibility(View.VISIBLE);
                Toast.makeText(MainActivity.this, "سجّل الدخول لتكملة مراقبة الفحص", Toast.LENGTH_LONG).show();
            });
        }

        @JavascriptInterface
        public void onWatcherResult(boolean found, String name) {
            runOnUiThread(() -> {
                if (!isWatching) return;
                if (found) {
                    String pid = watchingPatientId;
                    stopStudyWatcher();
                    String msg = "نزل الفحص للكود " + pid + (!TextUtils.isEmpty(name) ? " (" + name + ")" : "");
                    sendWatcherNotification("الفحص جاهز على PACS!", msg);
                    Toast.makeText(MainActivity.this, msg, Toast.LENGTH_LONG).show();
                    if (isSettingEnabled(SET_WATCHER_AUTO, true)) {
                        etPatientId.setText(pid);
                        beginSingleExtraction(pid);
                    }
                } else {
                    watcherHandler.postDelayed(MainActivity.this::runWatcherCycle, 15000);
                }
            });
        }
    }

    // ==================== SEARCH PAGE ====================

    private void buildSearchPage(FrameLayout parent) {
        searchScroll = new ScrollView(this);
        searchScroll.setFillViewport(true);
        searchScroll.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(14), dp(16), dp(24));

        // Main ID, Name & Actions Card
        LinearLayout idCard = new LinearLayout(this);
        idCard.setOrientation(LinearLayout.VERTICAL);
        idCard.setBackground(roundedBg(Color.parseColor("#111827"), 18, Color.parseColor("#1E293B"), 1));
        idCard.setPadding(dp(16), dp(16), dp(16), dp(16));

        idCard.addView(makeLabel("كود المريض (أو عدة أكواد بمسافة للاستخراج الجماعي)"));

        LinearLayout idRow = new LinearLayout(this);
        idRow.setOrientation(LinearLayout.HORIZONTAL);
        idRow.setGravity(Gravity.CENTER_VERTICAL);

        etPatientId = makeInput("مثال: 22114 أو 22114 22230", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        etPatientId.setGravity(Gravity.CENTER);
        etPatientId.setImeOptions(EditorInfo.IME_ACTION_GO);
        etPatientId.setLayoutParams(new LinearLayout.LayoutParams(0, dp(48), 1f));
        etPatientId.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_DONE ||
                (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN)) {
                openViewer();
                return true;
            }
            return false;
        });

        Button btnClearId = new Button(this);
        btnClearId.setText("✕");
        btnClearId.setTextColor(Color.parseColor("#94A3B8"));
        btnClearId.setTextSize(15f);
        btnClearId.setBackground(roundedBg(Color.parseColor("#1E293B"), 12, Color.parseColor("#334155"), 1));
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(dp(42), dp(48));
        cLp.setMarginStart(dp(6));
        btnClearId.setLayoutParams(cLp);
        btnClearId.setOnClickListener(v -> { etPatientId.setText(""); etPatientId.requestFocus(); });

        Button btnPaste = new Button(this);
        btnPaste.setText("لصق");
        btnPaste.setAllCaps(false);
        btnPaste.setTextColor(Color.parseColor("#F8FAFC"));
        btnPaste.setTextSize(13f);
        btnPaste.setTypeface(null, Typeface.BOLD);
        btnPaste.setBackground(roundedBg(Color.parseColor("#1E293B"), 12, Color.parseColor("#334155"), 1));
        LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(dp(58), dp(48));
        pLp.setMarginStart(dp(6));
        btnPaste.setLayoutParams(pLp);
        btnPaste.setOnClickListener(v -> pasteFromClipboard(true));

        idRow.addView(etPatientId);
        idRow.addView(btnClearId);
        idRow.addView(btnPaste);
        idCard.addView(idRow);

        // Quick Patient Name Search Row (supports Arabic -> English)
        LinearLayout nameRow = new LinearLayout(this);
        nameRow.setOrientation(LinearLayout.HORIZONTAL);
        nameRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams nrLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        nrLp.topMargin = dp(8);
        nameRow.setLayoutParams(nrLp);

        etPatientName = makeInput("بحث بالاسم (عربي أو إنجليزي)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        etPatientName.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        etPatientName.setLayoutParams(new LinearLayout.LayoutParams(0, dp(46), 1f));
        etPatientName.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE ||
                (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN)) {
                openListWithFilters();
                return true;
            }
            return false;
        });

        Button btnClearName = new Button(this);
        btnClearName.setText("✕");
        btnClearName.setTextColor(Color.parseColor("#94A3B8"));
        btnClearName.setTextSize(14f);
        btnClearName.setBackground(roundedBg(Color.parseColor("#1E293B"), 12, Color.parseColor("#334155"), 1));
        LinearLayout.LayoutParams cnLp = new LinearLayout.LayoutParams(dp(42), dp(46));
        cnLp.setMarginStart(dp(6));
        btnClearName.setLayoutParams(cnLp);
        btnClearName.setOnClickListener(v -> { etPatientName.setText(""); etPatientName.requestFocus(); });

        nameRow.addView(etPatientName);
        nameRow.addView(btnClearName);
        idCard.addView(nameRow);

        // Open Viewer / List Row
        LinearLayout mainBtns = new LinearLayout(this);
        mainBtns.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams mbLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mbLp.topMargin = dp(12);
        mainBtns.setLayoutParams(mbLp);

        Button btnOpenViewer = new Button(this);
        btnOpenViewer.setText("فتح الفحص (Viewer)");
        btnOpenViewer.setAllCaps(false);
        btnOpenViewer.setTextColor(Color.WHITE);
        btnOpenViewer.setTextSize(13.5f);
        btnOpenViewer.setTypeface(null, Typeface.BOLD);
        btnOpenViewer.setBackground(gradientBg(Color.parseColor("#059669"), Color.parseColor("#10B981"), 12));
        btnOpenViewer.setLayoutParams(new LinearLayout.LayoutParams(0, dp(46), 1f));
        btnOpenViewer.setOnClickListener(v -> openViewer());

        Button btnOpenList = new Button(this);
        btnOpenList.setText("فتح القائمة (List)");
        btnOpenList.setAllCaps(false);
        btnOpenList.setTextColor(Color.WHITE);
        btnOpenList.setTextSize(13.5f);
        btnOpenList.setTypeface(null, Typeface.BOLD);
        btnOpenList.setBackground(gradientBg(Color.parseColor("#1D4ED8"), Color.parseColor("#2563EB"), 12));
        LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(0, dp(46), 1f);
        lLp.setMarginStart(dp(8));
        btnOpenList.setLayoutParams(lLp);
        btnOpenList.setOnClickListener(v -> openListWithFilters());

        mainBtns.addView(btnOpenViewer);
        mainBtns.addView(btnOpenList);
        idCard.addView(mainBtns);

        // Share & Study Watcher Row
        LinearLayout shareRow = new LinearLayout(this);
        shareRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams srLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        srLp.topMargin = dp(10);
        shareRow.setLayoutParams(srLp);

        btnShareViewer = new Button(this);
        btnShareViewer.setText("استخراج رابط Share");
        btnShareViewer.setAllCaps(false);
        btnShareViewer.setTextColor(Color.WHITE);
        btnShareViewer.setTextSize(13f);
        btnShareViewer.setTypeface(null, Typeface.BOLD);
        btnShareViewer.setBackground(gradientBg(Color.parseColor("#7C3AED"), Color.parseColor("#8B5CF6"), 12));
        btnShareViewer.setLayoutParams(new LinearLayout.LayoutParams(0, dp(46), 1.3f));
        btnShareViewer.setOnClickListener(v -> startBatchOrSingleShare());

        btnWatchStudy = new Button(this);
        btnWatchStudy.setText("مراقبة نزول الفحص");
        btnWatchStudy.setAllCaps(false);
        btnWatchStudy.setTextColor(Color.WHITE);
        btnWatchStudy.setTextSize(12f);
        btnWatchStudy.setTypeface(null, Typeface.BOLD);
        btnWatchStudy.setBackground(roundedBg(Color.parseColor("#0F766E"), 12, 0, 0));
        LinearLayout.LayoutParams wLp = new LinearLayout.LayoutParams(0, dp(46), 1f);
        wLp.setMarginStart(dp(8));
        btnWatchStudy.setLayoutParams(wLp);
        btnWatchStudy.setOnClickListener(v -> toggleStudyWatcher());

        shareRow.addView(btnShareViewer);
        shareRow.addView(btnWatchStudy);
        idCard.addView(shareRow);

        // Active Progress & Stop Panel
        progressCard = new LinearLayout(this);
        progressCard.setOrientation(LinearLayout.VERTICAL);
        progressCard.setBackground(roundedBg(Color.parseColor("#0F172A"), 14, Color.parseColor("#334155"), 1));
        progressCard.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams progLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        progLp.topMargin = dp(10);
        progressCard.setLayoutParams(progLp);
        progressCard.setVisibility(View.GONE);

        LinearLayout progRow = new LinearLayout(this);
        progRow.setOrientation(LinearLayout.HORIZONTAL);
        progRow.setGravity(Gravity.CENTER_VERTICAL);

        ProgressBar pb = new ProgressBar(this);
        LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(dp(22), dp(22));
        pbLp.setMarginEnd(dp(10));
        pb.setLayoutParams(pbLp);

        tvProgressStatus = new TextView(this);
        tvProgressStatus.setText("جاري الاستخراج...");
        tvProgressStatus.setTextColor(Color.parseColor("#38BDF8"));
        tvProgressStatus.setTextSize(13f);
        tvProgressStatus.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        progRow.addView(pb);
        progRow.addView(tvProgressStatus);
        progressCard.addView(progRow);

        Button btnCancelShare = new Button(this);
        btnCancelShare.setText("إيقاف / تغيير الكود");
        btnCancelShare.setAllCaps(false);
        btnCancelShare.setTextColor(Color.parseColor("#FCA5A5"));
        btnCancelShare.setTextSize(13f);
        btnCancelShare.setTypeface(null, Typeface.BOLD);
        btnCancelShare.setBackground(roundedBg(Color.parseColor("#450A0A"), 10, Color.parseColor("#DC2626"), 1));
        LinearLayout.LayoutParams cancelLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(38));
        cancelLp.topMargin = dp(10);
        btnCancelShare.setLayoutParams(cancelLp);
        btnCancelShare.setOnClickListener(v -> cancelBackgroundExtraction());
        progressCard.addView(btnCancelShare);

        idCard.addView(progressCard);
        col.addView(idCard);

        // Last Extracted Share Link Card
        lastLinkCard = new LinearLayout(this);
        lastLinkCard.setOrientation(LinearLayout.VERTICAL);
        lastLinkCard.setBackground(roundedBg(Color.parseColor("#064E3B"), 16, Color.parseColor("#10B981"), 1));
        lastLinkCard.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout.LayoutParams resLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        resLp.topMargin = dp(12);
        lastLinkCard.setLayoutParams(resLp);
        lastLinkCard.setVisibility(View.GONE);

        TextView tvResTitle = new TextView(this);
        tvResTitle.setText("آخر رابط Viewer جاهز");
        tvResTitle.setTextColor(Color.parseColor("#6EE7B7"));
        tvResTitle.setTextSize(12f);
        tvResTitle.setTypeface(null, Typeface.BOLD);
        lastLinkCard.addView(tvResTitle);

        tvPatientInfo = new TextView(this);
        tvPatientInfo.setTextColor(Color.parseColor("#FDE68A"));
        tvPatientInfo.setTextSize(14f);
        tvPatientInfo.setTypeface(null, Typeface.BOLD);
        tvPatientInfo.setPadding(0, dp(4), 0, dp(2));
        lastLinkCard.addView(tvPatientInfo);

        tvLastLink = new TextView(this);
        tvLastLink.setTextColor(Color.WHITE);
        tvLastLink.setTextSize(12f);
        tvLastLink.setTextDirection(View.TEXT_DIRECTION_LTR);
        tvLastLink.setMaxLines(2);
        tvLastLink.setEllipsize(TextUtils.TruncateAt.END);
        tvLastLink.setPadding(0, dp(2), 0, dp(10));
        lastLinkCard.addView(tvLastLink);

        LinearLayout resBtns = new LinearLayout(this);
        resBtns.setOrientation(LinearLayout.HORIZONTAL);

        Button btnCopyLast = new Button(this);
        btnCopyLast.setText("نسخ");
        btnCopyLast.setAllCaps(false);
        btnCopyLast.setTextColor(Color.WHITE);
        btnCopyLast.setTextSize(12.5f);
        btnCopyLast.setTypeface(null, Typeface.BOLD);
        btnCopyLast.setBackground(roundedBg(Color.parseColor("#10B981"), 10, 0, 0));
        btnCopyLast.setLayoutParams(new LinearLayout.LayoutParams(0, dp(40), 1f));
        btnCopyLast.setOnClickListener(v -> {
            String link = prefs.getString(KEY_LAST_LINK, "");
            if (!link.isEmpty()) copyToClipboard(link);
        });

        Button btnWaLast = new Button(this);
        btnWaLast.setText("واتساب");
        btnWaLast.setAllCaps(false);
        btnWaLast.setTextColor(Color.WHITE);
        btnWaLast.setTextSize(12.5f);
        btnWaLast.setTypeface(null, Typeface.BOLD);
        btnWaLast.setBackground(roundedBg(Color.parseColor("#16A34A"), 10, 0, 0));
        LinearLayout.LayoutParams waLp = new LinearLayout.LayoutParams(0, dp(40), 1f);
        waLp.setMarginStart(dp(6));
        btnWaLast.setLayoutParams(waLp);
        btnWaLast.setOnClickListener(v -> {
            String link = prefs.getString(KEY_LAST_LINK, "");
            if (!link.isEmpty()) {
                shareToWhatsApp(buildShareMessage(
                        prefs.getString(KEY_LAST_NAME, ""),
                        prefs.getString(KEY_LAST_ID, ""),
                        prefs.getString(KEY_LAST_MOD, ""),
                        prefs.getString(KEY_LAST_DATE, ""),
                        link));
            }
        });

        Button btnSendLast = new Button(this);
        btnSendLast.setText("مشاركة");
        btnSendLast.setAllCaps(false);
        btnSendLast.setTextColor(Color.WHITE);
        btnSendLast.setTextSize(12.5f);
        btnSendLast.setTypeface(null, Typeface.BOLD);
        btnSendLast.setBackground(roundedBg(Color.parseColor("#2563EB"), 10, 0, 0));
        LinearLayout.LayoutParams sendLp = new LinearLayout.LayoutParams(0, dp(40), 1f);
        sendLp.setMarginStart(dp(6));
        btnSendLast.setLayoutParams(sendLp);
        btnSendLast.setOnClickListener(v -> {
            String link = prefs.getString(KEY_LAST_LINK, "");
            if (!link.isEmpty()) {
                shareText(buildShareMessage(
                        prefs.getString(KEY_LAST_NAME, ""),
                        prefs.getString(KEY_LAST_ID, ""),
                        prefs.getString(KEY_LAST_MOD, ""),
                        prefs.getString(KEY_LAST_DATE, ""),
                        link));
            }
        });

        Button btnQrLast = new Button(this);
        btnQrLast.setText("QR");
        btnQrLast.setAllCaps(false);
        btnQrLast.setTextColor(Color.parseColor("#0B1120"));
        btnQrLast.setTextSize(12.5f);
        btnQrLast.setTypeface(null, Typeface.BOLD);
        btnQrLast.setBackground(roundedBg(Color.parseColor("#FDE68A"), 10, 0, 0));
        LinearLayout.LayoutParams qrLp = new LinearLayout.LayoutParams(dp(48), dp(40));
        qrLp.setMarginStart(dp(6));
        btnQrLast.setLayoutParams(qrLp);
        btnQrLast.setOnClickListener(v -> {
            String link = prefs.getString(KEY_LAST_LINK, "");
            if (!link.isEmpty()) {
                showQrDialog(link, prefs.getString(KEY_LAST_NAME, ""), prefs.getString(KEY_LAST_ID, ""));
            }
        });

        resBtns.addView(btnCopyLast);
        resBtns.addView(btnWaLast);
        resBtns.addView(btnSendLast);
        resBtns.addView(btnQrLast);
        lastLinkCard.addView(resBtns);
        col.addView(lastLinkCard);

        // Quick Shortcuts Card
        LinearLayout quickCard = new LinearLayout(this);
        quickCard.setOrientation(LinearLayout.VERTICAL);
        quickCard.setBackground(roundedBg(Color.parseColor("#111827"), 18, Color.parseColor("#1E293B"), 1));
        quickCard.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout.LayoutParams qcLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        qcLp.topMargin = dp(12);
        quickCard.setLayoutParams(qcLp);

        quickCard.addView(makeLabel("اختصارات فورية (بضغطة واحدة)"));

        LinearLayout quickRow1 = new LinearLayout(this);
        quickRow1.setOrientation(LinearLayout.HORIZONTAL);
        quickRow1.addView(makeQuickBtn("فحوصات اليوم", "#0F766E", () ->
                launchUrl(BASE_LIST + "?studydate=today", "فحوصات اليوم", "List", "", "", "", "")));
        Button btnCtToday = makeQuickBtn("CT اليوم", "#0369A1", () ->
                launchUrl(BASE_LIST + "?studydate=today&modality=ct", "فحوصات CT اليوم", "List", "", "", "", ""));
        ((LinearLayout.LayoutParams) btnCtToday.getLayoutParams()).setMarginStart(dp(6));
        quickRow1.addView(btnCtToday);
        Button btnMrToday = makeQuickBtn("MR اليوم", "#4338CA", () ->
                launchUrl(BASE_LIST + "?studydate=today&modality=mr", "فحوصات MR اليوم", "List", "", "", "", ""));
        ((LinearLayout.LayoutParams) btnMrToday.getLayoutParams()).setMarginStart(dp(6));
        quickRow1.addView(btnMrToday);
        quickCard.addView(quickRow1);

        LinearLayout quickRow2 = new LinearLayout(this);
        quickRow2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams qr2Lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        qr2Lp.topMargin = dp(8);
        quickRow2.setLayoutParams(qr2Lp);
        quickRow2.addView(makeQuickBtn("DX اليوم", "#B45309", () ->
                launchUrl(BASE_LIST + "?studydate=today&modality=dx", "فحوصات DX اليوم", "List", "", "", "", "")));
        Button btnCrToday = makeQuickBtn("CR اليوم", "#6D28D9", () ->
                launchUrl(BASE_LIST + "?studydate=today&modality=cr", "فحوصات CR اليوم", "List", "", "", "", ""));
        ((LinearLayout.LayoutParams) btnCrToday.getLayoutParams()).setMarginStart(dp(6));
        quickRow2.addView(btnCrToday);
        quickCard.addView(quickRow2);
        col.addView(quickCard);

        // Advanced Filters Card
        LinearLayout filterCard = new LinearLayout(this);
        filterCard.setOrientation(LinearLayout.VERTICAL);
        filterCard.setBackground(roundedBg(Color.parseColor("#111827"), 18, Color.parseColor("#1E293B"), 1));
        filterCard.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout.LayoutParams fcLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        fcLp.topMargin = dp(12);
        filterCard.setLayoutParams(fcLp);

        LinearLayout filterHeader = new LinearLayout(this);
        filterHeader.setOrientation(LinearLayout.HORIZONTAL);
        filterHeader.setGravity(Gravity.CENTER_VERTICAL);
        filterHeader.setPadding(0, 0, 0, dp(10));

        TextView tvFilterHead = new TextView(this);
        tvFilterHead.setText("فلاتر البحث المتقدم (SonicDICOM)");
        tvFilterHead.setTextColor(Color.parseColor("#38BDF8"));
        tvFilterHead.setTextSize(14f);
        tvFilterHead.setTypeface(null, Typeface.BOLD);
        tvFilterHead.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView btnResetFilters = new TextView(this);
        btnResetFilters.setText("تصفير");
        btnResetFilters.setTextColor(Color.parseColor("#94A3B8"));
        btnResetFilters.setTextSize(12f);
        btnResetFilters.setTypeface(null, Typeface.BOLD);
        btnResetFilters.setBackground(roundedBg(Color.parseColor("#1E293B"), 8, Color.parseColor("#334155"), 1));
        btnResetFilters.setPadding(dp(10), dp(4), dp(10), dp(4));
        btnResetFilters.setOnClickListener(v -> resetAllFilters());

        filterHeader.addView(tvFilterHead);
        filterHeader.addView(btnResetFilters);
        filterCard.addView(filterHeader);

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        etAccession = makeInput("Accession No.", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        etAccession.setLayoutParams(new LinearLayout.LayoutParams(0, dp(46), 1f));
        etBodyPart = makeInput("العضو (Chest, Knee)", InputType.TYPE_CLASS_TEXT);
        LinearLayout.LayoutParams bpLp = new LinearLayout.LayoutParams(0, dp(46), 1f);
        bpLp.setMarginStart(dp(8));
        etBodyPart.setLayoutParams(bpLp);
        row1.addView(etAccession);
        row1.addView(etBodyPart);
        filterCard.addView(row1);

        etStudyDesc = makeInput("وصف الفحص (Brain, Chest, Spine...)", InputType.TYPE_CLASS_TEXT);
        LinearLayout.LayoutParams descLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
        descLp.topMargin = dp(8);
        etStudyDesc.setLayoutParams(descLp);
        filterCard.addView(etStudyDesc);

        TextView lblSex = makeLabel("النوع (Patient Sex)");
        lblSex.setPadding(0, dp(12), 0, dp(6));
        filterCard.addView(lblSex);

        LinearLayout sexRow = new LinearLayout(this);
        sexRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < SEX_OPTIONS.length; i++) {
            final String label = SEX_OPTIONS[i][0];
            final String val = SEX_OPTIONS[i][1];
            TextView chip = makeGridChip(label);
            chip.setTag(val);
            if (i > 0) ((LinearLayout.LayoutParams) chip.getLayoutParams()).setMarginStart(dp(6));
            chip.setOnClickListener(v -> { selectedSex = val; refreshChipStyles(); });
            sexChips.add(chip);
            sexRow.addView(chip);
        }
        filterCard.addView(sexRow);

        TextView lblDate = makeLabel("التاريخ (Study Date)");
        lblDate.setPadding(0, dp(14), 0, dp(6));
        filterCard.addView(lblDate);

        HorizontalScrollView dateScroll = new HorizontalScrollView(this);
        dateScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout dateRow = new LinearLayout(this);
        dateRow.setOrientation(LinearLayout.HORIZONTAL);
        for (String[] opt : DATE_OPTIONS) {
            final String label = opt[0];
            final String val = opt[1];
            TextView chip = makeChip(label);
            chip.setTag(val);
            chip.setOnClickListener(v -> {
                selectedDate = val;
                dateRangeRow.setVisibility("range".equals(val) ? View.VISIBLE : View.GONE);
                refreshChipStyles();
            });
            dateChips.add(chip);
            dateRow.addView(chip);
        }
        dateScroll.addView(dateRow);
        filterCard.addView(dateScroll);

        dateRangeRow = new LinearLayout(this);
        dateRangeRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams drLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        drLp.topMargin = dp(8);
        dateRangeRow.setLayoutParams(drLp);
        dateRangeRow.setVisibility(View.GONE);

        btnDateFrom = new Button(this);
        btnDateFrom.setText("من تاريخ");
        btnDateFrom.setAllCaps(false);
        btnDateFrom.setTextColor(Color.parseColor("#CBD5E1"));
        btnDateFrom.setTextSize(12.5f);
        btnDateFrom.setBackground(roundedBg(Color.parseColor("#0B1120"), 10, Color.parseColor("#334155"), 1));
        btnDateFrom.setLayoutParams(new LinearLayout.LayoutParams(0, dp(42), 1f));
        btnDateFrom.setOnClickListener(v -> pickDate(true));

        btnDateTo = new Button(this);
        btnDateTo.setText("إلى تاريخ");
        btnDateTo.setAllCaps(false);
        btnDateTo.setTextColor(Color.parseColor("#CBD5E1"));
        btnDateTo.setTextSize(12.5f);
        btnDateTo.setBackground(roundedBg(Color.parseColor("#0B1120"), 10, Color.parseColor("#334155"), 1));
        LinearLayout.LayoutParams dtLp = new LinearLayout.LayoutParams(0, dp(42), 1f);
        dtLp.setMarginStart(dp(8));
        btnDateTo.setLayoutParams(dtLp);
        btnDateTo.setOnClickListener(v -> pickDate(false));

        dateRangeRow.addView(btnDateFrom);
        dateRangeRow.addView(btnDateTo);
        filterCard.addView(dateRangeRow);

        TextView lblMod = makeLabel("نوع الجهاز (Modality — يمكنك اختيار أكثر من جهاز)");
        lblMod.setPadding(0, dp(14), 0, dp(6));
        filterCard.addView(lblMod);

        filterCard.addView(makeModalityRow(MODALITY_ROW1, 0));
        filterCard.addView(makeModalityRow(MODALITY_ROW2, 6));

        btnToggleExtra = new TextView(this);
        btnToggleExtra.setText("+ خيارات إضافية (Study ID، تاريخ الميلاد، ملاحظات)");
        btnToggleExtra.setTextColor(Color.parseColor("#38BDF8"));
        btnToggleExtra.setTextSize(12.5f);
        btnToggleExtra.setTypeface(null, Typeface.BOLD);
        btnToggleExtra.setPadding(0, dp(14), 0, dp(4));
        btnToggleExtra.setOnClickListener(v -> {
            boolean show = extraFiltersBox.getVisibility() != View.VISIBLE;
            extraFiltersBox.setVisibility(show ? View.VISIBLE : View.GONE);
            btnToggleExtra.setText(show
                    ? "− إخفاء الخيارات الإضافية"
                    : "+ خيارات إضافية (Study ID، تاريخ الميلاد، ملاحظات)");
        });
        filterCard.addView(btnToggleExtra);

        extraFiltersBox = new LinearLayout(this);
        extraFiltersBox.setOrientation(LinearLayout.VERTICAL);
        extraFiltersBox.setVisibility(View.GONE);
        LinearLayout.LayoutParams efLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        efLp.topMargin = dp(8);
        extraFiltersBox.setLayoutParams(efLp);

        LinearLayout extraRow1 = new LinearLayout(this);
        extraRow1.setOrientation(LinearLayout.HORIZONTAL);
        etStudyId = makeInput("Study ID", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        etStudyId.setLayoutParams(new LinearLayout.LayoutParams(0, dp(44), 1f));
        etBirthDate = makeInput("الميلاد (1990/04/01)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        LinearLayout.LayoutParams bdLp = new LinearLayout.LayoutParams(0, dp(44), 1f);
        bdLp.setMarginStart(dp(8));
        etBirthDate.setLayoutParams(bdLp);
        extraRow1.addView(etStudyId);
        extraRow1.addView(etBirthDate);
        extraFiltersBox.addView(extraRow1);

        etComments = makeInput("ملاحظات المريض", InputType.TYPE_CLASS_TEXT);
        LinearLayout.LayoutParams cmLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(44));
        cmLp.topMargin = dp(8);
        etComments.setLayoutParams(cmLp);
        extraFiltersBox.addView(etComments);

        filterCard.addView(extraFiltersBox);

        col.addView(filterCard);
        refreshChipStyles();

        searchScroll.addView(col);
        parent.addView(searchScroll);
    }

    private LinearLayout makeModalityRow(String[] mods, int topMarginDp) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        if (topMarginDp > 0) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(topMarginDp);
            row.setLayoutParams(lp);
        }
        for (int i = 0; i < mods.length; i++) {
            final String mLower = mods[i].toLowerCase(Locale.US);
            TextView chip = makeGridChip(mods[i]);
            chip.setTag(mLower);
            if (i > 0) ((LinearLayout.LayoutParams) chip.getLayoutParams()).setMarginStart(dp(6));
            chip.setOnClickListener(v -> {
                if (selectedModalities.contains(mLower)) selectedModalities.remove(mLower);
                else selectedModalities.add(mLower);
                refreshChipStyles();
            });
            modalityChips.add(chip);
            row.addView(chip);
        }
        return row;
    }

    private void pickDate(boolean isFrom) {
        Calendar cal = Calendar.getInstance();
        DatePickerDialog dlg = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            String formatted = String.format(Locale.US, "%04d/%02d/%02d", year, month + 1, dayOfMonth);
            if (isFrom) {
                customDateFrom = formatted;
                btnDateFrom.setText("من: " + formatted);
                btnDateFrom.setTextColor(Color.parseColor("#38BDF8"));
            } else {
                customDateTo = formatted;
                btnDateTo.setText("إلى: " + formatted);
                btnDateTo.setTextColor(Color.parseColor("#38BDF8"));
            }
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        dlg.show();
    }

    // ==================== HISTORY PAGE ====================

    private void buildHistoryPage(FrameLayout parent) {
        historyPage = new LinearLayout(this);
        historyPage.setOrientation(LinearLayout.VERTICAL);
        historyPage.setPadding(dp(16), dp(14), dp(16), dp(12));
        historyPage.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        historyPage.setVisibility(View.GONE);

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams topLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        topLp.bottomMargin = dp(8);
        topRow.setLayoutParams(topLp);

        etHistorySearch = new EditText(this);
        etHistorySearch.setHint("بحث في السجل بالاسم أو الكود...");
        etHistorySearch.setTextColor(Color.parseColor("#F8FAFC"));
        etHistorySearch.setHintTextColor(Color.parseColor("#64748B"));
        etHistorySearch.setTextSize(13.5f);
        etHistorySearch.setSingleLine(true);
        etHistorySearch.setBackground(roundedBg(Color.parseColor("#111827"), 12, Color.parseColor("#334155"), 1));
        etHistorySearch.setPadding(dp(12), 0, dp(12), 0);
        etHistorySearch.setLayoutParams(new LinearLayout.LayoutParams(0, dp(42), 1f));
        etHistorySearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                loadHistory(s != null ? s.toString() : "");
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        Button btnClearHist = new Button(this);
        btnClearHist.setText("مسح الكل");
        btnClearHist.setAllCaps(false);
        btnClearHist.setTextColor(Color.parseColor("#FCA5A5"));
        btnClearHist.setTextSize(12.5f);
        btnClearHist.setTypeface(null, Typeface.BOLD);
        btnClearHist.setBackground(roundedBg(Color.parseColor("#450A0A"), 10, Color.parseColor("#991B1B"), 1));
        btnClearHist.setPadding(dp(12), 0, dp(12), 0);
        LinearLayout.LayoutParams clrLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(42));
        clrLp.setMarginStart(dp(8));
        btnClearHist.setLayoutParams(clrLp);
        btnClearHist.setOnClickListener(v -> confirmClearHistory());

        topRow.addView(etHistorySearch);
        topRow.addView(btnClearHist);
        historyPage.addView(topRow);

        // History Filter & Privacy Mode Row
        LinearLayout histFilterRow = new LinearLayout(this);
        histFilterRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams hfLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hfLp.bottomMargin = dp(10);
        histFilterRow.setLayoutParams(hfLp);

        chipHistAll = makeGridChip("الكل");
        chipHistAll.setOnClickListener(v -> {
            historyShareOnly = false;
            refreshHistoryFilterStyles();
            loadHistory(etHistorySearch.getText().toString());
        });

        chipHistShare = makeGridChip("روابط Share");
        ((LinearLayout.LayoutParams) chipHistShare.getLayoutParams()).setMarginStart(dp(6));
        chipHistShare.setOnClickListener(v -> {
            historyShareOnly = true;
            refreshHistoryFilterStyles();
            loadHistory(etHistorySearch.getText().toString());
        });

        chipHistPrivacy = makeGridChip("إخفاء الأسماء");
        ((LinearLayout.LayoutParams) chipHistPrivacy.getLayoutParams()).setMarginStart(dp(6));
        chipHistPrivacy.setOnClickListener(v -> {
            privacyMode = !privacyMode;
            refreshHistoryFilterStyles();
            loadHistory(etHistorySearch.getText().toString());
        });

        histFilterRow.addView(chipHistAll);
        histFilterRow.addView(chipHistShare);
        histFilterRow.addView(chipHistPrivacy);
        historyPage.addView(histFilterRow);
        refreshHistoryFilterStyles();

        ScrollView histScroll = new ScrollView(this);
        histScroll.setFillViewport(true);
        histScroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        historyListLayout = new LinearLayout(this);
        historyListLayout.setOrientation(LinearLayout.VERTICAL);
        histScroll.addView(historyListLayout);
        historyPage.addView(histScroll);

        parent.addView(historyPage);
    }

    private void refreshHistoryFilterStyles() {
        if (chipHistAll == null || chipHistShare == null || chipHistPrivacy == null) return;
        chipHistAll.setBackground(roundedBg(
                !historyShareOnly ? Color.parseColor("#2563EB") : Color.parseColor("#111827"),
                10, !historyShareOnly ? Color.parseColor("#3B82F6") : Color.parseColor("#334155"), 1));
        chipHistAll.setTextColor(!historyShareOnly ? Color.WHITE : Color.parseColor("#94A3B8"));

        chipHistShare.setBackground(roundedBg(
                historyShareOnly ? Color.parseColor("#7C3AED") : Color.parseColor("#111827"),
                10, historyShareOnly ? Color.parseColor("#8B5CF6") : Color.parseColor("#334155"), 1));
        chipHistShare.setTextColor(historyShareOnly ? Color.WHITE : Color.parseColor("#94A3B8"));

        chipHistPrivacy.setBackground(roundedBg(
                privacyMode ? Color.parseColor("#D97706") : Color.parseColor("#111827"),
                10, privacyMode ? Color.parseColor("#F59E0B") : Color.parseColor("#334155"), 1));
        chipHistPrivacy.setTextColor(privacyMode ? Color.WHITE : Color.parseColor("#94A3B8"));
    }

    private String maskName(String name) {
        if (!privacyMode || name == null || name.trim().isEmpty()) return name;
        return "••••••••••";
    }

    private TextView makeLabel(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(Color.parseColor("#94A3B8"));
        tv.setTextSize(12f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(0, 0, 0, dp(6));
        return tv;
    }

    private EditText makeInput(String hint, int inputType) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setTextColor(Color.parseColor("#F8FAFC"));
        et.setHintTextColor(Color.parseColor("#475569"));
        et.setTextSize(13f);
        et.setSingleLine(true);
        et.setInputType(inputType);
        et.setBackground(roundedBg(Color.parseColor("#0B1120"), 12, Color.parseColor("#334155"), 1));
        et.setPadding(dp(10), 0, dp(10), 0);
        return et;
    }

    private TextView makeChip(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(12.5f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(12), dp(8), dp(12), dp(8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(dp(8));
        tv.setLayoutParams(lp);
        return tv;
    }

    private TextView makeGridChip(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(12.5f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(6), dp(9), dp(6), dp(9));
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        return tv;
    }

    private Button makeQuickBtn(String text, String hexColor, Runnable action) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setAllCaps(false);
        btn.setTextColor(Color.WHITE);
        btn.setTextSize(12.5f);
        btn.setTypeface(null, Typeface.BOLD);
        btn.setBackground(roundedBg(Color.parseColor(hexColor), 10, 0, 0));
        btn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(42), 1f));
        btn.setOnClickListener(v -> action.run());
        return btn;
    }

    private void refreshChipStyles() {
        for (TextView chip : dateChips) {
            boolean active = selectedDate.equals(chip.getTag());
            chip.setBackground(roundedBg(
                    active ? Color.parseColor("#2563EB") : Color.parseColor("#0B1120"),
                    10, active ? Color.parseColor("#3B82F6") : Color.parseColor("#334155"), 1));
            chip.setTextColor(active ? Color.WHITE : Color.parseColor("#94A3B8"));
        }
        for (TextView chip : sexChips) {
            boolean active = selectedSex.equals(chip.getTag());
            chip.setBackground(roundedBg(
                    active ? Color.parseColor("#7C3AED") : Color.parseColor("#0B1120"),
                    10, active ? Color.parseColor("#8B5CF6") : Color.parseColor("#334155"), 1));
            chip.setTextColor(active ? Color.WHITE : Color.parseColor("#94A3B8"));
        }
        for (TextView chip : modalityChips) {
            boolean active = selectedModalities.contains(chip.getTag());
            chip.setBackground(roundedBg(
                    active ? Color.parseColor("#059669") : Color.parseColor("#0B1120"),
                    10, active ? Color.parseColor("#10B981") : Color.parseColor("#334155"), 1));
            chip.setTextColor(active ? Color.WHITE : Color.parseColor("#94A3B8"));
        }
    }

    private void switchTab(boolean showSearch) {
        if (showSearch) {
            searchScroll.setVisibility(View.VISIBLE);
            historyPage.setVisibility(View.GONE);
            tabSearch.setBackground(roundedBg(Color.parseColor("#1E293B"), 10, Color.parseColor("#334155"), 1));
            tabSearch.setTextColor(Color.parseColor("#F8FAFC"));
            tabHistory.setBackground(null);
            tabHistory.setTextColor(Color.parseColor("#64748B"));
        } else {
            searchScroll.setVisibility(View.GONE);
            historyPage.setVisibility(View.VISIBLE);
            tabHistory.setBackground(roundedBg(Color.parseColor("#1E293B"), 10, Color.parseColor("#334155"), 1));
            tabHistory.setTextColor(Color.parseColor("#F8FAFC"));
            tabSearch.setBackground(null);
            tabSearch.setTextColor(Color.parseColor("#64748B"));
            if (isHistoryDirty) {
                loadHistory(etHistorySearch != null ? etHistorySearch.getText().toString() : "");
            }
        }
    }

    private void resetAllFilters() {
        etPatientId.setText("");
        etPatientName.setText("");
        etAccession.setText("");
        etStudyDesc.setText("");
        etBodyPart.setText("");
        etStudyId.setText("");
        etBirthDate.setText("");
        etComments.setText("");
        selectedDate = "";
        selectedSex = "";
        customDateFrom = "";
        customDateTo = "";
        btnDateFrom.setText("من تاريخ");
        btnDateFrom.setTextColor(Color.parseColor("#CBD5E1"));
        btnDateTo.setText("إلى تاريخ");
        btnDateTo.setTextColor(Color.parseColor("#CBD5E1"));
        dateRangeRow.setVisibility(View.GONE);
        selectedModalities.clear();
        refreshChipStyles();
        Toast.makeText(this, "تم تصفير جميع الخانات والفلاتر", Toast.LENGTH_SHORT).show();
    }

    // ==================== OPEN VIEWER / LIST ====================

    private void openViewer() {
        String idRaw = normalizeDigits(etPatientId.getText().toString());
        String accRaw = normalizeDigits(etAccession.getText().toString());

        if (idRaw.isEmpty() && accRaw.isEmpty()) {
            Toast.makeText(this, "أدخل كود المريض أو Accession Number لفتح الـ Viewer", Toast.LENGTH_SHORT).show();
            etPatientId.requestFocus();
            return;
        }
        etPatientId.setText(idRaw);

        List<String> params = new ArrayList<>();
        StringBuilder title = new StringBuilder();
        String firstId = "";
        if (!idRaw.isEmpty()) {
            firstId = idRaw.split("[\\s,]+")[0].trim();
            params.add("patientid=" + encode(firstId));
            title.append("ID: ").append(firstId);
        }
        if (!accRaw.isEmpty()) {
            params.add("accessionnumber=" + encode(accRaw));
            if (title.length() > 0) title.append(" • ");
            title.append("Acc: ").append(accRaw);
        }

        String url = BASE_VIEWER + "?" + TextUtils.join("&", params);
        launchUrl(url, title.toString(), "Viewer", firstId, "", "", "");
    }

    private void openListWithFilters() {
        String idRaw = normalizeDigits(etPatientId.getText().toString());
        String nameRaw = transliterateArabicName(etPatientName.getText().toString().trim());
        String accRaw = normalizeDigits(etAccession.getText().toString());
        String descRaw = etStudyDesc.getText().toString().trim();
        String bodyRaw = etBodyPart.getText().toString().trim();
        String studyIdRaw = normalizeDigits(etStudyId.getText().toString());
        String birthRaw = normalizeDigits(etBirthDate.getText().toString());
        String commentsRaw = etComments.getText().toString().trim();

        List<String> params = new ArrayList<>();
        List<String> summary = new ArrayList<>();
        String fbQuery = "";
        String fbField = "";

        if (!idRaw.isEmpty()) {
            String[] ids = idRaw.split("[\\s,]+");
            for (String id : ids) {
                if (!id.trim().isEmpty()) params.add("patientid=" + encode(id.trim()));
            }
            summary.add("ID: " + idRaw);
        }
        if (!nameRaw.isEmpty()) {
            String cleanName = nameRaw.replace("*", "").replace("%", "").replaceAll("\\s+", " ").trim();
            params.add("patientname=%2A%2A%25" + encode(cleanName) + "%25");
            summary.add("الاسم: " + cleanName);
            fbQuery = cleanName;
            fbField = "name";
        }
        if (!accRaw.isEmpty()) {
            params.add("accessionnumber=" + encode(accRaw));
            summary.add("Acc: " + accRaw);
        }
        if (!descRaw.isEmpty()) {
            String cleanDesc = descRaw.replace("*", "").replaceAll("\\s+", " ").trim();
            params.add("studydescription=" + encode(cleanDesc));
            summary.add(cleanDesc);
            if (fbQuery.isEmpty()) { fbQuery = cleanDesc; fbField = "description"; }
        }
        if (!bodyRaw.isEmpty()) {
            String cleanBody = bodyRaw.replace("*", "").replaceAll("\\s+", " ").trim().toUpperCase(Locale.US);
            params.add("bodypartexamined=" + encode(cleanBody));
            summary.add(cleanBody);
            if (fbQuery.isEmpty()) { fbQuery = cleanBody; fbField = "body"; }
        }
        if (!selectedSex.isEmpty()) {
            params.add("patientsex=" + selectedSex);
            summary.add(selectedSex.toUpperCase(Locale.US));
        }
        if (!studyIdRaw.isEmpty()) {
            params.add("studyid=" + encode(studyIdRaw));
            summary.add("StudyID: " + studyIdRaw);
        }
        if (!birthRaw.isEmpty()) {
            params.add("patientbirthdate=" + encode(birthRaw));
            summary.add("DOB: " + birthRaw);
        }
        if (!commentsRaw.isEmpty()) {
            String cleanComm = commentsRaw.replace("*", "").replaceAll("\\s+", " ").trim();
            params.add("patientcomments=" + encode(cleanComm));
            summary.add("ملاحظة");
        }

        if ("range".equals(selectedDate)) {
            if (!customDateFrom.isEmpty() || !customDateTo.isEmpty()) {
                String rangeVal = customDateFrom + "-" + customDateTo;
                params.add("studydate=" + rangeVal);
                summary.add(rangeVal);
            }
        } else if (!selectedDate.isEmpty()) {
            params.add("studydate=" + selectedDate);
            summary.add(selectedDate);
        }

        if (!selectedModalities.isEmpty()) {
            for (String mod : selectedModalities) params.add("modality=" + mod);
            summary.add(TextUtils.join("/", selectedModalities).toUpperCase(Locale.US));
        }

        String url = params.isEmpty() ? BASE_LIST : BASE_LIST + "?" + TextUtils.join("&", params);
        String label = summary.isEmpty() ? "كل الفحوصات" : TextUtils.join(" • ", summary);
        launchUrl(url, label, "List", idRaw, nameRaw, fbQuery, fbField);
    }

    private String encode(String value) {
        try {
            return URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20");
        } catch (Exception e) {
            return value;
        }
    }

    private void launchUrl(String url, String title, String mode, String patientId, String patientName, String fbQuery, String fbField) {
        saveToHistory(title, mode, url, patientId, patientName, "", "", "");
        if (useInternalBrowser) {
            handler.removeCallbacksAndMessages(null);
            currentWebUrl = url;
            currentWebTitle = title;
            currentWebId = patientId != null ? patientId : "";
            pendingFallbackQuery = fbQuery != null ? fbQuery : "";
            pendingFallbackField = fbField != null ? fbField : "";
            String displayTitle = (patientName != null && !patientName.isEmpty())
                    ? patientName + (!currentWebId.isEmpty() ? " (ID: " + currentWebId + ")" : "")
                    : title;
            tvWebTitle.setText(displayTitle);
            webOverlay.setVisibility(View.VISIBLE);
            if (webProgressBar != null) {
                webProgressBar.setProgress(15);
                webProgressBar.setVisibility(View.VISIBLE);
            }
            internalWebView.stopLoading();
            internalWebView.clearHistory();
            internalWebView.loadUrl(url);
        } else {
            openExternalBrowser(url);
        }
    }

    private void openExternalBrowser(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            Toast.makeText(this, "تعذر فتح الرابط في المتصفح الخارجي", Toast.LENGTH_SHORT).show();
        }
    }

    // ==================== SHARING & QR ====================

    private String buildShareMessage(String patientName, String patientId, String modality, String studyDate, String link) {
        StringBuilder sb = new StringBuilder();
        sb.append("رابط فحص الأشعة (PACS):\n");
        if (patientName != null && !patientName.trim().isEmpty()) {
            sb.append("الاسم: ").append(patientName.trim()).append("\n");
        }
        if (patientId != null && !patientId.trim().isEmpty()) {
            sb.append("الكود: ").append(patientId.trim()).append("\n");
        }
        if ((modality != null && !modality.trim().isEmpty()) || (studyDate != null && !studyDate.trim().isEmpty())) {
            sb.append("الفحص: ");
            if (modality != null && !modality.trim().isEmpty()) sb.append(modality.trim());
            if (studyDate != null && !studyDate.trim().isEmpty()) {
                if (modality != null && !modality.trim().isEmpty()) sb.append(" • ");
                sb.append(studyDate.trim());
            }
            sb.append("\n");
        }
        sb.append(link);
        return sb.toString();
    }

    private void shareToWhatsApp(String text) {
        try {
            Intent waIntent = new Intent(Intent.ACTION_SEND);
            waIntent.setType("text/plain");
            waIntent.setPackage("com.whatsapp");
            waIntent.putExtra(Intent.EXTRA_TEXT, text);
            startActivity(waIntent);
        } catch (Exception e) {
            try {
                Intent waBus = new Intent(Intent.ACTION_SEND);
                waBus.setType("text/plain");
                waBus.setPackage("com.whatsapp.w4b");
                waBus.putExtra(Intent.EXTRA_TEXT, text);
                startActivity(waBus);
            } catch (Exception e2) {
                shareText(text);
            }
        }
    }

    private void showQrDialog(String link, String patientName, String patientId) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setBackgroundColor(Color.parseColor("#0F172A"));
        box.setPadding(dp(20), dp(18), dp(20), dp(16));

        String info = !TextUtils.isEmpty(patientName)
                ? patientName + (!TextUtils.isEmpty(patientId) ? " (ID: " + patientId + ")" : "")
                : (!TextUtils.isEmpty(patientId) ? "ID: " + patientId : "رابط الفحص");

        TextView tvInfo = new TextView(this);
        tvInfo.setText(info);
        tvInfo.setTextColor(Color.parseColor("#FDE68A"));
        tvInfo.setTextSize(14.5f);
        tvInfo.setTypeface(null, Typeface.BOLD);
        tvInfo.setGravity(Gravity.CENTER);
        tvInfo.setPadding(0, 0, 0, dp(12));
        box.addView(tvInfo);

        FrameLayout qrFrame = new FrameLayout(this);
        qrFrame.setBackground(roundedBg(Color.WHITE, 14, 0, 0));
        qrFrame.setPadding(dp(12), dp(12), dp(12), dp(12));
        qrFrame.setLayoutParams(new LinearLayout.LayoutParams(dp(240), dp(240)));

        ProgressBar pb = new ProgressBar(this);
        FrameLayout.LayoutParams pbLp = new FrameLayout.LayoutParams(dp(42), dp(42));
        pbLp.gravity = Gravity.CENTER;
        pb.setLayoutParams(pbLp);

        ImageView ivQr = new ImageView(this);
        ivQr.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        ivQr.setScaleType(ImageView.ScaleType.FIT_CENTER);

        qrFrame.addView(ivQr);
        qrFrame.addView(pb);
        box.addView(qrFrame);

        TextView tvHint = new TextView(this);
        tvHint.setText("امسح الكود بكاميرا الموبايل لفتح الفحص مباشرة");
        tvHint.setTextColor(Color.parseColor("#94A3B8"));
        tvHint.setTextSize(12f);
        tvHint.setGravity(Gravity.CENTER);
        tvHint.setPadding(0, dp(12), 0, 0);
        box.addView(tvHint);

        AlertDialog dlg = new AlertDialog.Builder(this)
                .setView(box)
                .setPositiveButton("إغلاق", null)
                .setNeutralButton("نسخ الرابط", (d1, w) -> copyToClipboard(link))
                .create();
        dlg.show();

        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                String qrApi = "https://api.qrserver.com/v1/create-qr-code/?size=480x480&margin=10&data=" + encode(link);
                conn = (HttpURLConnection) new URL(qrApi).openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                InputStream is = conn.getInputStream();
                Bitmap bmp = BitmapFactory.decodeStream(is);
                is.close();
                if (bmp != null) {
                    runOnUiThread(() -> { pb.setVisibility(View.GONE); ivQr.setImageBitmap(bmp); });
                }
            } catch (Exception e) {
                runOnUiThread(() -> {
                    pb.setVisibility(View.GONE);
                    tvHint.setText("تعذر تحميل QR Code — تأكد من الاتصال بالإنترنت");
                    tvHint.setTextColor(Color.parseColor("#FCA5A5"));
                });
            } finally {
                if (conn != null) conn.disconnect();
            }
        }).start();
    }

    private void refreshLastLink() {
        String link = prefs.getString(KEY_LAST_LINK, "");
        String name = prefs.getString(KEY_LAST_NAME, "");
        String id = prefs.getString(KEY_LAST_ID, "");
        String mod = prefs.getString(KEY_LAST_MOD, "");
        String sdate = prefs.getString(KEY_LAST_DATE, "");

        if (lastLinkCard == null) return;
        if (link.isEmpty()) {
            lastLinkCard.setVisibility(View.GONE);
        } else {
            lastLinkCard.setVisibility(View.VISIBLE);
            StringBuilder info = new StringBuilder();
            if (!name.isEmpty()) info.append(name);
            if (!id.isEmpty()) { if (info.length() > 0) info.append("  •  "); info.append("ID: ").append(id); }
            if (!mod.isEmpty()) { if (info.length() > 0) info.append("  •  "); info.append(mod); }
            if (!sdate.isEmpty()) { if (info.length() > 0) info.append("  •  "); info.append(sdate); }
            if (info.length() > 0) {
                tvPatientInfo.setText(info.toString());
                tvPatientInfo.setVisibility(View.VISIBLE);
            } else {
                tvPatientInfo.setVisibility(View.GONE);
            }
            tvLastLink.setText(link);
        }
    }

    // ==================== HISTORY STORAGE ====================

    private void updateHistoryCountOnly() {
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_HISTORY, "[]"));
            if (tabHistory != null) tabHistory.setText("السجل (" + arr.length() + ")");
        } catch (Exception ignored) {
        }
    }

    private void saveToHistory(String title, String mode, String url, String patientId,
                               String patientName, String shareLink, String modality, String studyDate) {
        try {
            JSONArray oldArr = new JSONArray(prefs.getString(KEY_HISTORY, "[]"));
            JSONArray newArr = new JSONArray();

            String existingName = patientName != null ? patientName : "";
            String existingShare = shareLink != null ? shareLink : "";
            String existingMod = modality != null ? modality : "";
            String existingDate = studyDate != null ? studyDate : "";

            for (int i = 0; i < oldArr.length(); i++) {
                JSONObject obj = oldArr.optJSONObject(i);
                if (obj != null && (url.equals(obj.optString("url", "")) || (!patientId.isEmpty() && patientId.equals(obj.optString("id", ""))))) {
                    if (existingName.isEmpty()) existingName = obj.optString("name", "");
                    if (existingShare.isEmpty()) existingShare = obj.optString("share_link", "");
                    if (existingMod.isEmpty()) existingMod = obj.optString("modality", "");
                    if (existingDate.isEmpty()) existingDate = obj.optString("study_date", "");
                    break;
                }
            }

            String time = new SimpleDateFormat("dd/MM - hh:mm a", Locale.US).format(new Date());
            JSONObject entry = new JSONObject();
            entry.put("title", title);
            entry.put("mode", mode);
            entry.put("url", url);
            entry.put("id", patientId != null ? patientId : "");
            entry.put("name", existingName);
            entry.put("share_link", existingShare);
            entry.put("modality", existingMod);
            entry.put("study_date", existingDate);
            entry.put("time", time);
            newArr.put(entry);

            for (int i = 0; i < oldArr.length() && newArr.length() < MAX_HISTORY; i++) {
                JSONObject obj = oldArr.optJSONObject(i);
                if (obj == null) continue;
                if (url.equals(obj.optString("url", ""))) continue;
                if (!patientId.isEmpty() && patientId.equals(obj.optString("id", "")) && "Share".equals(mode)) continue;
                newArr.put(obj);
            }

            prefs.edit().putString(KEY_HISTORY, newArr.toString()).apply();
            isHistoryDirty = true;
            if (tabHistory != null) tabHistory.setText("السجل (" + newArr.length() + ")");
            if (historyPage != null && historyPage.getVisibility() == View.VISIBLE) {
                loadHistory(etHistorySearch != null ? etHistorySearch.getText().toString() : "");
            }
        } catch (Exception ignored) {
        }
    }

    private void updateHistoryPatientName(String url, String detectedName) {
        if (url == null || url.isEmpty() || detectedName == null || detectedName.isEmpty()) return;
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_HISTORY, "[]"));
            boolean changed = false;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.optJSONObject(i);
                if (obj != null && url.equals(obj.optString("url", ""))) {
                    obj.put("name", detectedName);
                    changed = true;
                    break;
                }
            }
            if (changed) {
                prefs.edit().putString(KEY_HISTORY, arr.toString()).apply();
                isHistoryDirty = true;
                if (historyPage != null && historyPage.getVisibility() == View.VISIBLE) {
                    loadHistory(etHistorySearch != null ? etHistorySearch.getText().toString() : "");
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void deleteHistoryItem(int index) {
        try {
            JSONArray oldArr = new JSONArray(prefs.getString(KEY_HISTORY, "[]"));
            JSONArray newArr = new JSONArray();
            for (int i = 0; i < oldArr.length(); i++) {
                if (i == index) continue;
                newArr.put(oldArr.get(i));
            }
            prefs.edit().putString(KEY_HISTORY, newArr.toString()).apply();
            loadHistory(etHistorySearch != null ? etHistorySearch.getText().toString() : "");
        } catch (Exception ignored) {
        }
    }

    private void confirmClearHistory() {
        new AlertDialog.Builder(this)
                .setTitle("مسح السجل")
                .setMessage("هل تريد حذف جميع عمليات البحث والمشاركة السابقة؟")
                .setPositiveButton("مسح", (dialog, which) -> {
                    prefs.edit().remove(KEY_HISTORY).apply();
                    if (etHistorySearch != null) etHistorySearch.setText("");
                    loadHistory("");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void loadHistory(String query) {
        if (historyListLayout == null) return;
        isHistoryDirty = false;
        historyListLayout.removeAllViews();
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_HISTORY, "[]"));
            if (tabHistory != null) tabHistory.setText("السجل (" + arr.length() + ")");

            if (arr.length() == 0) {
                TextView empty = new TextView(this);
                empty.setText("السجل فارغ حالياً");
                empty.setTextColor(Color.parseColor("#64748B"));
                empty.setTextSize(14f);
                empty.setGravity(Gravity.CENTER);
                empty.setPadding(0, dp(40), 0, dp(20));
                historyListLayout.addView(empty);
                return;
            }

            String filter = query != null ? query.trim().toLowerCase() : "";
            int shown = 0;

            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.optJSONObject(i);
                if (obj == null) continue;

                final int idx = i;
                final String title = obj.optString("title", "");
                final String mode = obj.optString("mode", "List");
                final String url = obj.optString("url", "");
                final String id = obj.optString("id", "");
                final String name = obj.optString("name", "");
                final String shareLink = obj.optString("share_link", "");
                final String modality = obj.optString("modality", "");
                final String studyDate = obj.optString("study_date", "");
                final String time = obj.optString("time", "");

                if (historyShareOnly && shareLink.isEmpty()) continue;

                if (!filter.isEmpty()) {
                    if (!title.toLowerCase().contains(filter)
                            && !id.toLowerCase().contains(filter)
                            && !name.toLowerCase().contains(filter)) {
                        continue;
                    }
                }

                shown++;

                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setBackground(roundedBg(Color.parseColor("#111827"), 14, Color.parseColor("#1E293B"), 1));
                card.setPadding(dp(14), dp(12), dp(14), dp(12));
                LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                cLp.bottomMargin = dp(10);
                card.setLayoutParams(cLp);

                LinearLayout topRow = new LinearLayout(this);
                topRow.setOrientation(LinearLayout.HORIZONTAL);
                topRow.setGravity(Gravity.CENTER_VERTICAL);

                TextView tvT = new TextView(this);
                if (!name.isEmpty()) {
                    tvT.setText(maskName(name));
                    tvT.setTextColor(Color.parseColor("#FDE68A"));
                } else {
                    tvT.setText(title);
                    tvT.setTextColor(Color.parseColor("#F8FAFC"));
                }
                tvT.setTextSize(14.5f);
                tvT.setTypeface(null, Typeface.BOLD);
                tvT.setMaxLines(1);
                tvT.setEllipsize(TextUtils.TruncateAt.END);
                tvT.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                String badgeColor = "Share".equals(mode) ? "#7C3AED" : ("Viewer".equals(mode) ? "#059669" : "#2563EB");
                TextView badge = new TextView(this);
                badge.setText(!modality.isEmpty() ? mode + " • " + modality : mode);
                badge.setTextColor(Color.WHITE);
                badge.setTextSize(10.5f);
                badge.setTypeface(null, Typeface.BOLD);
                badge.setBackground(roundedBg(Color.parseColor(badgeColor), 8, 0, 0));
                badge.setPadding(dp(8), dp(2), dp(8), dp(2));

                topRow.addView(tvT);
                topRow.addView(badge);
                card.addView(topRow);

                StringBuilder sub = new StringBuilder();
                if (!id.isEmpty()) sub.append("ID: ").append(id);
                else if (!name.isEmpty()) sub.append(title);
                if (!studyDate.isEmpty()) { if (sub.length() > 0) sub.append("  •  "); sub.append(studyDate); }
                if (!time.isEmpty()) { if (sub.length() > 0) sub.append("  •  "); sub.append(time); }

                TextView tvSubInfo = new TextView(this);
                tvSubInfo.setText(sub.toString());
                tvSubInfo.setTextColor(Color.parseColor("#38BDF8"));
                tvSubInfo.setTextSize(11.5f);
                tvSubInfo.setPadding(0, dp(4), 0, dp(6));
                card.addView(tvSubInfo);

                if (!shareLink.isEmpty()) {
                    TextView tvShare = new TextView(this);
                    tvShare.setText("🔗 " + shareLink);
                    tvShare.setTextColor(Color.parseColor("#6EE7B7"));
                    tvShare.setTextSize(11f);
                    tvShare.setTextDirection(View.TEXT_DIRECTION_LTR);
                    tvShare.setMaxLines(1);
                    tvShare.setEllipsize(TextUtils.TruncateAt.END);
                    tvShare.setPadding(0, 0, 0, dp(8));
                    card.addView(tvShare);
                }

                LinearLayout btnRow = new LinearLayout(this);
                btnRow.setOrientation(LinearLayout.HORIZONTAL);

                Button btnOpen = new Button(this);
                btnOpen.setText("فتح");
                btnOpen.setAllCaps(false);
                btnOpen.setTextColor(Color.WHITE);
                btnOpen.setTextSize(11.5f);
                btnOpen.setTypeface(null, Typeface.BOLD);
                btnOpen.setBackground(roundedBg(Color.parseColor("#1E293B"), 10, Color.parseColor("#334155"), 1));
                btnOpen.setLayoutParams(new LinearLayout.LayoutParams(0, dp(36), 1f));
                btnOpen.setOnClickListener(v -> launchUrl(url, title, mode, id, name, "", ""));
                btnRow.addView(btnOpen);

                if (!shareLink.isEmpty()) {
                    Button btnCopyS = new Button(this);
                    btnCopyS.setText("نسخ");
                    btnCopyS.setAllCaps(false);
                    btnCopyS.setTextColor(Color.WHITE);
                    btnCopyS.setTextSize(11.5f);
                    btnCopyS.setTypeface(null, Typeface.BOLD);
                    btnCopyS.setBackground(roundedBg(Color.parseColor("#059669"), 10, 0, 0));
                    LinearLayout.LayoutParams csLp = new LinearLayout.LayoutParams(0, dp(36), 1f);
                    csLp.setMarginStart(dp(5));
                    btnCopyS.setLayoutParams(csLp);
                    btnCopyS.setOnClickListener(v -> copyToClipboard(shareLink));
                    btnRow.addView(btnCopyS);

                    Button btnWaS = new Button(this);
                    btnWaS.setText("واتساب");
                    btnWaS.setAllCaps(false);
                    btnWaS.setTextColor(Color.WHITE);
                    btnWaS.setTextSize(11.5f);
                    btnWaS.setTypeface(null, Typeface.BOLD);
                    btnWaS.setBackground(roundedBg(Color.parseColor("#16A34A"), 10, 0, 0));
                    LinearLayout.LayoutParams wsLp = new LinearLayout.LayoutParams(0, dp(36), 1f);
                    wsLp.setMarginStart(dp(5));
                    btnWaS.setLayoutParams(wsLp);
                    btnWaS.setOnClickListener(v -> shareToWhatsApp(buildShareMessage(name, id, modality, studyDate, shareLink)));
                    btnRow.addView(btnWaS);

                    Button btnQrS = new Button(this);
                    btnQrS.setText("QR");
                    btnQrS.setAllCaps(false);
                    btnQrS.setTextColor(Color.parseColor("#0B1120"));
                    btnQrS.setTextSize(11.5f);
                    btnQrS.setTypeface(null, Typeface.BOLD);
                    btnQrS.setBackground(roundedBg(Color.parseColor("#FDE68A"), 10, 0, 0));
                    LinearLayout.LayoutParams qLp = new LinearLayout.LayoutParams(dp(40), dp(36));
                    qLp.setMarginStart(dp(5));
                    btnQrS.setLayoutParams(qLp);
                    btnQrS.setOnClickListener(v -> showQrDialog(shareLink, name, id));
                    btnRow.addView(btnQrS);
                } else if (!id.isEmpty()) {
                    Button btnUseId = new Button(this);
                    btnUseId.setText("الكود");
                    btnUseId.setAllCaps(false);
                    btnUseId.setTextColor(Color.parseColor("#CBD5E1"));
                    btnUseId.setTextSize(12f);
                    btnUseId.setBackground(roundedBg(Color.parseColor("#0F172A"), 10, Color.parseColor("#334155"), 1));
                    LinearLayout.LayoutParams uLp = new LinearLayout.LayoutParams(dp(64), dp(36));
                    uLp.setMarginStart(dp(5));
                    btnUseId.setLayoutParams(uLp);
                    btnUseId.setOnClickListener(v -> {
                        etPatientId.setText(id);
                        etPatientId.setSelection(id.length());
                        switchTab(true);
                    });
                    btnRow.addView(btnUseId);
                }

                Button btnDel = new Button(this);
                btnDel.setText("✕");
                btnDel.setTextColor(Color.parseColor("#FCA5A5"));
                btnDel.setTextSize(13f);
                btnDel.setBackground(roundedBg(Color.parseColor("#450A0A"), 10, Color.parseColor("#991B1B"), 1));
                LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(dp(36), dp(36));
                dLp.setMarginStart(dp(5));
                btnDel.setLayoutParams(dLp);
                btnDel.setOnClickListener(v -> deleteHistoryItem(idx));

                btnRow.addView(btnDel);
                card.addView(btnRow);

                historyListLayout.addView(card);
            }

            if (shown == 0) {
                TextView empty = new TextView(this);
                empty.setText(historyShareOnly ? "لا توجد روابط Share محفوظة" : "لا توجد نتائج مطابقة للبحث");
                empty.setTextColor(Color.parseColor("#64748B"));
                empty.setTextSize(13.5f);
                empty.setGravity(Gravity.CENTER);
                empty.setPadding(0, dp(24), 0, dp(12));
                historyListLayout.addView(empty);
            }
        } catch (Exception ignored) {
        }
    }

    private void copyToClipboard(String text) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("SONIC KEM Share", text));
            Toast.makeText(this, "تم النسخ بنجاح!", Toast.LENGTH_SHORT).show();
        }
    }

    private void shareText(String text) {
        Intent sendIntent = new Intent(Intent.ACTION_SEND);
        sendIntent.setType("text/plain");
        sendIntent.putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(sendIntent, "مشاركة رابط الفحص"));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshLastLink();
        pingPacsServer();
    }

    @Override
    protected void onPause() {
        super.onPause();
        CookieManager.getInstance().flush();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        keepAliveHandler.removeCallbacksAndMessages(null);
        watcherHandler.removeCallbacksAndMessages(null);
        if (updateDownloadReceiver != null) {
            try { unregisterReceiver(updateDownloadReceiver); } catch (Exception ignored) {}
        }
        if (internalWebView != null) internalWebView.destroy();
        if (bgWebView != null) bgWebView.destroy();
        super.onDestroy();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && etPatientId != null && etPatientId.getText().toString().trim().isEmpty()) {
            pasteFromClipboard(false);
        }
    }

    private void pasteFromClipboard(boolean showToastIfEmpty) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null && clipboard.hasPrimaryClip()) {
            ClipData clip = clipboard.getPrimaryClip();
            if (clip != null && clip.getItemCount() > 0) {
                CharSequence text = clip.getItemAt(0).coerceToText(this);
                if (text != null) {
                    String clean = normalizeDigits(text.toString());
                    if (!clean.isEmpty() && clean.length() < 40 && !clean.startsWith("http")
                            && (showToastIfEmpty || clean.matches(".*\\d.*"))) {
                        etPatientId.setText(clean);
                        etPatientId.setSelection(clean.length());
                        return;
                    }
                }
            }
        }
        if (showToastIfEmpty) {
            Toast.makeText(this, "لا يوجد كود مريض في الحافظة", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onBackPressed() {
        if (bgOverlay != null && bgOverlay.getVisibility() == View.VISIBLE) {
            bgOverlay.setVisibility(View.INVISIBLE);
        } else if (webOverlay != null && webOverlay.getVisibility() == View.VISIBLE) {
            closeInternalBrowser();
        } else if (historyPage != null && historyPage.getVisibility() == View.VISIBLE) {
            switchTab(true);
        } else {
            super.onBackPressed();
        }
    }
}
