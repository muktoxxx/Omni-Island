package app.islandproto;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.media.MediaMetadata;
import android.media.session.*;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.os.*;
import android.provider.Settings;
import android.media.AudioManager;
import android.media.AudioDeviceInfo;
import android.bluetooth.BluetoothDevice;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiManager;
import android.nfc.NfcAdapter;
import android.hardware.camera2.CameraManager;
import android.media.AudioRecordingConfiguration;
import android.app.NotificationManager;
import android.view.*;

/** IslandProto v0.3 — clean-room native island, One UI 9.5-style UX.
 *  Custom-canvas renderer: glass pill, real album art / app icons,
 *  waveform, vector controls, second bubble, peek alerts, spring morph,
 *  adaptive album-art colour. No copied code or assets. */
public class IslandService extends Service {
    static IslandService inst;static Act replyAct;
    static final int K_IDLE=0,K_MEDIA=1,K_NOTIF=2,K_POWER=3,K_TIMER=4,K_NAV=5;
    static class Act{
        String id;int kind;String title,sub,pkg,value;
        // A4: incoming/ongoing call (category=call) outranks every other activity
        boolean call=false;
        // A5: media position anchor (PlaybackState) for smooth extrapolation
        long posAt=0;float speed=1f;
        Bitmap art,icon,blurArt;PendingIntent open;boolean ongoing;
        long pos,dur;int prog=-1,progMax=0;int accent=0xFF6EA8FF;
        // timer/stopwatch chronometer state (wall-clock anchors)
        boolean chronoDown=false,chronoRunning=false;long chronoEnd=0,chronoStart=0,chronoFrozen=0,chronoTotal=0;
        String[] actLabels;PendingIntent[] actIntents;
        String[] replyChoices;PendingIntent replyIntent;String replyKey;
        String fullText;boolean glimpse=false;String glyph=null;long expiresAt=0;
        Act(String id,int kind,String title,String sub){this.id=id;this.kind=kind;this.title=title;this.sub=sub;}
    }
    final java.util.ArrayList<Act> queue=new java.util.ArrayList<>();
    int cur=0;boolean expanded=false,peeking=false;String peekId=null;boolean dragging=false;int dragX=0,dragY=0;
    // v0.64 placement: smart tuck + auto-minimize/hide so the pill stops
    // blocking the app underneath (mukto 2026-12-19).
    boolean minimized=false,hiddenUntilEvent=false;int anchorW=0;
    final Handler h=new Handler(Looper.getMainLooper());
    WindowManager wm;IslandView view;WindowManager.LayoutParams lp;View scrim;boolean scrimShown=false;
    ZoneView zones;boolean zonesShown=false;int dragZone=0; //0 none/cancel 1 left 2 right 3 popup
    static final int Z_CANCEL=0,Z_LEFT=1,Z_RIGHT=2,Z_POPUP=3;
    int battery=-1;boolean charging=false,locked=false;KeyguardManager km;
    int battVoltageMv=0,battTempTenths=0,battPlugged=0,chargeTarget=100;long battCurrentNowUa=Long.MIN_VALUE,battCurrentAvgUa=Long.MIN_VALUE,battEtaFullMs=-1;
    MediaController mediaCtl;boolean mediaPlaying=false;String mediaKey="";
    Bitmap mediaArt,mediaBlur,mediaIcon;String mediaIconPkg="";int mediaAccent=0xFF6EA8FF;
    float density;SharedPreferences prefs;int statusBarPx=0;
    // Touch geometry (v0.47): TYPE_APPLICATION_OVERLAY sits BELOW the
    // StatusBar window, so any part of the pill inside the status-bar
    // strip (56px on this tablet) never receives touch DOWN - SystemUI
    // steals it for the shade. The pill therefore floats just below the
    // status bar, wrapped in transparent touch padding so swipe/tap can
    // start around the pill, not only on its exact pixels. ROM/SystemUI
    // build can live inside the status bar; the overlay prototype cannot.
    int touchPadX(){return dp(16);}int touchPadT(){return dp(4);}int touchPadB(){return dp(16);}
    void computeStatusBar(){
        int id=getResources().getIdentifier("status_bar_height","dimen","android");
        statusBarPx=id>0?getResources().getDimensionPixelSize(id):dp(24);
    }
    int bgCur=0xFF050607,bgTarget=0xFF050607,accentCur=0xFF6EA8FF,accentTarget=0xFF6EA8FF;
    boolean colorAnim=false;int emotion=0;long emotionUntil=0;
    float wCur,wVel,hCur,hVel,rCur,rVel,wTarget,hTarget,rTarget;
    // Deterministic morph clock (v0.61 twitch fix): width/height/corner
    // share ONE time-based progress. The old per-axis spring ODE plus
    // render(false) snapping wCur/hCur to target mid-flight (media pos
    // tick, battery watts, notification updates) while velocities lived
    // on made the pill jump, then lurch away from the target = twitch.
    boolean spring=false;long springStartMs=0,springDurMs=360;
    float animFromW,animFromH,animFromR,animToW,animToH,animToR;
    // v0.66 ColorOS animation language (mukto: keep our pill+card, only
    // animations): directional morph clock + tuck interpolation so the
    // pill never jumps 11dp when tuck releases on expand/peek.
    float animT=1f;boolean animGrowing=true;float tuckCur=-1f,animFromTuck=0,animToTuck=0;
    long waveStart=System.currentTimeMillis();
    long userHoldUntil=0;boolean collapseArmed=false;String lastRenderSig="";String lastMediaSig="";boolean pollScheduled=false;
    String foregroundPkg="";boolean fgPollScheduled=false;long lastFgQuery=0;
    // A1/B1: current overlay window size (fixed while animating, exact when settled)
    int winW=0,winH=0;
    // A3: One UI native multi-window drag in progress (island hidden, icon shadow travels)
    boolean nativeDragging=false;
    // A6/stability: callbacks kept so onDestroy can unregister them
    ConnectivityManager.NetworkCallback netCb;CameraManager.TorchCallback torchCb;CameraManager.AvailabilityCallback camCb;
    AudioManager.AudioRecordingCallback recCb;MediaSessionManager.OnActiveSessionsChangedListener sessCb;
    static int unreadCount=0;boolean lastVpn=false;final java.util.HashMap<String,Long> dismissedUntil=new java.util.HashMap<>();boolean torchOn=false,micOn=false,camOn=false;long glowFlashUntil=0;String lastTrackKey="";

