package tv.bootv.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.app.PictureInPictureParams;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.util.Rational;
import android.webkit.JavascriptInterface;
import android.widget.SeekBar;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.GeolocationPermissions;
import android.webkit.PermissionRequest;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import org.json.JSONArray;
import org.json.JSONObject;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class MainActivity extends Activity {

    public MainActivity() {
        super();
    }

    private static final String TARGET_URL = AppGuard.getTargetUrl();
    private static final String MAIN_DOMAIN = AppGuard.getMainDomain();
    private static final String ANIME_URL = "https://4anime.com.ro/";
    private static final String ANIME_DOMAIN = "4anime.com.ro";

    // Portal Hub UI (Dual Thumbnails: SPICY & ANIME)
    private View mLayoutPortalHub;
    private View mCardSpicy;
    private View mCardAnime;
    private View mBtnEnterSpicy;
    private View mBtnEnterAnime;
    private View mHeaderBrand;
    private boolean mIsPortalHubVisible = true;
    private String mCurrentChannel = "HOME";

    // Tab History Tracking (Max 4 items per tab)
    public static class HistoryEntry {
        public String title;
        public String url;
        public long timestamp;

        public HistoryEntry(String title, String url) {
            this.title = title;
            this.url = url;
            this.timestamp = System.currentTimeMillis();
        }
    }

    private final LinkedList<HistoryEntry> mSpicyHistory = new LinkedList<>();
    private final LinkedList<HistoryEntry> mAnimeHistory = new LinkedList<>();
    private String mLibActiveTab = "SPICY";

    // Persistent Session & History Storage Keys
    private static final String PREFS_SESSION = "siska_session_state";
    private static final String KEY_PORTAL_HUB_VISIBLE = "portal_hub_visible";
    private static final String KEY_LAST_ACTIVE_CHANNEL = "last_active_channel";
    private static final String KEY_LAST_URL_SPICY = "last_url_spicy";
    private static final String KEY_LAST_TITLE_SPICY = "last_title_spicy";
    private static final String KEY_LAST_URL_ANIME = "last_url_anime";
    private static final String KEY_LAST_TITLE_ANIME = "last_title_anime";
    private static final String KEY_HISTORY_SPICY = "history_spicy";
    private static final String KEY_HISTORY_ANIME = "history_anime";

    // Known ad networks, popunder CDNs, redirect engines and telemetry hosts
    private static final String[] AD_HOST_KEYWORDS = {
        "xadsmart", "atwilio.com", "popads", "popcash", "popunder", "adsterra",
        "exoclick", "juicyads", "trafficjunky", "propellerads", "adcash",
        "onclick", "googlesyndication", "google-analytics", "googletagmanager",
        "doubleclick", "adservice", "adnxs", "syndication", "liveinternet.ru",
        "bet365", "1xbet", "melbet", "mostbet", "parimatch", "spinbetter",
        "vavada", "adserver", "trafficfactory.biz", "realsrv.com", "ero-advertising",
        "tsyndicate", "cpmstar", "yadro.ru", "histats", "scorecardresearch",
        "whos.amung.us", "ad-delivery", "adform", "smartadserver", "zergnet",
        "mgid", "outbrain", "taboola", "revcontent", "clicksor", "adcolony",
        "adclick", "adroll", "adsupply", "popmyads", "hilltopads", "monetag.com",
        "richads", "clickadu", "bidvertiser", "yllix", "adtrue", "bidgear",
        "galaksion", "adsco.re", "admaven", "poulpeo", "creativecdn", "adx.com",
        "aniview", "bidswitch", "casalemedia", "criteo", "pubmatic", "rubiconproject",
        "openx.net", "spotxchange", "teads", "yieldmo", "undertone", "sovrn",
        "sharethrough", "inmobi", "smaato", "applovin", "ironsource", "vungle",
        "unityads", "mintegral", "chartboost", "fyber", "startapp", "admob",
        "leadbolt", "adgate", "monlix", "revlum", "adbreak", "playoutone",
        "streamtape.com/ad", "mp4upload.com/ad", "fembed.com/ad",
        "streamwish.to/ad", "streamwish.com/ad", "awish.pro/ad", "dwish.pro/ad",
        "alwingulla", "gulla.com", "propu.sh", "prmsrv", "deloton", "onclas",
        "adkeeper", "exosrv", "wigetmedia", "directrev", "ptengine", "pushame",
        "stake.com", "bcgame", "chaturbate", "stripchat", "vidoza.net/ad",
        "dropload.io/ad", "mixdrop.co/ad", "bestcontentcost",
        "highcpmrevenuegate", "revenuecpmgate", "profitableratecpm", "effectivecpmgate",
        "deloplen", "coomeet", "whomeet", "topcreativeformat", "monetag.com"
    };

    // Client-side script to neutralize ad popups and overlays
    private static final String ADBLOCK_JS =
        "(function() {" +
        "  try {" +
        "    try {" +
        "      Object.defineProperty(window, 'open', {" +
        "        value: function() { return null; }," +
        "        writable: false," +
        "        configurable: false" +
        "      });" +
        "    } catch(e) { window.open = function() { return null; }; }" +
        "    window.onbeforeunload = null;" +
        "    window.onunload = null;" +
        "    window.alert = function() { return null; };" +
        "    window.confirm = function() { return true; };" +
        "    window.prompt = function() { return null; };" +
        "    function grantFs(ifr) {" +
        "      if (!ifr) return;" +
        "      try {" +
        "        ifr.setAttribute('allowfullscreen', 'true');" +
        "        ifr.setAttribute('webkitallowfullscreen', 'true');" +
        "        ifr.setAttribute('mozallowfullscreen', 'true');" +
        "        ifr.setAttribute('allow', 'autoplay *; fullscreen *; encrypted-media *; picture-in-picture *');" +
        "        if (ifr.contentWindow) {" +
        "          try {" +
        "            Object.defineProperty(ifr.contentWindow, 'open', {" +
        "              value: function() { return null; }," +
        "              writable: false," +
        "              configurable: false" +
        "            });" +
        "          } catch(err) { ifr.contentWindow.open = function() { return null; }; }" +
        "        }" +
        "      } catch(e) {}" +
        "    }" +
        "    try {" +
        "      var obs = new MutationObserver(function(mutations) {" +
        "        for (var m = 0; m < mutations.length; m++) {" +
        "          var added = mutations[m].addedNodes;" +
        "          for (var n = 0; n < added.length; n++) {" +
        "            var el = added[n];" +
        "            if (el && el.tagName === 'IFRAME') grantFs(el);" +
        "            else if (el && el.querySelectorAll) {" +
        "              var ifrs = el.querySelectorAll('iframe');" +
        "              for (var k = 0; k < ifrs.length; k++) grantFs(ifrs[k]);" +
        "            }" +
        "          }" +
        "        }" +
        "      });" +
        "      obs.observe(document.documentElement || document.body, { childList: true, subtree: true });" +
        "    } catch(e) {}" +
        "    function cleanAdOverlays() {" +
        "      var badSelectors = [" +
        "        'iframe[src*=\"ad\"]', 'iframe[src*=\"pop\"]'," +
        "        'div[id*=\"pop\"]', 'div[class*=\"pop\"]'," +
        "        'div[id*=\"banner\"]', 'div[class*=\"banner\"]'," +
        "        'div[id*=\"ad-\"]', 'div[class*=\"ad-\"]'," +
        "        'div[id*=\"ads\"]', 'div[class*=\"ads\"]'," +
        "        'div[id*=\"sponsor\"]', 'div[class*=\"sponsor\"]'," +
        "        'div[id*=\"overlay\"]', 'div[class*=\"overlay\"]'," +
        "        'div[style*=\"z-index: 2147483647\"]'," +
        "        'div[style*=\"z-index: 999999\"]'," +
        "        'div[style*=\"z-index: 9999\"]'" +
        "      ];" +
        "      badSelectors.forEach(function(sel) {" +
        "        try {" +
        "          var items = document.querySelectorAll(sel);" +
        "          for (var i = 0; i < items.length; i++) {" +
        "            var el = items[i];" +
        "            if (!el.querySelector('video') && !el.querySelector('iframe')) {" +
        "              el.remove();" +
        "            }" +
        "          }" +
        "        } catch(e) {}" +
        "      });" +
        "      try {" +
        "        var allDivs = document.querySelectorAll('div, a');" +
        "        for (var d = 0; d < allDivs.length; d++) {" +
        "          var node = allDivs[d];" +
        "          if (!node.querySelector('video') && !node.querySelector('iframe')) {" +
        "            var s = window.getComputedStyle ? window.getComputedStyle(node) : null;" +
        "            if (s && (s.position === 'fixed' || s.position === 'absolute')) {" +
        "              var zi = parseInt(s.zIndex, 10);" +
        "              if (zi > 100 && (parseFloat(s.opacity) < 0.1 || s.backgroundColor === 'transparent' || s.backgroundColor.indexOf('rgba(0, 0, 0, 0)') !== -1)) {" +
        "                if (node.offsetWidth > window.innerWidth * 0.7 && node.offsetHeight > window.innerHeight * 0.7) {" +
        "                  node.remove();" +
        "                }" +
        "              }" +
        "            }" +
        "          }" +
        "        }" +
        "      } catch(e) {}" +
        "      try {" +
        "        var allIframes = document.querySelectorAll('iframe');" +
        "        for (var j = 0; j < allIframes.length; j++) {" +
        "          grantFs(allIframes[j]);" +
        "        }" +
        "      } catch(e) {}" +
        "    }" +
        "    document.addEventListener('click', function(e) {" +
        "      var target = e.target;" +
        "      while (target && target.tagName !== 'A') {" +
        "        target = target.parentElement;" +
        "      }" +
        "      if (target && target.tagName === 'A') {" +
        "        var href = target.getAttribute('href') || '';" +
        "        var hLower = href.toLowerCase();" +
        "        var badKw = ['bet', 'casino', 'stake', 'click', 'track', 'ad', 'pop', 'bonus', 'crypto', 'game', 'streamwish', 'monetag', 'hilltop', 'alwingulla', 'propu'];" +
        "        var isAd = false;" +
        "        for (var b = 0; b < badKw.length; b++) {" +
        "          if (hLower.indexOf(badKw[b]) !== -1 && hLower.indexOf('4anime') === -1) {" +
        "            isAd = true; break;" +
        "          }" +
        "        }" +
        "        if (isAd) {" +
        "          e.preventDefault();" +
        "          e.stopPropagation();" +
        "          return false;" +
        "        }" +
        "        if (target.target === '_blank') {" +
        "          target.removeAttribute('target');" +
        "        }" +
        "      }" +
        "    }, true);" +
        "    cleanAdOverlays();" +
        "    setInterval(cleanAdOverlays, 1200);" +
        "  } catch(e) {}" +
        "})();";

    // YouTube Dark Theme CSS injected into web views
    private static final String YOUTUBE_THEME_CSS =
        "(function() {" +
        "  try {" +
        "    if (!document.getElementById('__yt_theme_style')) {" +
        "      var style = document.createElement('style');" +
        "      style.id = '__yt_theme_style';" +
        "      style.innerHTML = '" +
        "        body, html { background-color: #0f0f0f !important; color: #ffffff !important; } " +
        "        a { color: #ffffff !important; text-decoration: none !important; } " +
        "        img, video { border-radius: 8px !important; } " +
        "        .item, .card, .thumb, .video-card { border-radius: 12px !important; background: #1c1c24 !important; } " +
        "        .back { background: #1c1c24 !important; border-radius: 12px !important; border: 1px solid #2a2a38 !important; padding: 8px !important; margin-bottom: 12px !important; box-shadow: 0 4px 10px rgba(0,0,0,0.4) !important; } " +
        "        .title_desc { color: #ffffff !important; font-size: 13px !important; line-height: 1.35 !important; font-weight: 600 !important; margin: 6px 0 !important; } " +
        "        .th_video_duration { background: rgba(0,0,0,0.85) !important; color: #ffffff !important; border-radius: 4px !important; font-size: 11px !important; padding: 2px 6px !important; font-weight: bold !important; } " +
        "        .release-date { color: #888899 !important; font-size: 10px !important; } " +
        "        .icon-hd { border-radius: 4px !important; } " +
        "        .title.pure-u-1, .title.pure-u-1 h1, .title.pure-u-1 h1.bg { color: #ffffff !important; background: transparent !important; font-size: 15px !important; border: none !important; } " +
        "        .act_list a, .like a { color: #ff3366 !important; font-size: 11px !important; font-weight: 500 !important; } " +
        "        #searchform, #topNav, #topBar, .header_top, .header, #header, .pure-u-3-8.search, .search, .hidden-xs, .hidden-sm, .menu-link { display: none !important; } " +
        "        .content { margin-top: 0 !important; padding: 8px 6px !important; } " +
        "        .container { max-width: 100% !important; padding: 0 !important; } " +
        "        header, nav, .header, .navbar { background-color: #0f0f0f !important; border-bottom: 1px solid #282828 !important; } " +
        "      ';" +
        "      document.head.appendChild(style);" +
        "    }" +
        "    function fixLazy() {" +
        "      var imgs = document.querySelectorAll('img[data-src]');" +
        "      for (var i = 0; i < imgs.length; i++) {" +
        "        var ds = imgs[i].getAttribute('data-src');" +
        "        if (ds && (!imgs[i].src || imgs[i].src.indexOf('data:') === 0)) {" +
        "          imgs[i].src = ds;" +
        "        }" +
        "      }" +
        "    }" +
        "    fixLazy();" +
        "    window.addEventListener('scroll', fixLazy, { passive: true });" +
        "  } catch(e) {}" +
        "})();";

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private SecurityManager mSecurityManager;
    private static boolean sIsAuthenticated = false;
    private final StringBuilder mEnteredPin = new StringBuilder();

    private WebView mWebViewSpicy;
    private WebView mWebViewAnime;
    private WebView mWebView;
    private FrameLayout mFullscreenContainer;
    private FrameLayout mVideoSurfaceHolder;
    private View mCustomView;
    private WebChromeClient.CustomViewCallback mCustomViewCallback;

    private ProgressBar mProgressBar;
    private LinearLayout mErrorLayout;
    private Button mBtnRetry;

    // Gesture Controller & Top Bar Views
    private GestureController mGestureController;
    private View mGestureTouchView;
    private View mPlayerTopBar;
    private TextView mBtnPlayerClose;
    private TextView mBtnRewind10;
    private TextView mBtnPlayPause;
    private TextView mBtnForward10;
    private TextView mBtnAspectRatio;
    private TextView mBtnSpeed;
    private TextView mBtnLock;
    private TextView mBtnPlayerBrowse;
    private TextView mBtnPip;
    private TextView mBtnFullscreenExtPlayer;
    private LinearLayout mPillExternalPlayer;
    private String mLastStreamUrl = null;
    private String mLastStreamFormat = "HLS";
    private String mLastStreamTitle = null;



    // Soul Browser / Via Browser Player Controls & Timeline
    private View mPlayerBottomBar;
    private TextView mTxtPlayerTitle;
    private TextView mTxtPlayerClock;
    private TextView mTxtPlayerBattery;
    private TextView mTxtTimeCurrent;
    private TextView mTxtTimeTotal;
    private SeekBar mPlayerSeekBar;
    private boolean mIsUserSeeking = false;
    private double mVideoDuration = 0;
    private double mCurrentVideoPosition = 0;


    // Battery Receiver & Clock Updater
    private BroadcastReceiver mBatteryReceiver;
    private boolean mIsBatteryReceiverRegistered = false;
    private final Runnable mClockUpdateRunnable = new Runnable() {
        @Override
        public void run() {
            if (mTxtPlayerClock != null) {
                SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
                mTxtPlayerClock.setText(sdf.format(new Date()));
            }
            mHandler.postDelayed(this, 10000);
        }
    };

    // UI & Security Elements
    private FrameLayout mFabSettings;
    private LinearLayout mPopupBootloop;
    private View mLockOverlay;
    private View mDot1, mDot2, mDot3, mDot4;

    // Mandatory Update Lockout
    private View mLayoutUpdateLockout;
    private TextView mTxtLockoutVersionInfo;
    private Button mBtnLockoutUpdate;
    private Button mBtnLockoutExit;

    // YouTube App Shell Elements
    private View mYtAppHeader;
    private View mLayoutSearchBox;
    private EditText mEditSearchInput;
    private View mBtnSearchSubmit;
    private View mBtnHeaderCast;
    private TextView mBtnHeaderSearch;
    private TextView mBtnHeaderProfile;

    private View mYtChipsScroll;
    private TextView mChipAll, mChipTrending, mChipMovies, mChipSeries, mChipAnime, mChipAction, mChipRecently;

    private RelativeLayout mMiniPlayerContainer;
    private FrameLayout mMiniVideoSurface;
    private TextView mTxtMiniBadge;
    private TextView mTxtMiniTitle;
    private TextView mTxtMiniSubtitle;
    private TextView mTxtMiniChannelIcon;
    private TextView mBtnMiniPlayPause;
    private TextView mBtnMiniExpand;
    private TextView mBtnMiniClose;
    private ProgressBar mPbMiniProgress;
    private boolean mIsMiniPlayerActive = false;

    public static void safeRemoveFromParent(View view) {
        if (view != null && view.getParent() instanceof ViewGroup) {
            try {
                ((ViewGroup) view.getParent()).removeView(view);
            } catch (Exception ignored) {}
        }
    }

    private View mYtBottomNav;
    private View mTabHome, mTabTrending, mTabLibrary, mTabYou;
    private TextView mTxtTabHome, mTxtTabTrending, mTxtTabLibrary, mTxtTabYou;

    private View mYtCenterControls;

    // Active Settings Dialog
    private AlertDialog mActiveSettingsDialog = null;

    private int mOriginalOrientation;
    private String mUserAgentString;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Install CrashGuard global defensive protection
        CrashGuard.install(this);

        // Enterprise runtime integrity, signature & anti-cloning verification
        if (!AppGuard.verifyIntegrity(this)) {
            return;
        }

        mSecurityManager = new SecurityManager(this);

        // Enable edge-to-edge into display cutout / notch area
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(lp);
        }

        // Keep screen awake while streaming & ensure hardware acceleration
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED, WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED);

        setContentView(R.layout.activity_main);
        applyEdgeToEdgeImmersive();

        mWebViewSpicy = findViewById(R.id.webview_spicy);
        mWebViewAnime = findViewById(R.id.webview_anime);
        mWebView = mWebViewSpicy;

        mFullscreenContainer = findViewById(R.id.fullscreen_container);
        mVideoSurfaceHolder = findViewById(R.id.video_surface_holder);
        mProgressBar = findViewById(R.id.progressBar);
        mErrorLayout = findViewById(R.id.error_layout);
        mBtnRetry = findViewById(R.id.btn_retry);

        // Gesture and Player Controls
        mGestureTouchView = findViewById(R.id.gesture_touch_view);
        mPlayerTopBar = findViewById(R.id.player_top_bar);
        mBtnPlayerClose = findViewById(R.id.btn_player_close);
        mBtnRewind10 = findViewById(R.id.btn_rewind_10);
        mBtnPlayPause = findViewById(R.id.btn_play_pause);
        mBtnForward10 = findViewById(R.id.btn_forward_10);
        mBtnAspectRatio = findViewById(R.id.btn_aspect_ratio);
        mBtnSpeed = findViewById(R.id.btn_speed);
        mBtnLock = findViewById(R.id.btn_lock);
        mBtnPlayerBrowse = findViewById(R.id.btn_player_browse);
        mBtnPip = findViewById(R.id.btn_pip);
        mBtnFullscreenExtPlayer = findViewById(R.id.btn_fullscreen_ext_player);

        // Soul Browser Top & Bottom Bars
        mPlayerBottomBar = findViewById(R.id.player_bottom_bar);
        mTxtPlayerTitle = findViewById(R.id.txt_player_title);
        mTxtPlayerClock = findViewById(R.id.txt_player_clock);
        mTxtPlayerBattery = findViewById(R.id.txt_player_battery);
        mTxtTimeCurrent = findViewById(R.id.txt_time_current);
        mTxtTimeTotal = findViewById(R.id.txt_time_total);
        mPlayerSeekBar = findViewById(R.id.player_seekbar);

        if (mBtnPip != null) {
            mBtnPip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    enterPipMode();
                }
            });
        }

        View.OnClickListener extPlayerClickListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launchExternalPlayer(mLastStreamUrl, mLastStreamFormat);
            }
        };

        if (mBtnFullscreenExtPlayer != null) {
            mBtnFullscreenExtPlayer.setOnClickListener(extPlayerClickListener);
        }

        if (mPlayerSeekBar != null) {
            mPlayerSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    if (fromUser) {
                        double ratio = progress / 1000.0;
                        if (mVideoDuration > 0) {
                            double targetSec = ratio * mVideoDuration;
                            mCurrentVideoPosition = targetSec;
                            if (mTxtTimeCurrent != null) {
                                mTxtTimeCurrent.setText(formatTime((long) targetSec));
                            }
                        } else {
                            if (mTxtTimeCurrent != null) {
                                mTxtTimeCurrent.setText(String.format(Locale.getDefault(), "%d%%", (int)(ratio * 100)));
                            }
                        }
                    }
                }

                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {
                    mIsUserSeeking = true;
                    if (mGestureController != null) {
                        mGestureController.cancelAutoHideControls();
                    }
                }

                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {
                    mIsUserSeeking = false;
                    double ratio = seekBar.getProgress() / 1000.0;
                    if (mVideoDuration > 0) {
                        double targetSec = ratio * mVideoDuration;
                        seekVideoTo(targetSec);
                    } else {
                        seekVideoRatio(ratio);
                    }
                    if (mGestureController != null) {
                        mGestureController.scheduleAutoHideControls();
                    }
                }
            });
        }



        mBatteryReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (intent != null && Intent.ACTION_BATTERY_CHANGED.equals(intent.getAction())) {
                    int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                    int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
                    if (level >= 0 && scale > 0) {
                        int pct = (int) ((level / (float) scale) * 100);
                        if (mTxtPlayerBattery != null) {
                            mTxtPlayerBattery.setText(" 🔋 " + pct + "%");
                        }
                    }
                }
            }
        };

        // UI & Security Elements
        mFabSettings = findViewById(R.id.fab_settings);
        mPopupBootloop = findViewById(R.id.popup_bootloop);
        mLockOverlay = findViewById(R.id.lock_overlay);
        mDot1 = findViewById(R.id.dot_1);
        mDot2 = findViewById(R.id.dot_2);
        mDot3 = findViewById(R.id.dot_3);
        mDot4 = findViewById(R.id.dot_4);

        // Mandatory Update Lockout
        mLayoutUpdateLockout = findViewById(R.id.layout_update_lockout);
        mTxtLockoutVersionInfo = findViewById(R.id.txt_lockout_version_info);
        mBtnLockoutUpdate = findViewById(R.id.btn_lockout_update);
        mBtnLockoutExit = findViewById(R.id.btn_lockout_exit);

        setupGestureController();
        setupYouTubeAppShell();
        setupWebView();
        setupPortalHub();
        setupSettingsAndKeypad();

        if (mBtnRetry != null) {
            mBtnRetry.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (mErrorLayout != null) mErrorLayout.setVisibility(View.GONE);
                    if (mWebView != null) {
                        mWebView.setVisibility(View.VISIBLE);
                        mWebView.reload();
                    }
                }
            });
        }

        // Enforce lock verification
        checkSecurityLock();

        if (savedInstanceState != null) {
            Bundle spicyBundle = savedInstanceState.getBundle("spicy_state");
            if (spicyBundle != null && mWebViewSpicy != null) {
                mWebViewSpicy.restoreState(spicyBundle);
            }
            Bundle animeBundle = savedInstanceState.getBundle("anime_state");
            if (animeBundle != null && mWebViewAnime != null) {
                mWebViewAnime.restoreState(animeBundle);
            }
            mIsPortalHubVisible = savedInstanceState.getBoolean("is_portal_hub_visible", true);
            mCurrentChannel = savedInstanceState.getString("current_channel", "HOME");
            loadHistoryFromPrefs();
            if (mIsPortalHubVisible) {
                showPortalHub();
            } else {
                if (mLayoutPortalHub != null) mLayoutPortalHub.setVisibility(View.GONE);
                if (mYtChipsScroll != null) mYtChipsScroll.setVisibility(View.VISIBLE);
                if ("ANIME".equals(mCurrentChannel)) {
                    openAnimePortal();
                } else {
                    openSpicyPortal();
                }
            }
        } else {
            restorePersistentSession();
        }

        // Start periodic background OTA update checker
        AppUpdateManager.startPeriodicUpdateChecker(this);
        handleUpdateIntent(getIntent());
    }

    private void setupPortalHub() {
        mLayoutPortalHub = findViewById(R.id.layout_portal_hub);
        mCardSpicy = findViewById(R.id.card_spicy);
        mCardAnime = findViewById(R.id.card_anime);
        mBtnEnterSpicy = findViewById(R.id.btn_enter_spicy);
        mBtnEnterAnime = findViewById(R.id.btn_enter_anime);
        mHeaderBrand = findViewById(R.id.header_brand);

        View.OnClickListener spicyClick = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSpicyPortal();
            }
        };
        if (mCardSpicy != null) mCardSpicy.setOnClickListener(spicyClick);
        if (mBtnEnterSpicy != null) mBtnEnterSpicy.setOnClickListener(spicyClick);

        View.OnClickListener animeClick = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openAnimePortal();
            }
        };
        if (mCardAnime != null) mCardAnime.setOnClickListener(animeClick);
        if (mBtnEnterAnime != null) mBtnEnterAnime.setOnClickListener(animeClick);

        if (mHeaderBrand != null) {
            mHeaderBrand.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showPortalHub();
                }
            });
        }

        // Hero Featured Card Actions
        View btnHeroWatch = findViewById(R.id.btn_hero_watch);
        View cardHero = findViewById(R.id.card_hero_featured);
        View.OnClickListener heroWatchClick = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSpicyPortal();
            }
        };
        if (btnHeroWatch != null) btnHeroWatch.setOnClickListener(heroWatchClick);
        if (cardHero != null) cardHero.setOnClickListener(heroWatchClick);

        View btnHeroPlayer = findViewById(R.id.btn_hero_player);
        if (btnHeroPlayer != null) {
            btnHeroPlayer.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (mLastStreamUrl != null) {
                        launchExternalPlayer(mLastStreamUrl, mLastStreamFormat);
                    } else {
                        openSpicyPortal();
                    }
                }
            });
        }

        View btnHeroSave = findViewById(R.id.btn_hero_save);
        if (btnHeroSave != null) {
            btnHeroSave.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Toast.makeText(MainActivity.this, "❤️ Added to Saved Library", Toast.LENGTH_SHORT).show();
                }
            });
        }

        // Top Bar Random Shuffle
        View btnRandom = findViewById(R.id.btn_header_random);
        if (btnRandom != null) {
            btnRandom.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    String[] categories = {"Featured", "Trending", "Popular", "Anal", "Asian", "MILF", "Anime"};
                    String randCat = categories[(int)(Math.random() * categories.length)];
                    Toast.makeText(MainActivity.this, "🔀 Discovering: " + randCat, Toast.LENGTH_SHORT).show();
                    performWebSearch(randCat);
                }
            });
        }

        // Browse by Category Chips
        setupCatalogCategoryChips();

        // Continue Watching Cards
        setupContinueWatchingCards();
    }

    private void setupCatalogCategoryChips() {
        int[] chipIds = {
            R.id.chip_18_23, R.id.chip_anal, R.id.chip_asian,
            R.id.chip_big_cock, R.id.chip_beautiful_tits, R.id.chip_milf,
            R.id.chip_anime_cat
        };

        for (int id : chipIds) {
            final TextView chip = findViewById(id);
            if (chip != null) {
                chip.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        String cat = chip.getText().toString().replace("⚡ ", "").trim();
                        if ("Anime".equalsIgnoreCase(cat)) {
                            openAnimePortal();
                        } else {
                            performWebSearch(cat);
                        }
                    }
                });
            }
        }

        View btnAllCategories = findViewById(R.id.btn_all_categories);
        if (btnAllCategories != null) {
            btnAllCategories.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    performWebSearch("categories");
                }
            });
        }
    }

    private void setupContinueWatchingCards() {
        View card1 = findViewById(R.id.card_continue_1);
        if (card1 != null) {
            card1.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openSpicyPortal();
                }
            });
        }

        View card2 = findViewById(R.id.card_continue_2);
        if (card2 != null) {
            card2.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openAnimePortal();
                }
            });
        }

        View btnHistory = findViewById(R.id.btn_continue_history);
        if (btnHistory != null) {
            btnHistory.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showLibraryDialog();
                }
            });
        }

        // Dynamically reflect recent history count and titles if available
        TextView txtContinueCount = findViewById(R.id.txt_continue_count);
        TextView txtCard1Title = findViewById(R.id.txt_card1_title);
        TextView txtCard1Studio = findViewById(R.id.txt_card1_studio);
        TextView txtCard2Title = findViewById(R.id.txt_card2_title);
        TextView txtCard2Studio = findViewById(R.id.txt_card2_studio);

        int totalCount = mSpicyHistory.size() + mAnimeHistory.size();
        if (txtContinueCount != null) {
            txtContinueCount.setText(String.valueOf(Math.max(2, totalCount)));
        }

        if (!mSpicyHistory.isEmpty()) {
            HistoryEntry entry1 = mSpicyHistory.get(0);
            if (txtCard1Title != null && entry1.title != null && !entry1.title.isEmpty()) {
                txtCard1Title.setText(entry1.title);
            }
            if (txtCard1Studio != null) {
                txtCard1Studio.setText("Brazzers");
            }
        }

        if (!mAnimeHistory.isEmpty()) {
            HistoryEntry entry2 = mAnimeHistory.get(0);
            if (txtCard2Title != null && entry2.title != null && !entry2.title.isEmpty()) {
                txtCard2Title.setText(entry2.title);
            }
            if (txtCard2Studio != null) {
                txtCard2Studio.setText("HiAnime");
            }
        }
    }

    public static String cleanTitle(String rawTitle, String url, String channel) {
        String title = rawTitle != null ? rawTitle.trim() : null;
        if (title != null && !title.isEmpty()) {
            title = title.replaceAll("(?i)\\s*[-|–—]\\s*(Watch\\s+)?(Siska|Anime|Zoro|HiAnime|Aniwatch|9anime|Gogoanime|WatchFree|FreeOnline|ThePornDude|Bootv).*$", "");
            title = title.replaceAll("(?i)^(Watch\\s+)", "");
            title = title.trim();
            if (!title.isEmpty()
                    && !title.equalsIgnoreCase("untitled")
                    && !title.contains("Just a moment")
                    && !title.contains("Cloudflare")
                    && !title.contains("Attention Required")
                    && !title.startsWith("http://")
                    && !title.startsWith("https://")) {
                return title;
            }
        }

        if (url != null && !url.isEmpty()) {
            try {
                Uri uri = Uri.parse(url);
                String path = uri.getPath();
                if (path != null && path.length() > 1) {
                    if (path.endsWith("/")) path = path.substring(0, path.length() - 1);
                    int idx = path.lastIndexOf('/');
                    String slug = (idx >= 0) ? path.substring(idx + 1) : path;
                    if (slug.contains(".")) slug = slug.substring(0, slug.lastIndexOf('.'));
                    slug = slug.replace('-', ' ').replace('_', ' ').replaceAll("\\s+", " ").trim();
                    if (slug.length() > 2 && !slug.matches("^[0-9]+$")) {
                        return capitalizeWords(slug);
                    }
                }
            } catch (Exception ignored) {}
        }

        return "ANIME".equalsIgnoreCase(channel) ? "Anime Video" : "Spicy Video";
    }

    private static String capitalizeWords(String str) {
        if (str == null || str.isEmpty()) return str;
        String[] words = str.split(" ");
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (w.isEmpty()) continue;
            sb.append(Character.toUpperCase(w.charAt(0)));
            if (w.length() > 1) {
                sb.append(w.substring(1).toLowerCase(Locale.ROOT));
            }
            sb.append(" ");
        }
        return sb.toString().trim();
    }

    private boolean isValidPageUrl(String url) {
        if (url == null || url.isEmpty() || url.equals("about:blank") || url.startsWith("javascript:")) {
            return false;
        }
        if (isAdOrTracker(url)) {
            return false;
        }
        try {
            Uri uri = Uri.parse(url);
            String scheme = uri.getScheme();
            if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
                return false;
            }
            String host = uri.getHost();
            if (host == null || host.isEmpty()) return false;
        } catch (Exception ignored) {
            return false;
        }
        return true;
    }

    private void addHistoryEntry(String channel, String title, String url) {
        if (!isValidPageUrl(url)) return;

        String clean = cleanTitle(title, url, channel);

        LinkedList<HistoryEntry> list = "ANIME".equals(channel) ? mAnimeHistory : mSpicyHistory;
        synchronized (list) {
            for (Iterator<HistoryEntry> it = list.iterator(); it.hasNext();) {
                HistoryEntry entry = it.next();
                if (url.equalsIgnoreCase(entry.url)) {
                    it.remove();
                }
            }
            list.addFirst(new HistoryEntry(clean, url));
            while (list.size() > 25) {
                list.removeLast();
            }
        }
        saveHistoryToPrefs();
    }

    private void updateHistoryTitle(String channel, String url, String newTitle) {
        if (newTitle == null || newTitle.trim().isEmpty()) return;
        String clean = cleanTitle(newTitle, url, channel);
        if (clean == null || clean.isEmpty()) return;

        LinkedList<HistoryEntry> list = "ANIME".equals(channel) ? mAnimeHistory : mSpicyHistory;
        boolean updated = false;
        synchronized (list) {
            if (url != null) {
                for (HistoryEntry entry : list) {
                    if (url.equalsIgnoreCase(entry.url)) {
                        entry.title = clean;
                        updated = true;
                        break;
                    }
                }
            } else if (!list.isEmpty()) {
                list.getFirst().title = clean;
                updated = true;
            }
        }
        if (updated) {
            saveHistoryToPrefs();
        }
    }

    private void saveHistoryToPrefs() {
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS_SESSION, Context.MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();

            JSONArray spicyArr = new JSONArray();
            synchronized (mSpicyHistory) {
                for (HistoryEntry entry : mSpicyHistory) {
                    JSONObject obj = new JSONObject();
                    obj.put("title", entry.title);
                    obj.put("url", entry.url);
                    obj.put("timestamp", entry.timestamp);
                    spicyArr.put(obj);
                }
            }
            editor.putString(KEY_HISTORY_SPICY, spicyArr.toString());

            JSONArray animeArr = new JSONArray();
            synchronized (mAnimeHistory) {
                for (HistoryEntry entry : mAnimeHistory) {
                    JSONObject obj = new JSONObject();
                    obj.put("title", entry.title);
                    obj.put("url", entry.url);
                    obj.put("timestamp", entry.timestamp);
                    animeArr.put(obj);
                }
            }
            editor.putString(KEY_HISTORY_ANIME, animeArr.toString());
            editor.apply();
        } catch (Exception ignored) {}
    }

    private void loadHistoryFromPrefs() {
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS_SESSION, Context.MODE_PRIVATE);
            String spicyJson = prefs.getString(KEY_HISTORY_SPICY, null);
            if (spicyJson != null && !spicyJson.isEmpty()) {
                JSONArray arr = new JSONArray(spicyJson);
                synchronized (mSpicyHistory) {
                    mSpicyHistory.clear();
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject obj = arr.getJSONObject(i);
                        HistoryEntry e = new HistoryEntry(obj.optString("title"), obj.optString("url"));
                        e.timestamp = obj.optLong("timestamp", System.currentTimeMillis());
                        mSpicyHistory.add(e);
                    }
                }
            }

            String animeJson = prefs.getString(KEY_HISTORY_ANIME, null);
            if (animeJson != null && !animeJson.isEmpty()) {
                JSONArray arr = new JSONArray(animeJson);
                synchronized (mAnimeHistory) {
                    mAnimeHistory.clear();
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject obj = arr.getJSONObject(i);
                        HistoryEntry e = new HistoryEntry(obj.optString("title"), obj.optString("url"));
                        e.timestamp = obj.optLong("timestamp", System.currentTimeMillis());
                        mAnimeHistory.add(e);
                    }
                }
            }
        } catch (Exception ignored) {}
    }

    private void saveLastVisitedPage(String channel, String url, String title) {
        if (!isValidPageUrl(url)) return;
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS_SESSION, Context.MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();
            if ("ANIME".equalsIgnoreCase(channel)) {
                editor.putString(KEY_LAST_URL_ANIME, url);
                if (title != null) editor.putString(KEY_LAST_TITLE_ANIME, cleanTitle(title, url, "ANIME"));
            } else {
                editor.putString(KEY_LAST_URL_SPICY, url);
                if (title != null) editor.putString(KEY_LAST_TITLE_SPICY, cleanTitle(title, url, "SPICY"));
            }
            editor.putString(KEY_LAST_ACTIVE_CHANNEL, channel);
            editor.putBoolean(KEY_PORTAL_HUB_VISIBLE, false);
            editor.apply();
        } catch (Exception ignored) {}
    }

    private String getLastVisitedPage(String channel) {
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS_SESSION, Context.MODE_PRIVATE);
            if ("ANIME".equalsIgnoreCase(channel)) {
                return prefs.getString(KEY_LAST_URL_ANIME, null);
            } else {
                return prefs.getString(KEY_LAST_URL_SPICY, null);
            }
        } catch (Exception ignored) {
            return null;
        }
    }

    private void saveSessionCategory(String channel, boolean hubVisible) {
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS_SESSION, Context.MODE_PRIVATE);
            prefs.edit()
                .putString(KEY_LAST_ACTIVE_CHANNEL, channel)
                .putBoolean(KEY_PORTAL_HUB_VISIBLE, hubVisible)
                .apply();
        } catch (Exception ignored) {}
    }

    private void savePortalHubVisible(boolean hubVisible) {
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS_SESSION, Context.MODE_PRIVATE);
            prefs.edit()
                .putBoolean(KEY_PORTAL_HUB_VISIBLE, hubVisible)
                .apply();
        } catch (Exception ignored) {}
    }

    private void restorePersistentSession() {
        loadHistoryFromPrefs();

        SharedPreferences prefs = getSharedPreferences(PREFS_SESSION, Context.MODE_PRIVATE);
        boolean hubVisible = prefs.getBoolean(KEY_PORTAL_HUB_VISIBLE, true);
        String lastChannel = prefs.getString(KEY_LAST_ACTIVE_CHANNEL, null);

        if (!hubVisible && lastChannel != null && ("SPICY".equals(lastChannel) || "ANIME".equals(lastChannel))) {
            if ("ANIME".equals(lastChannel)) {
                openAnimePortal();
            } else {
                openSpicyPortal();
            }
        } else {
            showPortalHub();
        }
    }

    private void showPortalHub() {
        if (mFullscreenContainer != null && mFullscreenContainer.getVisibility() == View.VISIBLE) {
            exitFullscreenVideo();
        }
        if (mWebViewSpicy != null) mWebViewSpicy.onPause();
        if (mWebViewAnime != null) mWebViewAnime.onPause();

        mIsPortalHubVisible = true;
        savePortalHubVisible(true);
        if (mLayoutPortalHub != null) {
            mLayoutPortalHub.setVisibility(View.VISIBLE);
            mLayoutPortalHub.bringToFront();
        }
        if (mWebViewSpicy != null) mWebViewSpicy.setVisibility(View.GONE);
        if (mWebViewAnime != null) mWebViewAnime.setVisibility(View.GONE);
        if (mYtChipsScroll != null) {
            mYtChipsScroll.setVisibility(View.GONE);
        }
        if (mProgressBar != null) {
            mProgressBar.setVisibility(View.GONE);
        }
        if (mErrorLayout != null) {
            mErrorLayout.setVisibility(View.GONE);
        }
        setBottomNavActive(0);
        if (mFabSettings != null) {
            mFabSettings.bringToFront();
        }
    }

    private void openSpicyPortal() {
        if (mWebViewAnime != null) {
            mWebViewAnime.onPause();
        }
        mIsPortalHubVisible = false;
        mCurrentChannel = "SPICY";
        mWebView = mWebViewSpicy;
        if (mWebViewSpicy != null) {
            mWebViewSpicy.onResume();
        }
        saveSessionCategory("SPICY", false);
        if (mLayoutPortalHub != null) {
            mLayoutPortalHub.setVisibility(View.GONE);
        }
        if (mYtChipsScroll != null) {
            mYtChipsScroll.setVisibility(View.VISIBLE);
        }
        if (mWebViewAnime != null) {
            mWebViewAnime.setVisibility(View.GONE);
        }
        if (mWebViewSpicy != null) {
            mWebViewSpicy.setVisibility(View.VISIBLE);
            if (mWebViewSpicy.getUrl() == null) {
                String lastUrl = getLastVisitedPage("SPICY");
                if (isValidPageUrl(lastUrl)) {
                    mWebViewSpicy.loadUrl(lastUrl);
                } else {
                    mWebViewSpicy.loadUrl(TARGET_URL);
                }
            }
        }
        selectChip(mChipAll);
    }

    private void openAnimePortal() {
        if (mWebViewSpicy != null) {
            mWebViewSpicy.onPause();
        }
        mIsPortalHubVisible = false;
        mCurrentChannel = "ANIME";
        mWebView = mWebViewAnime;
        if (mWebViewAnime != null) {
            mWebViewAnime.onResume();
        }
        saveSessionCategory("ANIME", false);
        if (mLayoutPortalHub != null) {
            mLayoutPortalHub.setVisibility(View.GONE);
        }
        if (mYtChipsScroll != null) {
            mYtChipsScroll.setVisibility(View.VISIBLE);
        }
        if (mWebViewSpicy != null) {
            mWebViewSpicy.setVisibility(View.GONE);
        }
        if (mWebViewAnime != null) {
            mWebViewAnime.setVisibility(View.VISIBLE);
            if (mWebViewAnime.getUrl() == null) {
                String lastUrl = getLastVisitedPage("ANIME");
                if (isValidPageUrl(lastUrl)) {
                    mWebViewAnime.loadUrl(lastUrl);
                } else {
                    mWebViewAnime.loadUrl(ANIME_URL);
                }
            }
        }
        selectChip(mChipAnime);
    }

    private boolean mHasShownPopup = false;

    private void showBootloopSignaturePopup() {
        if (mHasShownPopup || mPopupBootloop == null) return;
        mHasShownPopup = true;
        mPopupBootloop.bringToFront();
        mPopupBootloop.setVisibility(View.VISIBLE);
        mPopupBootloop.setAlpha(0f);
        mPopupBootloop.setTranslationY(40f);
        mPopupBootloop.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(400)
                .start();

        // Auto dismiss after 3.5 seconds
        mHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (mPopupBootloop != null) {
                    mPopupBootloop.animate()
                            .alpha(0f)
                            .translationY(40f)
                            .setDuration(500)
                            .withEndAction(new Runnable() {
                                @Override
                                public void run() {
                                    mPopupBootloop.setVisibility(View.GONE);
                                }
                            }).start();
                }
            }
        }, 3500);
    }

    private void updatePinDots() {
        int len = mEnteredPin.length();
        if (mDot1 != null) mDot1.setBackgroundResource(len >= 1 ? R.drawable.pin_dot_filled : R.drawable.pin_dot_empty);
        if (mDot2 != null) mDot2.setBackgroundResource(len >= 2 ? R.drawable.pin_dot_filled : R.drawable.pin_dot_empty);
        if (mDot3 != null) mDot3.setBackgroundResource(len >= 3 ? R.drawable.pin_dot_filled : R.drawable.pin_dot_empty);
        if (mDot4 != null) mDot4.setBackgroundResource(len >= 4 ? R.drawable.pin_dot_filled : R.drawable.pin_dot_empty);
    }

    private void onKeypadDigit(String digit) {
        if (mEnteredPin.length() < 6) {
            mEnteredPin.append(digit);
            updatePinDots();

            // INSTANT AUTO-UNLOCK: As soon as PIN matches, enter app automatically!
            if (mSecurityManager.verifyPin(mEnteredPin.toString())) {
                unlockApp();
                mEnteredPin.setLength(0);
                updatePinDots();
                return;
            }

            int requiredLen = mSecurityManager.getPinLength();
            if (mEnteredPin.length() >= requiredLen) {
                // Incorrect PIN entered
                Toast.makeText(MainActivity.this, "Incorrect PIN. Try again.", Toast.LENGTH_SHORT).show();
                mHandler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        mEnteredPin.setLength(0);
                        updatePinDots();
                    }
                }, 250);
            }
        }
    }

    private void setupSettingsAndKeypad() {
        // Floating Action Button (60% transparent)
        if (mFabSettings != null) {
            mFabSettings.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showSettingsDialog();
                }
            });
        }

        // Numeric Keypad Click Listeners
        int[] keyIds = {R.id.key_0, R.id.key_1, R.id.key_2, R.id.key_3, R.id.key_4, R.id.key_5, R.id.key_6, R.id.key_7, R.id.key_8, R.id.key_9};
        for (int id : keyIds) {
            final TextView key = findViewById(id);
            if (key != null) {
                key.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(final View v) {
                        v.animate().scaleX(0.88f).scaleY(0.88f).setDuration(50).withEndAction(new Runnable() {
                            @Override
                            public void run() {
                                v.animate().scaleX(1.0f).scaleY(1.0f).setDuration(70).start();
                            }
                        }).start();
                        onKeypadDigit(key.getText().toString());
                    }
                });
            }
        }

        View keyDel = findViewById(R.id.key_del);
        if (keyDel != null) {
            keyDel.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(final View v) {
                    v.animate().scaleX(0.88f).scaleY(0.88f).setDuration(50).withEndAction(new Runnable() {
                        @Override
                        public void run() {
                            v.animate().scaleX(1.0f).scaleY(1.0f).setDuration(70).start();
                        }
                    }).start();
                    if (mEnteredPin.length() > 0) {
                        mEnteredPin.deleteCharAt(mEnteredPin.length() - 1);
                        updatePinDots();
                    }
                }
            });
        }

        View keyBio = findViewById(R.id.key_bio);
        if (keyBio != null) {
            keyBio.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    triggerBiometricUnlock();
                }
            });
        }
    }

    private void checkSecurityLock() {
        if (!mSecurityManager.isPinSet() || !mSecurityManager.isLockEnabled()) {
            mLockOverlay.setVisibility(View.GONE);
            sIsAuthenticated = true;
            showBootloopSignaturePopup();
            return;
        }

        if (!sIsAuthenticated) {
            mLockOverlay.setVisibility(View.VISIBLE);
            mLockOverlay.bringToFront();
            mEnteredPin.setLength(0);
            updatePinDots();

            TextView txtPrompt = findViewById(R.id.txt_lock_prompt);
            if (txtPrompt != null) {
                if (mSecurityManager.isDefaultPin()) {
                    txtPrompt.setText("Enter PIN to Unlock\n(Default: 0000)");
                } else {
                    txtPrompt.setText("Enter PIN to Unlock");
                }
            }

            if (mSecurityManager.isBiometricEnabled() && mSecurityManager.isBiometricSupported()) {
                triggerBiometricUnlock();
            }
        } else {
            mLockOverlay.setVisibility(View.GONE);
            showBootloopSignaturePopup();
        }
    }

    private void triggerBiometricUnlock() {
        mSecurityManager.authenticateWithBiometrics(this, new SecurityManager.BiometricCallback() {
            @Override
            public void onSuccess() {
                unlockApp();
            }

            @Override
            public void onUsePin() {
                // Keep keypad active
            }

            @Override
            public void onError(String message) {
                // Keep keypad active
            }

            @Override
            public void onFailed() {
                Toast.makeText(MainActivity.this, "Fingerprint not recognized", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void unlockApp() {
        sIsAuthenticated = true;
        mLockOverlay.setVisibility(View.GONE);
        applyEdgeToEdgeImmersive();
        showBootloopSignaturePopup();
    }

    private void showSettingsDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        LayoutInflater inflater = getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_settings, null);
        builder.setView(dialogView);

        final AlertDialog dialog = builder.create();
        mActiveSettingsDialog = dialog;
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        View btnClose = dialogView.findViewById(R.id.btn_close_settings);
        Button btnDone = dialogView.findViewById(R.id.btn_done_settings);
        final View rowPinLock = dialogView.findViewById(R.id.row_pin_lock);
        final Switch switchPin = dialogView.findViewById(R.id.switch_pin_lock);
        final Button btnChangePin = dialogView.findViewById(R.id.btn_change_pin);
        final Button btnRemovePin = dialogView.findViewById(R.id.btn_remove_pin);
        final Button btnLockNow = dialogView.findViewById(R.id.btn_lock_now);
        final View rowFingerprint = dialogView.findViewById(R.id.row_fingerprint);
        final Switch switchFingerprint = dialogView.findViewById(R.id.switch_fingerprint);
        final View rowAutoUpdate = dialogView.findViewById(R.id.row_auto_update);
        final Switch switchAutoUpdate = dialogView.findViewById(R.id.switch_auto_update);
        Button btnClearCache = dialogView.findViewById(R.id.btn_clear_cache);

        if (rowPinLock != null) {
            rowPinLock.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    switchPin.toggle();
                }
            });
        }

        final Runnable refreshPinButtons = new Runnable() {
            @Override
            public void run() {
                boolean hasPin = mSecurityManager.isPinSet();
                boolean lockEnabled = mSecurityManager.isLockEnabled();
                btnChangePin.setText(hasPin ? "🔑 Change PIN Code" : "🔑 Set PIN Code");
                btnChangePin.setEnabled(true);
                btnChangePin.setAlpha(1.0f);
                if (btnRemovePin != null) {
                    btnRemovePin.setVisibility(hasPin ? View.VISIBLE : View.GONE);
                }
                if (btnLockNow != null) {
                    btnLockNow.setVisibility((hasPin && lockEnabled) ? View.VISIBLE : View.GONE);
                }
                switchFingerprint.setEnabled(hasPin && lockEnabled && mSecurityManager.isBiometricSupported());
            }
        };

        if (btnLockNow != null) {
            btnLockNow.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                    sIsAuthenticated = false;
                    checkSecurityLock();
                }
            });
        }

        switchPin.setChecked(mSecurityManager.isLockEnabled());
        switchFingerprint.setChecked(mSecurityManager.isBiometricEnabled());
        refreshPinButtons.run();

        switchPin.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (isChecked) {
                    if (!mSecurityManager.isPinSet()) {
                        showPinSetupDialog(new Runnable() {
                            @Override
                            public void run() {
                                mSecurityManager.setLockEnabled(true);
                                switchPin.setChecked(true);
                                switchFingerprint.setEnabled(mSecurityManager.isBiometricSupported());
                                refreshPinButtons.run();
                            }
                        }, new Runnable() {
                            @Override
                            public void run() {
                                switchPin.setChecked(false);
                                refreshPinButtons.run();
                            }
                        });
                    } else {
                        mSecurityManager.setLockEnabled(true);
                        switchFingerprint.setEnabled(mSecurityManager.isBiometricSupported());
                        refreshPinButtons.run();
                    }
                } else {
                    mSecurityManager.setLockEnabled(false);
                    if (mSecurityManager.isDefaultPin()) {
                        mSecurityManager.removePin();
                    }
                    switchFingerprint.setChecked(false);
                    switchFingerprint.setEnabled(false);
                    refreshPinButtons.run();
                    mEnteredPin.setLength(0);
                    sIsAuthenticated = true;
                    mLockOverlay.setVisibility(View.GONE);
                }
            }
        });

        btnChangePin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showPinSetupDialog(new Runnable() {
                    @Override
                    public void run() {
                        refreshPinButtons.run();
                    }
                }, null);
            }
        });

        btnRemovePin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("Remove Password")
                        .setMessage("Are you sure you want to remove password protection? BOOTV will open without a PIN or fingerprint.")
                        .setPositiveButton("Remove", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int which) {
                                mSecurityManager.removePin();
                                switchPin.setChecked(false);
                                switchFingerprint.setChecked(false);
                                switchFingerprint.setEnabled(false);
                                refreshPinButtons.run();
                                mEnteredPin.setLength(0);
                                sIsAuthenticated = true;
                                mLockOverlay.setVisibility(View.GONE);
                                Toast.makeText(MainActivity.this, "Password protection removed", Toast.LENGTH_SHORT).show();
                            }
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            }
        });

        if (rowFingerprint != null) {
            rowFingerprint.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (!mSecurityManager.isBiometricSupported()) {
                        Toast.makeText(MainActivity.this, "Fingerprint not available or not enrolled in device settings", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (!mSecurityManager.isPinSet() || !mSecurityManager.isLockEnabled()) {
                        Toast.makeText(MainActivity.this, "Enable PIN lock first to use Fingerprint unlock", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    switchFingerprint.toggle();
                }
            });
        }

        switchFingerprint.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (isChecked) {
                    if (!mSecurityManager.isBiometricSupported()) {
                        Toast.makeText(MainActivity.this, "Fingerprint not available or not enrolled in device settings", Toast.LENGTH_SHORT).show();
                        switchFingerprint.setChecked(false);
                        return;
                    }
                    if (!mSecurityManager.isPinSet() || !mSecurityManager.isLockEnabled()) {
                        Toast.makeText(MainActivity.this, "Enable PIN lock first to use Fingerprint unlock", Toast.LENGTH_SHORT).show();
                        switchFingerprint.setChecked(false);
                        return;
                    }
                }
                mSecurityManager.setBiometricEnabled(isChecked);
            }
        });

        btnClearCache.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mWebView.clearCache(true);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    CookieManager.getInstance().removeAllCookies(null);
                    CookieManager.getInstance().flush();
                }
                Toast.makeText(MainActivity.this, "Cache and Cookies cleared successfully!", Toast.LENGTH_SHORT).show();
            }
        });

        if (switchAutoUpdate != null) {
            switchAutoUpdate.setChecked(AppUpdateManager.isAutoUpdateEnabled(MainActivity.this));
            switchAutoUpdate.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    AppUpdateManager.setAutoUpdateEnabled(MainActivity.this, isChecked);
                    if (isChecked) {
                        AppUpdateManager.startPeriodicUpdateChecker(MainActivity.this);
                        Toast.makeText(MainActivity.this, "Auto-update background checker enabled", Toast.LENGTH_SHORT).show();
                    } else {
                        AppUpdateManager.stopPeriodicUpdateChecker();
                        Toast.makeText(MainActivity.this, "Auto-update background checker disabled", Toast.LENGTH_SHORT).show();
                    }
                }
            });
        }

        if (rowAutoUpdate != null) {
            rowAutoUpdate.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (switchAutoUpdate != null) {
                        switchAutoUpdate.toggle();
                    }
                }
            });
        }

        Button btnCheckUpdate = dialogView.findViewById(R.id.btn_check_update);
        if (btnCheckUpdate != null) {
            btnCheckUpdate.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    AppUpdateManager.checkForUpdates(MainActivity.this, true);
                }
            });
        }

        Button btnTelegram = dialogView.findViewById(R.id.btn_telegram_owner);
        if (btnTelegram != null) {
            btnTelegram.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    try {
                        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(AppGuard.getTelegramUrl()));
                        startActivity(intent);
                    } catch (Exception e) {
                        Toast.makeText(MainActivity.this, "Unable to open Telegram link", Toast.LENGTH_SHORT).show();
                    }
                }
            });
        }

        View.OnClickListener dismissListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (dialog != null && dialog.isShowing()) {
                    dialog.dismiss();
                }
                applyEdgeToEdgeImmersive();
            }
        };

        if (btnClose != null) btnClose.setOnClickListener(dismissListener);
        if (btnDone != null) btnDone.setOnClickListener(dismissListener);

        dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface d) {
                mActiveSettingsDialog = null;
                applyEdgeToEdgeImmersive();
            }
        });

        dialog.setOnCancelListener(new DialogInterface.OnCancelListener() {
            @Override
            public void onCancel(DialogInterface d) {
                mActiveSettingsDialog = null;
                applyEdgeToEdgeImmersive();
            }
        });

        dialog.show();

        if (dialog.getWindow() != null) {
            Window window = dialog.getWindow();
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.setWindowAnimations(android.R.style.Animation_Dialog);
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);

            WindowManager.LayoutParams lp = new WindowManager.LayoutParams();
            lp.copyFrom(window.getAttributes());
            lp.dimAmount = 0.65f;

            int displayWidth = getResources().getDisplayMetrics().widthPixels;
            int maxDialogWidth = (int) (480 * getResources().getDisplayMetrics().density);
            lp.width = Math.min((int) (displayWidth * 0.92f), maxDialogWidth);
            lp.height = WindowManager.LayoutParams.WRAP_CONTENT;
            lp.gravity = Gravity.CENTER;
            window.setAttributes(lp);
        }
    }

    private void showPinSetupDialog(final Runnable onSuccess, final Runnable onCancel) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        LayoutInflater inflater = getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_pin_setup, null);
        builder.setView(dialogView);

        final AlertDialog dialog = builder.create();
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        final EditText edtPin = dialogView.findViewById(R.id.edt_pin_input);
        Button btnCancel = dialogView.findViewById(R.id.btn_cancel_pin);
        Button btnConfirm = dialogView.findViewById(R.id.btn_confirm_pin);

        btnConfirm.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String pin = edtPin.getText().toString().trim();
                if (pin.length() < 4) {
                    Toast.makeText(MainActivity.this, "PIN must be at least 4 digits", Toast.LENGTH_SHORT).show();
                    return;
                }
                mSecurityManager.savePin(pin);
                Toast.makeText(MainActivity.this, "PIN saved successfully!", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
                if (onSuccess != null) onSuccess.run();
                applyEdgeToEdgeImmersive();
            }
        });

        btnCancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
                if (onCancel != null) onCancel.run();
                applyEdgeToEdgeImmersive();
            }
        });

        dialog.show();

        if (dialog.getWindow() != null) {
            Window window = dialog.getWindow();
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);

            WindowManager.LayoutParams lp = new WindowManager.LayoutParams();
            lp.copyFrom(window.getAttributes());
            lp.dimAmount = 0.65f;

            int displayWidth = getResources().getDisplayMetrics().widthPixels;
            int maxDialogWidth = (int) (400 * getResources().getDisplayMetrics().density);
            lp.width = Math.min((int) (displayWidth * 0.88f), maxDialogWidth);
            lp.height = WindowManager.LayoutParams.WRAP_CONTENT;
            lp.gravity = Gravity.CENTER;
            window.setAttributes(lp);
        }

        edtPin.requestFocus();
        edtPin.postDelayed(new Runnable() {
            @Override
            public void run() {
                InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.showSoftInput(edtPin, InputMethodManager.SHOW_IMPLICIT);
                }
            }
        }, 150);
    }

    public void applyEdgeToEdgeImmersive() {
        int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;

        getWindow().getDecorView().setSystemUiVisibility(flags);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            applyEdgeToEdgeImmersive();
        }
    }

    private void setupGestureController() {
        View hudBrightness = findViewById(R.id.hud_brightness);
        TextView txtBrightness = findViewById(R.id.txt_brightness);
        ProgressBar pbBrightness = findViewById(R.id.pb_brightness);

        View hudVolume = findViewById(R.id.hud_volume);
        TextView txtVolume = findViewById(R.id.txt_volume);
        ProgressBar pbVolume = findViewById(R.id.pb_volume);

        View hudSeek = findViewById(R.id.hud_seek);
        TextView txtSeekDelta = findViewById(R.id.txt_seek_delta);
        TextView hudFeedback = findViewById(R.id.hud_feedback);

        View seekZoneLeft = findViewById(R.id.seek_zone_left);
        View seekZoneRight = findViewById(R.id.seek_zone_right);
        View badgeSpeedBoost = findViewById(R.id.badge_speed_boost);
        TextView txtSeekTarget = findViewById(R.id.txt_seek_target);
        TextView txtVolumeIcon = findViewById(R.id.txt_volume_icon);

        mGestureController = new GestureController(
                this,
                mGestureTouchView,
                mPlayerTopBar,
                mBtnRewind10,
                mBtnPlayPause,
                mBtnForward10,
                hudBrightness, txtBrightness, pbBrightness,
                hudVolume, txtVolume, pbVolume,
                hudSeek, txtSeekDelta,
                hudFeedback,
                new GestureController.VideoActionListener() {
                    @Override
                    public void onSeek(int secondsDelta) {
                        executeVideoSeek(secondsDelta);
                    }

                    @Override
                    public void onPlaybackControl(boolean shouldPlay) {
                        executeVideoPlaybackState(shouldPlay);
                    }

                    @Override
                    public void onSpeedChange(float speed) {
                        executeVideoSpeed(speed);
                        mBtnSpeed.setText("⚡ " + speed + "x");
                    }

                    @Override
                    public void onAspectRatioChange(int mode) {
                        applyAspectRatio(mode);
                    }

                    @Override
                    public void onMinimize() {
                        minimizeToMiniPlayer();
                    }
                }
        );

        mGestureController.setSeekZones(seekZoneLeft, seekZoneRight);
        mGestureController.setSpeedBoostBadge(badgeSpeedBoost);
        mGestureController.setSeekTargetView(txtSeekTarget);
        mGestureController.setVolumeIconView(txtVolumeIcon);
        mGestureController.setBottomBar(mPlayerBottomBar);

        mBtnPlayerClose.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                minimizeToMiniPlayer();
            }
        });

        mBtnAspectRatio.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int mode = mGestureController.cycleAspectRatio();
                switch (mode) {
                    case 1: mBtnAspectRatio.setText("⤢ Fill"); break;
                    case 2: mBtnAspectRatio.setText("⤢ Stretch"); break;
                    default: mBtnAspectRatio.setText("⤢ Fit"); break;
                }
            }
        });

        mBtnSpeed.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mGestureController.cycleSpeed();
            }
        });

        mBtnLock.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean locked = mGestureController.toggleLock();
                mBtnLock.setText(locked ? "🔒 Locked" : "🔓 Lock");
            }
        });

        if (mBtnPlayerBrowse != null) {
            mBtnPlayerBrowse.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showLibraryDialog();
                }
            });
        }
    }

    private void setupYouTubeAppShell() {
        mYtAppHeader = findViewById(R.id.yt_app_header);
        mLayoutSearchBox = findViewById(R.id.layout_search_box);
        mEditSearchInput = findViewById(R.id.edit_search_input);
        mBtnSearchSubmit = findViewById(R.id.btn_search_submit);
        mBtnHeaderCast = findViewById(R.id.btn_header_cast);
        mBtnHeaderSearch = findViewById(R.id.btn_header_search);
        mBtnHeaderProfile = findViewById(R.id.btn_header_profile);

        mYtChipsScroll = findViewById(R.id.yt_chips_scroll);
        mChipAll = findViewById(R.id.chip_all);
        mChipTrending = findViewById(R.id.chip_trending);
        mChipMovies = findViewById(R.id.chip_movies);
        mChipSeries = findViewById(R.id.chip_series);
        mChipAnime = findViewById(R.id.chip_anime);
        mChipAction = findViewById(R.id.chip_action);
        mChipRecently = findViewById(R.id.chip_recently);

        mMiniPlayerContainer = findViewById(R.id.mini_player_container);
        mMiniVideoSurface = findViewById(R.id.mini_video_surface);
        mTxtMiniBadge = findViewById(R.id.txt_mini_badge);
        mTxtMiniTitle = findViewById(R.id.txt_mini_title);
        mTxtMiniSubtitle = findViewById(R.id.txt_mini_subtitle);
        mTxtMiniChannelIcon = findViewById(R.id.txt_mini_channel_icon);
        mBtnMiniPlayPause = findViewById(R.id.btn_mini_play_pause);
        mBtnMiniExpand = findViewById(R.id.btn_mini_expand);
        mBtnMiniClose = findViewById(R.id.btn_mini_close);
        mPbMiniProgress = findViewById(R.id.pb_mini_progress);

        mYtBottomNav = findViewById(R.id.yt_bottom_nav);
        mTabHome = findViewById(R.id.tab_home);
        mTabTrending = findViewById(R.id.tab_trending);
        mTabLibrary = findViewById(R.id.tab_library);
        mTabYou = findViewById(R.id.tab_you);
        mTxtTabHome = findViewById(R.id.txt_tab_home);
        mTxtTabTrending = findViewById(R.id.txt_tab_trending);
        mTxtTabLibrary = findViewById(R.id.txt_tab_library);
        mTxtTabYou = findViewById(R.id.txt_tab_you);

        mYtCenterControls = findViewById(R.id.yt_center_controls);
        if (mGestureController != null) {
            mGestureController.setCenterControls(mYtCenterControls);
        }

        if (mBtnHeaderCast != null) {
            mBtnHeaderCast.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (mLastStreamUrl != null) {
                        launchExternalPlayer(mLastStreamUrl, mLastStreamFormat);
                    } else {
                        Toast.makeText(MainActivity.this, "Play a video first to cast to VLC/MPV", Toast.LENGTH_SHORT).show();
                    }
                }
            });
        }

        View.OnClickListener performSearchListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mEditSearchInput != null) {
                    String query = mEditSearchInput.getText().toString().trim();
                    if (!query.isEmpty()) {
                        performWebSearch(query);
                        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                        if (imm != null) {
                            imm.hideSoftInputFromWindow(mEditSearchInput.getWindowToken(), 0);
                        }
                    } else {
                        mEditSearchInput.requestFocus();
                        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                        if (imm != null) {
                            imm.showSoftInput(mEditSearchInput, InputMethodManager.SHOW_IMPLICIT);
                        }
                    }
                }
            }
        };

        if (mBtnHeaderSearch != null) {
            mBtnHeaderSearch.setOnClickListener(performSearchListener);
        }

        if (mBtnSearchSubmit != null) {
            mBtnSearchSubmit.setOnClickListener(performSearchListener);
        }

        if (mEditSearchInput != null) {
            mEditSearchInput.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    if (mBtnSearchSubmit != null) {
                        mBtnSearchSubmit.setVisibility(s != null && s.toString().trim().length() > 0 ? View.VISIBLE : View.GONE);
                    }
                }

                @Override
                public void afterTextChanged(Editable s) {}
            });

            mEditSearchInput.setOnEditorActionListener(new TextView.OnEditorActionListener() {
                @Override
                public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                    if (actionId == EditorInfo.IME_ACTION_SEARCH ||
                        actionId == EditorInfo.IME_ACTION_GO ||
                        actionId == EditorInfo.IME_ACTION_DONE ||
                        (event != null && event.getAction() == KeyEvent.ACTION_DOWN && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                        String query = v.getText().toString().trim();
                        if (!query.isEmpty()) {
                            performWebSearch(query);
                            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                            if (imm != null) {
                                imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
                            }
                            return true;
                        }
                    }
                    return false;
                }
            });
        }

        if (mBtnHeaderProfile != null) {
            mBtnHeaderProfile.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showSettingsDialog();
                }
            });
        }

        setupCategoryChips();

        View.OnClickListener miniExpandListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                expandFromMiniPlayer();
            }
        };

        if (mMiniPlayerContainer != null) mMiniPlayerContainer.setOnClickListener(miniExpandListener);
        if (mBtnMiniExpand != null) mBtnMiniExpand.setOnClickListener(miniExpandListener);
        if (mMiniVideoSurface != null) mMiniVideoSurface.setOnClickListener(miniExpandListener);
        if (mTxtMiniTitle != null) mTxtMiniTitle.setOnClickListener(miniExpandListener);
        if (mTxtMiniSubtitle != null) mTxtMiniSubtitle.setOnClickListener(miniExpandListener);
        if (mTxtMiniChannelIcon != null) mTxtMiniChannelIcon.setOnClickListener(miniExpandListener);

        if (mBtnMiniPlayPause != null) {
            mBtnMiniPlayPause.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (mGestureController != null) {
                        mGestureController.togglePlayPause();
                    }
                }
            });
        }

        if (mBtnMiniClose != null) {
            mBtnMiniClose.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dismissMiniPlayer();
                }
            });
        }

        setupBottomNavTabs();
    }

    private void selectChip(TextView selected) {
        TextView[] chips = {mChipAll, mChipTrending, mChipMovies, mChipSeries, mChipAnime, mChipAction, mChipRecently};
        for (TextView chip : chips) {
            if (chip != null) {
                if (chip == selected) {
                    chip.setBackgroundResource(R.drawable.yt_chip_active);
                    chip.setTextColor(getResources().getColor(R.color.yt_chip_selected_text));
                } else {
                    chip.setBackgroundResource(R.drawable.yt_chip_inactive);
                    chip.setTextColor(getResources().getColor(R.color.yt_text_primary));
                }
            }
        }
    }

    private void setupCategoryChips() {
        if (mChipAll != null) {
            mChipAll.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectChip(mChipAll);
                    openSpicyPortal();
                }
            });
        }
        if (mChipTrending != null) {
            mChipTrending.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectChip(mChipTrending);
                    performWebSearch("Trending");
                }
            });
        }
        if (mChipMovies != null) {
            mChipMovies.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectChip(mChipMovies);
                    performWebSearch("Movies");
                }
            });
        }
        if (mChipSeries != null) {
            mChipSeries.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectChip(mChipSeries);
                    performWebSearch("Series");
                }
            });
        }
        if (mChipAnime != null) {
            mChipAnime.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectChip(mChipAnime);
                    openAnimePortal();
                }
            });
        }
        if (mChipAction != null) {
            mChipAction.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectChip(mChipAction);
                    performWebSearch("Action");
                }
            });
        }
        if (mChipRecently != null) {
            mChipRecently.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectChip(mChipRecently);
                    performWebSearch("Latest");
                }
            });
        }
    }

    private void setBottomNavActive(int index) {
        TextView[] tabTexts = {mTxtTabHome, mTxtTabTrending, mTxtTabLibrary, mTxtTabYou};
        TextView iconHome = findViewById(R.id.icon_tab_home);
        TextView iconBrowse = findViewById(R.id.icon_tab_browse);
        TextView iconLibrary = findViewById(R.id.icon_tab_library);
        TextView iconSearch = findViewById(R.id.icon_tab_search);
        TextView[] tabIcons = {iconHome, iconBrowse, iconLibrary, iconSearch};

        int activeColor = getResources().getColor(R.color.brand_pink_red);
        int inactiveColor = getResources().getColor(R.color.catalog_text_muted);

        for (int i = 0; i < tabTexts.length; i++) {
            if (tabTexts[i] != null) {
                tabTexts[i].setTextColor(i == index ? activeColor : inactiveColor);
            }
            if (tabIcons[i] != null) {
                tabIcons[i].setTextColor(i == index ? activeColor : inactiveColor);
            }
        }
    }

    private void setupBottomNavTabs() {
        if (mTabHome != null) {
            mTabHome.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    setBottomNavActive(0);
                    showPortalHub();
                }
            });
        }
        if (mTabTrending != null) {
            mTabTrending.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    setBottomNavActive(1);
                    openSpicyPortal();
                }
            });
        }
        if (mTabLibrary != null) {
            mTabLibrary.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    setBottomNavActive(2);
                    showLibraryDialog();
                }
            });
        }
        if (mTabYou != null) {
            mTabYou.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    setBottomNavActive(3);
                    if (mLayoutSearchBox != null) {
                        mLayoutSearchBox.setVisibility(View.VISIBLE);
                    }
                    if (mEditSearchInput != null) {
                        mEditSearchInput.requestFocus();
                        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                        if (imm != null) {
                            imm.showSoftInput(mEditSearchInput, InputMethodManager.SHOW_IMPLICIT);
                        }
                    }
                }
            });
        }
    }

    private void performWebSearch(String query) {
        if (query == null || query.trim().isEmpty()) return;
        final String cleanQuery = query.trim();

        if (mEditSearchInput != null) {
            if (!cleanQuery.equals(mEditSearchInput.getText().toString())) {
                mEditSearchInput.setText(cleanQuery);
                mEditSearchInput.setSelection(cleanQuery.length());
            }
        }
        if (mLayoutSearchBox != null) {
            mLayoutSearchBox.setVisibility(View.VISIBLE);
        }
        if (mBtnSearchSubmit != null) {
            mBtnSearchSubmit.setVisibility(View.VISIBLE);
        }

        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null && mEditSearchInput != null) {
            imm.hideSoftInputFromWindow(mEditSearchInput.getWindowToken(), 0);
        }

        if (mFullscreenContainer != null && mFullscreenContainer.getVisibility() == View.VISIBLE) {
            exitFullscreenVideo();
        }

        mIsPortalHubVisible = false;
        savePortalHubVisible(false);
        if (mLayoutPortalHub != null) {
            mLayoutPortalHub.setVisibility(View.GONE);
        }
        if (mYtChipsScroll != null) {
            mYtChipsScroll.setVisibility(View.VISIBLE);
        }

        String searchUrl;
        if ("ANIME".equals(mCurrentChannel)) {
            mWebView = mWebViewAnime;
            if (mWebViewSpicy != null) mWebViewSpicy.setVisibility(View.GONE);
            if (mWebViewAnime != null) {
                mWebViewAnime.setVisibility(View.VISIBLE);
                mWebViewAnime.bringToFront();
                mWebViewAnime.onResume();
            }
            searchUrl = ANIME_URL + (ANIME_URL.endsWith("/") ? "" : "/") + "?s=" + Uri.encode(cleanQuery);
        } else {
            mCurrentChannel = "SPICY";
            mWebView = mWebViewSpicy;
            if (mWebViewAnime != null) mWebViewAnime.setVisibility(View.GONE);
            if (mWebViewSpicy != null) {
                mWebViewSpicy.setVisibility(View.VISIBLE);
                mWebViewSpicy.bringToFront();
                mWebViewSpicy.onResume();
            }
            if ("categories".equalsIgnoreCase(cleanQuery) || "all categories".equalsIgnoreCase(cleanQuery)) {
                searchUrl = "https://siska.tv/category.php";
            } else {
                searchUrl = "https://siska.tv/search.php?s=" + Uri.encode(cleanQuery);
            }
        }

        if (mProgressBar != null) {
            mProgressBar.setVisibility(View.VISIBLE);
        }

        if (mWebView != null) {
            mWebView.loadUrl(searchUrl);
        }
    }

    private void minimizeToMiniPlayer() {
        if (mCustomView == null) {
            exitFullscreenVideo();
            return;
        }

        mIsMiniPlayerActive = true;
        mVideoSurfaceHolder.removeAllViews();
        if (mMiniVideoSurface != null) {
            safeRemoveFromParent(mCustomView);
            mMiniVideoSurface.removeAllViews();
            mMiniVideoSurface.addView(mCustomView, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            ));
        }

        mFullscreenContainer.setVisibility(View.GONE);
        if (mPlayerBottomBar != null) mPlayerBottomBar.setVisibility(View.GONE);
        if (mPlayerTopBar != null) mPlayerTopBar.setVisibility(View.GONE);
        if (mYtCenterControls != null) mYtCenterControls.setVisibility(View.GONE);

        if (mMiniPlayerContainer != null) {
            mMiniPlayerContainer.setVisibility(View.VISIBLE);
            mMiniPlayerContainer.bringToFront();
            if (mTxtMiniTitle != null && mTxtPlayerTitle != null) {
                mTxtMiniTitle.setText(mTxtPlayerTitle.getText());
            }
        }

        if (mYtAppHeader != null) mYtAppHeader.setVisibility(View.VISIBLE);
        if (mYtChipsScroll != null && !mIsPortalHubVisible) mYtChipsScroll.setVisibility(View.VISIBLE);
        if (mYtBottomNav != null) mYtBottomNav.setVisibility(View.VISIBLE);
        if (mFabSettings != null) mFabSettings.setVisibility(View.VISIBLE);
        if (mWebView != null && !mIsPortalHubVisible) mWebView.setVisibility(View.VISIBLE);

        if (mGestureController != null) {
            mGestureController.restoreDefaultBrightness();
            mGestureController.setCustomView(null);
        }

        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        applyEdgeToEdgeImmersive();
    }

    private void expandFromMiniPlayer() {
        if (mCustomView == null) return;

        mIsMiniPlayerActive = false;
        if (mMiniVideoSurface != null) {
            mMiniVideoSurface.removeAllViews();
        }
        if (mMiniPlayerContainer != null) {
            mMiniPlayerContainer.setVisibility(View.GONE);
        }

        safeRemoveFromParent(mCustomView);
        mVideoSurfaceHolder.removeAllViews();
        mVideoSurfaceHolder.addView(mCustomView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        mFullscreenContainer.bringToFront();
        mFullscreenContainer.setVisibility(View.VISIBLE);
        if (mPlayerBottomBar != null) {
            mPlayerBottomBar.setVisibility(View.VISIBLE);
            mPlayerBottomBar.bringToFront();
        }
        if (mPlayerTopBar != null) {
            mPlayerTopBar.setVisibility(View.VISIBLE);
            mPlayerTopBar.bringToFront();
        }
        if (mYtCenterControls != null) {
            mYtCenterControls.setVisibility(View.VISIBLE);
            mYtCenterControls.bringToFront();
        }

        if (mYtAppHeader != null) mYtAppHeader.setVisibility(View.GONE);
        if (mYtChipsScroll != null) mYtChipsScroll.setVisibility(View.GONE);
        if (mYtBottomNav != null) mYtBottomNav.setVisibility(View.GONE);
        if (mFabSettings != null) mFabSettings.setVisibility(View.GONE);

        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        applyEdgeToEdgeImmersive();

        if (mGestureController != null) {
            mGestureController.setCustomView(mCustomView);
            mGestureController.reset();
            mGestureController.scheduleAutoHideControls();
        }
    }

    private void dismissMiniPlayer() {
        mIsMiniPlayerActive = false;
        if (mMiniVideoSurface != null) {
            mMiniVideoSurface.removeAllViews();
        }
        if (mMiniPlayerContainer != null) {
            mMiniPlayerContainer.setVisibility(View.GONE);
        }
        exitFullscreenVideo();
    }

    private void showLibraryDialog() {
        if (isFinishing() || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && isDestroyed())) {
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_library, null);
        builder.setView(dialogView);

        final AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            dialog.getWindow().setGravity(Gravity.BOTTOM);
            dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        View btnClose = dialogView.findViewById(R.id.btn_close_library);
        final TextView btnTabSpicy = dialogView.findViewById(R.id.btn_tab_spicy_hist);
        final TextView btnTabAnime = dialogView.findViewById(R.id.btn_tab_anime_hist);
        final TextView txtSecLabel = dialogView.findViewById(R.id.txt_history_section_label);
        final TextView txtEmpty = dialogView.findViewById(R.id.txt_history_empty);
        final LinearLayout containerHistory = dialogView.findViewById(R.id.container_history_items);

        TextView txtLastTitle = dialogView.findViewById(R.id.txt_lib_last_title);
        TextView txtLastUrl = dialogView.findViewById(R.id.txt_lib_last_url);
        Button btnResume = dialogView.findViewById(R.id.btn_lib_resume);
        Button btnExternal = dialogView.findViewById(R.id.btn_lib_external);
        View btnClear = dialogView.findViewById(R.id.btn_lib_clear);
        View btnReload = dialogView.findViewById(R.id.btn_lib_reload);

        mLibActiveTab = "ANIME".equals(mCurrentChannel) ? "ANIME" : "SPICY";

        final Runnable populateHistory = new Runnable() {
            @Override
            public void run() {
                boolean isAnime = "ANIME".equals(mLibActiveTab);
                if (btnTabSpicy != null && btnTabAnime != null) {
                    btnTabSpicy.setBackgroundResource(isAnime ? R.drawable.yt_chip_inactive : R.drawable.yt_chip_active);
                    btnTabSpicy.setTextColor(isAnime ? getResources().getColor(R.color.yt_text_primary) : getResources().getColor(R.color.white));
                    btnTabAnime.setBackgroundResource(isAnime ? R.drawable.yt_chip_active : R.drawable.yt_chip_inactive);
                    btnTabAnime.setTextColor(isAnime ? getResources().getColor(R.color.white) : getResources().getColor(R.color.yt_text_primary));
                }
                if (txtSecLabel != null) {
                    txtSecLabel.setText(isAnime ? "⚡ ANIME PAGE HISTORY" : "🌶️ SPICY PAGE HISTORY");
                    txtSecLabel.setTextColor(isAnime ? 0xFF00E5FF : 0xFFFF1744);
                }

                if (containerHistory != null) {
                    containerHistory.removeAllViews();
                }

                LinkedList<HistoryEntry> list = isAnime ? mAnimeHistory : mSpicyHistory;
                List<HistoryEntry> copy;
                synchronized (list) {
                    copy = new ArrayList<>(list);
                }

                if (copy.isEmpty()) {
                    if (txtEmpty != null) {
                        txtEmpty.setVisibility(View.VISIBLE);
                        txtEmpty.setText(isAnime ? "No pages visited in Anime tab yet." : "No pages visited in Spicy tab yet.");
                    }
                } else {
                    if (txtEmpty != null) txtEmpty.setVisibility(View.GONE);
                    float density = getResources().getDisplayMetrics().density;
                    int padH = (int) (12 * density);
                    int padV = (int) (10 * density);
                    int marginB = (int) (6 * density);

                    for (final HistoryEntry entry : copy) {
                        if (containerHistory == null) break;

                        LinearLayout item = new LinearLayout(MainActivity.this);
                        item.setOrientation(LinearLayout.HORIZONTAL);
                        item.setGravity(Gravity.CENTER_VERTICAL);
                        item.setPadding(padH, padV, padH, padV);
                        item.setBackgroundResource(R.drawable.row_touch_selector);
                        item.setClickable(true);
                        item.setFocusable(true);

                        LinearLayout.LayoutParams itemLp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        itemLp.bottomMargin = marginB;
                        item.setLayoutParams(itemLp);

                        TextView icon = new TextView(MainActivity.this);
                        icon.setText(isAnime ? "⚡ " : "🌶️ ");
                        icon.setTextSize(13);
                        item.addView(icon);

                        TextView txtTitle = new TextView(MainActivity.this);
                        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f);
                        txtTitle.setLayoutParams(tlp);
                        txtTitle.setText(cleanTitle(entry.title, entry.url, mLibActiveTab));
                        txtTitle.setTextColor(getResources().getColor(R.color.yt_text_primary));
                        txtTitle.setTextSize(13);
                        txtTitle.setTypeface(null, Typeface.BOLD);
                        txtTitle.setSingleLine(true);
                        txtTitle.setEllipsize(TextUtils.TruncateAt.END);
                        item.addView(txtTitle);

                        item.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                dialog.dismiss();
                                if ("ANIME".equals(mLibActiveTab)) {
                                    openAnimePortal();
                                    if (mWebViewAnime != null) mWebViewAnime.loadUrl(entry.url);
                                } else {
                                    openSpicyPortal();
                                    if (mWebViewSpicy != null) mWebViewSpicy.loadUrl(entry.url);
                                }
                            }
                        });

                        containerHistory.addView(item);
                    }
                }
            }
        };

        if (btnTabSpicy != null) {
            btnTabSpicy.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    mLibActiveTab = "SPICY";
                    populateHistory.run();
                }
            });
        }
        if (btnTabAnime != null) {
            btnTabAnime.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    mLibActiveTab = "ANIME";
                    populateHistory.run();
                }
            });
        }

        populateHistory.run();

        if (mLastStreamUrl != null) {
            if (txtLastTitle != null && mTxtPlayerTitle != null) {
                txtLastTitle.setText(mTxtPlayerTitle.getText());
            }
            if (txtLastUrl != null) {
                txtLastUrl.setVisibility(View.GONE);
            }
        }

        if (btnClose != null) {
            btnClose.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                }
            });
        }

        if (btnResume != null) {
            btnResume.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                    if (mIsMiniPlayerActive) {
                        expandFromMiniPlayer();
                    } else if (mLastStreamUrl != null && mWebView != null) {
                        mWebView.loadUrl(mLastStreamUrl);
                    }
                }
            });
        }

        if (btnExternal != null) {
            btnExternal.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                    launchExternalPlayer(mLastStreamUrl, mLastStreamFormat);
                }
            });
        }

        if (btnClear != null) {
            btnClear.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if ("ANIME".equals(mLibActiveTab)) {
                        synchronized (mAnimeHistory) { mAnimeHistory.clear(); }
                    } else {
                        synchronized (mSpicyHistory) { mSpicyHistory.clear(); }
                    }
                    saveHistoryToPrefs();
                    if (mWebView != null) mWebView.clearCache(true);
                    Toast.makeText(MainActivity.this, mLibActiveTab + " history cleared", Toast.LENGTH_SHORT).show();
                    populateHistory.run();
                }
            });
        }

        if (btnReload != null) {
            btnReload.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (mWebView != null) mWebView.reload();
                    dialog.dismiss();
                }
            });
        }

        dialog.show();
    }

    private void injectYouTubeThemeCss(WebView view) {
        if (view == null || "ANIME".equals(mCurrentChannel)) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            view.evaluateJavascript(YOUTUBE_THEME_CSS, null);
        } else {
            view.loadUrl("javascript:" + YOUTUBE_THEME_CSS);
        }
    }

    private void applyAspectRatio(int mode) {
        if (mVideoSurfaceHolder != null) {
            if (mode == 1) { // Fill / Crop
                mVideoSurfaceHolder.setScaleX(1.15f);
                mVideoSurfaceHolder.setScaleY(1.15f);
            } else if (mode == 2) { // Stretch
                mVideoSurfaceHolder.setScaleX(1.30f);
                mVideoSurfaceHolder.setScaleY(1.0f);
            } else { // Fit
                mVideoSurfaceHolder.setScaleX(1.0f);
                mVideoSurfaceHolder.setScaleY(1.0f);
            }
        }
        String fit = mode == 1 ? "cover" : (mode == 2 ? "fill" : "contain");
        executeJs("try { var vs = document.querySelectorAll('video'); for (var i = 0; i < vs.length; i++) vs[i].style.objectFit = '" + fit + "'; } catch(e){}" +
                  "try { window.postMessage({ type: 'SISKA_VIDEO_RATIO', mode: " + mode + " }, '*'); } catch(e){}");
    }

    private void executeJs(String script) {
        if (script == null || script.isEmpty()) return;
        WebView target = mWebView;
        if (target == null) {
            target = "ANIME".equalsIgnoreCase(mCurrentChannel) ? mWebViewAnime : mWebViewSpicy;
        }
        if (target != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            try {
                target.evaluateJavascript(script, null);
            } catch (Exception ignored) {}
        }
    }

    private void executeVideoSeek(int secondsDelta) {
        seekVideoDelta(secondsDelta);
    }

    private void executeVideoPlaybackState(boolean shouldPlay) {
        setVideoPlayState(shouldPlay);
    }

    private void executeVideoSpeed(float speed) {
        setVideoSpeed(speed);
    }

    private void seekVideoDelta(int secondsDelta) {
        double newPosition = mCurrentVideoPosition + secondsDelta;
        if (mVideoDuration > 0) {
            newPosition = Math.max(0, Math.min(mVideoDuration, newPosition));
        } else {
            newPosition = Math.max(0, newPosition);
        }
        mCurrentVideoPosition = newPosition;
        updatePlaybackProgress(mCurrentVideoPosition, mVideoDuration, true);

        if (mCustomView != null) {
            int keyCode = (secondsDelta > 0) ? KeyEvent.KEYCODE_DPAD_RIGHT : KeyEvent.KEYCODE_DPAD_LEFT;
            int mediaKeyCode = (secondsDelta > 0) ? KeyEvent.KEYCODE_MEDIA_FAST_FORWARD : KeyEvent.KEYCODE_MEDIA_REWIND;
            try {
                mCustomView.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, keyCode));
                mCustomView.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, keyCode));
                mCustomView.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, mediaKeyCode));
                mCustomView.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, mediaKeyCode));

                View focused = mCustomView.findFocus();
                if (focused != null && focused != mCustomView) {
                    focused.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, keyCode));
                    focused.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, keyCode));
                }
            } catch (Exception ignored) {}
        }

        seekVideoTo(mCurrentVideoPosition);
    }

    private void seekVideoTo(double targetSeconds) {
        if (mVideoDuration > 0) {
            targetSeconds = Math.max(0, Math.min(mVideoDuration, targetSeconds));
        } else {
            targetSeconds = Math.max(0, targetSeconds);
        }
        mCurrentVideoPosition = targetSeconds;
        updatePlaybackProgress(mCurrentVideoPosition, mVideoDuration, true);

        String script =
            "(function(target) {" +
            "  function getAllVideos(root) {" +
            "    var res = [];" +
            "    try {" +
            "      var walker = document.createTreeWalker(root || document.documentElement || document.body, NodeFilter.SHOW_ELEMENT, null, false);" +
            "      var n = walker.currentNode;" +
            "      while (n) {" +
            "        if (n.tagName === 'VIDEO') res.push(n);" +
            "        if (n.shadowRoot) res = res.concat(getAllVideos(n.shadowRoot));" +
            "        n = walker.nextNode();" +
            "      }" +
            "    } catch(e) {}" +
            "    return res;" +
            "  }" +
            "  try {" +
            "    var vs = getAllVideos(document);" +
            "    for (var i = 0; i < vs.length; i++) {" +
            "      try { vs[i].currentTime = target; } catch(e) {}" +
            "    }" +
            "  } catch(e) {}" +
            "  try {" +
            "    if (window.jwplayer) {" +
            "      var p = (typeof window.jwplayer === 'function') ? window.jwplayer() : null;" +
            "      if (p && typeof p.seek === 'function') p.seek(target);" +
            "    }" +
            "  } catch(e) {}" +
            "  try {" +
            "    if (window.videojs && typeof window.videojs.getAllPlayers === 'function') {" +
            "      var ps = window.videojs.getAllPlayers();" +
            "      for (var k in ps) {" +
            "        if (ps[k] && typeof ps[k].currentTime === 'function') ps[k].currentTime(target);" +
            "      }" +
            "    }" +
            "  } catch(e) {}" +
            "  function sendToFrames(win) {" +
            "    if (!win) return;" +
            "    try {" +
            "      var msgs = [" +
            "        { context: 'player.js', version: '0.0.11', event: 'command', method: 'setCurrentTime', value: target }," +
            "        { context: 'player.js', version: '0.0.11', event: 'command', method: 'seek', value: target }," +
            "        { method: 'setCurrentTime', value: target }," +
            "        { method: 'seek', value: target }," +
            "        { type: 'seek', data: { position: target } }," +
            "        { action: 'seek', position: target }," +
            "        { type: 'SISKA_VIDEO_SEEK_TO', target: target }" +
            "      ];" +
            "      for (var m = 0; m < msgs.length; m++) {" +
            "        try { win.postMessage(msgs[m], '*'); } catch(e) {}" +
            "        try { win.postMessage(JSON.stringify(msgs[m]), '*'); } catch(e) {}" +
            "      }" +
            "    } catch(e) {}" +
            "    try {" +
            "      var iframes = win.document ? win.document.querySelectorAll('iframe') : [];" +
            "      for (var i = 0; i < iframes.length; i++) {" +
            "        try { if (iframes[i].contentWindow) sendToFrames(iframes[i].contentWindow); } catch(err) {}" +
            "      }" +
            "    } catch(e) {}" +
            "    try {" +
            "      for (var j = 0; j < win.frames.length; j++) {" +
            "        try { sendToFrames(win.frames[j]); } catch(err) {}" +
            "      }" +
            "    } catch(e) {}" +
            "  }" +
            "  sendToFrames(window);" +
            "})(" + targetSeconds + ");";
        executeJs(script);
    }

    private void seekVideoRatio(double ratio) {
        if (mVideoDuration > 0) {
            seekVideoTo(ratio * mVideoDuration);
            return;
        }
        String script =
            "(function(r) {" +
            "  function getAllVideos(root) {" +
            "    var res = [];" +
            "    try {" +
            "      var walker = document.createTreeWalker(root || document.documentElement || document.body, NodeFilter.SHOW_ELEMENT, null, false);" +
            "      var n = walker.currentNode;" +
            "      while (n) {" +
            "        if (n.tagName === 'VIDEO') res.push(n);" +
            "        if (n.shadowRoot) res = res.concat(getAllVideos(n.shadowRoot));" +
            "        n = walker.nextNode();" +
            "      }" +
            "    } catch(e) {}" +
            "    return res;" +
            "  }" +
            "  try {" +
            "    var vs = getAllVideos(document);" +
            "    for (var i = 0; i < vs.length; i++) {" +
            "      var v = vs[i];" +
            "      var d = v.duration;" +
            "      if ((!d || !isFinite(d)) && v.seekable && v.seekable.length > 0) d = v.seekable.end(v.seekable.length - 1);" +
            "      if (d && isFinite(d) && d > 0) { v.currentTime = d * r; break; }" +
            "    }" +
            "  } catch(e) {}" +
            "  try {" +
            "    if (window.jwplayer) {" +
            "      var p = (typeof window.jwplayer === 'function') ? window.jwplayer() : null;" +
            "      if (p && typeof p.seek === 'function') {" +
            "        var dur = (typeof p.getDuration === 'function' ? p.getDuration() : 0) || 0;" +
            "        if (dur > 0) p.seek(dur * r);" +
            "      }" +
            "    }" +
            "  } catch(e) {}" +
            "  function sendToFrames(win) {" +
            "    if (!win) return;" +
            "    try {" +
            "      var msgs = [" +
            "        { type: 'SISKA_VIDEO_SEEK_RATIO', ratio: r }" +
            "      ];" +
            "      for (var m = 0; m < msgs.length; m++) {" +
            "        try { win.postMessage(msgs[m], '*'); } catch(e) {}" +
            "        try { win.postMessage(JSON.stringify(msgs[m]), '*'); } catch(e) {}" +
            "      }" +
            "    } catch(e) {}" +
            "    try {" +
            "      var iframes = win.document ? win.document.querySelectorAll('iframe') : [];" +
            "      for (var i = 0; i < iframes.length; i++) {" +
            "        try { if (iframes[i].contentWindow) sendToFrames(iframes[i].contentWindow); } catch(err) {}" +
            "      }" +
            "    } catch(e) {}" +
            "    try {" +
            "      for (var j = 0; j < win.frames.length; j++) {" +
            "        try { sendToFrames(win.frames[j]); } catch(err) {}" +
            "      }" +
            "    } catch(e) {}" +
            "  }" +
            "  sendToFrames(window);" +
            "})(" + ratio + ");";
        executeJs(script);
    }

    private void setVideoPlayState(boolean shouldPlay) {
        String script =
            "(function(play) {" +
            "  function getAllVideos(root) {" +
            "    var res = [];" +
            "    try {" +
            "      var walker = document.createTreeWalker(root || document.documentElement || document.body, NodeFilter.SHOW_ELEMENT, null, false);" +
            "      var n = walker.currentNode;" +
            "      while (n) {" +
            "        if (n.tagName === 'VIDEO') res.push(n);" +
            "        if (n.shadowRoot) res = res.concat(getAllVideos(n.shadowRoot));" +
            "        n = walker.nextNode();" +
            "      }" +
            "    } catch(e) {}" +
            "    return res;" +
            "  }" +
            "  try {" +
            "    var vs = getAllVideos(document);" +
            "    for (var i = 0; i < vs.length; i++) {" +
            "      if (play) { var pr = vs[i].play(); if (pr !== undefined) pr.catch(function(e){}); }" +
            "      else vs[i].pause();" +
            "    }" +
            "  } catch(e) {}" +
            "  try {" +
            "    if (window.jwplayer) {" +
            "      var p = (typeof window.jwplayer === 'function') ? window.jwplayer() : null;" +
            "      if (p) { if (play) p.play(); else p.pause(); }" +
            "    }" +
            "  } catch(e) {}" +
            "  function sendToFrames(win) {" +
            "    if (!win) return;" +
            "    try {" +
            "      var msgs = [" +
            "        { context: 'player.js', version: '0.0.11', event: 'command', method: play ? 'play' : 'pause' }," +
            "        { method: play ? 'play' : 'pause' }," +
            "        { action: play ? 'play' : 'pause' }," +
            "        { type: 'SISKA_VIDEO_SET_PLAY', play: play }" +
            "      ];" +
            "      for (var m = 0; m < msgs.length; m++) {" +
            "        try { win.postMessage(msgs[m], '*'); } catch(e) {}" +
            "        try { win.postMessage(JSON.stringify(msgs[m]), '*'); } catch(e) {}" +
            "      }" +
            "    } catch(e) {}" +
            "    try {" +
            "      var iframes = win.document ? win.document.querySelectorAll('iframe') : [];" +
            "      for (var i = 0; i < iframes.length; i++) {" +
            "        try { if (iframes[i].contentWindow) sendToFrames(iframes[i].contentWindow); } catch(err) {}" +
            "      }" +
            "    } catch(e) {}" +
            "    try {" +
            "      for (var j = 0; j < win.frames.length; j++) {" +
            "        try { sendToFrames(win.frames[j]); } catch(err) {}" +
            "      }" +
            "    } catch(e) {}" +
            "  }" +
            "  sendToFrames(window);" +
            "})(" + shouldPlay + ");";
        executeJs(script);

        if (mCustomView != null) {
            try {
                mCustomView.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));
                mCustomView.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));
                View focused = mCustomView.findFocus();
                if (focused != null && focused != mCustomView) {
                    focused.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));
                    focused.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));
                }
            } catch (Exception ignored) {}
        }

        if (mBtnPlayPause != null) {
            mBtnPlayPause.setText(shouldPlay ? "⏸" : "▶");
        }
        if (mBtnMiniPlayPause != null) {
            mBtnMiniPlayPause.setText(shouldPlay ? "⏸" : "▶");
        }
    }

    private void setVideoSpeed(float speed) {
        String script =
            "(function(spd) {" +
            "  function getAllVideos(root) {" +
            "    var res = [];" +
            "    try {" +
            "      var walker = document.createTreeWalker(root || document.documentElement || document.body, NodeFilter.SHOW_ELEMENT, null, false);" +
            "      var n = walker.currentNode;" +
            "      while (n) {" +
            "        if (n.tagName === 'VIDEO') res.push(n);" +
            "        if (n.shadowRoot) res = res.concat(getAllVideos(n.shadowRoot));" +
            "        n = walker.nextNode();" +
            "      }" +
            "    } catch(e) {}" +
            "    return res;" +
            "  }" +
            "  try {" +
            "    var vs = getAllVideos(document);" +
            "    for (var i = 0; i < vs.length; i++) vs[i].playbackRate = spd;" +
            "  } catch(e) {}" +
            "  try {" +
            "    if (window.jwplayer) {" +
            "      var p = (typeof window.jwplayer === 'function') ? window.jwplayer() : null;" +
            "      if (p && typeof p.setPlaybackRate === 'function') p.setPlaybackRate(spd);" +
            "    }" +
            "  } catch(e) {}" +
            "  function sendToFrames(win) {" +
            "    if (!win) return;" +
            "    try {" +
            "      var msgs = [" +
            "        { context: 'player.js', version: '0.0.11', event: 'command', method: 'setPlaybackRate', value: spd }," +
            "        { method: 'setPlaybackRate', value: spd }," +
            "        { type: 'SISKA_VIDEO_SPEED', speed: spd }" +
            "      ];" +
            "      for (var m = 0; m < msgs.length; m++) {" +
            "        try { win.postMessage(msgs[m], '*'); } catch(e) {}" +
            "        try { win.postMessage(JSON.stringify(msgs[m]), '*'); } catch(e) {}" +
            "      }" +
            "    } catch(e) {}" +
            "    try {" +
            "      var iframes = win.document ? win.document.querySelectorAll('iframe') : [];" +
            "      for (var i = 0; i < iframes.length; i++) {" +
            "        try { if (iframes[i].contentWindow) sendToFrames(iframes[i].contentWindow); } catch(err) {}" +
            "      }" +
            "    } catch(e) {}" +
            "    try {" +
            "      for (var j = 0; j < win.frames.length; j++) {" +
            "        try { sendToFrames(win.frames[j]); } catch(err) {}" +
            "      }" +
            "    } catch(e) {}" +
            "  }" +
            "  sendToFrames(window);" +
            "})(" + speed + ");";
        executeJs(script);
    }

    private boolean isAdOrTracker(String url) {
        if (url == null || url.isEmpty()) return false;
        String lower = url.toLowerCase();

        // 1. Whitelist primary video portals and verified embed providers FIRST
        if (url.contains(MAIN_DOMAIN) || url.contains(ANIME_DOMAIN) || url.contains("4anime")) return false;
        if (url.contains("megacloud") || url.contains("rabbitstream") || url.contains("rapid-cloud")
                || url.contains("vidstream") || url.contains("streamtape") || url.contains("mp4upload")
                || url.contains("filemoon") || url.contains("dood") || url.contains("playhide")
                || url.contains("streamwish") || url.contains("awish") || url.contains("dwish")
                || url.contains("playmogo") || url.contains("luluvid") || url.contains("vidara") || url.contains("gasobni")
                || url.contains("bunnycdn") || url.contains("b-cdn.net") || url.contains("cloudflare")
                || url.contains("google.com") || url.contains("gstatic.com")) {
            return false;
        }

        // 2. Never block video stream fragments, playlists, keys or media
        if (lower.contains(".m3u8") || lower.contains(".mpd") || lower.contains(".mp4")
                || lower.contains(".m4s") || lower.contains(".webm") || lower.contains(".ts")
                || lower.contains(".key") || lower.contains("/key/") || lower.contains(".mkv")
                || lower.contains("mime=video") || lower.contains("videoplayback")) {
            return false;
        }

        // 3. Evaluate known ad networks
        for (String keyword : AD_HOST_KEYWORDS) {
            if (lower.contains(keyword)) {
                return true;
            }
        }

        return false;
    }

    private void injectAdBlockScript(WebView view) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            view.evaluateJavascript(ADBLOCK_JS, null);
        } else {
            view.loadUrl("javascript:" + ADBLOCK_JS);
        }
    }

    private static final WebResourceResponse EMPTY_RESOURCE_RESPONSE =
            new WebResourceResponse("text/plain", "UTF-8", new ByteArrayInputStream(new byte[0]));

    private void setupWebView() {
        if (mWebViewSpicy != null) {
            configureSingleWebView(mWebViewSpicy, "SPICY");
        }
        if (mWebViewAnime != null) {
            configureSingleWebView(mWebViewAnime, "ANIME");
        }
    }

    private void configureSingleWebView(final WebView targetWebView, final String channelName) {
        WebSettings settings = targetWebView.getSettings();

        // Core capabilities & streaming stability
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setSupportZoom(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);

        // Anti-redirect & anti-popup settings
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setSupportMultipleWindows(false);

        // Media streaming optimizations & hardware accelerated render priority
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setRenderPriority(WebSettings.RenderPriority.HIGH);

        // Maximum network & resource caching (Fast back-forward navigation & offline chunking)
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);

        // Enable HTML5 Database Storage
        try {
            java.io.File dbDir = new java.io.File(getFilesDir(), "databases");
            if (!dbDir.exists()) dbDir.mkdirs();
            settings.setDatabasePath(dbDir.getAbsolutePath());
        } catch (Exception ignored) {}

        // Performance & latency optimizations
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            settings.setSafeBrowsingEnabled(false);
        }
        settings.setGeolocationEnabled(true);
        settings.setSaveFormData(false);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
            CookieManager cookieManager = CookieManager.getInstance();
            cookieManager.setAcceptCookie(true);
            cookieManager.setAcceptThirdPartyCookies(targetWebView, true);
        }

        // Clean, modern desktop-class Chrome mobile user agent (prevents degraded mobile fallback video players)
        String defaultUa = settings.getUserAgentString();
        if (defaultUa != null) {
            mUserAgentString = defaultUa.replace("; wv", "");
            settings.setUserAgentString(mUserAgentString);
        } else {
            mUserAgentString = "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36";
        }

        targetWebView.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        targetWebView.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);
        targetWebView.setScrollbarFadingEnabled(true);
        targetWebView.setVerticalScrollBarEnabled(false);
        targetWebView.setHorizontalScrollBarEnabled(false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            targetWebView.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        }

        targetWebView.addJavascriptInterface(new AndroidBridge(channelName), "AndroidBridge");

        targetWebView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                if (targetWebView == mWebView) {
                    mProgressBar.setVisibility(View.VISIBLE);
                    mErrorLayout.setVisibility(View.GONE);
                }
                injectAdBlockScript(view);
                injectYouTubeThemeCss(view);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    CookieManager.getInstance().flush();
                }
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (targetWebView == mWebView) {
                    mProgressBar.setVisibility(View.GONE);
                }
                injectAdBlockScript(view);
                injectVideoSyncScript(view);
                injectYouTubeThemeCss(view);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    CookieManager.getInstance().flush();
                }
                String rawTitle = view != null ? view.getTitle() : null;
                String clean = cleanTitle(rawTitle, url, channelName);
                if (clean != null && !clean.isEmpty()) {
                    if (targetWebView == mWebView) {
                        if (mTxtPlayerTitle != null) {
                            mTxtPlayerTitle.setText(clean);
                        }
                        if (mTxtMiniTitle != null) {
                            mTxtMiniTitle.setText(clean);
                            mTxtMiniTitle.setSelected(true);
                        }
                    }
                }
                saveLastVisitedPage(channelName, url, clean);
                addHistoryEntry(channelName, clean, url);
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request != null && request.isForMainFrame()) {
                    if (targetWebView == mWebView) {
                        mProgressBar.setVisibility(View.GONE);
                        targetWebView.setVisibility(View.GONE);
                        mErrorLayout.setVisibility(View.VISIBLE);
                    }
                }
            }

            @Override
            public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
                // Recover gracefully without crashing if an embedded player exhausts GPU memory
                if (mCustomView != null) {
                    exitFullscreenVideo();
                }
                if (view != null) {
                    try {
                        view.destroy();
                    } catch (Exception ignored) {}
                }
                return true;
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                if (request != null && request.getUrl() != null) {
                    String url = request.getUrl().toString();
                    if (isAdOrTracker(url)) {
                        return EMPTY_RESOURCE_RESPONSE;
                    }
                }
                return super.shouldInterceptRequest(view, request);
            }

            @SuppressWarnings("deprecation")
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, String url) {
                if (isAdOrTracker(url)) {
                    return EMPTY_RESOURCE_RESPONSE;
                }
                return super.shouldInterceptRequest(view, url);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                if (request == null || request.getUrl() == null) return false;
                Uri uri = request.getUrl();
                return handleUrlNavigation(view, uri, request.isForMainFrame());
            }

            @SuppressWarnings("deprecation")
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                if (url == null) return false;
                return handleUrlNavigation(view, Uri.parse(url), true);
            }

            private boolean handleUrlNavigation(WebView view, Uri uri, boolean isMainFrame) {
                String scheme = uri.getScheme();
                if (scheme == null) return true;

                if (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https")) {
                    return true;
                }

                String urlString = uri.toString();
                if (isAdOrTracker(urlString)) {
                    return true;
                }

                String host = uri.getHost();
                if (host == null) return true;

                // Strict auto-redirection prevention
                if (isMainFrame) {
                    boolean isAllowedEmbed = host.contains("vidstream") || host.contains("megacloud") || host.contains("rapid-cloud")
                            || host.contains("streamtape") || host.contains("mp4upload") || host.contains("filemoon") || host.contains("dood")
                            || host.contains("playmogo") || host.contains("luluvid") || host.contains("vidara") || host.contains("gasobni")
                            || host.contains("rabbitstream") || host.contains("playhide") || host.contains("bunnycdn") || host.contains("b-cdn.net")
                            || host.contains("streamwish") || host.contains("awish") || host.contains("dwish");

                    if ("ANIME".equals(channelName)) {
                        boolean isAllowedAnime = host.endsWith(ANIME_DOMAIN) || host.contains("4anime");
                        if (isAllowedAnime || isAllowedEmbed) {
                            return false;
                        }
                        // Block any auto-redirection attempt to external ad networks
                        return true;
                    } else {
                        boolean isAllowedSiska = host.endsWith(MAIN_DOMAIN) || host.equals(MAIN_DOMAIN) || host.contains("xxxtime") || host.contains("theporndude");
                        if (isAllowedSiska || isAllowedEmbed) {
                            return false;
                        }
                        return true;
                    }
                }

                return false;
            }
        });

        targetWebView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onReceivedTitle(WebView view, String title) {
                super.onReceivedTitle(view, title);
                if (title != null && !title.trim().isEmpty()) {
                    String url = view != null ? view.getUrl() : null;
                    String clean = cleanTitle(title, url, channelName);
                    updateHistoryTitle(channelName, url, clean);
                    saveLastVisitedPage(channelName, url, clean);
                    handleChannelVideoTitle(channelName, clean);
                }
            }

            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (targetWebView == mWebView) {
                    if (newProgress < 100) {
                        mProgressBar.setVisibility(View.VISIBLE);
                    } else {
                        mProgressBar.setVisibility(View.GONE);
                    }
                }
            }

            @Override
            public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture, Message resultMsg) {
                return false;
            }

            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                if (request != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    try {
                        request.grant(request.getResources());
                    } catch (Exception e) {
                        try { request.deny(); } catch (Exception ignored) {}
                    }
                }
            }

            @Override
            public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback callback) {
                if (callback != null) {
                    callback.invoke(origin, false, false);
                }
            }

            @Override
            public Bitmap getDefaultVideoPoster() {
                // Return a 1x1 transparent bitmap to prevent grey placeholder boxes while loading media
                return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888);
            }

            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                if (mCustomView != null) {
                    safeRemoveFromParent(mCustomView);
                    if (mCustomViewCallback != null && mCustomViewCallback != callback) {
                        try { mCustomViewCallback.onCustomViewHidden(); } catch (Exception ignored) {}
                    }
                }

                mCustomView = view;
                mCustomViewCallback = callback;
                mOriginalOrientation = getRequestedOrientation();
                mCurrentChannel = channelName;
                mWebView = targetWebView;

                // Keep targetWebView VISIBLE behind mFullscreenContainer so Chromium never throttles rendering or pauses DOM timers!
                targetWebView.setVisibility(View.VISIBLE);
                if (mFabSettings != null) mFabSettings.setVisibility(View.GONE);
                if (mYtAppHeader != null) mYtAppHeader.setVisibility(View.GONE);
                if (mYtChipsScroll != null) mYtChipsScroll.setVisibility(View.GONE);
                if (mYtBottomNav != null) mYtBottomNav.setVisibility(View.GONE);
                if (mMiniPlayerContainer != null) mMiniPlayerContainer.setVisibility(View.GONE);

                mFullscreenContainer.bringToFront();
                mFullscreenContainer.setVisibility(View.VISIBLE);

                safeRemoveFromParent(view);
                mVideoSurfaceHolder.removeAllViews();
                mVideoSurfaceHolder.addView(view, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                ));

                if (mPlayerBottomBar != null) {
                    mPlayerBottomBar.setVisibility(View.VISIBLE);
                    mPlayerBottomBar.bringToFront();
                }
                if (mPlayerTopBar != null) {
                    mPlayerTopBar.setVisibility(View.VISIBLE);
                    mPlayerTopBar.bringToFront();
                }
                if (mYtCenterControls != null) {
                    mYtCenterControls.setVisibility(View.VISIBLE);
                    mYtCenterControls.bringToFront();
                }
                if (mBtnFullscreenExtPlayer != null && mLastStreamUrl != null) {
                    mBtnFullscreenExtPlayer.setVisibility(View.VISIBLE);
                    mBtnFullscreenExtPlayer.setText("📺 " + mLastStreamFormat);
                }

                applyEdgeToEdgeImmersive();
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);

                if (mGestureController != null) {
                    mGestureController.setCustomView(view);
                    mGestureController.reset();
                    mGestureController.scheduleAutoHideControls();
                }
                injectVideoSyncScript(targetWebView);
            }

            @Override
            public void onShowCustomView(View view, int requestedOrientation, CustomViewCallback callback) {
                onShowCustomView(view, callback);
            }

            @Override
            public void onHideCustomView() {
                exitFullscreenVideo();
            }
        });
    }

    private void exitFullscreenVideo() {
        if (mCustomView == null && (mFullscreenContainer == null || mFullscreenContainer.getVisibility() != View.VISIBLE) && !mIsMiniPlayerActive) return;

        mIsUserSeeking = false;
        mIsMiniPlayerActive = false;

        if (mMiniVideoSurface != null) {
            mMiniVideoSurface.removeAllViews();
        }
        if (mMiniPlayerContainer != null) {
            mMiniPlayerContainer.setVisibility(View.GONE);
        }

        mVideoSurfaceHolder.removeAllViews();
        if (mFullscreenContainer != null) {
            mFullscreenContainer.setVisibility(View.GONE);
        }
        if ("ANIME".equalsIgnoreCase(mCurrentChannel)) {
            if (mWebViewAnime != null && !mIsPortalHubVisible) mWebViewAnime.setVisibility(View.VISIBLE);
            if (mWebViewSpicy != null) mWebViewSpicy.setVisibility(View.GONE);
        } else {
            if (mWebViewSpicy != null && !mIsPortalHubVisible) mWebViewSpicy.setVisibility(View.VISIBLE);
            if (mWebViewAnime != null) mWebViewAnime.setVisibility(View.GONE);
        }
        if (mWebView != null && !mIsPortalHubVisible) {
            mWebView.setVisibility(View.VISIBLE);
        }

        if (mYtAppHeader != null) mYtAppHeader.setVisibility(View.VISIBLE);
        if (mYtChipsScroll != null && !mIsPortalHubVisible) mYtChipsScroll.setVisibility(View.VISIBLE);
        if (mYtBottomNav != null) mYtBottomNav.setVisibility(View.VISIBLE);
        if (mFabSettings != null) mFabSettings.setVisibility(View.VISIBLE);

        if (mPlayerBottomBar != null) mPlayerBottomBar.setVisibility(View.GONE);
        if (mPlayerTopBar != null) mPlayerTopBar.setVisibility(View.GONE);
        if (mYtCenterControls != null) mYtCenterControls.setVisibility(View.GONE);

        // Reset brightness to system default when exiting fullscreen!
        if (mGestureController != null) {
            mGestureController.restoreDefaultBrightness();
            mGestureController.setCustomView(null);
        }

        applyEdgeToEdgeImmersive();
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);

        if (mCustomViewCallback != null) {
            try {
                mCustomViewCallback.onCustomViewHidden();
            } catch (Exception ignored) {}
            mCustomViewCallback = null;
        }
        if (mCustomView != null) {
            safeRemoveFromParent(mCustomView);
            mCustomView = null;
        }
    }

    public void enforceUpdateLockout(final String remoteVersionName, final String changelog, final String apkUrl) {
        if (isFinishing() || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && isDestroyed())) {
            return;
        }
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (mLayoutUpdateLockout != null) {
                    mLayoutUpdateLockout.setVisibility(View.VISIBLE);
                    mLayoutUpdateLockout.bringToFront();
                    if (mTxtLockoutVersionInfo != null) {
                        mTxtLockoutVersionInfo.setText("BOOTV v" + remoteVersionName + " is required to continue.");
                    }
                    if (mBtnLockoutUpdate != null) {
                        mBtnLockoutUpdate.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                AppUpdateManager.checkForUpdates(MainActivity.this, true);
                            }
                        });
                    }
                    if (mBtnLockoutExit != null) {
                        mBtnLockoutExit.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                finishAffinity();
                                System.exit(0);
                            }
                        });
                    }
                }
                if (mWebView != null) {
                    mWebView.onPause();
                    mWebView.pauseTimers();
                }
            }
        });
    }

    @Override
    public void onBackPressed() {
        if (mLayoutUpdateLockout != null && mLayoutUpdateLockout.getVisibility() == View.VISIBLE) {
            finishAffinity();
            System.exit(0);
            return;
        }

        // If settings menu dialog is open, cleanly dismiss it
        if (mActiveSettingsDialog != null && mActiveSettingsDialog.isShowing()) {
            mActiveSettingsDialog.dismiss();
            mActiveSettingsDialog = null;
            return;
        }

        // If locked, back button should not bypass lock
        if (mLockOverlay != null && mLockOverlay.getVisibility() == View.VISIBLE) {
            finish();
            return;
        }

        if (mFullscreenContainer != null && mFullscreenContainer.getVisibility() == View.VISIBLE) {
            minimizeToMiniPlayer();
            return;
        }

        if (mIsMiniPlayerActive) {
            dismissMiniPlayer();
            return;
        }

        if (mCustomView != null) {
            exitFullscreenVideo();
            return;
        }

        if (mWebView != null && mWebView.canGoBack()) {
            mWebView.goBack();
            return;
        }

        if (!mIsPortalHubVisible) {
            showPortalHub();
            return;
        }

        super.onBackPressed();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (mWebViewSpicy != null) {
            Bundle spicyBundle = new Bundle();
            mWebViewSpicy.saveState(spicyBundle);
            outState.putBundle("spicy_state", spicyBundle);
        }
        if (mWebViewAnime != null) {
            Bundle animeBundle = new Bundle();
            mWebViewAnime.saveState(animeBundle);
            outState.putBundle("anime_state", animeBundle);
        }
        outState.putBoolean("is_portal_hub_visible", mIsPortalHubVisible);
        outState.putString("current_channel", mCurrentChannel);
    }

    private void launchExternalPlayer(String url, String format) {
        if (url == null || url.isEmpty()) {
            Toast.makeText(this, "No video stream captured yet. Play a video first!", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            Uri uri = Uri.parse(url);
            String mimeType = "video/*";
            if (url.contains(".m3u8") || "HLS".equals(format)) mimeType = "application/x-mpegURL";
            else if (url.contains(".mpd") || "DASH".equals(format)) mimeType = "application/dash+xml";
            else if (url.contains(".mp4") || "MP4".equals(format)) mimeType = "video/mp4";
            else if (url.contains(".webm") || "WEBM".equals(format)) mimeType = "video/webm";
            else if (url.contains(".mkv") || "MKV".equals(format)) mimeType = "video/x-matroska";
            else if (url.contains(".flv") || "FLV".equals(format)) mimeType = "video/x-flv";
            else if (url.contains(".mov") || "MOV".equals(format)) mimeType = "video/quicktime";
            else if (url.contains(".m4v") || "M4V".equals(format)) mimeType = "video/x-m4v";

            intent.setDataAndType(uri, mimeType);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

            Bundle headers = new Bundle();
            headers.putString("User-Agent", mUserAgentString);
            String referer = "ANIME".equals(mCurrentChannel) ? ANIME_URL : TARGET_URL;
            headers.putString("Referer", referer);
            intent.putExtra("android.media.intent.extra.HTTP_HEADERS", headers);

            startActivity(Intent.createChooser(intent, "Play " + format + " in External Player"));
        } catch (Exception e) {
            Toast.makeText(this, "No external video player found. Install VLC, MX Player, or Just Player.", Toast.LENGTH_LONG).show();
        }
    }

    public void enterPipMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                PictureInPictureParams.Builder builder = new PictureInPictureParams.Builder();
                builder.setAspectRatio(new Rational(16, 9));
                enterPictureInPictureMode(builder.build());
            } catch (Exception e) {
                try {
                    enterPictureInPictureMode();
                } catch (Exception ignored) {}
            }
        } else {
            Toast.makeText(this, "Picture-in-Picture requires Android 8.0+", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onUserLeaveHint() {
        super.onUserLeaveHint();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (mFullscreenContainer != null && mFullscreenContainer.getVisibility() == View.VISIBLE) {
                enterPipMode();
            } else if (mLastStreamUrl != null) {
                enterPipMode();
            }
        }
    }

    @Override
    public void onPictureInPictureModeChanged(boolean isInPictureInPictureMode, Configuration newConfig) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig);
        if (isInPictureInPictureMode) {
            if (mPlayerTopBar != null) mPlayerTopBar.setVisibility(View.GONE);
            if (mPlayerBottomBar != null) mPlayerBottomBar.setVisibility(View.GONE);
            if (mFabSettings != null) mFabSettings.setVisibility(View.GONE);
            if (mPillExternalPlayer != null) mPillExternalPlayer.setVisibility(View.GONE);
            if (mPopupBootloop != null) mPopupBootloop.setVisibility(View.GONE);
            if (mLockOverlay != null) mLockOverlay.setVisibility(View.GONE);
            if (mGestureTouchView != null) mGestureTouchView.setVisibility(View.GONE);
        } else {
            if (mFullscreenContainer != null && mFullscreenContainer.getVisibility() == View.VISIBLE) {
                if (mPlayerTopBar != null) mPlayerTopBar.setVisibility(View.VISIBLE);
                if (mPlayerBottomBar != null) mPlayerBottomBar.setVisibility(View.VISIBLE);
                if (mGestureController != null) mGestureController.scheduleAutoHideControls();
            }
            if (mGestureTouchView != null) mGestureTouchView.setVisibility(View.VISIBLE);
            applyEdgeToEdgeImmersive();
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        applyEdgeToEdgeImmersive();
        if (mFullscreenContainer != null && mFullscreenContainer.getVisibility() == View.VISIBLE) {
            if (mGestureController != null) {
                mGestureController.scheduleAutoHideControls();
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mIsBatteryReceiverRegistered) {
            try {
                if (mBatteryReceiver != null) unregisterReceiver(mBatteryReceiver);
            } catch (Exception ignored) {}
            mIsBatteryReceiverRegistered = false;
        }
        mHandler.removeCallbacks(mClockUpdateRunnable);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInPictureInPictureMode()) {
            return;
        }
        // Authentication persists while running in background; force-close or manual lock resets it
        if (mGestureController != null) {
            mGestureController.restoreDefaultBrightness();
        }
        if (mWebViewSpicy != null) {
            if (isValidPageUrl(mWebViewSpicy.getUrl())) {
                saveLastVisitedPage("SPICY", mWebViewSpicy.getUrl(), mWebViewSpicy.getTitle());
            }
            mWebViewSpicy.onPause();
            mWebViewSpicy.pauseTimers();
        }
        if (mWebViewAnime != null) {
            if (isValidPageUrl(mWebViewAnime.getUrl())) {
                saveLastVisitedPage("ANIME", mWebViewAnime.getUrl(), mWebViewAnime.getTitle());
            }
            mWebViewAnime.onPause();
            mWebViewAnime.pauseTimers();
        }
        saveSessionCategory(mCurrentChannel, mIsPortalHubVisible);
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyEdgeToEdgeImmersive();
        if (!mIsBatteryReceiverRegistered) {
            try {
                registerReceiver(mBatteryReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
                mIsBatteryReceiverRegistered = true;
            } catch (Exception ignored) {}
        }
        mHandler.post(mClockUpdateRunnable);

        if (mCustomView == null && mGestureController != null) {
            mGestureController.restoreDefaultBrightness();
        }
        checkSecurityLock();
        if (mWebViewSpicy != null) {
            mWebViewSpicy.onResume();
            mWebViewSpicy.resumeTimers();
        }
        if (mWebViewAnime != null) {
            mWebViewAnime.onResume();
            mWebViewAnime.resumeTimers();
        }
        AppUpdateManager.startPeriodicUpdateChecker(this);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleUpdateIntent(intent);
    }

    private void handleUpdateIntent(Intent intent) {
        if (intent != null && intent.getBooleanExtra(AppUpdateManager.EXTRA_SHOW_UPDATE, false)) {
            AppUpdateManager.checkForUpdates(this, true);
        }
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (mWebViewSpicy != null) {
            mWebViewSpicy.freeMemory();
        }
        if (mWebViewAnime != null) {
            mWebViewAnime.freeMemory();
        }
        if (level >= TRIM_MEMORY_MODERATE) {
            System.gc();
        }
    }

    @Override
    protected void onDestroy() {
        if (mIsBatteryReceiverRegistered) {
            try {
                if (mBatteryReceiver != null) unregisterReceiver(mBatteryReceiver);
            } catch (Exception ignored) {}
            mIsBatteryReceiverRegistered = false;
        }
        mHandler.removeCallbacks(mClockUpdateRunnable);
        mHandler.removeCallbacksAndMessages(null);
        AppUpdateManager.stopPeriodicUpdateChecker();
        if (mWebViewSpicy != null) {
            try {
                mWebViewSpicy.stopLoading();
                mWebViewSpicy.loadUrl("about:blank");
                mWebViewSpicy.clearHistory();
                mWebViewSpicy.removeAllViews();
                mWebViewSpicy.destroy();
            } catch (Exception ignored) {}
            mWebViewSpicy = null;
        }
        if (mWebViewAnime != null) {
            try {
                mWebViewAnime.stopLoading();
                mWebViewAnime.loadUrl("about:blank");
                mWebViewAnime.clearHistory();
                mWebViewAnime.removeAllViews();
                mWebViewAnime.destroy();
            } catch (Exception ignored) {}
            mWebViewAnime = null;
        }
        mWebView = null;
        super.onDestroy();
    }

    private void updatePlaybackProgress(final double currentSec, final double totalSec, final boolean isPlaying) {
        if (isFinishing() || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && isDestroyed())) {
            return;
        }
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (totalSec > 0 && !Double.isInfinite(totalSec) && !Double.isNaN(totalSec)) {
                    mVideoDuration = totalSec;
                }
                if (currentSec >= 0 && !Double.isInfinite(currentSec) && !Double.isNaN(currentSec)) {
                    mCurrentVideoPosition = currentSec;
                }
                if (!mIsUserSeeking) {
                    if (mTxtTimeCurrent != null) {
                        mTxtTimeCurrent.setText(formatTime((long) mCurrentVideoPosition));
                    }
                    if (mTxtTimeTotal != null) {
                        if (mVideoDuration > 0) {
                            mTxtTimeTotal.setText(formatTime((long) mVideoDuration));
                        } else {
                            mTxtTimeTotal.setText("--:--");
                        }
                    }
                    if (mPlayerSeekBar != null && mVideoDuration > 0) {
                        int progress = (int) ((mCurrentVideoPosition / mVideoDuration) * 1000);
                        mPlayerSeekBar.setProgress(Math.max(0, Math.min(1000, progress)));
                    }
                }
                if (mBtnPlayPause != null) {
                    mBtnPlayPause.setText(isPlaying ? "⏸" : "▶");
                }
                if (mBtnMiniPlayPause != null) {
                    mBtnMiniPlayPause.setText(isPlaying ? "⏸" : "▶");
                }
                if (mTxtMiniChannelIcon != null) {
                    mTxtMiniChannelIcon.setText(isPlaying ? "⏸" : "▶");
                }
                if (mPbMiniProgress != null && mVideoDuration > 0) {
                    int progress = (int) ((mCurrentVideoPosition / mVideoDuration) * 1000);
                    mPbMiniProgress.setProgress(Math.max(0, Math.min(1000, progress)));
                }
                if (mGestureController != null) {
                    mGestureController.updatePlaybackTime((long) mCurrentVideoPosition, (long) mVideoDuration);
                    mGestureController.updatePlaybackState(isPlaying);
                }
            }
        });
    }

    private String formatTime(long totalSec) {
        if (totalSec < 0) totalSec = 0;
        long h = totalSec / 3600;
        long m = (totalSec % 3600) / 60;
        long s = totalSec % 60;
        if (h > 0) {
            return String.format(Locale.getDefault(), "%d:%02d:%02d", h, m, s);
        } else {
            return String.format(Locale.getDefault(), "%02d:%02d", m, s);
        }
    }

    private void triggerFullscreenVideo() {
        String script =
            "(function() {" +
            "  function getAllVideos(root) {" +
            "    var res = [];" +
            "    try {" +
            "      var walker = document.createTreeWalker(root || document.documentElement || document.body, NodeFilter.SHOW_ELEMENT, null, false);" +
            "      var n = walker.currentNode;" +
            "      while (n) {" +
            "        if (n.tagName === 'VIDEO') res.push(n);" +
            "        if (n.shadowRoot) res = res.concat(getAllVideos(n.shadowRoot));" +
            "        n = walker.nextNode();" +
            "      }" +
            "    } catch(e) {}" +
            "    return res;" +
            "  }" +
            "  function findActiveVideo(win) {" +
            "    if (!win || !win.document) return null;" +
            "    var vs = getAllVideos(win.document);" +
            "    for (var i = 0; i < vs.length; i++) {" +
            "      var v = vs[i];" +
            "      if (!v.paused && v.currentTime > 0) return v;" +
            "    }" +
            "    for (var j = 0; j < vs.length; j++) {" +
            "      var v2 = vs[j];" +
            "      var d = v2.duration || 0;" +
            "      if (d > 0 || v2.currentTime > 0 || (v2.readyState && v2.readyState >= 2)) return v2;" +
            "    }" +
            "    for (var k = 0; k < vs.length; k++) {" +
            "      var v3 = vs[k];" +
            "      var hasSrc = (v3.src && v3.src.length > 5) || (v3.currentSrc && v3.currentSrc.length > 5) || v3.querySelector('source');" +
            "      var rect = v3.getBoundingClientRect ? v3.getBoundingClientRect() : null;" +
            "      var isVis = rect ? (rect.width > 20 && rect.height > 20) : true;" +
            "      if (hasSrc && isVis) return v3;" +
            "    }" +
            "    return vs.length > 0 ? vs[0] : null;" +
            "  }" +
            "  function reqFs(win) {" +
            "    if (!win) return false;" +
            "    try {" +
            "      if (win.jwplayer && typeof win.jwplayer === 'function') {" +
            "        var p = win.jwplayer();" +
            "        if (p && typeof p.setFullscreen === 'function') {" +
            "          var st = p.getState ? p.getState() : '';" +
            "          var pos = p.getPosition ? p.getPosition() : 0;" +
            "          if (st === 'playing' || pos > 0 || (p.getDuration && p.getDuration() > 0)) {" +
            "            p.setFullscreen(true); return true;" +
            "          }" +
            "        }" +
            "      }" +
            "    } catch(e) {}" +
            "    try {" +
            "      var v = findActiveVideo(win);" +
            "      if (v) {" +
            "        try { v.scrollIntoView({ behavior: 'smooth', block: 'center' }); } catch(err) {}" +
            "        try { v.dispatchEvent(new MouseEvent('click', { bubbles: true, cancelable: true, view: win })); } catch(ce) {}" +
            "        if (v.requestFullscreen) { v.requestFullscreen(); return true; }" +
            "        else if (v.webkitRequestFullscreen) { v.webkitRequestFullscreen(); return true; }" +
            "        else if (v.webkitEnterFullscreen) { v.webkitEnterFullscreen(); return true; }" +
            "      }" +
            "    } catch(e) {}" +
            "    try {" +
            "      var selectors = ['.vjs-fullscreen-control', '.jw-icon-fullscreen', '[aria-label*=\"fullscreen\" i]', '[title*=\"fullscreen\" i]', '.plyr__control--fullscreen', 'button.fullscreen', '.fullscreen-button', '.btn-fullscreen', '.art-control-fullscreen'];" +
            "      for (var s = 0; s < selectors.length; s++) {" +
            "        var btn = win.document ? win.document.querySelector(selectors[s]) : null;" +
            "        if (btn) {" +
            "          try { btn.dispatchEvent(new MouseEvent('click', { bubbles: true, cancelable: true, view: win })); } catch(be) {}" +
            "          btn.click(); return true;" +
            "        }" +
            "      }" +
            "    } catch(e) {}" +
            "    return false;" +
            "  }" +
            "  if (reqFs(window)) return;" +
            "  function sendFs(win) {" +
            "    if (!win) return;" +
            "    try {" +
            "      var msgs = [" +
            "        { context: 'player.js', version: '0.0.11', event: 'command', method: 'setFullscreen', value: true }," +
            "        { method: 'setFullscreen', value: true }," +
            "        { action: 'fullscreen' }," +
            "        { type: 'SISKA_VIDEO_FULLSCREEN' }" +
            "      ];" +
            "      for (var m = 0; m < msgs.length; m++) {" +
            "        try { win.postMessage(msgs[m], '*'); } catch(e) {}" +
            "        try { win.postMessage(JSON.stringify(msgs[m]), '*'); } catch(e) {}" +
            "      }" +
            "    } catch(e) {}" +
            "    try {" +
            "      var iframes = win.document ? win.document.querySelectorAll('iframe') : [];" +
            "      for (var i = 0; i < iframes.length; i++) {" +
            "        try {" +
            "          var ifr = iframes[i];" +
            "          ifr.setAttribute('allowfullscreen', 'true');" +
            "          ifr.setAttribute('webkitallowfullscreen', 'true');" +
            "          ifr.setAttribute('mozallowfullscreen', 'true');" +
            "          if (ifr.contentWindow) {" +
            "            if (reqFs(ifr.contentWindow)) return;" +
            "            sendFs(ifr.contentWindow);" +
            "          }" +
            "        } catch(err) {}" +
            "      }" +
            "    } catch(e) {}" +
            "  }" +
            "  sendFs(window);" +
            "})();";
        executeJs(script);
    }

    private void injectVideoSyncScript(WebView view) {
        String script =
            "(function() {" +
            "  if (window.__siska_sync_injected) return;" +
            "  window.__siska_sync_injected = true;" +
            "  function getAllVideos(root) {" +
            "    var res = [];" +
            "    try {" +
            "      var walker = document.createTreeWalker(root || document.documentElement || document.body, NodeFilter.SHOW_ELEMENT, null, false);" +
            "      var n = walker.currentNode;" +
            "      while (n) {" +
            "        if (n.tagName === 'VIDEO') res.push(n);" +
            "        if (n.shadowRoot) res = res.concat(getAllVideos(n.shadowRoot));" +
            "        n = walker.nextNode();" +
            "      }" +
            "    } catch(e) {}" +
            "    return res;" +
            "  }" +
            "  var _cachedDur = 0;" +
            "  function parsePageDuration() {" +
            "    if (_cachedDur > 0) return _cachedDur;" +
            "    try {" +
            "      var els = document.querySelectorAll('.duration, [class*=\"duration\"], [id*=\"duration\"], time, .vjs-duration-display');" +
            "      for (var i = 0; i < els.length; i++) {" +
            "        var txt = els[i].textContent || '';" +
            "        var m = txt.match(/(\\d+)\\s*:\\s*(\\d+)(?:\\s*:\\s*(\\d+))?/);" +
            "        if (m) {" +
            "          _cachedDur = m[3] !== undefined ? parseInt(m[1], 10) * 3600 + parseInt(m[2], 10) * 60 + parseInt(m[3], 10) : parseInt(m[1], 10) * 60 + parseInt(m[2], 10);" +
            "          if (_cachedDur > 0) return _cachedDur;" +
            "        }" +
            "      }" +
            "    } catch(e) {}" +
            "    return 0;" +
            "  }" +
            "  function getValidDuration(v) {" +
            "    if (!v) return 0;" +
            "    var d = v.duration;" +
            "    if (typeof d === 'number' && isFinite(d) && d > 0) return d;" +
            "    try {" +
            "      if (v.seekable && v.seekable.length > 0) {" +
            "        var s = v.seekable.end(v.seekable.length - 1);" +
            "        if (typeof s === 'number' && isFinite(s) && s > 0) return s;" +
            "      }" +
            "    } catch(e) {}" +
            "    try {" +
            "      if (v.buffered && v.buffered.length > 0) {" +
            "        var b = v.buffered.end(v.buffered.length - 1);" +
            "        if (typeof b === 'number' && isFinite(b) && b > 0) return b;" +
            "      }" +
            "    } catch(e) {}" +
            "    return parsePageDuration();" +
            "  }" +
            "  function sendUpdate(cur, dur, playing) {" +
            "    if (typeof cur !== 'number' || !isFinite(cur)) cur = -1;" +
            "    if (typeof dur !== 'number' || !isFinite(dur) || dur <= 0) dur = parsePageDuration();" +
            "    if (window.AndroidBridge && typeof window.AndroidBridge.onVideoTimeUpdate === 'function') {" +
            "      window.AndroidBridge.onVideoTimeUpdate(cur, dur, !!playing);" +
            "    }" +
            "  }" +
            "  window.addEventListener('message', function(e) {" +
            "    if (!e || !e.data) return;" +
            "    var d = e.data;" +
            "    if (typeof d === 'string') {" +
            "      try { d = JSON.parse(d); } catch(err) { return; }" +
            "    }" +
            "    if (!d || typeof d !== 'object') return;" +
            "    if (d.type === 'SISKA_VIDEO_TIME_UPDATE') {" +
            "      sendUpdate(d.current, d.duration, d.playing);" +
            "      return;" +
            "    }" +
            "    if (d.context === 'player.js' || d.event === 'time' || d.event === 'timeupdate' || d.method === 'getCurrentTime') {" +
            "      var cur = -1; var dur = 0; var playing = true;" +
            "      if (d.data) {" +
            "        if (typeof d.data.seconds === 'number') cur = d.data.seconds;" +
            "        if (typeof d.data.duration === 'number') dur = d.data.duration;" +
            "        if (typeof d.data.currentTime === 'number') cur = d.data.currentTime;" +
            "      }" +
            "      if (d.value) {" +
            "        if (typeof d.value.seconds === 'number') cur = d.value.seconds;" +
            "        if (typeof d.value.duration === 'number') dur = d.value.duration;" +
            "        if (typeof d.value === 'number') cur = d.value;" +
            "      }" +
            "      if (typeof d.seconds === 'number') cur = d.seconds;" +
            "      if (typeof d.duration === 'number') dur = d.duration;" +
            "      if (typeof d.position === 'number') cur = d.position;" +
            "      if (typeof d.currentTime === 'number') cur = d.currentTime;" +
            "      if (d.event === 'pause') playing = false;" +
            "      if (d.event === 'play') playing = true;" +
            "      sendUpdate(cur, dur, playing);" +
            "      return;" +
            "    }" +
            "    if (d.type === 'time' || d.type === 'timeupdate' || d.event === 'playProgress') {" +
            "      var cur = (d.position !== undefined) ? d.position : ((d.currentTime !== undefined) ? d.currentTime : (d.data && d.data.seconds !== undefined ? d.data.seconds : -1));" +
            "      var dur = (d.duration !== undefined) ? d.duration : (d.data && d.data.duration !== undefined ? d.data.duration : 0);" +
            "      var playing = (d.type !== 'pause' && d.event !== 'pause');" +
            "      sendUpdate(cur, dur, playing);" +
            "      return;" +
            "    }" +
            "    if (d.event === 'play' || d.event === 'playing' || d.type === 'play') {" +
            "      sendUpdate(-1, -1, true);" +
            "    } else if (d.event === 'pause' || d.type === 'pause') {" +
            "      sendUpdate(-1, -1, false);" +
            "    }" +
            "  });" +
            "  function hookVideo(v) {" +
            "    if (!v || v.__siska_hooked) return;" +
            "    v.__siska_hooked = true;" +
            "    var evts = ['timeupdate', 'play', 'pause', 'seeking', 'seeked', 'durationchange', 'loadedmetadata'];" +
            "    for (var i = 0; i < evts.length; i++) {" +
            "      v.addEventListener(evts[i], function() {" +
            "        var d = getValidDuration(v);" +
            "        sendUpdate(v.currentTime || 0, d, !v.paused);" +
            "      }, true);" +
            "    }" +
            "  }" +
            "  function hookAll() {" +
            "    try {" +
            "      var vs = getAllVideos(document);" +
            "      for (var i = 0; i < vs.length; i++) hookVideo(vs[i]);" +
            "    } catch(e) {}" +
            "    try {" +
            "      if (window.jwplayer) {" +
            "        var p = (typeof window.jwplayer === 'function') ? window.jwplayer() : null;" +
            "        if (p && typeof p.on === 'function' && !p.__siska_hooked) {" +
            "          p.__siska_hooked = true;" +
            "          p.on('time', function(e) { sendUpdate(e.position, e.duration || parsePageDuration(), true); });" +
            "          p.on('play', function() { sendUpdate(p.getPosition() || 0, p.getDuration() || parsePageDuration(), true); });" +
            "          p.on('pause', function() { sendUpdate(p.getPosition() || 0, p.getDuration() || parsePageDuration(), false); });" +
            "          p.on('seek', function(e) { sendUpdate(e.offset || 0, p.getDuration() || parsePageDuration(), true); });" +
            "        }" +
            "      }" +
            "    } catch(e) {}" +
            "    try {" +
            "      var ifrs = document.querySelectorAll('iframe');" +
            "      for (var j = 0; j < ifrs.length; j++) {" +
            "        var ifr = ifrs[j];" +
            "        ifr.setAttribute('allowfullscreen', 'true');" +
            "        ifr.setAttribute('webkitallowfullscreen', 'true');" +
            "        ifr.setAttribute('allow', 'autoplay *; fullscreen *; encrypted-media *');" +
            "        try {" +
            "          if (ifr.contentWindow) {" +
            "            var subMsg = { context: 'player.js', version: '0.0.11', event: 'command', method: 'addEventListener', value: 'time' };" +
            "            ifr.contentWindow.postMessage(subMsg, '*');" +
            "            ifr.contentWindow.postMessage(JSON.stringify(subMsg), '*');" +
            "          }" +
            "        } catch(e) {}" +
            "      }" +
            "    } catch(e) {}" +
            "  }" +
            "  hookAll();" +
            "  try {" +
            "    var obs = new MutationObserver(function() { hookAll(); });" +
            "    obs.observe(document.documentElement || document.body, { childList: true, subtree: true });" +
            "  } catch(e) {}" +
            "  function syncNow() {" +
            "    try {" +
            "      var vs = getAllVideos(document);" +
            "      for (var i = 0; i < vs.length; i++) {" +
            "        var v = vs[i];" +
            "        if (!v.paused && v.currentTime > 0) {" +
            "          sendUpdate(v.currentTime, getValidDuration(v), true);" +
            "          return;" +
            "        }" +
            "      }" +
            "      if (window.jwplayer) {" +
            "        var p = (typeof window.jwplayer === 'function') ? window.jwplayer() : null;" +
            "        if (p && typeof p.getPosition === 'function') {" +
            "          var cur = p.getPosition() || 0;" +
            "          var dur = (typeof p.getDuration === 'function' ? p.getDuration() : 0) || 0;" +
            "          sendUpdate(cur, dur, p.getState && p.getState() === 'playing');" +
            "          return;" +
            "        }" +
            "      }" +
            "      var ifrs = document.querySelectorAll('iframe');" +
            "      for (var j = 0; j < ifrs.length; j++) {" +
            "        try {" +
            "          if (ifrs[j].contentWindow) {" +
            "            var q1 = { context: 'player.js', version: '0.0.11', event: 'command', method: 'getCurrentTime' };" +
            "            var q2 = { context: 'player.js', version: '0.0.11', event: 'command', method: 'getDuration' };" +
            "            ifrs[j].contentWindow.postMessage(q1, '*');" +
            "            ifrs[j].contentWindow.postMessage(JSON.stringify(q1), '*');" +
            "            ifrs[j].contentWindow.postMessage(q2, '*');" +
            "            ifrs[j].contentWindow.postMessage(JSON.stringify(q2), '*');" +
            "          }" +
            "        } catch(e) {}" +
            "      }" +
            "    } catch(e) {}" +
            "  }" +
            "  setInterval(syncNow, 500);" +
            "})();";
        if (view != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            view.evaluateJavascript(script, null);
        } else {
            executeJs(script);
        }
    }

    private void handleChannelVideoTitle(final String channel, final String title) {
        if (title == null || title.trim().isEmpty()) return;
        final String clean = cleanTitle(title, null, channel);
        updateHistoryTitle(channel, null, clean);

        final boolean isCurrent = channel == null || channel.equalsIgnoreCase(mCurrentChannel);
        if (isCurrent && clean != null && !clean.isEmpty()) {
            if (isFinishing() || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && isDestroyed())) {
                return;
            }
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    if (isCurrent && mTxtPlayerTitle != null) {
                        mTxtPlayerTitle.setText(clean);
                    }
                    if (mTxtMiniTitle != null) {
                        mTxtMiniTitle.setText(clean);
                        mTxtMiniTitle.setSelected(true);
                    }
                }
            });
        }
    }

    public class AndroidBridge {
        private final String mChannel;

        public AndroidBridge() {
            this("SPICY");
        }

        public AndroidBridge(String channel) {
            mChannel = channel != null ? channel : "SPICY";
        }

        @JavascriptInterface
        public void onVideoTimeUpdate(final double currentSec, final double totalSec, final boolean isPlaying) {
            if (mChannel == null || mChannel.equalsIgnoreCase(mCurrentChannel) || "HOME".equalsIgnoreCase(mCurrentChannel) || mCustomView != null) {
                updatePlaybackProgress(currentSec, totalSec, isPlaying);
            }
        }

        @JavascriptInterface
        public void onVideoTitle(final String title) {
            handleChannelVideoTitle(mChannel, title);
        }
    }
}