    void haptic(View v,int c){if(pref("haptics",true))try{v.performHapticFeedback(c);}catch(Exception ignored){}}
    boolean pref(String k,boolean d){return prefs==null?d:prefs.getBoolean(k,d);}
    int prefI(String k,int d){return prefs==null?d:prefs.getInt(k,d);}
    float scalePref(String k,int d){return prefI(k,d)/100f;}
    int themeAccent(){int[] c={0,0xFF6EA8FF,0xFF34D399,0xFFFBBF24,0xFFF472B6,0xFFFFFFFF};int i=prefI("accent_choice",0);return i>0&&i<c.length?c[i]:accentCur;}
    boolean quietNow(){if(!pref("quiet_hours",false))return false;int h=java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);int a=prefI("quiet_start",23),b=prefI("quiet_end",7);return a<=b?(h>=a&&h<b):(h>=a||h<b);}
    // Measured charging data (UI.md §4): watts = current x voltage, ETA from
    // the system estimate. Never invented; unknown stays unknown.
    // System battery-protection target: Samsung protect_battery mode 1 =
    // Maximum (verified live: charging stopped at exactly 80%, status FULL,
    // mProtectBatteryMode=1, mProtectionThreshold=80). Other modes charge to
    // full, so ETA follows the user's own Battery setting, never a guess.
    int readChargeTarget(){
        try{int mode=Settings.Global.getInt(getContentResolver(),"protect_battery",0);
            if(mode==1){int t=Settings.Global.getInt(getContentResolver(),"battery_protection_threshold",80);
                return Math.max(50,Math.min(95,t));}
        }catch(Exception ignored){}
        return 100;
    }
    void updateBatteryExtras(Intent i){
        chargeTarget=readChargeTarget();
        battVoltageMv=i.getIntExtra(BatteryManager.EXTRA_VOLTAGE,0);
        battTempTenths=i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,0);
        battPlugged=i.getIntExtra(BatteryManager.EXTRA_PLUGGED,0);
        try{BatteryManager bm=getSystemService(BatteryManager.class);
            battCurrentNowUa=bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
            battCurrentAvgUa=bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE);
            battEtaFullMs=bm.computeChargeTimeRemaining();
        }catch(Exception ignored){}
    }
    double battWatts(){ // signed: + into battery, - net draw while plugged
        long ua=battCurrentAvgUa!=Long.MIN_VALUE&&battCurrentAvgUa!=0?battCurrentAvgUa:battCurrentNowUa;
        if(ua==Long.MIN_VALUE||ua==0||battVoltageMv<=0)return Double.NaN;
        return ua/1e6*(battVoltageMv/1000.0);
    }
    static String fmtEta(long ms){
        if(ms<0)return "—";
        long m=Math.round(ms/60000.0);
        if(m<1)return "<1 min";
        if(m<60)return m+" min";
        return (m/60)+" h "+String.format("%02d",m%60)+" min";
    }
    String etaClock(long ms){
        if(ms<0)return "";
        return " \u00b7 "+android.text.format.DateFormat.format("h:mm a",new java.util.Date(System.currentTimeMillis()+ms));
    }
    final BroadcastReceiver br=new BroadcastReceiver(){public void onReceive(Context c,Intent i){
        String a=i.getAction();
        if(Intent.ACTION_BATTERY_CHANGED.equals(a)){
            int lvl=i.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),sc=i.getIntExtra(BatteryManager.EXTRA_SCALE,100),prev=battery;
            battery=sc>0?lvl*100/sc:-1;int st=i.getIntExtra(BatteryManager.EXTRA_STATUS,0);
            charging=st==BatteryManager.BATTERY_STATUS_CHARGING||st==BatteryManager.BATTERY_STATUS_FULL;
            updateBatteryExtras(i);
            if(prev>=0&&battery>=0&&!charging&&pref("act_lowbatt",true)&&((battery<=20&&prev>20)||(battery<=10&&prev>10)))peekPower("Battery low",battery+"% remaining");
            else if(charging){Act pw=find("power");
                if(pw==null)peekPower("Charging","Plugged in");
                else{String v=battery>=0?battery+"%":"";if(!v.equals(pw.value)){pw.title="Charging";pw.sub="Plugged in";pw.value=v;render(false);}}}
            else render(false);
        }else if(Intent.ACTION_POWER_CONNECTED.equals(a)){charging=true;peekPower("Charging","Plugged in");}
        else if(Intent.ACTION_POWER_DISCONNECTED.equals(a)){charging=false;peekPower("Unplugged","On battery");}
        else if(Intent.ACTION_AIRPLANE_MODE_CHANGED.equals(a)){
            boolean on=i.getBooleanExtra("state",false);
            glimpse("airplane",on?"Airplane mode on":"Airplane mode off",on?"Radios off":"Radios on",0xFF6EA8FF,"glimpse_system");}
        else if("android.bluetooth.device.action.ACL_CONNECTED".equals(a)||"android.bluetooth.device.action.ACL_DISCONNECTED".equals(a)){
            boolean conn=a.endsWith("CONNECTED")&&!a.contains("DISCONNECTED");
            String name="Bluetooth device";int bl=-1;
            try{BluetoothDevice d=i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                if(d!=null&&d.getName()!=null)name=d.getName();
                bl=i.getIntExtra("android.bluetooth.device.extra.BATTERY_LEVEL",-1);}catch(Exception ignored){}
            glimpse("bt",name,conn?("Connected"+(bl>=0?" · "+bl+"% battery":"")):"Disconnected",0xFF6EA8FF,"glimpse_bt");}
        else if(Intent.ACTION_HEADSET_PLUG.equals(a)){
            boolean on=i.getIntExtra("state",0)==1;
            glimpse("headset",on?"Headphones connected":"Headphones disconnected","Wired audio",0xFF6EA8FF,"glimpse_bt");}
        else if("android.net.wifi.WIFI_AP_STATE_CHANGED".equals(a)){
            int st=i.getIntExtra("wifi_state",0);
            if(st==13)glimpse("hotspot","Hotspot on","Sharing connection",0xFF34D399,"glimpse_system");
            else if(st==11)glimpse("hotspot","Hotspot off","",0xFF9AA1AD,"glimpse_system");}
        else if("android.nfc.action.ADAPTER_STATE_CHANGED".equals(a)){
            int st=i.getIntExtra("android.nfc.extra.ADAPTER_STATE",0);
            if(st==3)glimpse("nfc","NFC on","",0xFF6EA8FF,"glimpse_system");
            else if(st==1)glimpse("nfc","NFC off","",0xFF9AA1AD,"glimpse_system");}
        else if(AudioManager.RINGER_MODE_CHANGED_ACTION.equals(a)){
            int rm=i.getIntExtra(AudioManager.EXTRA_RINGER_MODE,AudioManager.RINGER_MODE_NORMAL);
            glimpse("dnd",rm==AudioManager.RINGER_MODE_SILENT?"Silent mode":rm==AudioManager.RINGER_MODE_VIBRATE?"Vibrate mode":"Ring mode","",0xFFFBBF24,"glimpse_system");}
        else if("android.net.wifi.WIFI_STATE_CHANGED".equals(a)){
            int st=i.getIntExtra("wifi_state",0);
            if(st==3)glimpse("wifi","Wi-Fi on","",0xFF6EA8FF,"glimpse_system");
            else if(st==1)glimpse("wifi","Wi-Fi off","",0xFF9AA1AD,"glimpse_system");}
        else if("android.media.VOLUME_CHANGED_ACTION".equals(a)){
            int vol=i.getIntExtra("android.media.EXTRA_VOLUME_STREAM_VALUE",-1);
            int stream=i.getIntExtra("android.media.EXTRA_VOLUME_STREAM_TYPE",AudioManager.STREAM_MUSIC);
            try{AudioManager am=getSystemService(AudioManager.class);int max=am.getStreamMaxVolume(stream);
                if(vol>=0&&max>0)glimpse("volume","Volume",Math.round(100f*vol/max)+"%",0xFF6EA8FF,"glimpse_system");}catch(Exception ignored){}}
        else if(Intent.ACTION_SCREEN_OFF.equals(a)){locked=true;render(false);}
        else if(Intent.ACTION_USER_PRESENT.equals(a)){locked=false;glimpse("unlock","Unlocked","",0xFF34D399,"glimpse_system");render(false);}
    }};

    public IBinder onBind(Intent i){return null;}
    public int onStartCommand(Intent intent,int flags,int startId){
        if(intent!=null&&intent.getBooleanExtra("peek",false)){restoreFromMinimize();peekPower(charging?"Charging":"Battery",charging?"Plugged in":"On battery");}
        if(intent!=null&&intent.getBooleanExtra("expand",false)){restoreFromMinimize();expanded=true;render(true);}
        if(intent!=null&&intent.getBooleanExtra("minimize",false))minimizeNow();
        if(intent!=null&&intent.getBooleanExtra("hide",false))hideUntilEvent();
        // v0.65 explicit user test from settings preview: real island peeks
        // ~8s so size/placement can be judged in place, then removes itself.
        // Only on this button press; idle rules unchanged otherwise.
        if(intent!=null&&intent.getBooleanExtra("testpreview",false)){
            restoreFromMinimize();
            Act a=new Act("testpreview",K_MEDIA,"Preview song","Preview artist");
            a.glimpse=true;a.ongoing=false;a.accent=0xFF38BDF8;a.prog=40;a.progMax=100;
            a.expiresAt=System.currentTimeMillis()+8000;
            upsert(a,true,true);scheduleExpiry(a);
        }
        h.postDelayed(()->{if(NotifListener.inst!=null)NotifListener.inst.replayActive();},600);
        return START_STICKY;
    }
    public void onCreate(){
        super.onCreate();inst=this;prefs=getSharedPreferences("island",MODE_PRIVATE);
        if(!prefs.contains("v29defaults"))prefs.edit().putBoolean("character",false).putBoolean("wide",false).putBoolean("v29defaults",true).apply();
        density=getResources().getDisplayMetrics().density;km=getSystemService(KeyguardManager.class);computeStatusBar();
        NotificationChannel ch=new NotificationChannel("i","Island",NotificationManager.IMPORTANCE_LOW);
        getSystemService(NotificationManager.class).createNotificationChannel(ch);
        startForeground(1,new Notification.Builder(this,"i").setContentTitle("Island").setContentText("Dynamic Island is running")
            .setSmallIcon(android.R.drawable.ic_dialog_info).build());
        wm=getSystemService(WindowManager.class);view=new IslandView(this);
        lp=new WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                |WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH, // A2: ACTION_OUTSIDE collapses; outside tap still reaches the app
            PixelFormat.TRANSLUCENT);
        // No FLAG_BLUR_BEHIND: it blurs the whole rectangular overlay window
        // on this port and washes out the pill. Glass is rendered in-canvas.
        // Window top = status-bar bottom (touch padding starts there);
        // visual pill top = status bar + touchPadT. See touchPadX note.
        // v0.62 twitch root cause (frame capture 2026-12-19): with
        // CENTER_HORIZONTAL gravity, a window resize is applied by
        // SurfaceFlinger a frame or two before the recentring, so the
        // pill (drawn centred in the NEW width) appeared ~490px right
        // for 3 frames on expand, then snapped back. Fix: gravity LEFT
        // with a CONSTANT lp.x anchored to a fixed virtual width, and
        // pillLeft() computed from that same fixed width. Window size
        // may still change between states, but the pill's local coords
        // and the window origin never move, so a lagging resize can
        // only clip, never shift, the pill.
        lp.gravity=Gravity.TOP|Gravity.LEFT;lp.x=winX();lp.y=statusBarPx;
        view.setElevation(dp(14));
        view.setOnDragListener((v,ev)->{if(ev.getAction()==DragEvent.ACTION_DRAG_ENDED)endNativeDrag();return true;});
        wm.addView(view,lp);
        // outside-tap catcher, only present while expanded
        scrim=new View(this);
        scrim.setOnTouchListener((v,e)->{
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN&&expanded){expanded=false;render(true);}
            return true;
        });
        IntentFilter f=new IntentFilter();
        f.addAction(Intent.ACTION_BATTERY_CHANGED);f.addAction(Intent.ACTION_POWER_CONNECTED);
        f.addAction(Intent.ACTION_POWER_DISCONNECTED);f.addAction(Intent.ACTION_SCREEN_OFF);f.addAction(Intent.ACTION_USER_PRESENT);
        f.addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED);f.addAction(Intent.ACTION_HEADSET_PLUG);
        f.addAction("android.bluetooth.device.action.ACL_CONNECTED");
        f.addAction("android.bluetooth.device.action.ACL_DISCONNECTED");
        f.addAction("android.net.wifi.WIFI_AP_STATE_CHANGED");
        f.addAction("android.nfc.action.ADAPTER_STATE_CHANGED");
        f.addAction(AudioManager.RINGER_MODE_CHANGED_ACTION);
        f.addAction("android.net.wifi.WIFI_STATE_CHANGED");
        f.addAction("android.media.VOLUME_CHANGED_ACTION");
        registerReceiver(br,f);
        try{ConnectivityManager cm=getSystemService(ConnectivityManager.class);
            final boolean[] firstNet={true};
            cm.registerDefaultNetworkCallback(netCb=new ConnectivityManager.NetworkCallback(){
                public void onAvailable(Network n){if(firstNet[0]){firstNet[0]=false;return;}
                    h.post(()->glimpse("net","Back online","Connection restored",0xFF34D399,"glimpse_system"));}
                public void onLost(Network n){h.post(()->glimpse("net","Offline","No connection",0xFFF87171,"glimpse_system"));}
                public void onCapabilitiesChanged(Network n,NetworkCapabilities c){
                    boolean vpn=c.hasTransport(NetworkCapabilities.TRANSPORT_VPN);
                    if(vpn!=lastVpn){lastVpn=vpn;h.post(()->glimpse("vpn",vpn?"VPN on":"VPN off","",0xFF6EA8FF,"glimpse_system"));}}
            });}catch(Exception ignored){}
        wCur=wTarget=dp(168);hCur=hTarget=dp(36);rCur=rTarget=dp(18);applyGeometry();
        Intent sticky=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if(sticky!=null){int lvl=sticky.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),sc=sticky.getIntExtra(BatteryManager.EXTRA_SCALE,100);
            battery=sc>0?lvl*100/sc:-1;int st=sticky.getIntExtra(BatteryManager.EXTRA_STATUS,0);
            charging=st==BatteryManager.BATTERY_STATUS_CHARGING||st==BatteryManager.BATTERY_STATUS_FULL;
            updateBatteryExtras(sticky);
            if(charging)peekPower("Charging","Plugged in");}
        try{CameraManager cmgr=getSystemService(CameraManager.class);
            cmgr.registerTorchCallback(torchCb=new CameraManager.TorchCallback(){
                public void onTorchModeChanged(String id,boolean on){torchOn=on;h.post(()->updateTorch());}},h);
            cmgr.registerAvailabilityCallback(camCb=new CameraManager.AvailabilityCallback(){
                public void onCameraUnavailable(String id){camOn=true;h.post(()->updateRecording());}
                public void onCameraAvailable(String id){camOn=false;h.post(()->updateRecording());}},h);
        }catch(Exception ignored){}
        try{AudioManager amgr=getSystemService(AudioManager.class);
            amgr.registerAudioRecordingCallback(recCb=new AudioManager.AudioRecordingCallback(){
                public void onRecordingConfigChanged(java.util.List<AudioRecordingConfiguration> c){
                    micOn=c!=null&&!c.isEmpty();h.post(()->updateRecording());}},h);
        }catch(Exception ignored){}
        // A6: media sessions appearing/disappearing wake pollMedia (no 5 s poll when nothing plays)
        try{sessCb=cs->schedulePoll(100);
            getSystemService(MediaSessionManager.class).addOnActiveSessionsChangedListener(sessCb,new ComponentName(this,NotifListener.class),h);
        }catch(Exception ignored){}
        schedulePoll(500);h.postDelayed(()->{if(NotifListener.inst!=null)NotifListener.inst.replayActive();},800);render(false);
    }
    // v0.30: no per-second tick/full render. Updates are event-driven
    // (media callback, notification, battery %) with a 5s media fallback poll.
    Act navAct(){for(Act a:queue)if(a.kind==K_NAV)return a;return null;}
    Act timerAct(){for(Act a:queue)if(a.kind==K_TIMER)return a;return null;}
    // Priority hysteresis: live navigation is pinned primary; media is the
    // bubble and never steals focus. Only a manual cycle/expand holds focus
    // away from nav, for 15s, then nav re-pins.
    Act callAct(){for(Act a:queue)if(a.call)return a;return null;}
    void enforcePriority(){
        // A4: a call always wins (ignores the manual 15 s hold); nav/media follow as the bubble
        Act call=callAct();
        if(call!=null){if(!expanded)cur=queue.indexOf(call);return;}
        Act nav=navAct();if(nav==null||expanded||peeking)return;
        if(System.currentTimeMillis()<userHoldUntil)return;
        cur=queue.indexOf(nav);
        Act m=find("media");
        if(m!=null&&queue.indexOf(m)!=cur+1){queue.remove(m);queue.add(Math.min(cur+1,queue.size()),m);}
    }
    boolean hasActivity(){return !queue.isEmpty();}

    // ---------- queue ----------
    Act current(){
        if(queue.isEmpty())return new Act("none",K_IDLE,"","");
        cur=Math.max(0,Math.min(cur,queue.size()-1));
        return queue.get(cur);
    }
    Act find(String id){for(Act a:queue)if(a.id.equals(id))return a;return null;}
    void upsert(Act a,boolean peek,boolean focus){
        Act old=find(a.id);int idx;
        if(old!=null){idx=queue.indexOf(old);queue.set(idx,a);}
        else{idx=Math.min(cur+1,queue.size());queue.add(idx,a);
            if(queue.size()>7)for(int i=queue.size()-1;i>=0;i--){Act q=queue.get(i);if(q.kind==K_NOTIF&&i!=cur){queue.remove(i);break;}}}
        if(old==null||peek)restoreFromMinimize();
        if(a.kind==K_NAV&&!expanded)cur=queue.indexOf(a);else if(focus&&navAct()==null)cur=queue.indexOf(a);enforcePriority();
        if(peek&&!expanded){glowFlashUntil=System.currentTimeMillis()+prefI("glow_flash_ms",900);cur=queue.indexOf(a);peeking=true;peekId=a.id;h.removeCallbacks(peekEnd);h.postDelayed(peekEnd,prefI("peek_secs",4)*1000L);}
        // Updates to an existing activity (download % ticks) must not restart
        // the spring/peeking; diff-guarded render only.
        render(old==null||peek);
    }
    final Runnable autoCollapse=()->{expanded=false;render(true);};
    final Runnable peekEnd=()->{peeking=false;Act a=peekId!=null?find(peekId):current();peekId=null;if(a==null){render(true);return;}
        // v0.62: user expanded during peek - peek timer must not delete
        // the open card (it vanished mid-read = closing twitch).
        if(expanded){h.removeCallbacks(autoCollapse);int ac=prefI("autocollapse_secs",7);if(ac>0)h.postDelayed(autoCollapse,ac*1000L);return;}
        if(a.kind==K_POWER&&charging){Act m=find("media");
            Act nv=navAct();if(nv!=null)cur=queue.indexOf(nv);else if(m!=null&&mediaPlaying)cur=queue.indexOf(m);render(true);}
        else if(a.kind==K_NOTIF&&a.progMax>0&&a.prog>=0&&a.prog<a.progMax){
            // download/progress: peek once, then shrink to compact pill and
            // stay live until the notification itself is removed/completes.
            Act nv=navAct();Act m=find("media");
            if(nv!=null)cur=queue.indexOf(nv);else if(m!=null&&mediaPlaying)cur=queue.indexOf(m);
            render(true);}
        else if(a.glimpse||a.kind==K_POWER||(a.kind==K_NOTIF&&!a.ongoing))removeById(a.id);
        else{enforcePriority();render(true);}};
    void removeById(String id){Act a=find(id);if(a==null)return;int idx=queue.indexOf(a);queue.remove(idx);if(cur>idx)cur--;render(true);}
    void openApp(boolean popup){openAppMode(popup?Z_POPUP:-1);}
    // mode: -1 fullscreen, Z_LEFT/Z_RIGHT split half, Z_POPUP freeform centre.
    // Windowing modes: 3=split primary, 4=split secondary, 5=freeform (One UI popup).
    void openAppMode(int mode){
        Act a=current();String pkg=a.pkg!=null?a.pkg:(mediaCtl!=null?mediaCtl.getPackageName():null);
        if(pkg==null)return;
        try{
            Intent i=getPackageManager().getLaunchIntentForPackage(pkg);
            if(i==null)return;i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            if(mode>=0){
                android.app.ActivityOptions o=android.app.ActivityOptions.makeBasic();
                int wmMode=mode==Z_POPUP?5:(mode==Z_LEFT?3:4);
                try{o.getClass().getMethod("setLaunchWindowingMode",int.class).invoke(o,wmMode);}catch(Exception ignored){}
                int sw=getResources().getDisplayMetrics().widthPixels,sh=getResources().getDisplayMetrics().heightPixels;
                boolean land=sw>=sh;android.graphics.Rect b;
                if(mode==Z_LEFT)b=land?new android.graphics.Rect(0,0,sw/2,sh):new android.graphics.Rect(0,0,sw,sh/2);
                else if(mode==Z_RIGHT)b=land?new android.graphics.Rect(sw/2,0,sw,sh):new android.graphics.Rect(0,sh/2,sw,sh);
                else b=new android.graphics.Rect(sw/4,sh/5,sw*3/4,sh*4/5);
                o.setLaunchBounds(b);
                // MULTIPLE_TASK for popup too: without it an existing
                // fullscreen task is reused and bounds/mode are ignored.
                i.addFlags(Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
                if(mode!=Z_POPUP)i.addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT);
                startActivity(i,o.toBundle());
            }else startActivity(i);
        }catch(Exception e){
            // Never silent: multi-window launch failure must be visible.
            try{android.widget.Toast.makeText(this,"Multi-window failed: "+e.getClass().getSimpleName(),android.widget.Toast.LENGTH_SHORT).show();}catch(Exception ignored){}
        }
        expanded=false;render(true);
    }
    // A3 (mukto): long-press the pill/card and drag = One UI's OWN drop UI (pop-up, left/right,
    // top/bottom) - the same one you get dragging an app from the Edge panel or taskbar. The WM Shell
    // drag-and-drop controller handles global drags whose ClipData carries an app MIME type; the
    // taskbar/Edge panel use the same mechanism. No custom zones.
    // ROM priv-app: for an app that is already running prefer MIMETYPE_APPLICATION_TASK +
    // Intent.EXTRA_TASK_ID (needs START_TASKS_FROM_RECENTS) so the existing task moves instead of
    // a second instance being started.
    static class IconShadow extends View.DragShadowBuilder{
        final Bitmap icon;final int size;
        IconShadow(Bitmap icon,int size){this.icon=icon;this.size=size;}
        public void onProvideShadowMetrics(Point outSize,Point outTouch){outSize.set(size,size);outTouch.set(size/2,size/2);}
        public void onDrawShadow(Canvas c){
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
            if(icon!=null)c.drawBitmap(icon,null,new Rect(0,0,size,size),p);
            else{p.setColor(0xFF2A2B2F);c.drawCircle(size/2f,size/2f,size/2f,p);}
        }
    }
    boolean startNativeDrag(){
        Act a=current();String pkg=a.pkg!=null?a.pkg:(mediaCtl!=null?mediaCtl.getPackageName():null);
        if(pkg==null||view==null)return false;
        try{
            Intent launch=getPackageManager().getLaunchIntentForPackage(pkg);
            if(launch==null)return false;
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            PendingIntent pi=PendingIntent.getActivity(this,pkg.hashCode(),launch,
                PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            Intent data=new Intent();
            data.putExtra("android.intent.extra.PENDING_INTENT",pi); // ClipDescription.EXTRA_PENDING_INTENT (hidden API, literal for public SDK)
            data.putExtra(Intent.EXTRA_USER,android.os.Process.myUserHandle());
            CharSequence label=pkg;
            try{label=getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg,0));}catch(Exception ignored){}
            ClipData clip=new ClipData(new ClipDescription(label,new String[]{"application/vnd.android.activity"} /* ClipDescription.MIMETYPE_APPLICATION_ACTIVITY (hidden) */),
                new ClipData.Item(data));
            Bitmap ic=a.icon!=null?a.icon:appIcon(pkg);
            boolean ok=view.startDragAndDrop(clip,new IconShadow(ic,dp(56)),null,View.DRAG_FLAG_GLOBAL|View.DRAG_FLAG_OPAQUE);
            if(!ok)return false;
            nativeDragging=true;expanded=false;peeking=false;
            view.setAlpha(0f);                       // only the icon shadow travels, like the taskbar
            haptic(view,HapticFeedbackConstants.LONG_PRESS);
            h.removeCallbacks(nativeDragFailsafe);h.postDelayed(nativeDragFailsafe,20000);
            return true;
        }catch(Exception e){
            try{android.widget.Toast.makeText(this,"Drag failed: "+e.getClass().getSimpleName(),android.widget.Toast.LENGTH_SHORT).show();}catch(Exception ignored){}
            return false;
        }
    }
    void endNativeDrag(){if(!nativeDragging)return;nativeDragging=false;h.removeCallbacks(nativeDragFailsafe);
        if(view!=null)view.setAlpha(1f);render(true);}
    final Runnable nativeDragFailsafe=()->endNativeDrag();   // never leave the island invisible
    boolean dragHasApp(){Act a=current();return a.pkg!=null||mediaCtl!=null;}
    int zoneAt(float rawX,float rawY){
        int sw=getResources().getDisplayMetrics().widthPixels,sh=getResources().getDisplayMetrics().heightPixels;
        float fx=rawX/sw,fy=rawY/sh;
        if(fy>0.84f&&fx>0.36f&&fx<0.64f)return Z_CANCEL;
        if(sw<sh){
            // Portrait panels are top/bottom split + centre popup;
            // zoneAt must match what is drawn (was left/right: wrong).
            if(fy<0.30f)return Z_LEFT;
            if(fy>0.62f&&fy<0.84f)return Z_RIGHT;
            if(fy>=0.36f&&fy<=0.56f&&fx>0.30f&&fx<0.70f)return Z_POPUP;
            return Z_CANCEL;
        }
        if(fx<0.34f)return Z_LEFT;
        if(fx>0.66f)return Z_RIGHT;
        if(fy>0.16f&&fy<0.78f)return Z_POPUP;
        return Z_CANCEL;
    }
    void showZones(){
        if(zonesShown)return;
        if(zones==null)zones=new ZoneView(this);
        WindowManager.LayoutParams zp=new WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT);
        zp.gravity=Gravity.TOP|Gravity.LEFT;
        try{wm.addView(zones,zp);zonesShown=true;}catch(Exception ignored){}
        try{wm.removeView(view);wm.addView(view,lp);}catch(Exception ignored){}
        zones.invalidate();
    }
    void hideZones(){if(zonesShown){try{wm.removeView(zones);}catch(Exception ignored){}zonesShown=false;}}
    // UNUSED since A3 (native One UI drag). Delete ZoneView/zoneAt/showZones/beginZoneDrag/endDrag/openAppMode's
    // split branches once the native drag is confirmed on the tablet.
    void beginZoneDrag(float dx,float dy){
        dragging=true;dragX=(int)dx;dragY=(int)Math.max(-dp(4),dy);dragZone=Z_CANCEL;
        expanded=false;peeking=false; // drag the compact pill, not the card
        showZones();render(true);applyGeometry();
        try{haptic(view,HapticFeedbackConstants.LONG_PRESS);}catch(Exception ignored){}
    }
    void endDrag(float rawX,float rawY){
        int zone=zoneAt(rawX,rawY);
        dragging=false;dragX=0;dragY=0;dragZone=0;hideZones();applyGeometry();
        if(zone!=Z_CANCEL)openAppMode(zone);else render(true);
    }
    void cycle(int dir){if(queue.size()<2)return;cur=(cur+dir+queue.size())%queue.size();expanded=false;userHoldUntil=System.currentTimeMillis()+15000;render(true);}
    // Video reference (Short sRDRQi7kMWs): horizontal swipe cycles activities
    // in BOTH compact and expanded states; expanded stays expanded and the
    // card slides to the next activity. Manual hold vs nav pin unchanged.
    void cycleKeep(int dir){if(queue.size()<2)return;restoreFromMinimize();cur=(cur+dir+queue.size())%queue.size();peeking=false;userHoldUntil=System.currentTimeMillis()+15000;render(true);}
    Act neighbor(int dir){if(queue.size()<2)return null;return queue.get((cur+dir+queue.size())%queue.size());}
    // Video reference geometry (Short sRDRQi7kMWs, frame-checked v0.48):
    // compact = tiny pill, thumb/icon + short label only, no side bubble;
    // expanded = full-width card (small screen margins), not a narrow
    // centred slab. Tablet cap keeps the card readable in landscape.
    boolean portrait(){return getResources().getDisplayMetrics().widthPixels<getResources().getDisplayMetrics().heightPixels;}
    // Expanded card must NOT scale with the tablet's long edge: 620dp
    // is ~half of landscape but most of portrait, so the stopwatch
    // became a huge slab in portrait (mukto photo 2026-12-19).
    // Portrait caps are phone-card sized; landscape keeps tablet cap.
    float expandedCapW(Act a){
        int screenW=getResources().getDisplayMetrics().widthPixels;
        int cap=portrait()?(a.kind==K_MEDIA?460:a.kind==K_POWER?420:440)
                          :(a.kind==K_POWER?560:620);
        return Math.min(screenW-dp(portrait()?32:24),dp(cap)*scalePref("card_width",100));
    }
    float expandedCapH(Act a){
        boolean por=portrait();
        return dp(a.kind==K_MEDIA?(por?184:196):a.kind==K_POWER?(por?128:140)
            :a.kind==K_TIMER?(por?132:148):a.kind==K_NAV?(por?140:156)
            :(a.replyIntent!=null?(por?168:188):a.progMax>0?(por?132:144)
            :a.fullText!=null&&a.fullText.length()>60?(por?152:168):(por?124:132)));
    }
    final Paint measurePaint=new Paint(Paint.ANTI_ALIAS_FLAG);static Typeface MEDIUM;
    Typeface medium(){if(MEDIUM==null)MEDIUM=Typeface.create("sans-serif-medium",Typeface.NORMAL);return MEDIUM;}
    float widthFor(Act a,boolean exp,boolean peek){
        int screenW=getResources().getDisplayMetrics().widthPixels;boolean wide=pref("wide",false);
        if(exp)return expandedCapW(a);
        if(minimized&&!peek)return dp(prefI("minimized_style",0)==1?44:88);
        if(peek){
            Paint mp=measurePaint;mp.setTypeface(medium());
            mp.setTextSize(dp(15f*scalePref("text_size",100)));
            float tw=mp.measureText(a.title==null?"":a.title);
            mp.setTextSize(dp(13f*scalePref("text_size",100)));
            float sw2=pref("banner_second",true)?mp.measureText(a.sub==null?"":a.sub):0;
            float vw=(a.value!=null&&!a.value.isEmpty())?dp(64):0;
            float fit=dp(13+40+10)+Math.max(tw,sw2)+vw+dp(16);
            return Math.max(dp(216),Math.min(Math.min(screenW-dp(40),dp(344)),fit))*scalePref("banner_width",100);
        }
        if(a.kind==K_TIMER||a.kind==K_POWER){
            Paint mp=measurePaint;mp.setTextSize(dp(13.5f*scalePref("text_size",100)));
            mp.setTypeface(medium());
            String v=a.kind==K_TIMER?fmtChrono(chronoValueMs(a)):(a.value==null?"":a.value);
            float fit=dp(5+26+10)+mp.measureText(v)+dp(13);
            return Math.max(dp(a.kind==K_TIMER?104:92),Math.min(dp(168),fit))*scalePref("pill_width",100);
        }
        if(a.kind==K_NOTIF||a.kind==K_NAV){
            // Shrink-wrap: icon + measured title (+ value if present).
            // Fixed 152dp left "Wi-Fi on" with an empty right half.
            Paint mp=measurePaint;mp.setTextSize(dp(13.5f*scalePref("text_size",100)));
            mp.setTypeface(medium());
            float tw=mp.measureText(a.title==null?"":a.title);
            float vw=(a.value!=null&&!a.value.isEmpty())?mp.measureText(a.value)+dp(16):0;
            float fit=dp(5+26+10)+tw+vw+dp(13);
            return Math.max(dp(a.kind==K_NAV?140:104),Math.min(dp(232),fit))*scalePref("pill_width",100);
        }
        int base=a.kind==K_IDLE?220:a.kind==K_MEDIA?176:a.kind==K_TIMER?152:a.kind==K_POWER?132:152;
        int[] preset={-24,0,28,52,0};int pr=prefI("shape_preset",1);
        return dp((wide?base+24:base)+(pr>=0&&pr<preset.length?preset[pr]:0))*scalePref("pill_width",100);
    }
    float heightFor(Act a,boolean exp,boolean peek){
        if(exp)return expandedCapH(a);
        if(peek)return dp(66)*scalePref("banner_height",100);
        if(minimized)return dp(30);
        int[] presetH={-4,0,4,0,10};int pr=prefI("shape_preset",1);
        return dp(36+(pr>=0&&pr<presetH.length?presetH[pr]:0))*scalePref("pill_height",100);
    }
    void dismissCurrent(){Act a=current();if(a.kind==K_NOTIF){dismissedUntil.put(a.id.replace("notif:",""),System.currentTimeMillis()+600000);
            if(pref("swipe_clear_notif",false)&&NotifListener.inst!=null)try{NotifListener.inst.cancelNotification(a.id.replace("notif:",""));}catch(Exception ignored){}}
        if(a.kind==K_NOTIF||a.kind==K_POWER){queue.remove(cur);cur=Math.max(0,Math.min(cur,queue.size()-1));}expanded=false;render(true);}
    String plugLabel(){double w=battWatts();if(charging&&!Double.isNaN(w)&&Math.abs(w)>=15&&battPlugged!=BatteryManager.BATTERY_PLUGGED_WIRELESS)return "Fast charging";return battPlugged==BatteryManager.BATTERY_PLUGGED_AC?"AC charger":battPlugged==BatteryManager.BATTERY_PLUGGED_USB?"USB":battPlugged==BatteryManager.BATTERY_PLUGGED_WIRELESS?"Wireless":battPlugged==BatteryManager.BATTERY_PLUGGED_DOCK?"Dock":"Plugged in";}
    boolean reducedMotion(){try{return pref("reduced_motion",false)||Settings.Global.getFloat(getContentResolver(),Settings.Global.ANIMATOR_DURATION_SCALE,1f)==0f;}catch(Exception e){return pref("reduced_motion",false);}}
    String routeLabel(){
        try{AudioManager am=getSystemService(AudioManager.class);
            for(AudioDeviceInfo d:am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)){
                int t=d.getType();
                if(t==AudioDeviceInfo.TYPE_BLUETOOTH_A2DP||t==AudioDeviceInfo.TYPE_BLE_HEADSET||t==AudioDeviceInfo.TYPE_BLE_SPEAKER||t==AudioDeviceInfo.TYPE_BLUETOOTH_SCO){
                    CharSequence n=d.getProductName();
                    if(n!=null&&n.length()>0&&!"Bluetooth".equals(n.toString()))return n.toString();
                    return "Bluetooth audio";
                }
                if(t==AudioDeviceInfo.TYPE_WIRED_HEADPHONES||t==AudioDeviceInfo.TYPE_WIRED_HEADSET||t==AudioDeviceInfo.TYPE_USB_HEADSET)return "Wired headphones";
            }
        }catch(Exception ignored){}
        return null;
    }
    void updateTorch(){
        if(!pref("act_flashlight",true)){removeById("torch");return;}
        if(torchOn){Act a=new Act("torch",K_NOTIF,"Flashlight","Tap to open brightness");a.ongoing=true;a.accent=0xFFFBBF24;upsert(a,true,false);}
        else removeById("torch");}
    void updateRecording(){
        if(!pref("act_recording",true)){removeById("recording");return;}
        if(micOn||camOn){Act a=new Act("recording",K_NOTIF,micOn&&camOn?"Camera & mic in use":micOn?"Microphone in use":"Camera in use","Privacy indicator");a.ongoing=true;a.accent=0xFFF87171;upsert(a,false,false);}
        else removeById("recording");}
    String nextCalendarText(){
        if(checkSelfPermission(android.Manifest.permission.READ_CALENDAR)!=PackageManager.PERMISSION_GRANTED)return null;
        try{long now=System.currentTimeMillis();
            android.database.Cursor cur=getContentResolver().query(android.provider.CalendarContract.Instances.CONTENT_URI,
                new String[]{android.provider.CalendarContract.Instances.TITLE,android.provider.CalendarContract.Instances.BEGIN},
                android.provider.CalendarContract.Instances.BEGIN+">=? AND "+android.provider.CalendarContract.Instances.BEGIN+"<?",
                new String[]{String.valueOf(now),String.valueOf(now+86400000L)},
                android.provider.CalendarContract.Instances.BEGIN+" ASC");
            // Instances URI needs begin/end path segments; fallback query Events
            if(cur!=null)cur.close();
            android.net.Uri.Builder b=android.provider.CalendarContract.Instances.CONTENT_URI.buildUpon();
            android.content.ContentUris.appendId(b,now);android.content.ContentUris.appendId(b,now+86400000L);
            cur=getContentResolver().query(b.build(),new String[]{android.provider.CalendarContract.Instances.TITLE,android.provider.CalendarContract.Instances.BEGIN},
                null,null,android.provider.CalendarContract.Instances.BEGIN+" ASC");
            if(cur!=null){String out=null;if(cur.moveToFirst()){String t=cur.getString(0);long bg=cur.getLong(1);
                long mins=Math.max(0,(bg-now)/60000);out=(t==null?"Event":t)+" in "+(mins>=60?(mins/60)+"h "+(mins%60)+"m":mins+"m");}
                cur.close();return out;}
        }catch(Exception ignored){}
        return null;}
    void glimpse(String id,String title,String sub,int accent,String prefKey){
        if(!pref(prefKey,true)||quietNow())return;
        String indiv="glimpse_"+id; if(prefs!=null&&prefs.contains(indiv)&&!pref(indiv,true))return;
        // ONE glimpse at a time: a new glimpse replaces any older one.
        // v0.55 queued Wi-Fi + Silent forever (single peekEnd runnable was
        // overwritten by the next peek, so the first glimpse never expired
        // and the island showed with nothing playing).
        for(int i=queue.size()-1;i>=0;i--)if(queue.get(i).glimpse){queue.remove(i);if(cur>i)cur--;}
        Act a=new Act("glimpse:"+id,K_NOTIF,title,sub);a.glimpse=true;a.ongoing=false;a.accent=accent;
        a.glyph=id.equals("dnd")?(title.startsWith("Silent")?"silent":title.startsWith("Vibrate")?"vibrate":"ring"):id;
        a.expiresAt=System.currentTimeMillis()+Math.max(2500,prefI("peek_secs",4)*1000L);
        upsert(a,true,false);scheduleExpiry(a);
    }
    // Per-activity expiry (glimpses, unplugged/low-battery power): each
    // transient activity carries its own deadline and removes itself,
    // even if another peek overwrote peekEnd or the user cycled away.
    // While expanded it waits, then expires shortly after collapse.
    void scheduleExpiry(final Act a){
        if(a.expiresAt<=0)return;
        long delay=Math.max(50,a.expiresAt-System.currentTimeMillis());
        h.postDelayed(()->{
            Act cur2=find(a.id);
            if(cur2==null||cur2.expiresAt!=a.expiresAt)return;
            if(expanded&&current()==cur2){cur2.expiresAt=System.currentTimeMillis()+1500;scheduleExpiry(cur2);return;}
            if(peeking&&a.id.equals(peekId)){peeking=false;peekId=null;}
            removeById(a.id);
        },delay);
    }
    void peekPower(String title,String sub){
        if(!pref("charging",true)||quietNow())return;
        if(charging)sub=plugLabel();
        Act a=new Act("power",K_POWER,title,sub);a.value=battery>=0?battery+"%":"";a.accent=charging?0xFF34D399:(battery>=0&&battery<=15?0xFFF87171:0xFFFBBF24);
        a.prog=battery>=0?battery:-1;a.progMax=100;a.glyph="power";
        if(!charging)a.expiresAt=System.currentTimeMillis()+Math.max(2500,prefI("peek_secs",4)*1000L);
        upsert(a,true,false);scheduleExpiry(a);
    }
    Bitmap appIcon(String pkg){try{Drawable d=getPackageManager().getApplicationIcon(pkg);return drawableBitmap(d,64);}catch(Exception e){return null;}}
    static Bitmap drawableBitmap(Drawable d,int size){
        if(d==null)return null;Bitmap b=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(b);d.setBounds(0,0,size,size);d.draw(c);return b;
    }
    static Bitmap blurred(Bitmap src){
        if(src==null)return null;
        Bitmap tiny=Bitmap.createScaledBitmap(src,18,18,true);
        Bitmap up=Bitmap.createScaledBitmap(tiny,128,128,true);tiny.recycle();
        // second pass softens blockiness (frozen-blur look without RenderEffect cost)
        Bitmap tiny2=Bitmap.createScaledBitmap(up,36,36,true);
        Bitmap out=Bitmap.createScaledBitmap(tiny2,128,128,true);tiny2.recycle();up.recycle();return out;
    }
    static long parseClockText(String s){ // "00:00:11" / "09:41" -> ms, -1 if none
        if(s==null)return -1;java.util.regex.Matcher m=java.util.regex.Pattern.compile("(\\d{1,3}):(\\d{2})(?::(\\d{2}))?").matcher(s);
        if(!m.find())return -1;long a=Long.parseLong(m.group(1)),b=Long.parseLong(m.group(2));
        return m.group(3)!=null?((a*60+b)*60+Long.parseLong(m.group(3)))*1000:(a*60+b)*1000;}
    static long parseDurationText(String s){ // "10 m", "1 h 5 m", "45 s" -> ms
        if(s==null)return 0;long total=0;java.util.regex.Matcher m=java.util.regex.Pattern.compile("(\\d+)\\s*(h|m|s)\\b").matcher(s);
        while(m.find()){long v=Long.parseLong(m.group(1));total+=v*("h".equals(m.group(2))?3600000:"m".equals(m.group(2))?60000:1000);}
        return total;}
    static String fmtChrono(long ms){if(ms<0)ms=0;long s=(ms+999)/1000; // ceil: timer shows 0:01 until done
        if(s>=3600)return (s/3600)+":"+String.format("%02d:%02d",(s%3600)/60,s%60);
        return (s/60)+":"+String.format("%02d",s%60);}
    long chronoValueMs(Act a){long now=System.currentTimeMillis();
        if(!a.chronoRunning)return a.chronoFrozen;
        return a.chronoDown?Math.max(0,a.chronoEnd-now):Math.max(0,now-a.chronoStart);}
    final Runnable chronoTick=new Runnable(){public void run(){
        boolean any=false;for(Act a:queue)if(a.kind==K_TIMER&&a.chronoRunning)any=true;
        boolean powerExp=expanded&&current().kind==K_POWER;
        if(!any&&!powerExp)return;
        if(powerExp){Intent sticky=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if(sticky!=null)updateBatteryExtras(sticky);}
        if(!locked&&view!=null){
            Act ca=current();
            if(ca.kind==K_TIMER&&!expanded&&!spring&&Math.abs(widthFor(ca,false,peeking)-wCur)>dp(2))render(true); // width class changed
            else view.invalidate(); // 1s tick, invalidate only, no layout/render churn
        }
        h.postDelayed(this,1000);}};
    void ensureChronoTick(){h.removeCallbacks(chronoTick);h.postDelayed(chronoTick,1000);}
    void showNotif(String key,String pkg,String title,String text,boolean ongoing,PendingIntent open,Bitmap icon,String category,int prog,int progMax,String subText,
            String channel,String chronoTag,long when,long postTime,boolean showChrono,boolean countDown,String secondary,
            String[] actLabels,PendingIntent[] actIntents,String[] replyChoices,PendingIntent replyIntent,String replyKey,String fullText,boolean silent){
        try{java.util.Set<String> seen0=new java.util.HashSet<>(prefs.getStringSet("seen_apps",new java.util.HashSet<>()));
            if(seen0.add(pkg))prefs.edit().putStringSet("seen_apps",seen0).apply();}catch(Exception ignored){}
        if(!pref("notifications",true)||quietNow())return;
        Long du=dismissedUntil.get(key);if(du!=null&&System.currentTimeMillis()<du)return;
        if("call".equals(category)&&!pref("act_call",true))return;
        if("navigation".equals(category)&&!pref("act_nav",true))return;
        boolean isTimerCat="alarm".equals(category)||"countdown".equals(category)||(channel!=null&&(channel.contains("timer")||channel.contains("stopwatch")))||(chronoTag!=null&&(chronoTag.contains("timer")||chronoTag.contains("stopwatch")))||showChrono;
        if(isTimerCat&&!pref("act_timer",true))return;
        if(progMax>0&&prog>=0&&!pref("act_downloads",true)&&!"navigation".equals(category))return;
        String lowAll=((title==null?"":title)+" "+(text==null?"":text)+" "+pkg).toLowerCase();
        boolean delivery=lowAll.contains("zomato")||lowAll.contains("swiggy")||lowAll.contains("uber")||lowAll.contains("delivered")||lowAll.contains("out for delivery")||lowAll.contains("order arriving")||lowAll.contains("ride arriving")||lowAll.contains("driver arriving");
        if(delivery&&!pref("act_delivery",true))return;
        if("event".equals(category)&&!pref("act_calendar",false))return;
        if(pref("block_"+pkg,false))return;
        if(silent&&!pref("silent_notifs",false)&&!"navigation".equals(category)&&!isTimerCat)return;
        try{java.util.Set<String> seen=new java.util.HashSet<>(prefs.getStringSet("seen_apps",new java.util.HashSet<>()));
            if(seen.add(pkg))prefs.edit().putStringSet("seen_apps",seen).apply();}catch(Exception ignored){}
        if(pkg==null||pkg.equals(getPackageName())||pkg.equals("android")||pkg.equals("com.android.systemui"))return;
        if(title!=null&&title.contains("displaying over other apps"))return;
        boolean nav=pref("act_nav",true)&&("navigation".equals(category)||(ongoing&&("com.google.android.apps.maps".equals(pkg)
            ||"com.sygic.aura".equals(pkg)||"app.organicmaps".equals(pkg)||"net.osmand.plus".equals(pkg))));
        String sub=text;if((sub==null||sub.isEmpty())&&subText!=null&&!subText.isEmpty())sub=subText;
        if(sub==null||sub.equals(pkg)){try{sub=getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg,0)).toString();}catch(Exception e){sub="";}}
        // Some downloaders (e.g. IDM) use custom RemoteViews with no
        // EXTRA_PROGRESS; the % is only in title/text. Parse it so the
        // compact pill can show real progress instead of a blank big pill.
        if(!nav&&progMax<=0){
            java.util.regex.Matcher m=java.util.regex.Pattern.compile("(\\d{1,3})\\s*%").matcher((title==null?"":title)+" "+(sub==null?"":sub));
            if(m.find()){int pc=Integer.parseInt(m.group(1));if(pc>=0&&pc<=100){prog=pc;progMax=100;}}
        }
        boolean progress=!nav&&progMax>0&&prog>=0;
        // Dedupe companion notifications from same app (download + its
        // service notice): keep the one carrying progress, drop the other.
        for(int i=queue.size()-1;i>=0;i--){Act q=queue.get(i);
            if(q.kind==K_NOTIF&&pkg.equals(q.pkg)&&!q.id.equals("notif:"+key)){
                // only companion SERVICE notices are dropped; a real message from the same app
                // (Telegram message during a Telegram download) must still show
                if(progress&&q.progMax<=0&&q.ongoing){queue.remove(i);if(cur>i)cur--;}
                else if(!progress&&ongoing&&q.progMax>0)return;
            }}
        Act existing=find("notif:"+key);
        String actSig=actLabels==null?"":java.util.Arrays.toString(actLabels);
        String oldActSig=existing==null||existing.actLabels==null?"":java.util.Arrays.toString(existing.actLabels);
        if(existing!=null&&java.util.Objects.equals(existing.title,title)&&java.util.Objects.equals(existing.sub,sub)&&existing.ongoing==ongoing&&existing.prog==prog&&existing.progMax==progMax&&actSig.equals(oldActSig))return; // diff guard: identical updates render nothing
        // Samsung Clock: category is null; channel/chronometer-tag identify
        // timer (count down) vs stopwatch (count up). Standard chronometer
        // notifications (showChronometer) count from/to `when`.
        boolean stopwatch=(channel!=null&&channel.contains("stopwatch"))||(chronoTag!=null&&chronoTag.contains("stopwatch"));
        boolean timer=!nav&&("alarm".equals(category)||"countdown".equals(category)||stopwatch
            ||(channel!=null&&channel.contains("timer"))||(chronoTag!=null&&chronoTag.contains("timer"))
            ||showChrono);
        Act a=new Act("notif:"+key,nav?K_NAV:timer?K_TIMER:K_NOTIF,title,sub);a.pkg=pkg;a.open=open;
        a.ongoing=ongoing||(progress&&prog<progMax);a.prog=prog;a.progMax=progMax;
        a.actLabels=actLabels;a.actIntents=actIntents;a.replyChoices=replyChoices;a.replyIntent=replyIntent;a.replyKey=replyKey;a.fullText=fullText;
        if(progress&&!timer)a.value=Math.round(100f*prog/progMax)+"%";
        if("call".equals(category)){a.accent=0xFF34D399;a.call=true;a.ongoing=true;}
        if(nav)a.accent=0xFF3B82F6;
        if(timer){
            a.accent=0xFFFBBF24;a.ongoing=true;
            boolean paused=false,hasPause=false;
            if(actLabels!=null)for(String l:actLabels){String s=l.toLowerCase();
                if(s.contains("pause"))hasPause=true;
                if(s.contains("resume")||s.equals("start")||s.startsWith("start "))paused=true;}   // not "Restart"
            a.chronoDown=!stopwatch&&(countDown||!showChrono);
            a.chronoRunning=!paused;
            long now=System.currentTimeMillis();
            if(showChrono&&when>0){
                // AOSP chronometer: when = base (up) or end (down)
                if(a.chronoDown)a.chronoEnd=when;else a.chronoStart=when;
            }else if(stopwatch){
                long elapsed=parseClockText(text);
                // Samsung reposts every second with stale EXTRA_TEXT but
                // `when` stays at start+elapsed-at-first-post; anchor on
                // when, and never move an existing running anchor.
                if(existing!=null&&existing.kind==K_TIMER&&existing.chronoRunning&&existing.chronoStart>0&&!paused)
                    a.chronoStart=existing.chronoStart;
                else if(elapsed>=0&&(when>0||postTime>0))a.chronoStart=(when>0?when:postTime)-elapsed;
                else if(existing!=null&&existing.kind==K_TIMER)a.chronoStart=existing.chronoStart;
                else a.chronoStart=now;
                if(paused)a.chronoFrozen=elapsed>=0?elapsed:(existing!=null?chronoValueMs(existing):0);
                if(secondary!=null&&!secondary.isEmpty())a.sub=secondary;
            }else{
                // Samsung timer: secondary "10 m / 9:24 AM", when = start.
                long total=parseDurationText(secondary);
                if(total>0)a.chronoTotal=total;
                else if(existing!=null)a.chronoTotal=existing.chronoTotal;
                if(paused){
                    a.chronoFrozen=existing!=null&&existing.kind==K_TIMER?chronoValueMs(existing)
                        :(a.chronoTotal>0?Math.max(0,when+a.chronoTotal-now):0);
                }else if(existing!=null&&existing.kind==K_TIMER&&!existing.chronoRunning&&existing.chronoFrozen>0){
                    a.chronoEnd=now+existing.chronoFrozen; // resumed from pause
                }else if(existing!=null&&existing.kind==K_TIMER&&existing.chronoRunning&&existing.chronoEnd>now)
                    a.chronoEnd=existing.chronoEnd; // reposts must not move the end
                else if(when>0&&a.chronoTotal>0)a.chronoEnd=when+a.chronoTotal;
                else if(existing!=null&&existing.kind==K_TIMER)a.chronoEnd=existing.chronoEnd;
                else a.chronoEnd=now;
                if(secondary!=null&&secondary.contains("/"))
                    a.sub="Ends "+secondary.substring(secondary.indexOf('/')+1).trim()
                        +(a.chronoTotal>0?" · "+fmtChrono(a.chronoTotal)+" timer":"");
            }
            a.value=fmtChrono(chronoValueMs(a));
            if(a.chronoTotal>0){a.progMax=1000;
                a.prog=(int)Math.max(0,Math.min(1000,1000*(a.chronoTotal-chronoValueMs(a))/a.chronoTotal));}
            ensureChronoTick();
        }
        a.icon=icon!=null?icon:appIcon(pkg);
        // Navigation: peek once, then live as priority second bubble beside media
        // (or primary when nothing else). Never auto-removed while ongoing.
        // Peek ONLY on first appearance. Previously every download update
        // re-peeked and reset the 3.6s timer, so the big pill never shrank.
        // Timer/stopwatch peek once and take focus unless nav is pinned.
        boolean busy=(navAct()!=null||(find("media")!=null&&mediaPlaying))&&!nav&&!timer&&!a.call;
        upsert(a,existing==null&&!busy&&(!a.ongoing||progress||timer||(nav&&find("media")==null)),existing==null&&(nav||timer||a.call)); // focus only on first appearance: 1s Clock reposts must not steal cycle focus
    }
    void removeNotif(String key){removeById("notif:"+key);}

    // ---------- foreground app (hide media in its own app) ----------
    // iOS behaviour: a Live Activity minimises/hides while its own app is
    // foreground (YouTube open = no media pill over YouTube), and returns
    // when the app is backgrounded. UsageStats ACTIVITY_RESUMED events are
    // the prototype route (Usage access grant); the ROM priv-app will use
    // the privileged activity-task listener instead. Polled at 1s only
    // while a media session exists, diff-guarded so it costs no renders.
    String queryForegroundPkg(){
        try{
            UsageStatsManager u=getSystemService(UsageStatsManager.class);
            long now=System.currentTimeMillis();
            long begin=lastFgQuery>0?Math.max(lastFgQuery-2000,now-120000):now-600000;
            UsageEvents ev=u.queryEvents(begin,now);
            UsageEvents.Event e=new UsageEvents.Event();String latest=null;long latestT=0;
            while(ev.hasNextEvent()){ev.getNextEvent(e);
                if(e.getEventType()==UsageEvents.Event.ACTIVITY_RESUMED&&e.getTimeStamp()>=latestT){
                    latestT=e.getTimeStamp();latest=e.getPackageName();}}
            lastFgQuery=now;
            if(latest!=null)foregroundPkg=latest;
        }catch(Exception ignored){}
        return foregroundPkg;
    }
    boolean mediaIsForeground(){return mediaCtl!=null&&mediaCtl.getPackageName().equals(queryForegroundPkg());}
    void scheduleForegroundPoll(){
        if(fgPollScheduled)return;fgPollScheduled=true;
        h.postDelayed(()->{fgPollScheduled=false;checkForegroundMedia();},1000);
    }
    void checkForegroundMedia(){
        if(mediaCtl==null)return;
        boolean fg=mediaIsForeground();Act m=find("media");
        if(fg&&m!=null){expanded=false;peeking=false;lastMediaSig="";removeById("media");}
        else if(!fg&&m==null&&pref("media",true))schedulePoll(50);
        if(mediaPlaying)scheduleForegroundPoll();   // A6: only while something is PLAYING
    }

    // ---------- media ----------
    void schedulePoll(long d){if(pollScheduled)return;pollScheduled=true;h.postDelayed(()->{pollScheduled=false;pollMedia();},d);}
    void pollMedia(){
        try{
            if(pref("media",true)){
                MediaSessionManager m=getSystemService(MediaSessionManager.class);
                java.util.List<MediaController> cs=m.getActiveSessions(new ComponentName(this,NotifListener.class));
                MediaController chosen=null;
                for(MediaController c:cs){PlaybackState ps=c.getPlaybackState();if(ps!=null&&ps.getState()==PlaybackState.STATE_PLAYING){chosen=c;break;}if(chosen==null&&ps!=null)chosen=c;}
                if(chosen!=null){
                    if(mediaCtl!=chosen){if(mediaCtl!=null)try{mediaCtl.unregisterCallback(mediaCb);}catch(Exception ignored){}
                        chosen.registerCallback(mediaCb);}
                    mediaCtl=chosen;PlaybackState ps=chosen.getPlaybackState();
                    mediaPlaying=ps!=null&&ps.getState()==PlaybackState.STATE_PLAYING;
                    if(!mediaPlaying&&!pref("keep_paused",true)&&find("media")!=null){removeById("media");schedulePoll(5000);return;}
                    if(mediaIsForeground()){
                        // Own app foreground: no pill/bubble for this media.
                        // Other activities (Maps/download) stay visible.
                        if(find("media")!=null){expanded=false;peeking=false;lastMediaSig="";removeById("media");}
                        scheduleForegroundPoll();schedulePoll(5000);return;
                    }
                    scheduleForegroundPoll();
                    MediaMetadata md=chosen.getMetadata();
                    String title=md!=null?md.getString(MediaMetadata.METADATA_KEY_TITLE):null;
                    String artist=md!=null?md.getString(MediaMetadata.METADATA_KEY_ARTIST):null;
                    if(title==null)title=chosen.getPackageName();
                    String key=chosen.getPackageName()+"|"+title;boolean changed=!key.equals(mediaKey);mediaKey=key;
                    Act a=new Act("media",K_MEDIA,title,artist!=null?artist:chosen.getPackageName());
                    a.pkg=chosen.getPackageName();a.ongoing=true;
                    if(!a.pkg.equals(mediaIconPkg)){mediaIcon=appIcon(a.pkg);mediaIconPkg=a.pkg;}
                    a.icon=mediaIcon;
                    a.pos=ps!=null?ps.getPosition():0;a.dur=md!=null?md.getLong(MediaMetadata.METADATA_KEY_DURATION):0;
                    if(ps!=null){a.posAt=ps.getLastPositionUpdateTime();a.speed=ps.getPlaybackSpeed()==0f?1f:ps.getPlaybackSpeed();}
                    a.value=fmtTime(a.pos);
                    if(changed){Bitmap oa=mediaArt,ob=mediaBlur;mediaArt=artBitmap(md);mediaBlur=blurred(mediaArt);   // no recycle(): the hardware display list may still hold the old art ("trying to use a recycled bitmap" crash); 256px, GC frees it
                        mediaAccent=pref("adaptive",true)?accentFromArt(mediaArt):0xFF6EA8FF;}
                    a.art=mediaArt;a.blurArt=mediaBlur;a.accent=mediaAccent;
                    Act old=find("media");
                    boolean mediaVisible=old!=null&&current()==old;
                    // Diff guard: when Maps is pinned, media position/time is
                    // not visible, so it must not trigger renders at all.
                    String sig=key+"|"+artist+"|"+mediaPlaying+"|"+(mediaVisible?a.pos/1000:-1)+"|"+a.dur;
                    if(old!=null&&sig.equals(lastMediaSig)){/* unchanged: no queue churn, no render */}
                    else{lastMediaSig=sig;
                    if(old==null)upsert(a,false,mediaPlaying&&!peeking&&!expanded&&navAct()==null&&timerAct()==null);
                    else{queue.set(queue.indexOf(old),a);enforcePriority();render(false);}}
                    if(changed&&!lastTrackKey.isEmpty())restoreFromMinimize();
                    if(changed&&pref("open_on_song",false)&&mediaPlaying&&!lastTrackKey.isEmpty()){expanded=true;h.postDelayed(()->render(true),350);}
                    lastTrackKey=key;
                    if(changed)setAdaptiveColors(pref("adaptive",true)?darken(mediaAccent):0xFF050607,mediaAccent);
                }else if(find("media")!=null){lastMediaSig="";mediaCtl=null;mediaPlaying=false;mediaKey="";mediaArt=null;mediaBlur=null;removeById("media");setAdaptiveColors(0xFF050607,0xFF6EA8FF);}
            }
        }catch(Exception ignored){}
        if(mediaCtl!=null)schedulePoll(mediaPlaying?5000:30000);   // A6: session-change listener covers the rest
    }
    final MediaController.Callback mediaCb=new MediaController.Callback(){
        public void onPlaybackStateChanged(PlaybackState st){schedulePoll(300);}
        public void onMetadataChanged(MediaMetadata md){schedulePoll(300);}
    };
    Bitmap artBitmap(MediaMetadata md){
        if(md==null)return null;Bitmap art=md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
        if(art==null)art=md.getBitmap(MediaMetadata.METADATA_KEY_ART);
        if(art==null)art=md.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON);
        if(art==null)return null;
        int s=Math.min(art.getWidth(),art.getHeight());
        Bitmap sq=Bitmap.createBitmap(art,(art.getWidth()-s)/2,(art.getHeight()-s)/2,s,s);
        return Bitmap.createScaledBitmap(sq,256,256,true);
    }
    // A5: position between polls = anchor + elapsed * speed (smooth seek wave / time, no extra polling)
    long livePos(Act a){
        if(a==null)return 0;
        if(a.kind!=K_MEDIA||!mediaPlaying||a.posAt<=0)return a.pos;
        long p=a.pos+(long)((SystemClock.elapsedRealtime()-a.posAt)*a.speed);
        return a.dur>0?Math.max(0,Math.min(a.dur,p)):Math.max(0,p);
    }
    static String fmtTime(long ms){if(ms<0)ms=0;long s=ms/1000;return (s/60)+":"+String.format("%02d",s%60);}
    static int accentFromArt(Bitmap art){
        if(art==null)return 0xFF6EA8FF;
        Bitmap small=Bitmap.createScaledBitmap(art,48,48,true);
        java.util.HashMap<Integer,int[]> buckets=new java.util.HashMap<>();
        for(int y=0;y<48;y++)for(int x=0;x<48;x++){int p=small.getPixel(x,y);if(Color.alpha(p)<128)continue;
            int key=((Color.red(p)>>4)<<8)|((Color.green(p)>>4)<<4)|(Color.blue(p)>>4);
            int[] b=buckets.get(key);if(b==null){b=new int[4];buckets.put(key,b);}b[0]++;b[1]+=Color.red(p);b[2]+=Color.green(p);b[3]+=Color.blue(p);}
        int best=0xFF6EA8FF;double bs=-1;float[] hsv=new float[3];
        for(int[] b:buckets.values()){int r=b[1]/b[0],g=b[2]/b[0],bl=b[3]/b[0];Color.RGBToHSV(r,g,bl,hsv);
            if(hsv[2]<0.15f)continue;double score=b[0]*(0.25+hsv[1])*(0.4+hsv[2]);
            if(score>bs){bs=score;best=Color.rgb(r,g,bl);}}
        small.recycle();return brighten(best);
    }
    static int brighten(int c){float[] hsv=new float[3];Color.RGBToHSV(Color.red(c),Color.green(c),Color.blue(c),hsv);
        hsv[1]=Math.max(hsv[1],0.5f);hsv[2]=Math.max(hsv[2],0.88f);return Color.HSVToColor(hsv);}
    static int darken(int c){float[] hsv=new float[3];Color.RGBToHSV(Color.red(c),Color.green(c),Color.blue(c),hsv);
        hsv[2]=Math.min(hsv[2],0.34f);return blend(Color.HSVToColor(hsv),0xFF050607,0.55f);}
    static int blend(int a,int b,float t){return Color.rgb((int)(Color.red(a)+(Color.red(b)-Color.red(a))*t),
        (int)(Color.green(a)+(Color.green(b)-Color.green(a))*t),(int)(Color.blue(a)+(Color.blue(b)-Color.blue(a))*t));}
    static int alpha(int c,int a){return Color.argb(a,Color.red(c),Color.green(c),Color.blue(c));}
    void setAdaptiveColors(int bg,int accent){
        bgTarget=bg;accentTarget=accent;if(colorAnim)return;colorAnim=true;
        final long start=System.currentTimeMillis();final int bf=bgCur,af=accentCur;
        Runnable step=new Runnable(){public void run(){
            float t=Math.min(1f,(System.currentTimeMillis()-start)/520f);float e=1f-(1f-t)*(1f-t)*(1f-t);
            bgCur=blend(bf,bgTarget,e);accentCur=blend(af,accentTarget,e);view.invalidate();
            // Frame-aligned, not a 16ms timer racing the morph frames.
            if(t<1f)view.postOnAnimation(this);else colorAnim=false;}};
        view.postOnAnimation(step);
    }

    // ---------- v0.64 smart placement / minimize / hide ----------
    final Runnable autoMinimize=()->{
        if(expanded||peeking||minimized||hiddenUntilEvent||!hasActivity())return;
        Act a=current();
        if(a.call||a.kind==K_NAV||"recording".equals(a.id))return; // never shrink call/nav/privacy
        // Smart: on the home screen the pill blocks nothing, stay full;
        // re-check later in case the user opens an app.
        String fg=fgCached();
        if(prefI("placement_mode",0)==0&&fg!=null&&fg.contains("launcher")){
            h.postDelayed(()->armAutoMinimize(),5000);return;}
        if(prefI("minimized_style",0)==2)hideUntilEvent();else minimizeNow();
    };
    void armAutoMinimize(){
        h.removeCallbacks(autoMinimize);
        int secs=prefI("auto_minimize_secs",6);
        if(secs<=0||expanded||peeking||minimized||hiddenUntilEvent||!hasActivity())return;
        // HyperOS "less in landscape": video/game landscape shrinks sooner.
        if(prefI("placement_mode",0)==0&&!portrait())secs=Math.min(secs,3);
        Act a=current();if(a.call||a.kind==K_NAV||"recording".equals(a.id))return;
        h.postDelayed(autoMinimize,secs*1000L);
    }
    void minimizeNow(){
        if(expanded||peeking||!hasActivity())return;
        minimized=true;h.removeCallbacks(autoMinimize);render(true);
    }
    void hideUntilEvent(){
        hiddenUntilEvent=true;minimized=false;expanded=false;peeking=false;
        h.removeCallbacks(autoMinimize);render(true);
    }
    void restoreFromMinimize(){
        if(minimized||hiddenUntilEvent){minimized=false;hiddenUntilEvent=false;}
    }
    int tuckPx(){return tuckCur<0?tuckTargetPx():Math.round(tuckCur);}
    int tuckTargetPx(){
        // Smart tuck: compact/minimized pill overlaps the status-bar strip
        // (centre is empty on this tablet) instead of covering app content
        // below it. Expanded card stays below the status bar. The lower
        // half of the pill still receives touches; the ROM/SystemUI build
        // can live fully inside the status bar.
        if(prefI("placement_mode",0)!=0||expanded||peeking)return 0;
        return dp(minimized?16:11);
    }
    // ---------- geometry / spring ----------
    // A2: no scrim window any more. The island window has FLAG_WATCH_OUTSIDE_TOUCH and
    // collapses on ACTION_OUTSIDE (IslandView.onTouchEvent). The old scrim needed the island
    // window to be removed and re-added on every expand = blink + lost animation frames.
    void updateScrim(){
        if(scrim!=null&&scrimShown){try{wm.removeView(scrim);}catch(Exception ignored){}scrimShown=false;}
    }
    // A6: foreground package at most every 1.5 s (render() used to run a UsageStats query per render)
    String fgCached(){return System.currentTimeMillis()-lastFgQuery<1500?foregroundPkg:queryForegroundPkg();}
    long lastRecover=0;
    void recoverFromError(){
        long now=System.currentTimeMillis();if(now-lastRecover<2000)return;lastRecover=now;   // no recovery loop
        expanded=false;peeking=false;spring=false;
        if(view!=null){view.slideOffset=0f;view.slideAnimating=false;view.setAlpha(1f);}
        h.post(()->render(false));
    }
    void render(boolean animate){
        try{renderInner(animate);}catch(RuntimeException ex){android.util.Log.e("Island","render",ex);recoverFromError();}
    }
    void renderInner(boolean animate){
        if(view==null)return;
        if(nativeDragging)return;   // A3: island stays hidden while the One UI drag runs
        // Source toggles remove live activities, not only gate new ones
        for(int i=queue.size()-1;i>=0;i--){Act q=queue.get(i);boolean kill=false;
            if(q.expiresAt>0&&q.expiresAt<System.currentTimeMillis()&&!expanded)kill=true;
            if(q.kind==K_MEDIA&&!pref("media",true))kill=true;
            if(q.kind==K_POWER&&!pref("charging",true))kill=true;
            if(q.kind==K_TIMER&&!pref("act_timer",true))kill=true;
            if(q.kind==K_NAV&&!pref("act_nav",true))kill=true;
            if(q.kind==K_NOTIF&&!pref("notifications",true)&&!q.glimpse)kill=true;
            if(q.pkg!=null&&pref("block_"+q.pkg,false))kill=true;
            if(kill){queue.remove(i);if(cur>i)cur--;}}
        if(prefI("accent_choice",0)>0)accentCur=themeAccent();
        if(!animate&&hasActivity()){
            Act ca=current();Act nx=queue.size()>1?queue.get((cur+1)%queue.size()):null;
            String sig=ca.id+"|"+ca.title+"|"+ca.sub+"|"+ca.value+"|"+ca.prog+"/"+ca.progMax+"|"+expanded+"|"+peeking+"|"+charging+"|"+battery+"/"+chargeTarget+"|"+mediaPlaying+"|"+queue.size()+"|"+(nx==null?"":nx.id)+"|"+locked+"|"+minimized+"|"+hiddenUntilEvent+"|"+prefI("placement_mode",0)+"|"+pref("wide",false)+"|"+(expanded&&ca.kind==K_MEDIA?ca.pos/1000:-1)+"|"+(expanded&&ca.kind==K_POWER?(int)(battWatts()*10):0);
            if(sig.equals(lastRenderSig))return;
            lastRenderSig=sig;
        }else lastRenderSig="";
        boolean fsHide=false;
        if(pref("hide_fullscreen",true)){try{String fg=fgCached();
            if(fg!=null&&!fg.equals(getPackageName())){int cat=getPackageManager().getApplicationInfo(fg,0).category;
                fsHide=cat==android.content.pm.ApplicationInfo.CATEGORY_GAME||cat==android.content.pm.ApplicationInfo.CATEGORY_VIDEO;}}catch(Exception ignored){}}
        int showWhen=prefI("show_when",0);
        boolean whenHide=(showWhen==0&&locked);
        boolean homeHide=false,ownHide=false;
        if(pref("home_only",false)||pref("hide_own_app",false)){String fg2=fgCached();
            if(pref("home_only",false)&&fg2!=null&&!fg2.contains("launcher"))homeHide=true;
            if(pref("hide_own_app",false)&&getPackageName().equals(fg2))ownHide=true;}
        boolean landHide=hiddenUntilEvent||whenHide||homeHide||ownHide||fsHide||pref("hide_landscape",false)&&getResources().getDisplayMetrics().widthPixels>getResources().getDisplayMetrics().heightPixels;
        if(landHide){expanded=false;view.setVisibility(View.GONE);
            if(lp!=null&&(lp.width!=1||lp.height!=1)){lp.width=1;lp.height=1;lp.x=winX();lp.y=statusBarPx;
                if(view.isAttachedToWindow())try{wm.updateViewLayout(view,lp);}catch(Exception ignored){}}
            updateScrim();return;}
        if(!hasActivity()&&!pref("idle_pill",false)){expanded=false;peeking=false;view.setVisibility(View.GONE);
            // Shrink the overlay window itself: a GONE view inside a large
            // retained window would still intercept touches invisibly.
            if(lp!=null&&(lp.width!=1||lp.height!=1)){lp.width=1;lp.height=1;lp.x=winX();lp.y=statusBarPx;
                if(view.isAttachedToWindow())try{wm.updateViewLayout(view,lp);}catch(Exception ignored){}}
            updateScrim();return;}
        view.setVisibility(View.VISIBLE);
        try{Act ca=current();view.setContentDescription(ca.title+" "+(ca.sub==null?"":ca.sub)+" "+(ca.value==null?"":ca.value));}catch(Exception ignored){}
        Act a=current();
        wTarget=widthFor(a,expanded,peeking);hTarget=heightFor(a,expanded,peeking);
        rTarget=(expanded?dp(prefI("card_corner",28)):peeking?dp(33):dp(prefI("corner",19)));
        // Never snap geometry while a morph/slide is running, even for
        // render(false) content updates (media position, watts, timer):
        // retarget the running animation from the current size instead.
        if(animate||spring)startSpring();
        else if(view.slideAnimating||view.slideOffset!=0f){/* slide owns wCur/hCur */}
        else{wCur=wTarget;hCur=hTarget;rCur=rTarget;applyGeometry();}
        updateScrim();
        view.invalidate();
        if(expanded){if(!collapseArmed){collapseArmed=true;int ac=prefI("autocollapse_secs",7);if(ac>0)h.postDelayed(autoCollapse,ac*1000L);}ensureChronoTick();}
        else{collapseArmed=false;h.removeCallbacks(autoCollapse);}
        armAutoMinimize();
    }
    float measureTitle(Act a){Paint p=measurePaint;p.setTextSize(dp(14));p.setTypeface(medium());
        String s=a.kind==K_IDLE?clockText():a.title;return p.measureText(s==null?"":s);}
    void startSpring(){
        if(reducedMotion()){spring=false;animT=1f;tuckCur=tuckTargetPx();wCur=wTarget;hCur=hTarget;rCur=rTarget;applyGeometry();view.invalidate();return;}
        // Already animating to this exact target: do not restart (a
        // restart re-captures 'from' and stretches the morph = stutter).
        if(spring&&Math.abs(animToW-wTarget)<0.5f&&Math.abs(animToH-hTarget)<0.5f&&Math.abs(animToR-rTarget)<0.5f)return;
        if(Math.abs(wTarget-wCur)<0.5f&&Math.abs(hTarget-hCur)<0.5f&&Math.abs(rTarget-rCur)<0.5f){
            spring=false;wCur=wTarget;hCur=hTarget;rCur=rTarget;applyGeometry();view.invalidate();return;}
        animFromW=wCur;animFromH=hCur;animFromR=rCur;
        animToW=wTarget;animToH=hTarget;animToR=rTarget;
        animGrowing=(animToH-animFromH)+(animToW-animFromW)>0;
        if(tuckCur<0)tuckCur=tuckTargetPx();
        animFromTuck=tuckCur;animToTuck=tuckTargetPx();animT=0f;
        float dist=Math.max(Math.abs(animToW-animFromW),Math.abs(animToH-animFromH));
        // ColorOS timing: expand 360ms, collapse 300ms (was 400/340).
        long base=animGrowing?360:300;
        // Small retargets (timer width class, title change) stay short.
        if(dist<dp(40))base=180;
        springDurMs=Math.max(120,Math.round(base/Math.max(0.4f,scalePref("anim_speed",100))));
        springStartMs=android.os.SystemClock.uptimeMillis();
        boolean wasSpring=spring;spring=true;
        applyGeometry();view.invalidate();
        if(!wasSpring)view.postOnAnimation(springStep);
    }
    // One eased progress for every axis: no axis can run ahead, lag, or
    // overshoot on its own. Smootherstep: zero velocity at both ends, no
    // overshoot/bounce at all (bounce read as twitching), identical w/h/r.
    // Simulated 120Hz/400ms: max width step 17.6dp/frame, end step 0.04dp.
    static float morphEase(float t){return morphEase(t,true);}
    // Spring-like ease-out, NO overshoot: blend of smootherstep (gentle
    // start, soft landing) and ease-out cubic (decisive middle), like
    // ColorOS. Collapse delays shape 10% so content fades out FIRST,
    // then the shape shrinks into the exact pill (reverse morph).
    static float morphEase(float t,boolean growing){
        if(t<=0f)return 0f;if(t>=1f)return 1f;
        float u=growing?t:Math.max(0f,(t-0.10f)/0.90f);
        float smooth=u*u*u*(u*(u*6f-15f)+10f);
        float out=1f-(1f-u)*(1f-u)*(1f-u);
        return 0.5f*smooth+0.5f*out;
    }
    final Runnable springStep=new Runnable(){public void run(){
        if(!spring)return;
        float t=(android.os.SystemClock.uptimeMillis()-springStartMs)/(float)springDurMs;
        if(t>=1f){wCur=animToW;hCur=animToH;rCur=animToR;wVel=hVel=rVel=0;spring=false;animT=1f;tuckCur=animToTuck;
            applyGeometry();view.invalidate();return;}
        animT=t;
        float e=morphEase(t,animGrowing);
        tuckCur=animFromTuck+(animToTuck-animFromTuck)*e;
        wCur=animFromW+(animToW-animFromW)*e;
        hCur=animFromH+(animToH-animFromH)*e;
        rCur=animFromR+(animToR-animFromR)*e;
        applyGeometry();view.invalidate();
        view.postOnAnimation(this);
    }};
    // mukto 2026-12-19: keep the side app-icon bubble beside the small
    // pill (more convenient on tablet than the video's bracket). Compact
    // side-swipe cycles; bubble tap cycles too. No bubble when expanded.
    // Bubble diameter capped at pill height: taller bubble was the
    // asymmetry in mukto's photos. Default 36dp == pill height.
    // Symmetry rule (mukto photo 2026-12-19): bubble diameter EQUALS
    // pill height exactly and overlaps the pill edge by 4dp so the neck
    // is a liquid join, not a smaller detached circle hanging lower.
    // Connecting pills, NOT one fused pill (mukto 2026-12-19: v0.57
    // bubble = pill height overlapping 4dp read as a single long pill).
    // Bubble is visibly smaller, separated by a real gap, joined only
    // by the liquid neck; both share the pill's vertical axis and the
    // whole unit stays top-centre.
    // Bubble size is the COMPACT pill height, never hCur: during collapse
    // hCur is still card-sized, so the old hCur-6 bubble ballooned to
    // ~180dp beside the shrinking pill and blew the window width up.
    int bubbleReserve(){return Math.max(dp(24),dp(36f*scalePref("pill_height",100))-dp(6));}
    // v0.62: bubble visibility is morph-gated in drawBubble, not by the
    // expanded flag (flag flip made it vanish on expand tap and pop in
    // beside the big card, mid-height, on collapse).
    int bubbleSize(){if(minimized||queue.size()<=1||!pref("bubble_show",true))return 0;
        return bubbleReserve();}
    int bubbleGap(){return dp(prefI("bubble_gap",7));}
    float bubbleLeft(){return wCur+bubbleGap();}
    float unitWidth(){int bw=(expanded||peeking)?0:bubbleSize();return wCur+(bw>0?bubbleGap()+bw:0);}
    // B1: the MAIN pill is always exactly top-centre. The window is symmetric about the pill
    // (the bubble side is mirrored as empty space), so the pill no longer jumps sideways when
    // the bubble appears/disappears. The reserve is held even while expanded/peeking so the
    // window width formula does not change at the moment the bubble appears on collapse.
    int sideW(){return queue.size()>1&&pref("bubble_show",true)?bubbleGap()+bubbleReserve():0;}
    int winWidthFor(float w){return (int)Math.ceil(w+2f*sideW())+2*touchPadX();}
    // Fixed virtual width (v0.62): the widest the island can ever be in
    // this orientation. lp.x and pillLeft() are anchored to it and NEVER
    // change with state, so window resizes cannot shift the pill.
    int fixedWinW(){
        int screenW=getResources().getDisplayMetrics().widthPixels;
        float card=Math.min(screenW-dp(portrait()?32:24),dp(portrait()?460:620)*scalePref("card_width",100));
        float banner=dp(344)*scalePref("banner_width",100);
        float pill=dp(272)*scalePref("pill_width",100);
        float w=Math.max(card,Math.max(banner,pill));
        int side=pref("bubble_show",true)?bubbleGap()+bubbleReserve():0;
        return (int)Math.ceil(w+2f*side)+2*touchPadX();
    }
    int winX(){int screenW=getResources().getDisplayMetrics().widthPixels;
        int aw=anchorW>0?anchorW:fixedWinW();
        int mode=prefI("placement_mode",0);
        float centre;
        if(mode==2)centre=dp(14)+unitWidth()/2f;            // top-left
        else if(mode==3)centre=screenW-dp(14)-unitWidth()/2f; // top-right
        else centre=screenW/2f+(pref("auto_center",true)?0:dp(prefI("offset_x",0)));
        return Math.round(centre-aw/2f)+dragX;}
    float pillLeft(){int aw=anchorW>0?anchorW:fixedWinW();return (aw-wCur)/2f;}
    boolean geomAnimating(){return spring||(view!=null&&(view.slideAnimating||view.slideOffset!=0f));}
    // A1: the window is NOT resized every animation frame any more. While a spring/slide runs it
    // is sized once to the largest size the animation can reach (start, target, +overshoot) and
    // only grows if the finger drags it further; it shrinks to the exact size when settled.
    // Every updateViewLayout is a WindowManager relayout + surface resize through binder.
    void applyGeometry(){
        if(lp==null)return;
        // Width is ALWAYS fixedWinW (v0.62): pillLeft() is anchored to
        // it, so the window must be that wide for the pill to be inside
        // it. Height may vary: top-anchored, a lagging height resize
        // only clips the growing card's bottom edge, never shifts it.
        // Touches in the transparent side areas return false on DOWN.
        int nw,nh;
        if(geomAnimating()){
            nw=fixedWinW();
            float mh=Math.max(hCur,hTarget)+dp(16);
            nh=Math.max(winH,(int)Math.ceil(mh)+touchPadT()+touchPadB());
        }else if(minimized&&!expanded&&!peeking){
            // Settled minimized: shrink the WINDOW to the mini pill so the
            // transparent card-width area no longer sits over (and eats
            // touches from) the app underneath. anchorW/pillLeft and lp.x
            // move together, so the pill's screen position is unchanged.
            tuckCur=tuckTargetPx();
            nw=(int)Math.ceil(unitWidth())+2*touchPadX();
            nh=(int)Math.ceil(hCur)+touchPadT()+touchPadB();
        }else{
            tuckCur=tuckTargetPx(); // settled: remember for next morph start
            nw=fixedWinW();
            nh=(int)Math.ceil(hCur)+touchPadT()+touchPadB();
        }
        anchorW=nw;
        int nx=winX(), ny=statusBarPx-tuckPx()+dragY+dp(prefI("offset_y",0));
        boolean changed=lp.width!=nw||lp.height!=nh||lp.x!=nx||lp.y!=ny;
        winW=nw;winH=nh;
        if(changed){lp.width=nw;lp.height=nh;lp.x=nx;lp.y=ny;
            if(view!=null&&view.isAttachedToWindow()){try{wm.updateViewLayout(view,lp);}catch(Exception ignored){}}
            if(view!=null)view.requestLayout();}
    }
    public void onConfigurationChanged(android.content.res.Configuration c){
        super.onConfigurationChanged(c);density=getResources().getDisplayMetrics().density;km=getSystemService(KeyguardManager.class);computeStatusBar();anchorW=0;winH=0;render(true);
    }
    int dp(float v){return (int)(v*density+0.5f);}
    String clockText(){return android.text.format.DateFormat.format("HH:mm",new java.util.Date()).toString();}
    public void onDestroy(){h.removeCallbacksAndMessages(null);
        try{if(netCb!=null)getSystemService(ConnectivityManager.class).unregisterNetworkCallback(netCb);}catch(Exception ignored){}
        try{CameraManager cm2=getSystemService(CameraManager.class);if(torchCb!=null)cm2.unregisterTorchCallback(torchCb);if(camCb!=null)cm2.unregisterAvailabilityCallback(camCb);}catch(Exception ignored){}
        try{if(recCb!=null)getSystemService(AudioManager.class).unregisterAudioRecordingCallback(recCb);}catch(Exception ignored){}
        try{if(sessCb!=null)getSystemService(MediaSessionManager.class).removeOnActiveSessionsChangedListener(sessCb);}catch(Exception ignored){}
        try{if(mediaCtl!=null)mediaCtl.unregisterCallback(mediaCb);}catch(Exception ignored){}hideZones();if(scrimShown)try{wm.removeView(scrim);}catch(Exception ignored){} if(view!=null)try{wm.removeView(view);}catch(Exception ignored){}
        try{unregisterReceiver(br);}catch(Exception ignored){}inst=null;super.onDestroy();}

    // ---------- drag drop-zones (One UI style: left/right split, centre popup, bottom cancel) ----------
    class ZoneView extends View{
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint text=new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF rect=new RectF();
        ZoneView(Context c){super(c);}
        void panel(Canvas c,float l,float t,float r,float b,float rad,boolean hot,String label){
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(hot?alpha(accentCur,38):0x0DFFFFFF);
            rect.set(l,t,r,b);c.drawRoundRect(rect,rad,rad,paint);
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(hot?1.8f:0.9f));
            paint.setColor(hot?alpha(accentCur,200):0x40FFFFFF);
            c.drawRoundRect(rect,rad,rad,paint);paint.setStyle(Paint.Style.FILL);
            text.setColor(0xF2FFFFFF);text.setTextSize(dp(12.5f));
            text.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
            text.setTextAlign(Paint.Align.CENTER);
            c.drawText(label,(l+r)/2,(t+b)/2+dp(5),text);
            text.setTextAlign(Paint.Align.LEFT);
        }
        protected void onDraw(Canvas c){
            int sw=getWidth(),sh=getHeight();boolean land=sw>=sh;
            paint.setColor(0x24000000);c.drawRect(0,0,sw,sh,paint);
            float m=dp(14);
            if(land){
                panel(c,m,m,sw*0.34f-dp(8),sh-m,dp(28),dragZone==Z_LEFT,"Drop here to open");
                panel(c,sw*0.66f+dp(8),m,sw-m,sh-m,dp(28),dragZone==Z_RIGHT,"Drop here to open");
            }else{
                panel(c,m,m,sw-m,sh*0.30f,dp(28),dragZone==Z_LEFT,"Drop here to open");
                panel(c,m,sh*0.62f,sw-m,sh*0.82f,dp(28),dragZone==Z_RIGHT,"Drop here to open");
            }
            // centre popup zone (portrait: between the split panels)
            if(land)panel(c,sw*0.38f,sh*0.20f,sw*0.62f,sh*0.72f,dp(30),dragZone==Z_POPUP,"Popup");
            else panel(c,sw*0.30f,sh*0.36f,sw*0.70f,sh*0.56f,dp(30),dragZone==Z_POPUP,"Popup");
            // bottom cancel
            float cw=dp(122),chh=dp(38),cx=sw/2f,cy=sh*0.90f;
            boolean hot=dragZone==Z_CANCEL;
            paint.setColor(hot?0xE6FFFFFF:0xB3000000);
            rect.set(cx-cw/2,cy-chh/2,cx+cw/2,cy+chh/2);c.drawRoundRect(rect,chh/2,chh/2,paint);
            text.setColor(hot?0xFF111318:0xFFFFFFFF);text.setTextSize(dp(14.5f));
            text.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
            text.setTextAlign(Paint.Align.CENTER);
            c.drawText("\u2715  Cancel",cx,cy+dp(5),text);
            text.setTextAlign(Paint.Align.LEFT);
        }
    }

    // ---------- renderer ----------
    class IslandView extends View{
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint text=new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF rect=new RectF(),tmp=new RectF();final Path wavePath=new Path(),hillPath=new Path();
        float downX,downY;long downT;boolean swiped;boolean longPressed;boolean pressed;float pressScale=1f;boolean wasExpanded;
        long pressAnimAt=0;float pressFrom=1f,pressTo=1f;boolean pressAnimScheduled=false;
        void setPressState(boolean p){
            if(pressed==p&&pressTo==(p?0.965f:1f))return;
            pressed=p;pressFrom=pressScale;pressTo=p?0.965f:1f;
            pressAnimAt=android.os.SystemClock.uptimeMillis();
            if(!pressAnimScheduled){pressAnimScheduled=true;postOnAnimation(()->{pressAnimScheduled=false;invalidate();});}
            invalidate();
        }
        // Finger-tracking swipe (video reference): content follows the
        // finger, neighbour slides in, pill elastically morphs width/height
        // toward the neighbour, velocity/threshold commits, else springs back.
        float slideOffset=0f,slideVel=0f,lastMoveX=0f,lastMoveY=0f;long lastMoveT=0;
        boolean slideVertical=false; // expanded card: top/bottom swipe (photo), compact: side swipe
        int axisLock=0; //0 none 1 horizontal 2 vertical
        boolean slideAnimating=false,thresholdHaptic=false,waveTickScheduled=false;
        float baseW=0f,baseH=0f,slideSpan=0f;long bubblePopAt=0;
        final Runnable longPress=()->{if(!swiped&&!dragging&&!nativeDragging&&dragHasApp()){longPressed=true;restoreFromMinimize();startNativeDrag();}};
        IslandView(Context c){super(c);setLayerType(LAYER_TYPE_HARDWARE,null);}
        // Stability: an exception while drawing/handling touch is logged and the island recovers
        // (collapses) instead of crashing the service.
        public void draw(Canvas c){try{super.draw(c);}catch(RuntimeException ex){android.util.Log.e("Island","draw",ex);recoverFromError();}}
        public boolean dispatchTouchEvent(MotionEvent ev){try{return super.dispatchTouchEvent(ev);}catch(RuntimeException ex){android.util.Log.e("Island","touch",ex);recoverFromError();return true;}}
        protected void onMeasure(int wSpec,int hSpec){
            setMeasuredDimension(Math.max(1,winW),Math.max(1,winH));
        }
        protected void onDraw(Canvas canvas){
            if(!hasActivity()&&!pref("idle_pill",false))return;
            canvas.translate(pillLeft(),touchPadT());
            // Time-based press squash: the old per-draw 0.35 step ran at
            // whatever rate unrelated invalidates (wave tick, colour anim)
            // happened to draw, so the squash speed twitched randomly.
            if(pressScale!=pressTo){
                float pt=Math.min(1f,(android.os.SystemClock.uptimeMillis()-pressAnimAt)/90f);
                float pe=1f-(1f-pt)*(1f-pt);
                pressScale=pressFrom+(pressTo-pressFrom)*pe;
                if(pt<1f&&!pressAnimScheduled){pressAnimScheduled=true;
                    postOnAnimation(()->{pressAnimScheduled=false;invalidate();});}
            }
            if(pressScale!=1f)canvas.scale(pressScale,pressScale,wCur/2f,hCur/2f);
            Act a=current();float W=wCur,H=hCur;
            // Morph normalised to THIS card's expanded height (charging
            // 148dp previously capped at 0.76 = permanent ghost alpha).
            float morph=clamp((H-dp(36))/Math.max(1f,expandedHeight(a)-dp(36)),0f,1f);
            if(expanded)wasExpanded=true;else if(H<=dp(42))wasExpanded=false;
            boolean big=expanded||peeking;
            // shadow
            paint.setShader(null);paint.setColor(0x40000000);
            rect.set(dp(1),dp(3),W-dp(1),H+dp(1));canvas.drawRoundRect(rect,rCur,rCur,paint);
            if(bubbleSize()>0&&morph<0.25f)canvas.drawCircle(bubbleLeft()+bubbleSize()/2f,Math.min(H,dp(36)*scalePref("pill_height",100))/2f+dp(2),bubbleSize()/2f,paint);
            paint.setAlpha(255);
            // glass body: adaptive-tinted dark gradient
            int theme=prefI("theme",0); //0 Black 1 Glass 2 Minimal 3 Samsung 4 RGB
            // Body colour blends with morph, never flips at tap (v0.62).
            float bodyM=peeking?1f:morph;
            int top=!pref("glass",true)||theme==0?0xFF000000:theme==2?0xFF0A0A0C:theme==3?blend(0xFF101828,accentCur,0.18f):theme==4?blend(0xFF160A24,themeAccent(),0.25f):blend(0xFF000000,0xFF191A1D,bodyM);
            int bottom=!pref("glass",true)||theme==0?0xFF000000:theme==2?0xFF050506:theme==3?0xFF0B1220:theme==4?0xFF0A0618:blend(0xFF000000,0xFF141518,bodyM);
            int bodyAlpha=(int)(255*scalePref(expanded?"card_opacity":"opacity",100));
            // Video: expanded stopwatch/timer is a WHITE card. Blend the
            // black pill into it over the morph (glass off stays black).
            if(a.kind==K_TIMER&&pref("glass",true)&&(expanded||wasExpanded)){
                top=blend(top,0xFFF7F8FA,morph);bottom=blend(bottom,0xFFE9EBEF,morph);
            }
            paint.setShader(new LinearGradient(0,0,0,H,new int[]{alpha(top,bodyAlpha),alpha(bottom,bodyAlpha)},null,Shader.TileMode.CLAMP));
            rect.set(0,0,W,H);canvas.drawRoundRect(rect,rCur,rCur,paint);paint.setShader(null);
            // frozen-blur album-art background (expanded / morphing)
            float morphBg=clamp((H-dp(36))/dp(90),0f,1f);
            Bitmap bgArt=a.art!=null?a.art:a.blurArt;
            if(a.kind==K_MEDIA&&bgArt!=null&&morphBg>0.02f&&pref("glass",true)){
                canvas.save();Path clip=new Path();rect.set(0,0,W,H);
                clip.addRoundRect(rect,rCur,rCur,Path.Direction.CW);canvas.clipPath(clip);
                paint.setAlpha((int)(255*morphBg));paint.setShader(null);
                // cover-crop blurred art
                float scale=Math.max(W/bgArt.getWidth(),H/bgArt.getHeight());
                float bw=bgArt.getWidth()*scale,bh=bgArt.getHeight()*scale;
                tmp.set((W-bw)/2,(H-bh)/2,(W+bw)/2,(H+bh)/2);
                canvas.drawBitmap(bgArt,null,tmp,paint);
                paint.setAlpha(255);
                // Photo: art stays vivid; scrim only enough for text
                // (top-left) and controls (bottom), not a black wash.
                paint.setShader(new LinearGradient(0,0,0,H,
                    new int[]{alpha(0xFF000000,92),alpha(0xFF000000,18),alpha(0xFF000000,118)},
                    new float[]{0f,0.45f,1f},Shader.TileMode.CLAMP));
                rect.set(0,0,W,H);canvas.drawRoundRect(rect,rCur,rCur,paint);paint.setShader(null);
                canvas.restore();
            }
            // accent wash (adaptive colour, restrained)
            // No accent wash: One UI cards are flat neutral; accent lives
            // only in the wave/value (UI.md §1.7).
            // inner stroke + top highlight
            paint.setStyle(Paint.Style.STROKE);
            if(pref("glow",false)){paint.setStrokeWidth(dp(2.2f));paint.setColor(alpha(themeAccent(),(int)(220*scalePref("glow_strength",60))));rect.set(0,0,W,H);canvas.drawRoundRect(rect,rCur,rCur,paint);}
            if(pref("glow_flash",true)&&System.currentTimeMillis()<glowFlashUntil){paint.setStrokeWidth(dp(2.6f));paint.setColor(alpha(themeAccent(),200));rect.set(0,0,W,H);canvas.drawRoundRect(rect,rCur,rCur,paint);}
            paint.setStrokeWidth(Math.max(1f,density*(pref("border",true)?0.8f:0.01f)));
            paint.setColor(pref("border",true)?0x33FFFFFF:0x00000000);rect.inset(paint.getStrokeWidth()/2,paint.getStrokeWidth()/2);
            canvas.drawRoundRect(rect,rCur,rCur,paint);
            paint.setColor(0x26FFFFFF);canvas.drawLine(rCur,1.2f,W-rCur,1.2f,paint);
            paint.setStyle(Paint.Style.FILL);

            // SINGLE layout per state, expand AND collapse: expanded
            // content (scaled to current size) until nearly compact,
            // never compact+expanded crossfade ghosting.
            if(slideOffset!=0f&&!expanded&&!peeking&&!slideVertical){
                // Compact swipe: incoming activity EMERGES from the
                // connecting bubble. Its surface grows out of the bubble
                // (height = bubble -> pill), content is clipped to that
                // growing surface and travels from the bubble into place;
                // old content fades/shifts opposite. Bubble merges into
                // the pill (drawBubble shrinks it as prog rises).
                int dir=slideOffset<0?1:-1;Act nb=neighbor(dir);
                float span=slideSpan>0?slideSpan:W;
                float raw=clamp(Math.abs(slideOffset)/Math.max(1f,span),0f,1f);
                float prog=clamp(raw/0.8f,0f,1f);prog=prog*prog*(3f-2f*prog);
                canvas.save();Path eclip=new Path();rect.set(0,0,W,H);
                eclip.addRoundRect(rect,rCur,rCur,Path.Direction.CW);canvas.clipPath(eclip);
                canvas.saveLayerAlpha(0,0,W,H,(int)(255*(1f-prog)));
                canvas.translate(-dir*dp(16)*prog,0);drawContent(canvas,a,W,H,morph,big);canvas.restore();
                if(nb!=null){
                    float grow=prog*W;
                    float el=dir>0?W-grow:0f,er=dir>0?W:grow;
                    float eh=H*(0.72f+0.28f*prog),ey=(H-eh)/2f;
                    Path surf=new Path();rect.set(el,ey,er,ey+eh);
                    surf.addRoundRect(rect,eh/2,eh/2,Path.Direction.CW);
                    paint.setShader(new LinearGradient(0,ey,0,ey+eh,
                        new int[]{alpha(top,bodyAlpha),alpha(bottom,bodyAlpha)},null,Shader.TileMode.CLAMP));
                    canvas.drawPath(surf,paint);paint.setShader(null);
                    canvas.save();canvas.clipPath(surf);
                    canvas.saveLayerAlpha(0,0,W,H,(int)(255*Math.min(1f,prog*1.8f)));
                    canvas.translate(dir*(1f-prog)*(W-dp(36)),0);
                    drawContent(canvas,nb,W,H,morph,big);canvas.restore();
                    canvas.restore();
                }
                canvas.restore();
            }else if(slideOffset!=0f){
                // Expanded swipe: stacked-card slide (photo reference).
                int dir=slideOffset<0?1:-1;Act nb=neighbor(dir);
                canvas.save();Path sclip=new Path();rect.set(0,0,W,H);
                sclip.addRoundRect(rect,rCur,rCur,Path.Direction.CW);canvas.clipPath(sclip);
                canvas.save();canvas.translate(slideVertical?0:slideOffset,slideVertical?slideOffset:0);
                drawContent(canvas,a,W,H,morph,big);canvas.restore();
                if(nb!=null){canvas.save();canvas.translate(
                        slideVertical?0:slideOffset+(dir>0?W:-W),
                        slideVertical?slideOffset+(dir>0?H:-H):0);
                    // neighbour card body (white timer / dark) so the
                    // incoming card reads as a stacked card, photo-style
                    paint.setShader(null);
                    paint.setColor(nb.kind==K_TIMER&&pref("glass",true)?0xFFF2F4F7:0xFF141518);
                    rect.set(0,0,W,H);canvas.drawRoundRect(rect,rCur,rCur,paint);
                    drawContent(canvas,nb,W,H,morph,big);canvas.restore();}
                canvas.restore();
            }else drawContent(canvas,a,W,H,morph,big);
            if(!peeking&&morph<0.25f)drawBubble(canvas,morph);
            
            // Single guarded tick chain: unguarded postInvalidateDelayed
            // here multiplied chains on every external invalidate
            // (measured 53fps / 32% CPU / 260MB graphics cache).
            long tickMs=0;
            if(a.kind==K_MEDIA&&mediaPlaying&&!locked&&!(km!=null&&km.isKeyguardLocked())&&(pref("waveform",true)||pref("character",false)))tickMs=expanded?250:100;
            else if(expanded&&a.kind==K_POWER&&charging&&!locked)tickMs=50;
            else if(pref("character",false)&&System.currentTimeMillis()<emotionUntil)tickMs=120;
            if(tickMs>0&&!waveTickScheduled){waveTickScheduled=true;
                postDelayed(()->{waveTickScheduled=false;invalidate();},tickMs);}
        }
        float clamp(float v,float lo,float hi){return Math.max(lo,Math.min(hi,v));}
        void drawContent(Canvas c,Act a,float W,float H,float morph,boolean big){
            if(peeking||(minimized&&spring)){
                // Peek/minimize/restore ride the same morph clock: content
                // cross-fades with shape instead of popping at flag flip.
                if(spring){float fa=animGrowing?clamp(0.25f+animT/0.75f,0f,1f):clamp(1f-animT*0.7f,0.3f,1f);
                    c.saveLayerAlpha(0,0,W,H,(int)(255*fa));drawCompact(c,a,W,H,peeking);c.restore();return;}
                drawCompact(c,a,W,H,peeking);return;}
            // Crossfade (v0.62): compact content used to vanish the
            // instant expanded flipped (empty black pill growing), and
            // pop back at H<=42dp on collapse. Now compact fades out
            // over the first half of the morph, anchored to the top row
            // (never drifting down with H), expanded fades in over it.
            if(morph>0.02f&&morph<0.98f){
                float ca=spring&&!animGrowing?clamp((animT-0.50f)/0.45f,0f,1f):clamp(1f-morph*2.6f,0f,1f); // collapse: compact returns only after card content faded
                if(ca>0.02f){
                    c.save();Path cc=new Path();rect.set(0,0,W,H);
                    cc.addRoundRect(rect,rCur,rCur,Path.Direction.CW);c.clipPath(cc);
                    c.saveLayerAlpha(0,0,W,H,(int)(255*ca));
                    drawCompact(c,a,W,Math.min(H,dp(36)*scalePref("pill_height",100)),false);
                    c.restore();c.restore();
                }
                drawExpanded(c,a,W,H,morph);
            }
            else if(expanded||(wasExpanded&&H>dp(42)))drawExpanded(c,a,W,H,morph);
            else drawCompact(c,a,W,H,big);
        }
        // Settle animation after finger release: commit slides the rest of
        // the way (then swaps activity, expanded state kept), cancel springs
        // back to centre. Width/height morph rides the same progress.
        void settleSlide(final boolean commit,final int dir){
            if(slideAnimating)return;slideAnimating=true;spring=false; // slide owns wCur/hCur now
            final float from=slideOffset,fromW=wCur,fromH=hCur;
            Act nb=neighbor(dir);
            final float to=commit?-dir*(slideVertical?fromH:fromW):0f;
            final float toW=commit&&nb!=null?widthFor(nb,expanded,false):widthFor(current(),expanded,peeking);
            final float toH=commit&&nb!=null?heightFor(nb,expanded,false):heightFor(current(),expanded,peeking);
            final long start=System.currentTimeMillis();
            final long dur=commit?230:260;
            Runnable step=new Runnable(){public void run(){
                float t=Math.min(1f,(System.currentTimeMillis()-start)/(float)dur);
                // ease-out cubic with a hint of overshoot on cancel (elastic)
                float e=1f-(1f-t)*(1f-t)*(1f-t);
                if(!commit)e+= (float)(Math.sin(t*Math.PI)*0.06f*(1f-t));
                slideOffset=from+(to-from)*e;
                wCur=fromW+(toW-fromW)*e;hCur=fromH+(toH-fromH)*e;
                wTarget=toW;hTarget=toH;applyGeometry();invalidate();
                if(t<1f)postOnAnimation(this);
                else{slideAnimating=false;slideOffset=0f;slideVertical=false;
                    if(commit){cycleKeep(dir);bubblePopAt=System.currentTimeMillis();}else render(true);}
            }};
            postOnAnimation(step);
        }
        void drawCompact(Canvas c,Act a,float W,float H,boolean peek){
            if(a.kind==K_TIMER)a.value=fmtChrono(chronoValueMs(a))+(a.chronoRunning?"":" ⏸");
            if(minimized&&!peek){
                float iconS=dp(22),cy2=H/2f;
                if(a.kind==K_MEDIA)drawLead(c,a,dp(4),cy2-iconS/2,iconS,iconS/2);
                else drawLead(c,a,dp(4),cy2-iconS/2,iconS,dp(8));
                if(prefI("minimized_style",0)!=1){
                    String v=a.kind==K_MEDIA?fmtTime(livePos(a))
                        :(a.value!=null&&!a.value.isEmpty()?a.value:a.title);
                    drawText(c,v,dp(4)+iconS+dp(6),cy2+dp(4.5f),12f,
                        a.kind==K_TIMER?0xFFFBBF24:accentCur,true,W-dp(4)-iconS-dp(12));
                }
                float wf=compactWaveFrac(a);
                if(wf>-2f&&pref("waveform",true)){
                    c.save();Path clip=new Path();rect.set(0,0,W,H);
                    clip.addRoundRect(rect,H/2,H/2,Path.Direction.CW);c.clipPath(clip);
                    drawFlowWave(c,dp(3),H,W-dp(6),dp(4),wf,a.accent);c.restore();
                }
                return;
            }
            float pad=peek?dp(13):dp(5);float iconS=peek?dp(40):dp(26);
            float cy=H/2f;
            // UI.md §3.1/3.2: ONE bottom-edge hills wave for every live or
            // progress activity. No straight bars, wave behind text.
            float waveFrac=compactWaveFrac(a);
            if(!peek&&waveFrac>-2f){
                c.save();Path clip=new Path();rect.set(0,0,W,H);
                clip.addRoundRect(rect,H/2,H/2,Path.Direction.CW);c.clipPath(clip);
                drawFlowWave(c,dp(3),H,W-dp(6),a.kind==K_MEDIA?dp(7.5f):dp(4.6f),waveFrac,a.accent);
                c.restore();
            }
            if(a.kind==K_IDLE&&!peek&&pref("character",false))drawCharacter(c,pad+iconS/2,cy,iconS*0.42f);
            else drawLead(c,a,pad,cy-iconS/2,iconS,a.art!=null?iconS/2:(peek?dp(13):dp(9)));
            float tx=pad+iconS+dp(10);
            float trailW=a.kind==K_MEDIA?dp(46):dp(58);
            if(peek){
                float res=(a.value!=null&&!a.value.isEmpty())?trailW:dp(13);
                drawText(c,a.title,tx,cy-dp(3),15f,0xFFFFFFFF,true,W-tx-res);
                if(pref("banner_second",true))drawText(c,a.sub,tx,cy+dp(16),13f,0x99FFFFFF,false,W-tx-res);
            }else if(a.kind==K_IDLE){
                StringBuilder sb=new StringBuilder();
                if(pref("idle_time",true))sb.append(clockText());
                if(pref("idle_date",false)){if(sb.length()>0)sb.append(" · ");sb.append(android.text.format.DateFormat.format("EEE d MMM",new java.util.Date()));}
                if(pref("idle_alarm",false)){try{android.app.AlarmManager alm=getSystemService(android.app.AlarmManager.class);
                    android.app.AlarmManager.AlarmClockInfo ai=alm.getNextAlarmClock();
                    if(ai!=null){if(sb.length()>0)sb.append(" · ⏰ ");sb.append(android.text.format.DateFormat.format("h:mm a",new java.util.Date(ai.getTriggerTime())));}}catch(Exception ignored){}}
                if(pref("idle_calendar",false)){String ct=nextCalendarText();if(ct!=null){if(sb.length()>0)sb.append(" · ");sb.append(ct);}}
                if(pref("idle_unread",false)&&unreadCount>0){if(sb.length()>0)sb.append(" · ");sb.append(unreadCount+" unread");}
                if(sb.length()==0)sb.append(clockText());
                drawText(c,sb.toString(),tx,cy+dp(5),13f,0xFFFFFFFF,true,W-tx-dp(58));
            }else if(a.kind==K_MEDIA||a.kind==K_NAV||a.kind==K_NOTIF){
                // Video compact: short label only (thumb + name), value
                // lives on the right. Timer/power show value, no title.
                drawText(c,a.title,tx,cy+dp(5),13.5f,0xFFFFFFFF,true,W-tx-(a.kind==K_MEDIA?dp(46):(a.value!=null&&!a.value.isEmpty()?dp(56):dp(13))));
            }
            float rx=W-dp(13);
            if(a.kind==K_MEDIA){text.setTextAlign(Paint.Align.RIGHT);drawText(c,fmtTime(livePos(a)),rx,cy+dp(5),12.5f,accentCur,true,dp(44));text.setTextAlign(Paint.Align.LEFT);}
            else if(a.kind==K_POWER){
                // percent only + bottom wave (UI.md §4): no battery icon
                text.setTextAlign(Paint.Align.RIGHT);drawText(c,a.value,rx,cy+dp(5),peek?16f:14f,a.accent,true,dp(56));text.setTextAlign(Paint.Align.LEFT);
            }
            else if(a.value!=null&&!a.value.isEmpty()){
                text.setTextAlign(Paint.Align.RIGHT);drawText(c,a.value,rx,cy+dp(5),13.5f,a.kind==K_TIMER?(a.chronoRunning?0xFFFBBF24:0xFF9AA1AD):accentCur,true,dp(64));text.setTextAlign(Paint.Align.LEFT);
            }else if(a.kind==K_IDLE&&battery>=0&&pref("idle_battery",true)){
                text.setTextAlign(Paint.Align.RIGHT);drawText(c,battery+"%",rx,cy+dp(5),13f,0xFFC9CED6,true,dp(52));text.setTextAlign(Paint.Align.LEFT);
            }
        }
        float expandedWidth(Act a){return expandedCapW(a);}
        float expandedHeight(Act a){return expandedCapH(a);}
        void drawExpanded(Canvas c,Act a,float W,float H,float morph){
            // Delayed fade (v0.62): compact content owns morph 0..0.3,
            // expanded fades in 0.25..0.75 - no double-drawn ghost text.
            // ColorOS staging: expand = content cross-fades IN during
            // growth (morph .10-.65); collapse = content fades OUT first
            // (animT 0-.45) while shape is still near card size.
            int alpha=spring&&!animGrowing?(int)(255*clamp(1f-animT/0.45f,0f,1f))
                :(int)(255*clamp((morph-0.10f)/0.55f,0,1));
            if(alpha<=0)return;
            // Layer only mid-morph: steady expanded redraws (wave tick)
            // must not allocate a full-card GPU layer every frame.
            if(alpha<255)c.saveLayerAlpha(0,0,W,H,alpha);else c.save();
            // Reveal, don't squish (v0.62): final layout drawn at final
            // size, clipped to the morphing card. Text/icon never move
            // or distort; the growing card simply uncovers them. The old
            // non-uniform scale made every glyph crawl = twitching.
            float eW=expandedWidth(a),eH=expandedHeight(a);
            Path reveal=new Path();rect.set(0,0,W,H);
            reveal.addRoundRect(rect,rCur,rCur,Path.Direction.CW);c.clipPath(reveal);
            W=eW;H=eH;
            float pad=dp(18);
            if(a.kind==K_MEDIA){
                // Photo layout (mukto 2026-12-19): album art is the card
                // background (no thumb box), small output/app row on top
                // with output icon top-right, bold title under it, wavy
                // seek with thumb, elapsed/total under the ends, bottom
                // row: + | prev pause next (dark circles) | cast.
                String rl=routeLabel();String topLabel=rl!=null?rl:mediaAppLabel(a);
                drawText(c,topLabel,pad,pad+dp(14),12.5f,0xE6FFFFFF,false,W-2*pad-dp(44));
                drawOutputIcon(c,W-pad-dp(13),pad+dp(10),dp(10),0xFFFFFFFF);
                if(pref("character",false))drawCharacter(c,W-pad-dp(46),pad+dp(12),dp(13));
                drawText(c,a.title,pad,pad+dp(46),20f,0xFFFFFFFF,true,W-2*pad);
                if(a.sub!=null&&!a.sub.isEmpty())
                    drawText(c,a.sub,pad,pad+dp(68),13.5f,0xFFC9CED6,false,W-2*pad);
                // ONE Pixel-style wavy seek = the waveform (no straight line, no duplicate)
                float sy=H-dp(104);float frac=a.dur>0?clamp((float)livePos(a)/a.dur,0,1):0;
                if(pref("waveform",true)){
                    drawGlowWaveProgress(c,pad,sy,W-2*pad,frac,accentCur,mediaPlaying,-1f);
                    c.save();Path wclip=new Path();rect.set(0,0,W,H);
                    wclip.addRoundRect(rect,rCur,rCur,Path.Direction.CW);c.clipPath(wclip);
                    if(!pref("apple_music",false))drawFlowWave(c,dp(2),H,W-dp(4),dp(4),frac,accentCur);
                    c.restore();
                }
                drawText(c,fmtTime(livePos(a)),pad,sy+dp(24),11.5f,0xFFD6DAE1,true,dp(50));
                text.setTextAlign(Paint.Align.RIGHT);drawText(c,fmtTime(a.dur),W-pad,sy+dp(24),11.5f,0xFFD6DAE1,true,dp(60));text.setTextAlign(Paint.Align.LEFT);
                drawControls(c,W,H);
            }else if(a.kind==K_TIMER){
                // Video white card: clock glyph, big time, sub line,
                // wave, Lap bottom-left / Stop top-right text actions.
                boolean light=pref("glass",true);
                int ink=light?0xFF14161A:0xFFFFFFFF, subInk=light?0xFF6B7280:0xFFB8BDC7;
                float iconS=dp(40);
                paint.setColor(light?0xFFE3E6EB:0x26FFFFFF);
                c.drawCircle(pad+iconS/2,pad+iconS/2,iconS/2,paint);
                drawVectorIcon(c,K_TIMER,pad+iconS/2,pad+iconS/2,dp(11),light?0xFF4B5563:0xFFFBBF24);
                a.value=fmtChrono(chronoValueMs(a));
                float tx=pad+iconS+dp(16);
                drawText(c,a.value,tx,pad+dp(30),32f,ink,true,dp(260));
                String sub=a.sub!=null&&!a.sub.isEmpty()?a.sub:(a.chronoDown?"Timer":"Stopwatch");
                drawText(c,sub,tx,pad+dp(54),13.5f,subInk,false,W-tx-pad-dp(90));
                float tf=a.chronoDown?(a.chronoTotal>0?clamp(1f-(float)chronoValueMs(a)/a.chronoTotal,0,1):-1f)
                                     :(chronoValueMs(a)%60000)/60000f;
                if(pref("waveform",true))drawGlowWaveProgress(c,pad,H-dp(52),W-2*pad,tf,0xFFF59E0B,a.chronoRunning,-1f);
                drawTimerActions(c,a,W,H,light);
            }else{
                float iconS=dp(44);drawLead(c,a,pad,pad,iconS,dp(13));
                float tx=pad+iconS+dp(14);
                float reserve=a.kind==K_POWER?dp(150):dp(70);
                drawText(c,a.title,tx,pad+dp(22),17.5f,0xFFFFFFFF,true,W-tx-pad-reserve);
                if(a.kind==K_NOTIF&&a.fullText!=null&&a.fullText.length()>0&&!locked){
                    // preview-then-decide: full message text, wrapped
                    text.setTextSize(dp(13.5f));text.setColor(0xFFB8BDC7);
                    text.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));
                    android.text.StaticLayout sl=android.text.StaticLayout.Builder.obtain(a.fullText,0,a.fullText.length(),new android.text.TextPaint(text),(int)(W-tx-pad))
                        .setMaxLines(prefI("message_lines",3)).setEllipsize(android.text.TextUtils.TruncateAt.END).build();
                    c.save();c.translate(tx,pad+dp(34));sl.draw(c);c.restore();
                }else if(a.kind==K_NOTIF&&locked){
                    drawText(c,"Message hidden on lockscreen",tx,pad+dp(46),13.5f,0xFFB8BDC7,false,W-tx-pad-reserve);
                }else drawText(c,a.sub,tx,pad+dp(46),13.5f,0xFFB8BDC7,false,W-tx-pad-reserve);
                if(a.kind==K_POWER)drawPowerExpanded(c,a,W,H,pad);
                else if(a.value!=null&&!a.value.isEmpty()){
                    text.setTextAlign(Paint.Align.RIGHT);drawText(c,a.value,W-pad,pad+dp(24),17f,accentCur,true,dp(52));text.setTextAlign(Paint.Align.LEFT);
                }
                if(a.kind==K_NOTIF)drawNotifActions(c,a,W,H,pad);
                if(a.kind!=K_POWER&&a.progMax>0&&a.prog>=0){ // real route/download progress, wave only
                    float f=clamp((float)a.prog/a.progMax,0,1);
                    if(pref("waveform",true))drawWaveProgress(c,pad,H-dp(52),W-2*pad,f,a.accent,true,-1f);
                    drawText(c,Math.round(f*100)+(a.kind==K_NAV?"% of route":"% complete"),pad,H-dp(22),11.5f,0xFF9AA1AD,true,dp(140));
                }
            }
            c.restore();
        }
        String[] replyChips(Act a){
            if(a.replyChoices!=null&&a.replyChoices.length>0)return java.util.Arrays.copyOf(a.replyChoices,Math.min(3,a.replyChoices.length));
            return a.replyIntent!=null?new String[]{"OK","Thanks","On my way"}:new String[0];
        }
        void drawNotifActions(Canvas c,Act a,float W,float H,float pad){
            float y=H-dp(46);float x=pad;
            // notification own actions first (max2), then reply suggestions
            if(a.actLabels!=null)for(int i=0;i<Math.min(4,a.actLabels.length);i++){
                if(a.actLabels[i]==null||a.actLabels[i].isEmpty())continue;
                x=drawChip(c,a.actLabels[i],x,y,0xFF2A2D33,0xFFFFFFFF,W-pad);if(x<0)return;}
            for(String ch:replyChips(a)){x=drawChip(c,ch,x,y,alpha(a.accent,64),0xFFFFFFFF,W-pad);if(x<0)return;}
            if(a.replyIntent!=null)drawChip(c,"Reply",x,y,0xFF2A2D33,0xFFFFFFFF,W-pad);
        }
        float drawChip(Canvas c,String label,float x,float y,int bg,int fg,float maxX){
            text.setTextSize(dp(12.5f));text.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
            float w=Math.min(dp(150),text.measureText(label)+dp(26));
            if(x+w>maxX)return -1;
            paint.setShader(null);paint.setColor(bg);rect.set(x,y,x+w,y+dp(32));
            c.drawRoundRect(rect,dp(16),dp(16),paint);
            text.setTextAlign(Paint.Align.CENTER);drawText(c,label,x+w/2,y+dp(21),12.5f,fg,true,w-dp(14));
            text.setTextAlign(Paint.Align.LEFT);return x+w+dp(8);
        }
        void openReplyKeyboard(Act a){
            IslandService.replyAct=a;expanded=false;render(true);
            Intent i=new Intent(getContext(),MainActivity.class);
            i.putExtra("reply",true);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(i);
        }
        boolean sendReply(Act a,String msg){
            if(a.replyIntent==null||a.replyKey==null)return false;
            try{Intent i=new Intent();Bundle b=new Bundle();b.putCharSequence(a.replyKey,msg);
                android.app.RemoteInput.addResultsToIntent(new android.app.RemoteInput[]{new android.app.RemoteInput.Builder(a.replyKey).build()},i,b);
                a.replyIntent.send(getContext(),0,i);return true;}catch(Exception e){return false;}
        }
        void drawTimerActions(Canvas c,Act a,float W,float H,boolean light){
            if(a.actLabels==null||a.actLabels.length==0)return;
            float pad=dp(18);
            int n=Math.min(a.actLabels.length,3);
            for(int i=0;i<n;i++){
                String lb=a.actLabels[i].toLowerCase();
                boolean primary=lb.contains("stop")||lb.contains("pause")||lb.contains("resume");
                int ink=light?(primary?0xFFB45309:0xFF4B5563):(primary?0xFFFBBF24:0xFFFFFFFF);
                if(primary){text.setTextAlign(Paint.Align.RIGHT);
                    drawText(c,a.actLabels[i],W-pad,pad+dp(16),14.5f,ink,true,dp(110));
                    text.setTextAlign(Paint.Align.LEFT);}
                else drawText(c,a.actLabels[i],pad,H-dp(18),14.5f,ink,true,dp(110));
            }
        }
        String mediaAppLabel(Act a){
            // Photo top row is the output device; we have no route name
            // from MediaSession, so show the playing app honestly.
            try{String pkg=a.pkg!=null?a.pkg:(mediaCtl!=null?mediaCtl.getPackageName():null);
                if(pkg!=null)return getPackageManager().getApplicationLabel(
                    getPackageManager().getApplicationInfo(pkg,0)).toString();
            }catch(Exception ignored){}
            return "Now playing";
        }
        void drawOutputIcon(Canvas c,float cx,float cy,float r,int color){
            // speaker + arcs (output/cast glyph, photo top-right + bottom-right)
            paint.setColor(color);paint.setStyle(Paint.Style.FILL);
            Path p=new Path();p.moveTo(cx-r*0.9f,cy-r*0.32f);p.lineTo(cx-r*0.35f,cy-r*0.32f);
            p.lineTo(cx+r*0.05f,cy-r*0.75f);p.lineTo(cx+r*0.05f,cy+r*0.75f);
            p.lineTo(cx-r*0.35f,cy+r*0.32f);p.lineTo(cx-r*0.9f,cy+r*0.32f);p.close();c.drawPath(p,paint);
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(1.7f));paint.setStrokeCap(Paint.Cap.ROUND);
            rect.set(cx-r*0.15f,cy-r*0.55f,cx+r*0.95f,cy+r*0.55f);c.drawArc(rect,-55,110,false,paint);
            rect.set(cx-r*0.05f,cy-r*0.85f,cx+r*1.25f,cy+r*0.85f);c.drawArc(rect,-55,110,false,paint);
            paint.setStyle(Paint.Style.FILL);
        }
        void drawControls(Canvas c,float W,float H){
            // Photo bottom row: + (left), prev / pause / next in dark
            // translucent circles centre, cast/output (right). No white
            // centre disc.
            float cy=H-dp(36);float cx=W/2f;float pad=dp(18);
            int disc=0x59000000;
            // + button
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(1.8f));paint.setColor(0xE6FFFFFF);
            c.drawCircle(pad+dp(15),cy,dp(13),paint);
            c.drawLine(pad+dp(15)-dp(6),cy,pad+dp(15)+dp(6),cy,paint);
            c.drawLine(pad+dp(15),cy-dp(6),pad+dp(15),cy+dp(6),paint);
            paint.setStyle(Paint.Style.FILL);
            drawCircleBtn(c,cx-dp(92),cy,dp(24),disc);
            drawPrev(c,cx-dp(92),cy,0xFFFFFFFF);
            drawCircleBtn(c,cx,cy,dp(27),disc);
            if(mediaPlaying)drawPause(c,cx,cy,0xFFFFFFFF);else drawPlay(c,cx,cy,0xFFFFFFFF);
            drawCircleBtn(c,cx+dp(92),cy,dp(24),disc);
            drawNext(c,cx+dp(92),cy,0xFFFFFFFF);
            drawCastIcon(c,W-pad-dp(16),cy,dp(11),0xFFFFFFFF);
        }
        void drawCastIcon(Canvas c,float cx,float cy,float r,int color){
            // cast glyph (photo bottom-right): screen outline + arcs,
            // distinct from the top-right speaker/output icon.
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(1.8f));
            paint.setStrokeCap(Paint.Cap.ROUND);paint.setColor(color);
            rect.set(cx-r,cy-r*0.78f,cx+r,cy+r*0.78f);
            c.drawRoundRect(rect,dp(3),dp(3),paint);
            rect.set(cx-r*0.92f,cy+r*0.05f,cx-r*0.05f,cy+r*0.92f);
            c.drawArc(rect,180,90,false,paint);
            rect.set(cx-r*0.92f,cy-r*0.45f,cx+r*0.45f,cy+r*0.92f);
            c.drawArc(rect,180,90,false,paint);
            paint.setStyle(Paint.Style.FILL);
            c.drawCircle(cx-r*0.72f,cy+r*0.58f,dp(1.6f),paint);
        }
        void drawCircleBtn(Canvas c,float cx,float cy,float r,int color){paint.setColor(color);c.drawCircle(cx,cy,r,paint);}
        void drawPlay(Canvas c,float cx,float cy,int color){paint.setColor(color);Path p=new Path();
            p.moveTo(cx-dp(5),cy-dp(8));p.lineTo(cx+dp(9),cy);p.lineTo(cx-dp(5),cy+dp(8));p.close();c.drawPath(p,paint);}
        void drawPause(Canvas c,float cx,float cy,int color){paint.setColor(color);
            rect.set(cx-dp(7),cy-dp(8),cx-dp(2),cy+dp(8));c.drawRoundRect(rect,dp(2),dp(2),paint);
            rect.set(cx+dp(2),cy-dp(8),cx+dp(7),cy+dp(8));c.drawRoundRect(rect,dp(2),dp(2),paint);}
        void drawPrev(Canvas c,float cx,float cy,int color){paint.setColor(color);
            rect.set(cx-dp(10),cy-dp(8),cx-dp(7),cy+dp(8));c.drawRect(rect,paint);
            Path p=new Path();p.moveTo(cx+dp(9),cy-dp(8));p.lineTo(cx-dp(4),cy);p.lineTo(cx+dp(9),cy+dp(8));p.close();c.drawPath(p,paint);}
        void drawNext(Canvas c,float cx,float cy,int color){paint.setColor(color);
            rect.set(cx+dp(7),cy-dp(8),cx+dp(10),cy+dp(8));c.drawRect(rect,paint);
            Path p=new Path();p.moveTo(cx-dp(9),cy-dp(8));p.lineTo(cx+dp(4),cy);p.lineTo(cx-dp(9),cy+dp(8));p.close();c.drawPath(p,paint);}
        void drawLead(Canvas c,Act a,float x,float y,float size,float radius){
            Bitmap b=a.art!=null?a.art:a.icon;paint.setAlpha(255);paint.setShader(null);
            if(a.kind==K_NAV&&b!=null){paint.setColor(0xFFF2F4F7);rect.set(x,y,x+size,y+size);c.drawRoundRect(rect,radius,radius,paint);}
            if(b!=null){
                c.save();Path clip=new Path();rect.set(x,y,x+size,y+size);clip.addRoundRect(rect,radius,radius,Path.Direction.CW);c.clipPath(clip);
                c.drawBitmap(b,null,rect,paint);c.restore();
                paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Math.max(1f,density*0.7f));paint.setColor(0x2EFFFFFF);
                c.drawRoundRect(rect,radius,radius,paint);paint.setStyle(Paint.Style.FILL);return;
            }
            paint.setColor(alpha(a.accent,52));rect.set(x,y,x+size,y+size);c.drawRoundRect(rect,radius,radius,paint);
            if(a.glyph!=null)drawGlyph(c,a.glyph,x+size/2,y+size/2,size*0.36f,a.accent);
            else drawVectorIcon(c,a.kind,x+size/2,y+size/2,size*0.34f,a.accent);
        }
        void drawVectorIcon(Canvas c,int kind,float cx,float cy,float r,int color){
            paint.setColor(color);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Math.max(1.6f,density*1.7f));
            paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);
            Path p=new Path();
            if(kind==K_TIMER){c.drawCircle(cx,cy,r,paint);c.drawLine(cx,cy,cx,cy-r*0.62f,paint);c.drawLine(cx,cy,cx+r*0.5f,cy+r*0.25f,paint);}
            else if(kind==K_NAV){paint.setStyle(Paint.Style.FILL);p.moveTo(cx+r,cy-r);p.lineTo(cx-r*0.75f,cy+r*0.25f);p.lineTo(cx-r*0.1f,cy+r*0.25f);p.lineTo(cx+r*0.25f,cy+r);p.close();c.drawPath(p,paint);}
            else if(kind==K_POWER){paint.setStyle(Paint.Style.FILL);p.moveTo(cx+r*0.25f,cy-r);p.lineTo(cx-r*0.65f,cy+r*0.15f);p.lineTo(cx-r*0.02f,cy+r*0.15f);p.lineTo(cx-r*0.3f,cy+r);p.lineTo(cx+r*0.7f,cy-r*0.18f);p.lineTo(cx+r*0.05f,cy-r*0.18f);p.close();c.drawPath(p,paint);}
            else if(kind==K_MEDIA){paint.setStyle(Paint.Style.FILL);p.moveTo(cx-r*0.55f,cy-r*0.8f);p.lineTo(cx+r*0.85f,cy);p.lineTo(cx-r*0.55f,cy+r*0.8f);p.close();c.drawPath(p,paint);}
            else if(kind==K_NOTIF){rect.set(cx-r,cy-r*0.68f,cx+r,cy+r*0.68f);c.drawRoundRect(rect,r*0.28f,r*0.28f,paint);
                c.drawLine(cx-r,cy-r*0.55f,cx,cy+r*0.22f,paint);c.drawLine(cx+r,cy-r*0.55f,cx,cy+r*0.22f,paint);}
            else{c.drawCircle(cx,cy,r*0.72f,paint);paint.setStyle(Paint.Style.FILL);c.drawCircle(cx,cy,r*0.22f,paint);}
            paint.setStyle(Paint.Style.FILL);
        }
        // Real glyph per glimpse (v0.55 drew an envelope for Wi-Fi/silent).
        void drawGlyph(Canvas c,String g,float cx,float cy,float r,int color){
            paint.setColor(color);paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1.6f,density*1.8f));
            paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);
            Path p=new Path();
            if(g.equals("wifi")||g.equals("hotspot")){
                for(int i=0;i<3;i++){float rr=r*(0.45f+i*0.34f);
                    rect.set(cx-rr,cy+r*0.55f-rr,cx+rr,cy+r*0.55f+rr);
                    c.drawArc(rect,-135,90,false,paint);}
                paint.setStyle(Paint.Style.FILL);c.drawCircle(cx,cy+r*0.55f,r*0.14f,paint);
            }else if(g.equals("silent")||g.equals("ring")){
                p.moveTo(cx-r*0.55f,cy+r*0.45f);p.lineTo(cx-r*0.55f,cy-r*0.1f);
                p.quadTo(cx-r*0.55f,cy-r*0.75f,cx,cy-r*0.75f);
                p.quadTo(cx+r*0.55f,cy-r*0.75f,cx+r*0.55f,cy-r*0.1f);
                p.lineTo(cx+r*0.55f,cy+r*0.45f);p.close();c.drawPath(p,paint);
                c.drawLine(cx-r*0.75f,cy+r*0.45f,cx+r*0.75f,cy+r*0.45f,paint);
                paint.setStyle(Paint.Style.FILL);c.drawCircle(cx,cy+r*0.72f,r*0.15f,paint);
                if(g.equals("silent")){paint.setStyle(Paint.Style.STROKE);
                    c.drawLine(cx-r*0.85f,cy+r*0.85f,cx+r*0.85f,cy-r*0.85f,paint);}
            }else if(g.equals("vibrate")){
                rect.set(cx-r*0.34f,cy-r*0.8f,cx+r*0.34f,cy+r*0.8f);
                c.drawRoundRect(rect,r*0.18f,r*0.18f,paint);
                c.drawLine(cx-r*0.72f,cy-r*0.45f,cx-r*0.72f,cy+r*0.45f,paint);
                c.drawLine(cx+r*0.72f,cy-r*0.45f,cx+r*0.72f,cy+r*0.45f,paint);
            }else if(g.equals("airplane")){
                paint.setStyle(Paint.Style.FILL);
                p.moveTo(cx+r*0.9f,cy-r*0.9f);p.lineTo(cx-r*0.15f,cy+r*0.05f);
                p.lineTo(cx-r*0.9f,cy-r*0.05f);p.lineTo(cx-r*0.75f,cy+r*0.3f);
                p.lineTo(cx-r*0.05f,cy+r*0.35f);p.lineTo(cx-r*0.35f,cy+r*0.9f);
                p.lineTo(cx-r*0.02f,cy+r*0.9f);p.lineTo(cx+r*0.45f,cy+r*0.42f);
                p.lineTo(cx+r*0.9f,cy+r*0.25f);p.close();c.drawPath(p,paint);
            }else if(g.equals("bt")){
                p.moveTo(cx-r*0.35f,cy-r*0.85f);p.lineTo(cx+r*0.55f,cy-r*0.2f);
                p.lineTo(cx-r*0.35f,cy+r*0.45f);p.lineTo(cx-r*0.35f,cy-r*0.85f);
                p.moveTo(cx-r*0.35f,cy+r*0.85f);p.lineTo(cx+r*0.55f,cy+r*0.2f);
                p.lineTo(cx-r*0.35f,cy-r*0.45f);c.drawPath(p,paint);
                c.drawLine(cx-r*0.35f,cy-r*0.85f,cx-r*0.35f,cy+r*0.85f,paint);
            }else if(g.equals("headset")){
                rect.set(cx-r*0.8f,cy-r*0.75f,cx+r*0.8f,cy+r*0.85f);
                c.drawArc(rect,180,180,false,paint);
                paint.setStyle(Paint.Style.FILL);
                rect.set(cx-r*0.95f,cy-r*0.05f,cx-r*0.55f,cy+r*0.75f);c.drawRoundRect(rect,r*0.18f,r*0.18f,paint);
                rect.set(cx+r*0.55f,cy-r*0.05f,cx+r*0.95f,cy+r*0.75f);c.drawRoundRect(rect,r*0.18f,r*0.18f,paint);
            }else if(g.equals("nfc")){
                for(int i=0;i<3;i++){float rr=r*(0.35f+i*0.32f);
                    rect.set(cx-r*0.5f-rr,cy-rr,cx-r*0.5f+rr,cy+rr);
                    c.drawArc(rect,-55,110,false,paint);}
            }else if(g.equals("volume")){
                paint.setStyle(Paint.Style.FILL);
                p.moveTo(cx-r*0.85f,cy-r*0.28f);p.lineTo(cx-r*0.4f,cy-r*0.28f);
                p.lineTo(cx+r*0.05f,cy-r*0.75f);p.lineTo(cx+r*0.05f,cy+r*0.75f);
                p.lineTo(cx-r*0.4f,cy+r*0.28f);p.lineTo(cx-r*0.85f,cy+r*0.28f);
                p.close();c.drawPath(p,paint);paint.setStyle(Paint.Style.STROKE);
                rect.set(cx-r*0.05f,cy-r*0.55f,cx+r*1.05f,cy+r*0.55f);
                c.drawArc(rect,-50,100,false,paint);
            }else if(g.equals("unlock")){
                rect.set(cx-r*0.6f,cy-r*0.05f,cx+r*0.6f,cy+r*0.85f);
                c.drawRoundRect(rect,r*0.2f,r*0.2f,paint);
                rect.set(cx-r*0.38f,cy-r*0.85f,cx+r*0.38f,cy+r*0.25f);
                c.drawArc(rect,180,150,false,paint);
                paint.setStyle(Paint.Style.FILL);c.drawCircle(cx,cy+r*0.4f,r*0.14f,paint);
            }else if(g.equals("vpn")){
                p.moveTo(cx,cy-r*0.9f);p.lineTo(cx+r*0.7f,cy-r*0.55f);
                p.lineTo(cx+r*0.7f,cy+r*0.15f);p.quadTo(cx+r*0.7f,cy+r*0.7f,cx,cy+r*0.95f);
                p.quadTo(cx-r*0.7f,cy+r*0.7f,cx-r*0.7f,cy+r*0.15f);
                p.lineTo(cx-r*0.7f,cy-r*0.55f);p.close();c.drawPath(p,paint);
            }else if(g.equals("net")){
                c.drawCircle(cx,cy,r*0.85f,paint);
                rect.set(cx-r*0.42f,cy-r*0.85f,cx+r*0.42f,cy+r*0.85f);
                c.drawOval(rect,paint);c.drawLine(cx-r*0.85f,cy,cx+r*0.85f,cy,paint);
            }else if(g.equals("power"))drawVectorIcon(c,K_POWER,cx,cy,r,color);
            else drawVectorIcon(c,K_NOTIF,cx,cy,r,color);
            paint.setStyle(Paint.Style.FILL);
        }
        void drawWave(Canvas c,float x,float cy,float widthDp,int color){
            // Now Bar-style equaliser: gradient bars, smooth decay
            float bw=dp(3),gap=dp(2.2f);int bars=7;long t=System.currentTimeMillis()-waveStart;
            for(int i=0;i<bars;i++){
                float phase=(float)Math.sin(t/150.0+i*1.15)*0.5f+0.5f;
                float phase2=(float)Math.sin(t/95.0+i*1.9)*0.5f+0.5f;
                float env=(float)Math.sin(Math.PI*(i+0.5)/bars);
                float hgt=dp(4)+dp(14)*env*(0.3f+0.7f*((phase+phase2)/2f));
                if(!mediaPlaying)hgt=dp(5);
                paint.setColor(blend(color,0xFFFFFFFF,i/(float)(bars-1)*0.45f));
                float bx=x+i*(bw+gap);rect.set(bx,cy-hgt/2,bx+bw,cy+hgt/2);
                c.drawRoundRect(rect,bw/2,bw/2,paint);
            }
        }
        void drawWaveWide(Canvas c,float x,float cy,float width){
            int bars=28;float bw=dp(3.4f);float gap=(width-bars*bw)/(bars-1);
            long t=System.currentTimeMillis()-waveStart;
            for(int i=0;i<bars;i++){
                float env=(float)Math.sin(Math.PI*(i+0.5)/bars);
                float ph=(float)Math.sin(t/130.0+i*0.85)*0.5f+0.5f;
                float ph2=(float)Math.sin(t/80.0+i*1.7)*0.5f+0.5f;
                float hgt=dp(4)+dp(20)*env*(0.25f+0.75f*((ph+ph2)/2f));
                if(!mediaPlaying)hgt=dp(5);
                paint.setColor(alpha(blend(accentCur,0xFFFFFFFF,i/(float)(bars-1)*0.5f),235));
                float bx=x+i*(bw+gap);rect.set(bx,cy-hgt/2,bx+bw,cy+hgt/2);
                c.drawRoundRect(rect,bw/2,bw/2,paint);
            }
        }
        // UI.md §3.2: the ONE wave. frac<0 = indeterminate flowing hills,
        // frac>=0 = filled hills to the edge, muted hills after.
        float compactWaveFrac(Act a){if(!pref("waveform",true))return -2f;
            if(a.kind==K_MEDIA)return pref("waveform",true)?-1f:-2f;
            if(a.kind==K_TIMER)return a.chronoDown?(a.chronoTotal>0?clamp(1f-(float)chronoValueMs(a)/a.chronoTotal,0,1):-1f):(chronoValueMs(a)%60000)/60000f;
            if(a.kind==K_POWER)return battery>=0?battery/100f:-1f;
            if(a.progMax>0&&a.prog>=0)return clamp((float)a.prog/a.progMax,0,1);
            return -2f;
        }
        void drawFlowWave(Canvas c,float x,float yBottom,float width,float height,float frac,int accent){
            long t=System.currentTimeMillis()-waveStart;paint.setAlpha(255);
            Act ca=current();
            boolean live=(ca.kind==K_MEDIA&&mediaPlaying)||(ca.kind==K_TIMER&&ca.chronoRunning)||ca.kind==K_POWER;
            double posPh=ca.kind==K_MEDIA&&ca.dur>0?(double)livePos(ca)/900.0:0;
            float edge=frac>=0?x+width*clamp(frac,0,1):x+width;
            for(int layer=0;layer<3;layer++){
                for(int seg=0;seg<2;seg++){
                    float sx=seg==0?x:edge, ex=seg==0?edge:x+width;
                    if(ex-sx<dp(2))continue;
                    Path hill=hillPath;hill.reset();hill.moveTo(sx,yBottom);
                    float amp=height*(0.45f+layer*0.28f);
                    float base=yBottom-height*(0.18f+layer*0.16f);
                    for(float px=sx;px<=ex;px+=dp(4)){
                        float f=(px-x)/Math.max(1,width);
                        float env=0.45f+0.55f*(float)Math.abs(Math.sin(f*11.0+posPh)*0.65+Math.sin(f*23.0-posPh*0.7)*0.35);
                        float y=base-amp*env*(0.5f+0.5f*(float)Math.sin(f*9.0+layer*1.7-(live?t/620.0:0)+posPh))
                                       -amp*0.45f*env*(0.5f+0.5f*(float)Math.sin(f*17.0-layer*2.3-(live?t/430.0:0)));
                        hill.lineTo(px,y);
                    }
                    hill.lineTo(ex,yBottom);hill.close();
                    int col=blend(accent,layer==0?0xFFFFFFFF:0xFF000000,layer==0?0.35f:layer*0.18f);
                    if(seg==1)col=alpha(0xFFFFFFFF,36+layer*14);
                    paint.setShader(null);
                    paint.setColor(seg==1?col:alpha(col,layer==2?255:190));
                    c.drawPath(hill,paint);paint.setShader(null);
                }
            }
        }
        // Expanded wave band: filled hills + muted track + ring thumb.
        // marker>=0 draws a milestone tick (charging 80%).
        void drawWaveProgress(Canvas c,float x,float cy,float width,float frac,int accent,boolean live,float marker){
            long t=System.currentTimeMillis()-waveStart;
            float f=clamp(frac,0,1),playX=x+width*f;
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(dp(2));paint.setColor(alpha(0xFFFFFFFF,45));
            c.drawLine(playX+dp(8),cy,x+width,cy,paint);
            paint.setStyle(Paint.Style.FILL);
            for(int layer=0;layer<2;layer++){
                Path hill=hillPath;hill.reset();
                float base=cy+dp(6f),amp=dp(layer==0?17f:12f);
                hill.moveTo(x,base);
                for(float px=x;px<=playX;px+=dp(3)){
                    float pf=(px-x)/Math.max(1,width);
                    float y=base-amp*(0.62f+0.38f*(0.5f+0.5f*(float)Math.sin(pf*7.0+layer*1.6-(live?t/520.0:0))))
                                   -amp*0.30f*(0.5f+0.5f*(float)Math.sin(pf*13.0-layer*2.1-(live?t/380.0:0)));
                    hill.lineTo(px,y);
                }
                hill.lineTo(playX,base);hill.close();
                int col=layer==0?blend(accent,0xFFFFFFFF,0.28f):accent;
                paint.setShader(new LinearGradient(x,cy-dp(10),x,base,
                    new int[]{alpha(col,layer==0?215:255),alpha(col,layer==0?175:240)},null,Shader.TileMode.CLAMP));
                c.drawPath(hill,paint);paint.setShader(null);
            }
            if(marker>=0){
                float mx=x+width*clamp(marker,0,1);
                paint.setColor(alpha(0xFFFFFFFF,200));paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(1.6f));c.drawLine(mx,cy-dp(10),mx,cy+dp(7),paint);
                paint.setStyle(Paint.Style.FILL);
                // No numeric label: ETA row already says "To 80%"; a
                // second "80" here overlapped the ETA time.
            }
            paint.setColor(accent);c.drawCircle(playX,cy,dp(7),paint);
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(2.2f));paint.setColor(0xFFFFFFFF);
            c.drawCircle(playX,cy,dp(7),paint);paint.setStyle(Paint.Style.FILL);
        }
        // Charging expanded wave (UI.md §3.2): Pixel-style glowing wavy
        // LINE (mukto reference), not filled hills. Thick sine stroke
        // with layered-alpha glow, muted grey remainder, glowing thumb
        // riding the wave at the fill edge, tick-only target marker.
        // Info stays ours (percent / watts / ETA to system target).
        void drawGlowWaveProgress(Canvas c,float x,float cy,float width,float frac,int accent,boolean live,float marker){
            long t=System.currentTimeMillis()-waveStart;
            float f=clamp(frac,0,1),playX=x+width*f;
            double phase=live?t/650.0:0;
            // muted remainder track (reference grey tail)
            paint.setShader(null);paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(dp(5));paint.setColor(alpha(0xFFFFFFFF,52));
            c.drawLine(x,cy,x+width,cy,paint);
            if(marker>=0){
                float mx=x+width*clamp(marker,0,1);
                paint.setStrokeWidth(dp(1.6f));paint.setColor(alpha(0xFFFFFFFF,190));
                c.drawLine(mx,cy-dp(9),mx,cy+dp(9),paint);
                // No numeric label: ETA row already says "To 80%".
            }
            // sine path to the fill edge
            Path wave=wavePath;wave.reset();
            float amp=dp(3.4f),thumbY=cy;
            for(float px=x;px<=playX;px+=dp(2)){
                float y=cy+amp*(float)Math.sin((px-x)/dp(9.0f)-phase)
                           +dp(1.1f)*(float)Math.sin((px-x)/dp(4.6f)-phase*1.6);
                if(px==x)wave.moveTo(px,y);else wave.lineTo(px,y);
                thumbY=y;
            }
            if(playX<=x){wave.moveTo(x,cy);thumbY=cy;}
            // glow: wide faint layers under a bright core (shadow layers
            // don't render on hardware canvas, so glow is layered alpha)
            int bright=blend(accent,0xFFFFFFFF,0.42f);
            float[] widths={13f,9.5f,6.5f};
            int[] alphas={34,54,92};
            for(int i=0;i<widths.length;i++){
                paint.setStrokeWidth(dp(widths[i]));paint.setColor(alpha(accent,alphas[i]));
                c.drawPath(wave,paint);
            }
            paint.setStrokeWidth(dp(4.6f));
            paint.setShader(new LinearGradient(x,cy,Math.max(playX,x+dp(1)),cy,
                new int[]{accent,bright},null,Shader.TileMode.CLAMP));
            c.drawPath(wave,paint);paint.setShader(null);
            // glowing thumb on the wave
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(alpha(accent,52));c.drawCircle(playX,thumbY,dp(11),paint);
            paint.setColor(alpha(accent,96));c.drawCircle(playX,thumbY,dp(7.5f),paint);
            paint.setColor(bright);c.drawCircle(playX,thumbY,dp(5.2f),paint);
            paint.setColor(0xFFFFFFFF);c.drawCircle(playX,thumbY,dp(2.1f),paint);
            paint.setAlpha(255);
        }
        // Expanded charging (UI.md §4): One UI-native, quiet. Header
        // percent, then ONE small row: watts left, ETA to the system
        // battery-protection target (80% Maximum / full) right, wave below.
        // No temp/voltage/source clutter, no big stat columns.
        void drawPowerExpanded(Canvas c,Act a,float W,float H,float pad){
            text.setTextAlign(Paint.Align.RIGHT);
            drawText(c,a.value,W-pad,pad+dp(30),24f,0xFFFFFFFF,true,dp(110));
            text.setTextAlign(Paint.Align.LEFT);
            double w=battWatts();
            String watt=Double.isNaN(w)?"— W":String.format("%.1f W",Math.abs(w));
            float rowY=pad+dp(72);
            drawText(c,watt,pad,rowY,15f,0xFFFFFFFF,true,dp(110));
            drawText(c,Double.isNaN(w)?"Power unavailable":(w>=0?"Charging power":"Net draw"),pad,rowY+dp(17),11f,0xFF9AA1AD,false,dp(150));
            int target=chargeTarget;
            long eta=-1;
            if(charging&&battEtaFullMs>=0&&battery>=0&&battery<target)
                eta=target>=100?battEtaFullMs:Math.round(battEtaFullMs*(target-battery)/Math.max(1.0,100-battery));
            String etaVal=battery>=target?"Reached":fmtEta(eta);
            String etaLab=(target>=100?"To full":"To "+target+"%")+(battery<target?etaClock(eta):"");
            text.setTextAlign(Paint.Align.RIGHT);
            drawText(c,etaVal,W-pad,rowY,15f,0xFFFFFFFF,true,dp(150));
            drawText(c,etaLab,W-pad,rowY+dp(17),11f,0xFF9AA1AD,false,dp(190));
            text.setTextAlign(Paint.Align.LEFT);
            float f=battery>=0?battery/100f:0;
            if(pref("waveform",true))drawGlowWaveProgress(c,pad,H-dp(24),W-2*pad,f,a.accent,charging,target<100?target/100f:-1f);
        }
        void drawWaveSeek(Canvas c,float x,float cy,float width,float frac){
            int bars=44;float bw=dp(3.2f);float gap=(width-bars*bw)/(bars-1);
            long t=System.currentTimeMillis()-waveStart;
            for(int i=0;i<bars;i++){
                float f=(i+0.5f)/bars;
                // deterministic pseudo-waveform shape per position + live shimmer near playhead
                float shape=0.35f+0.65f*(float)Math.abs(Math.sin(i*1.37)*0.6+Math.sin(i*0.53+1.2)*0.4);
                float live=mediaPlaying?(float)Math.sin(t/140.0+i*0.9)*0.12f:0f;
                float hgt=dp(6)+dp(26)*clamp(shape+live,0.12f,1f);
                boolean played=f<=frac;
                boolean head=Math.abs(f-frac)<0.018f;
                paint.setColor(head?0xFFFFFFFF:played?blend(accentCur,0xFFFFFFFF,f*0.35f):alpha(0xFFFFFFFF,64));
                float bx=x+i*(bw+gap);rect.set(bx,cy-hgt/2,bx+bw,cy+hgt/2);
                c.drawRoundRect(rect,bw/2,bw/2,paint);
            }
        }
        // original little island character with emotions (clean-room)
        void drawCharacter(Canvas c,float cx,float cy,float r){
            long t=System.currentTimeMillis();
            float bob=(float)Math.sin(t/420.0)*dp(1.2f);
            cy+=bob;
            int emo=System.currentTimeMillis()<emotionUntil?emotion:(mediaPlaying?1:charging?2:(battery>=0&&battery<=15?3:0));
            paint.setShader(new LinearGradient(cx-r,cy-r,cx+r,cy+r,
                new int[]{blend(accentCur,0xFFFFFFFF,0.35f),accentCur},null,Shader.TileMode.CLAMP));
            c.drawCircle(cx,cy,r,paint);paint.setShader(null);
            // antenna
            paint.setColor(accentCur);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(1.8f));paint.setStrokeCap(Paint.Cap.ROUND);
            c.drawLine(cx,cy-r*0.92f,cx,cy-r*1.18f,paint);paint.setStyle(Paint.Style.FILL);
            c.drawCircle(cx,cy-r*1.24f,r*0.16f,paint);
            // eyes (blink every ~3.4s)
            boolean blink=(t%3400)<120;
            paint.setColor(0xFF10131A);
            float ex=r*0.36f,ey=cy-r*0.12f;
            if(emo==2){ // love: heart-ish dots bigger
                c.drawCircle(cx-ex,ey,r*0.17f,paint);c.drawCircle(cx+ex,ey,r*0.17f,paint);
            }else if(blink||emo==4){
                paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(1.8f));
                c.drawLine(cx-ex-r*0.14f,ey,cx-ex+r*0.14f,ey,paint);
                c.drawLine(cx+ex-r*0.14f,ey,cx+ex+r*0.14f,ey,paint);paint.setStyle(Paint.Style.FILL);
            }else{
                c.drawCircle(cx-ex,ey,r*0.13f,paint);c.drawCircle(cx+ex,ey,r*0.13f,paint);
                paint.setColor(0xFFFFFFFF);
                c.drawCircle(cx-ex+r*0.05f,ey-r*0.05f,r*0.045f,paint);
                c.drawCircle(cx+ex+r*0.05f,ey-r*0.05f,r*0.045f,paint);
            }
            // mouth by emotion: 0 calm 1 happy 2 love 3 sad 4 sleepy 5 surprised 6 cool
            paint.setColor(0xFF10131A);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(1.9f));paint.setStrokeCap(Paint.Cap.ROUND);
            Path m=new Path();float my=cy+r*0.34f;
            if(emo==1||emo==2){m.moveTo(cx-r*0.3f,my-r*0.08f);m.quadTo(cx,my+r*0.34f,cx+r*0.3f,my-r*0.08f);}
            else if(emo==3){m.moveTo(cx-r*0.26f,my+r*0.18f);m.quadTo(cx,my-r*0.14f,cx+r*0.26f,my+r*0.18f);}
            else if(emo==5){paint.setStyle(Paint.Style.FILL);c.drawCircle(cx,my,r*0.16f,paint);}
            else if(emo==6){m.moveTo(cx-r*0.24f,my);m.lineTo(cx+r*0.28f,my-r*0.06f);}
            else{m.moveTo(cx-r*0.2f,my);m.quadTo(cx,my+r*0.14f,cx+r*0.2f,my);}
            if(emo!=5)c.drawPath(m,paint);
            paint.setStyle(Paint.Style.FILL);
            if(emo==6){ // sunglasses
                paint.setColor(0xFF10131A);
                rect.set(cx-r*0.62f,ey-r*0.2f,cx-r*0.08f,ey+r*0.18f);c.drawRoundRect(rect,r*0.16f,r*0.16f,paint);
                rect.set(cx+r*0.08f,ey-r*0.2f,cx+r*0.62f,ey+r*0.18f);c.drawRoundRect(rect,r*0.16f,r*0.16f,paint);
            }
            // blush
            paint.setColor(0x55FF8FA3);
            c.drawCircle(cx-r*0.58f,cy+r*0.22f,r*0.16f,paint);
            c.drawCircle(cx+r*0.58f,cy+r*0.22f,r*0.16f,paint);
        }
        float bs0(){int b=bubbleSize();return b>0?b:hCur;}
        void drawBubble(Canvas c,float morph){
            if(minimized||queue.size()<2||!pref("bubble_show",true))return;Act next=queue.get((cur+1)%queue.size());
            // Swipe-left emergence: bubble swells + neck thickens while
            // its icon transfers into the pill (fades as it arrives).
            float span=slideSpan>0?slideSpan:wCur;
            float raw=(!expanded&&slideOffset!=0f)?clamp(Math.abs(slideOffset)/Math.max(1f,span),0f,1f):0f;
            float prog=clamp(raw/0.8f,0f,1f);prog=prog*prog*(3f-2f*prog);
            // Swipe-left: bubble is the source - it merges into the pill.
            // Swipe-right: old activity exits into the bubble - it swells.
            float merge=slideOffset<0?(1f-0.5f*prog):(1f+0.14f*(float)Math.sin(prog*Math.PI));
            float pop=1f;long popAge=System.currentTimeMillis()-bubblePopAt;
            if(popAge>=0&&popAge<340){float t=popAge/340f;
                pop=0.55f+0.45f*(1f-(1f-t)*(1f-t)*(1f-t))+0.08f*(float)Math.sin(t*Math.PI)*(1f-t);
                postInvalidateOnAnimation();}
            float fade=clamp(1f-morph/0.25f,0f,1f);
            float bs=bs0()*merge*pop*(0.6f+0.4f*fade),x=bubbleLeft()+(bs0()-bs)/2,y=Math.min(hCur,dp(36)*scalePref("pill_height",100))/2f-bs/2;
            // SAME material as pill body (theme/glass/opacity): opaque
            // black bubble beside a glass pill was the photo mismatch.
            int theme=prefI("theme",0);
            int top=!pref("glass",true)||theme==0?0xFF000000:theme==2?0xFF0A0A0C:theme==3?blend(0xFF101828,accentCur,0.18f):theme==4?blend(0xFF160A24,themeAccent(),0.25f):0xFF000000;
            int bot=!pref("glass",true)||theme==0?0xFF000000:theme==2?0xFF050506:theme==3?0xFF0B1220:theme==4?0xFF0A0618:0xFF000000;
            int ba=(int)(255*scalePref("opacity",100)*scalePref("bubble_opacity",100)*fade);
            paint.setShader(new LinearGradient(0,y,0,y+bs,new int[]{alpha(top,ba),alpha(bot,ba)},null,Shader.TileMode.CLAMP));
            // Symmetric liquid neck: mirrored concave curves top/bottom,
            // centred on pill axis, thickens mid-swipe.
            float cy=y+bs/2f,nh=bs*(0.26f+0.16f*(float)Math.sin(prog*Math.PI));
            float px=wCur-dp(8),bx=x+bs*0.30f,mx=(px+bx)/2f;
            Path neck=new Path();
            neck.moveTo(px,cy-nh);neck.quadTo(mx,cy-nh*0.42f,bx,cy-nh*0.88f);
            neck.lineTo(bx,cy+nh*0.88f);neck.quadTo(mx,cy+nh*0.42f,px,cy+nh);neck.close();
            c.drawPath(neck,paint);
            paint.setShader(new LinearGradient(0,y,0,y+bs,new int[]{alpha(top,ba),alpha(bot,ba)},null,Shader.TileMode.CLAMP));
            c.drawCircle(x+bs/2,y+bs/2,bs/2,paint);paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Math.max(1f,density*0.8f));
            paint.setColor(pref("border",true)?0x33FFFFFF:0x00000000);
            c.drawCircle(x+bs/2,y+bs/2,bs/2-paint.getStrokeWidth()/2,paint);paint.setStyle(Paint.Style.FILL);
            float iconS=bs*0.74f;
            if(slideOffset>=0||prog<0.85f){c.saveLayerAlpha(x,y,x+bs,y+bs,(int)(255*(slideOffset<0?1f-prog/0.85f:1f)));
                drawLead(c,next,x+(bs-iconS)/2,y+(bs-iconS)/2,iconS,iconS/2);c.restore();}
            if(queue.size()>2&&pref("count_badge",true)){paint.setColor(0xFF3B82F6);c.drawCircle(x+bs-dp(2),y+dp(2),dp(10),paint);
                text.setTextAlign(Paint.Align.CENTER);
                drawText(c,"+"+(queue.size()-2),x+bs-dp(2),y+dp(6),10.5f,0xFFFFFFFF,true,dp(20));
                text.setTextAlign(Paint.Align.LEFT);}
        }
        void drawText(Canvas c,String s,float x,float y,float sp,int color,boolean medium,float maxW){
            if(s==null)s="";text.setColor(color);text.setTextSize(dp(sp*scalePref("text_size",100)));
            text.setTypeface(Typeface.create(medium?"sans-serif-medium":"sans-serif",Typeface.NORMAL));
            text.setLetterSpacing(medium?0.005f:0f);
            String out=s;
            if(maxW>0&&text.measureText(out)>maxW){
                while(out.length()>1&&text.measureText(out+"…")>maxW)out=out.substring(0,out.length()-1);
                out=out.trim()+"…";
            }
            c.drawText(out,x,y,text);
        }
        public boolean onTouchEvent(MotionEvent e){
            // Hit-test coords are pill-local: strip the touch padding.
            float x=e.getX()-pillLeft(),y=e.getY()-touchPadT();
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_OUTSIDE:
                    if(expanded&&pref("tap_outside",true)){expanded=false;render(true);}
                    return false;
                case MotionEvent.ACTION_DOWN:
                    // B1: the window is symmetric about the pill, so the mirrored side is empty -
                    // a touch there (or in the animation margin) must not expand the island.
                    if(x<-dp(10)||x>unitWidth()+dp(10)||y<-dp(10)||y>hCur+dp(16)){if(expanded&&pref("tap_outside",true)){expanded=false;render(true);}return false;}
                    h.removeCallbacks(autoMinimize);
                    downX=e.getRawX();downY=e.getRawY();downT=System.currentTimeMillis();
                    swiped=false;longPressed=false;setPressState(true);axisLock=0;thresholdHaptic=false;slideVertical=false;
                    slideVel=0f;lastMoveX=e.getRawX();lastMoveY=e.getRawY();lastMoveT=downT;baseW=wCur;baseH=hCur;slideSpan=expanded?baseH:baseW;
                    // Long-press drag was dead code: runnable existed but
                    // was never scheduled. Schedule it; any axis-locked
                    // swipe cancels it below.
                    h.removeCallbacks(longPress);h.postDelayed(longPress,380);
                    invalidate();return true;
                case MotionEvent.ACTION_MOVE:{
                    float dx=e.getRawX()-downX,dy=e.getRawY()-downY;
                    long now=System.currentTimeMillis();
                    if(now>lastMoveT){slideVel=((expanded?e.getRawY()-lastMoveY:e.getRawX()-lastMoveX))/(now-lastMoveT)*1000f;
                        lastMoveX=e.getRawX();lastMoveY=e.getRawY();lastMoveT=now;}
                    if(dragging){
                        dragX=(int)dx;dragY=(int)Math.max(-dp(4),dy);applyGeometry();
                        int z=zoneAt(e.getRawX(),e.getRawY());
                        if(z!=dragZone){dragZone=z;if(zones!=null)zones.invalidate();}
                        return true;}
                    // Axis lock (mukto photos 2026-12-19): SMALL pill
                    // swipes SIDEWAYS to cycle; EXPANDED card swipes
                    // TOP/BOTTOM (stacked cards). Compact slide-down =
                    // multi-window, compact swipe-up = dismiss/collapse.
                    if(axisLock==0){
                        if(expanded&&queue.size()>1){
                            if(Math.abs(dy)>dp(10)&&Math.abs(dy)>Math.abs(dx)*1.15f)axisLock=2;
                        }else{
                            if(Math.abs(dx)>dp(10)&&Math.abs(dx)>Math.abs(dy)*1.3f)axisLock=1;
                            else if(Math.abs(dy)>dp(12)&&Math.abs(dy)>Math.abs(dx)*1.2f)axisLock=2;
                        }
                        if(expanded&&queue.size()>1&&axisLock==2)slideVertical=true;
                    }
                    if(axisLock!=0)h.removeCallbacks(longPress);
                    // Expanded deep pull-down = multi-window drag (normal
                    // vertical swipe still cycles stacked cards; only a
                    // pull past 150dp converts to zone drag).
                    if(axisLock==1||(axisLock==2&&slideVertical)){
                        // Finger-tracking slide. Single activity = rubber-band.
                        float damp=queue.size()>1?0.92f:0.32f;
                        float raw=slideVertical?dy:dx;
                        float span=slideVertical?baseH:baseW;
                        slideOffset=clamp(raw*damp,-span,span);
                        int dir=slideOffset<0?1:-1;Act nb=neighbor(dir);
                        if(nb!=null){
                            float prog=clamp(Math.abs(slideOffset)/Math.max(1f,span),0f,1f);
                            float nbW=widthFor(nb,expanded,false),nbH=heightFor(nb,expanded,false);
                            wTarget=Math.max(baseW,nbW);hTarget=Math.max(baseH,nbH);   // A1: window sized once for the slide
                            wCur=baseW+(nbW-baseW)*prog;
                            hCur=baseH+(nbH-baseH)*prog;
                            applyGeometry();
                            boolean over=Math.abs(slideOffset)>span*0.28f;
                            if(over&&!thresholdHaptic){thresholdHaptic=true;
                                IslandService.this.haptic(this,HapticFeedbackConstants.CLOCK_TICK);}
                            if(!over)thresholdHaptic=false;
                        }
                        invalidate();return true;
                    }
                    return true;}
                case MotionEvent.ACTION_CANCEL:{
                    setPressState(false);h.removeCallbacks(longPress);
                    if(dragging){dragging=false;dragX=0;dragY=0;dragZone=0;hideZones();applyGeometry();render(true);}
                    else if(slideOffset!=0f)settleSlide(false,slideOffset<0?1:-1);
                    axisLock=0;return true;}
                case MotionEvent.ACTION_UP:{
                    setPressState(false);h.removeCallbacks(longPress);
                    float dx=e.getRawX()-downX,dy=e.getRawY()-downY;
                    if(dragging){endDrag(e.getRawX(),e.getRawY());axisLock=0;return true;}
                    if((axisLock==1||slideVertical)&&slideOffset!=0f){
                        int dir=slideOffset<0?1:-1;
                        float span=slideVertical?baseH:baseW;
                        int swipeAct=prefI("swipe_action",0);
                        if(!expanded&&swipeAct==1&&Math.abs(slideOffset)>span*0.28f&&mediaCtl!=null){
                            if(dir>0)mediaCtl.getTransportControls().skipToNext();else mediaCtl.getTransportControls().skipToPrevious();
                            settleSlide(false,dir);axisLock=0;return true;}
                        if(!expanded&&swipeAct==2&&Math.abs(slideOffset)>span*0.28f){
                            slideOffset=0f;dismissCurrent();axisLock=0;return true;}
                        boolean commit=queue.size()>1&&(Math.abs(slideOffset)>span*0.28f
                            ||(Math.abs(slideVel)>650f&&Math.signum(slideVel)==Math.signum(slideOffset)&&Math.abs(slideOffset)>dp(18)));
                        settleSlide(commit,dir);axisLock=0;return true;
                    }
                    if(axisLock==2&&dy<-dp(34)&&!slideVertical){
                        // Swipe up: expanded collapses (video). Compact
                        // minimizes out of the way; swipe up again while
                        // minimized hides until the next event.
                        if(expanded){expanded=false;render(true);}
                        else if(!minimized)minimizeNow();
                        else hideUntilEvent();
                        axisLock=0;return true;
                    }
                    axisLock=0;
                    if(queue.size()>1&&!expanded&&x>wCur+bubbleGap()/2f){slideSpan=wCur;slideOffset=-dp(2);settleSlide(true,1);return true;}
                    if(expanded){handleExpandedTap(x,y);return true;}
                    if(System.currentTimeMillis()-downT<400){IslandService.this.haptic(this,HapticFeedbackConstants.VIRTUAL_KEY);
                        if(minimized){restoreFromMinimize();render(true);}
                        else if(prefI("tap_action",0)==1&&dragHasApp())openApp(false);else{expanded=!expanded;peeking=false;render(true);}}
                    return true;}
            }
            return true;
        }
        void openTorchBrightness(){
            try{Intent i=new Intent(getContext(),MainActivity.class);i.putExtra("torch",true);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);getContext().startActivity(i);}catch(Exception ignored){}}
        boolean handleCompactMediaTap(float x,float y){
            float cy=hCur/2f,W=wCur;
            if(dist(x,y,W-dp(78),cy)<dp(17)){if(mediaCtl!=null)mediaCtl.getTransportControls().skipToPrevious();return true;}
            if(dist(x,y,W-dp(48),cy)<dp(18)){
                if(mediaCtl!=null){if(mediaPlaying)mediaCtl.getTransportControls().pause();else mediaCtl.getTransportControls().play();schedulePoll(300);}
                else{mediaPlaying=!mediaPlaying;invalidate();}
                return true;}
            if(dist(x,y,W-dp(20),cy)<dp(17)){if(mediaCtl!=null)mediaCtl.getTransportControls().skipToNext();return true;}
            return false;
        }
        boolean handleExpandedTap(float x,float y){
            Act a=current();float W=wCur,H=hCur;
            if(a.kind==K_MEDIA){
                if(pref("character",false)&&dist(x,y,W-dp(38),dp(40))<dp(28)){
                    emotion=(emotion+1)%7;emotionUntil=System.currentTimeMillis()+2600;invalidate();return true;}
                float cy=H-dp(36),cx=W/2f;
                // + and cast/output: no MediaSession like/route API in
                // prototype, so they open the playing app (honest action,
                // not a dead button).
                if(dist(x,y,dp(33),cy)<dp(24)||dist(x,y,W-dp(34),cy)<dp(24)){openApp(false);return true;}
                if(dist(x,y,cx-dp(92),cy)<dp(28)){if(mediaCtl!=null)mediaCtl.getTransportControls().skipToPrevious();return true;}
                if(dist(x,y,cx,cy)<dp(32)){
                    if(mediaCtl!=null){if(mediaPlaying)mediaCtl.getTransportControls().pause();else mediaCtl.getTransportControls().play();schedulePoll(300);}
                    else{mediaPlaying=!mediaPlaying;invalidate();}
                    return true;}
                if(dist(x,y,cx+dp(92),cy)<dp(28)){if(mediaCtl!=null)mediaCtl.getTransportControls().skipToNext();return true;}
                float sy=H-dp(80);
                float sy2=H-dp(104);if(Math.abs(y-sy2)<dp(24)&&x>dp(18)&&x<W-dp(18)&&mediaCtl!=null&&a.dur>0){
                    long target=(long)((x-dp(18))/(W-dp(36))*a.dur);mediaCtl.getTransportControls().seekTo(target);a.pos=target;a.posAt=SystemClock.elapsedRealtime();invalidate();return true;}
                if(y<dp(92)&&x<W-dp(70)){openApp(false);return true;} // art/title only
                expanded=false;render(true);return true;
            }
            if(a.kind==K_TIMER&&a.actLabels!=null&&a.actLabels.length>0){
                // Video corners: secondary (Lap/Cancel) bottom-left,
                // primary (Stop/Pause/Resume) top-right.
                int n=Math.min(a.actLabels.length,3);
                for(int i=0;i<n;i++){
                    String lb=a.actLabels[i].toLowerCase();
                    boolean primary=lb.contains("stop")||lb.contains("pause")||lb.contains("resume");
                    boolean hit=primary?(x>W-dp(120)&&y<dp(56)):(x<dp(120)&&y>H-dp(56));
                    if(hit){try{if(a.actIntents!=null&&a.actIntents[i]!=null)a.actIntents[i].send();}catch(Exception ignored){}
                        IslandService.this.haptic(this,HapticFeedbackConstants.VIRTUAL_KEY);
                        h.removeCallbacks(autoCollapse);h.postDelayed(autoCollapse,7000);return true;}}
                if(y<dp(80)&&x<W-dp(120)){if("torch".equals(a.id)){openTorchBrightness();expanded=false;render(true);return true;}
            if(a.open!=null){try{a.open.send();}catch(Exception ignored){}}expanded=false;render(true);return true;}
                expanded=false;render(true);return true;
            }
            if(a.kind==K_NOTIF&&y>H-dp(54)){
                // chips row hit-test mirrors drawNotifActions layout
                float cx2=dp(18);text.setTextSize(dp(12.5f));
                if(a.actLabels!=null)for(int i=0;i<Math.min(4,a.actLabels.length);i++){
                    float w=Math.min(dp(150),text.measureText(a.actLabels[i])+dp(26));
                    if(x>=cx2&&x<=cx2+w){try{if(a.actIntents[i]!=null)a.actIntents[i].send();}catch(Exception ignored){}
                        expanded=false;render(true);return true;}cx2+=w+dp(8);}
                for(String ch:replyChips(a)){
                    float w=Math.min(dp(150),text.measureText(ch)+dp(26));
                    if(x>=cx2&&x<=cx2+w){if(sendReply(a,ch)){expanded=false;removeById(a.id);}return true;}cx2+=w+dp(8);}
                if(a.replyIntent!=null&&x>=cx2){openReplyKeyboard(a);return true;}
                return true;
            }
            if(pref("character",false)&&dist(x,y,W-dp(38),dp(40))<dp(28)){
                emotion=(emotion+1)%7;emotionUntil=System.currentTimeMillis()+2600;invalidate();return true;}
            if("torch".equals(a.id)){openTorchBrightness();expanded=false;render(true);return true;}
            if(a.open!=null){try{a.open.send();}catch(Exception ignored){}}
            expanded=false;render(true);return true;
        }
        float dist(float x1,float y1,float x2,float y2){float dx=x1-x2,dy=y1-y2;return (float)Math.sqrt(dx*dx+dy*dy);}
    }
}
