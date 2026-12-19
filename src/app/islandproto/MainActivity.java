package app.islandproto;

import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public class MainActivity extends Activity {
    SharedPreferences prefs;float d;
    FrameLayout pvStage;TextView pvCaption; // v0.65 sticky live preview
    int dp(float v){return (int)(v*d+0.5f);}
    protected void onCreate(Bundle b){
        super.onCreate(b);d=getResources().getDisplayMetrics().density;
        prefs=getSharedPreferences("island",MODE_PRIVATE);
        if(!prefs.contains("v29defaults"))prefs.edit().putBoolean("character",false).putBoolean("wide",false).putBoolean("v29defaults",true).apply();
        if(checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED||checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT)!=android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS,android.Manifest.permission.BLUETOOTH_CONNECT},1);
        if(getIntent().getBooleanExtra("reply",false)&&IslandService.replyAct!=null){replyUi();return;}
        if(getIntent().getBooleanExtra("torch",false)){torchUi();return;}
        int appTheme=prefs.getInt("app_theme",0);
        LinearLayout outer=new LinearLayout(this);outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackgroundColor(appTheme==1?0xFFF2F4F7:appTheme==2?0xFF000000:0xFF0B0C0E);
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(appTheme==1?0xFFF2F4F7:appTheme==2?0xFF000000:0xFF0B0C0E);
        scroll.setFillViewport(true);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22),dp(28),dp(22),dp(36));
        // centred readable column on tablet landscape, full width on phone
        FrameLayout wrap=new FrameLayout(this);
        int colW=Math.min(getResources().getDisplayMetrics().widthPixels,dp(640));
        FrameLayout.LayoutParams rlp=new FrameLayout.LayoutParams(colW,-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL);
        wrap.addView(root,rlp);scroll.addView(wrap);

        TextView eyebrow=text("ONE UI PORT",12,0xFF8AB4F8,true);eyebrow.setLetterSpacing(0.14f);root.addView(eyebrow);
        int appLang=prefs.getInt("app_lang",0);
        TextView title=text(appLang==1?"الجزيرة الديناميكية":appLang==2?"डायनामिक आइलैंड":"Dynamic Island",34,prefs.getInt("app_theme",0)==1?0xFF111318:0xFFFFFFFF,true);title.setPadding(0,dp(4),0,dp(4));root.addView(title);
        TextView sub=text("Live activities in a floating pill. Tap to expand, swipe to cycle.",15,0xFFA7ADB8,false);
        sub.setLineSpacing(0,1.25f);root.addView(sub);

        EditText search=new EditText(this);search.setHint("Search settings — try opacity, glow, quiet");
        search.setTextColor(0xFFFFFFFF);search.setHintTextColor(0xFF7C838F);search.setTextSize(15);
        GradientDrawable sg=new GradientDrawable();sg.setColor(0xFF17191D);sg.setCornerRadius(dp(18));search.setBackground(sg);
        search.setPadding(dp(18),dp(14),dp(18),dp(14));
        LinearLayout.LayoutParams slp=new LinearLayout.LayoutParams(-1,-2);slp.setMargins(0,dp(14),0,dp(2));search.setLayoutParams(slp);
        root.addView(search);
        search.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence c,int a,int b,int d){}
            public void onTextChanged(CharSequence c,int a,int b,int d){filterSettings(root,c.toString().trim().toLowerCase());}
            public void afterTextChanged(android.text.Editable e){}});
        root.addView(section("Setup"));
        LinearLayout setup=card();
        setup.addView(actionRow("Overlay permission","Draw the island over other apps",v->startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())))));
        setup.addView(divider());
        setup.addView(actionRow("Notification access","Media, timer and live notifications",v->startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))));
        setup.addView(divider());
        setup.addView(actionRow("Usage access","Hide media island while its app is open",v->startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))));
        root.addView(setup);

        root.addView(section("Show for"));
        LinearLayout show=card();
        addSwitch(show,"Media","Album art, waveform and controls","media",true);
        addSwitch(show,"Notifications","Live and incoming notifications","notifications",true);
        addSwitch(show,"Charging & battery","Percent, watts and charge ETA","charging",true);
        addSwitch(show,"Timer & stopwatch","Clock timer/stopwatch pill and card","act_timer",true);
        addSwitch(show,"Navigation","Maps/Waze/OsmAnd live directions","act_nav",true);
        addSwitch(show,"Calls","Incoming/ongoing call pill and actions","act_call",true);
        addSwitch(show,"Downloads & progress","Download/upload progress wave","act_downloads",true);
        addSwitch(show,"Delivery & rides","Live order/ride status from notifications","act_delivery",true);
        addSwitch(show,"Low battery warning","Peek at 20% and 10% while not charging","act_lowbatt",true);
        addSwitch(show,"Flashlight","Pill while torch is on","act_flashlight",true);
        addSwitch(show,"Recording / mic / camera","REC timer and privacy dots","act_recording",true);
        addSwitch(show,"Calendar countdown","Next event countdown and Join","act_calendar",false);
        root.addView(show);

        root.addView(section("Glimpses"));
        LinearLayout gl=card();
        addSwitch(gl,"Bluetooth & headphones","Earbuds/headphones connect + battery if reported","glimpse_bt",true);
        addSwitch(gl,"System glimpses","Offline/online, airplane, hotspot, NFC","glimpse_system",true);
        addSwitch(gl,"Silent notifications","Show silent/low-importance notifications","silent_notifs",false);
        addSwitch(gl,"Offline / back online","Network lost and restored peek","glimpse_net",true);
        addSwitch(gl,"Airplane mode","Radios on/off peek","glimpse_airplane",true);
        addSwitch(gl,"Hotspot","Hotspot on/off peek","glimpse_hotspot",true);
        addSwitch(gl,"NFC","NFC on/off peek","glimpse_nfc",true);
        addSwitch(gl,"Do Not Disturb / silent / vibrate","Ringer mode peek","glimpse_dnd",true);
        addSwitch(gl,"Wi-Fi connect / drop","Wi-Fi state peek","glimpse_wifi",true);
        addSwitch(gl,"VPN","VPN on/off peek","glimpse_vpn",false);
        addSwitch(gl,"Unlock","Unlock bloom peek","glimpse_unlock",false);
        addSwitch(gl,"Volume","Volume change peek","glimpse_volume",true);
        root.addView(gl);
        java.util.Set<String> seen=prefs.getStringSet("seen_apps",new java.util.HashSet<>());
        if(!seen.isEmpty()){
            root.addView(section("Block notifications by app"));
            LinearLayout bl=card();int shown=0;
            for(String pkg:new java.util.TreeSet<>(seen)){
                if(pkg.equals(getPackageName()))continue;shown++;
                String label=pkg;try{label=getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg,0)).toString();}catch(Exception ignored){}
                addSwitch(bl,label,pkg,"block_"+pkg,false);
            }
            root.addView(bl);
        }
        root.addView(section("Appearance"));
        LinearLayout look=card();
        addSwitch(look,"Frosted glass","Off = pure black card","glass",true);
        addSwitch(look,"Adaptive colour","Tint accents from album art","adaptive",true);
        addSwitch(look,"Waveform","Flowing wave progress, system-wide","waveform",true);
        addSwitch(look,"Character","Little island buddy with emotions","character",false);
        addSwitch(look,"Wide pill","Longer compact island","wide",false);
        root.addView(look);

        root.addView(section("Customize — Appearance"));
        LinearLayout ap=card();
        addChoice(ap,"Island theme","Black, glass, minimal, Samsung, RGB","theme",new String[]{"Classic Black","Glass","Minimal","Samsung","RGB Gaming"},0);
        addChoice(ap,"Accent colour","Adaptive from album art or fixed colour","accent_choice",new String[]{"Adaptive (album art)","Blue","Green","Amber","Pink","White"},0);
        addSlider(ap,"Pill width","Compact island width","pill_width",80,140,100,"%");
        addSlider(ap,"Pill height","Compact island height","pill_height",80,140,100,"%");
        addSlider(ap,"Corner roundness","Pill corner radius","corner",0,30,19,"dp");
        addSlider(ap,"Opacity","Pill background opacity","opacity",40,100,100,"%");
        addSwitch(ap,"Accent glow","Glow outline around the island","glow",false);
        addSlider(ap,"Glow strength","How strong the glow is","glow_strength",10,100,60,"%");
        addSwitch(ap,"Border outline","Thin outline around pill and card","border",true);
        addSlider(ap,"Text size","Island text size","text_size",80,130,100,"%");
        addSlider(ap,"Animation speed","Spring morph speed","anim_speed",50,200,100,"%");
        addSlider(ap,"Card / pop-up width","Expanded card width","card_width",70,110,100,"%");
        root.addView(ap);

        root.addView(section("Customize — Placement"));
        LinearLayout pl=card();
        addChoice(pl,"Placement","Smart tuck overlaps the status bar so the pill blocks less of the app","placement_mode",new String[]{"Smart tuck (top centre)","Below status bar","Top left","Top right"},0);
        addSlider(pl,"Auto-minimize after","Compact pill shrinks out of the way; 0 = never","auto_minimize_secs",0,30,6,"s");
        addChoice(pl,"Minimized style","What the pill becomes when minimized","minimized_style",new String[]{"Icon + value","Icon only","Hidden until next event"},0);
        addChoice(pl,"Shape preset","Small, normal, large, wide, tall","shape_preset",new String[]{"Small","Normal","Large","Wide","Tall"},1);
        addSwitch(pl,"Auto centre","Keep pill exactly top-centre","auto_center",true);
        addSlider(pl,"Left / right position","Used when auto centre is off","offset_x",-80,80,0,"dp");
        addSlider(pl,"Up / down position","Distance below status bar","offset_y",-10,80,0,"dp");
        addSwitch(pl,"Side bubble","Connecting bubble for next activity","bubble_show",true);
        addSlider(pl,"Bubble size","Side bubble diameter","bubble_size",24,52,36,"dp");
        addSlider(pl,"Bubble gap","Gap between pill and bubble","bubble_gap",0,24,2,"dp");
        root.addView(pl);

        root.addView(section("Customize — Card & banner"));
        LinearLayout cb=card();
        addSlider(cb,"Card corner","Expanded card corner radius","card_corner",8,44,28,"dp");
        addSlider(cb,"Card opacity","Expanded card opacity","card_opacity",40,100,100,"%");
        addSlider(cb,"Message lines","Lines of message text in card","message_lines",1,6,3,"");
        addSlider(cb,"Banner width","Peek banner width","banner_width",70,120,100,"%");
        addSlider(cb,"Banner height","Peek banner height","banner_height",70,140,100,"%");
        addSlider(cb,"Bubble opacity","Side bubble opacity","bubble_opacity",30,100,100,"%");
        addSwitch(cb,"Glow flash on pop-up","Accent flash when a peek arrives","glow_flash",true);
        addSlider(cb,"Glow flash time","Flash duration","glow_flash_ms",200,2500,900,"ms");
        addSwitch(cb,"Banner second line","Show sub-text in peek banner","banner_second",true);
        addSwitch(cb,"Count badge","Show +N badge on bubble","count_badge",true);
        root.addView(cb);

        root.addView(section("Customize — Behaviour"));
        LinearLayout bh=card();
        addSlider(bh,"Pop-up show time","How long a peek stays big","peek_secs",1,10,4,"s");
        addSlider(bh,"Auto-collapse card","0 = never auto-collapse","autocollapse_secs",0,30,7,"s");
        addChoice(bh,"Tap pill","Expand card or open app","tap_action",new String[]{"Expand","Open app"},0);
        addChoice(bh,"Swipe left / right","Cycle activities or skip track","swipe_action",new String[]{"Cycle activities","Next / previous track","Dismiss / hide"},0);
        addSwitch(bh,"Haptic feedback","Vibration on tap and swipe","haptics",true);
        addSwitch(bh,"Reduced motion","No spring overshoot","reduced_motion",false);
        addSwitch(bh,"Hide in landscape","No island in landscape","hide_landscape",false);
        addSwitch(bh,"Hide in fullscreen / games","Hide during immersive apps","hide_fullscreen",true);
        addSwitch(bh,"Tap outside to close","Collapse card on outside tap","tap_outside",true);
        addSwitch(bh,"Quiet hours","No peeks during quiet hours","quiet_hours",false);
        addSlider(bh,"Quiet hours start","Hour (24h)","quiet_start",0,23,23,"");
        addSlider(bh,"Quiet hours end","Hour (24h)","quiet_end",0,23,7,"");
        addSwitch(bh,"Keep pill while music paused","Paused media stays in island","keep_paused",true);
        addSwitch(bh,"Open card on song change","Expand when track changes","open_on_song",false);
        addChoice(bh,"Show when","Unlocked, screen on, or always","show_when",new String[]{"Unlocked","Screen on","Always"},0);
        addSwitch(bh,"Only on home screen","Hide island inside other apps","home_only",false);
        addSwitch(bh,"Hide in this app","No island over island settings","hide_own_app",false);
        addSwitch(bh,"Swipe also clears notification","Dismiss removes it from shade too","swipe_clear_notif",false);
        addSwitch(bh,"Start on boot","Island returns after reboot","start_on_boot",true);
        addSwitch(bh,"Apple-style music card","Thin seek, no bottom hills","apple_music",false);
        root.addView(bh);

        root.addView(section("Idle pill (off by default)"));
        LinearLayout idl=card();
        addSwitch(idl,"Idle pill","Show a small pill when nothing runs","idle_pill",false);
        addSwitch(idl,"Show time","Clock in idle pill","idle_time",true);
        addSwitch(idl,"Show battery","Battery % in idle pill","idle_battery",true);
        addSwitch(idl,"Show date","Date in idle pill","idle_date",false);
        addSwitch(idl,"Show next alarm","Next alarm in idle pill","idle_alarm",false);
        addSwitch(idl,"Show unread count","Unread notifications in idle pill","idle_unread",false);
        addSwitch(idl,"Show next calendar event","Needs calendar permission","idle_calendar",false);
        root.addView(idl);

        root.addView(section("App"));
        LinearLayout appc=card();
        addChoice(appc,"Settings theme","Dark, light or AMOLED settings","app_theme",new String[]{"Dark","Light","AMOLED"},0);
        addChoice(appc,"Language","Settings language","app_lang",new String[]{"English","Arabic","Hindi"},0);
        appc.addView(divider());
        appc.addView(actionRow("Backup settings","Copy all settings to clipboard",v->backupSettings()));
        appc.addView(divider());
        appc.addView(actionRow("Restore settings","Restore from clipboard backup",v->restoreSettings()));
        appc.addView(divider());
        appc.addView(actionRow("Reset everything","All island settings back to defaults",v->{prefs.edit().clear().apply();if(IslandService.inst!=null)IslandService.inst.render(true);recreate();}));
        root.addView(appc);

        root.addView(section("Test on the real island"));
        LinearLayout tc=card();
        tc.addView(actionRow("Test charging peek","Fire a charging peek now",v->startIsland("peek")));
        tc.addView(divider());
        tc.addView(actionRow("Test expand","Expand the current activity",v->startIsland("expand")));
        tc.addView(divider());
        tc.addView(actionRow("Minimize now","Shrink the pill out of the way (tap it to restore)",v->startIsland("minimize")));
        tc.addView(divider());
        tc.addView(actionRow("Hide until next event","Swipe up on the pill does the same",v->startIsland("hide")));
        root.addView(tc);

        Button start=primary("Start island");start.setOnClickListener(v->startIsland(null));root.addView(start);
        Button peek=secondary("Test charging peek");peek.setOnClickListener(v->startIsland("peek"));root.addView(peek);
        Button stop=secondary("Stop island");stop.setOnClickListener(v->{prefs.edit().putBoolean("island_enabled",false).apply();stopService(new Intent(this,IslandService.class));});root.addView(stop);
        String ver="";try{ver=getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(Exception ignored){}
        TextView note=text("Native prototype v"+ver+" · ROM build will pre-grant access and suppress the stock capsule.",12.5f,0xFF7C838F,false);
        note.setGravity(Gravity.CENTER);note.setPadding(dp(12),dp(18),dp(12),0);root.addView(note);
        outer.addView(preview());
        outer.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        setContentView(outer);refreshPreview();
        String auto=getIntent().getStringExtra("auto");
        if(auto!=null&&Settings.canDrawOverlays(this))startIsland(auto.equals("start")?null:auto);
    }
    void torchUi(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24),dp(36),dp(24),dp(24));root.setBackgroundColor(0xFF0B0C0E);
        root.addView(text("Flashlight",26,0xFFFFFFFF,true));
        root.addView(text("Brightness (Android 13+ torch strength)",14,0xFF9AA1AD,false));
        SeekBar sb=new SeekBar(this);sb.setMax(100);sb.setProgress(prefs.getInt("torch_level",60));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int pr,boolean u){prefs.edit().putInt("torch_level",pr).apply();setTorchLevel(pr);}
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){}});
        root.addView(sb);
        Button off=secondary("Turn off");off.setOnClickListener(v->{setTorchLevel(0);finish();});root.addView(off);
        Button close=primary("Done");close.setOnClickListener(v->finish());root.addView(close);
        setContentView(root);}
    void setTorchLevel(int pct){
        try{android.hardware.camera2.CameraManager cm=getSystemService(android.hardware.camera2.CameraManager.class);
            for(String id:cm.getCameraIdList()){
                android.hardware.camera2.CameraCharacteristics ch=cm.getCameraCharacteristics(id);
                Boolean flash=ch.get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE);
                if(flash!=null&&flash){
                    if(pct<=0)cm.setTorchMode(id,false);
                    else{Integer max=ch.get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL);
                        if(max!=null&&max>1)cm.turnOnTorchWithStrengthLevel(id,Math.max(1,Math.round(max*pct/100f)));
                        else cm.setTorchMode(id,true);}
                    break;}}
        }catch(Exception e){Toast.makeText(this,"Torch failed: "+e.getMessage(),Toast.LENGTH_SHORT).show();}}
    void replyUi(){
        IslandService.Act a=IslandService.replyAct;
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24),dp(36),dp(24),dp(24));root.setBackgroundColor(0xFF0B0C0E);
        root.addView(text("Reply",26,0xFFFFFFFF,true));
        root.addView(text(a.title,16,0xFFC9CED6,true));
        if(a.fullText!=null)root.addView(text(a.fullText,14,0xFF9AA1AD,false));
        EditText et=new EditText(this);et.setHint("Message");et.setTextColor(0xFFFFFFFF);
        et.setHintTextColor(0xFF7C838F);et.setTextSize(16);et.setSingleLine(false);
        LinearLayout.LayoutParams elp=new LinearLayout.LayoutParams(-1,dp(96));elp.setMargins(0,dp(20),0,dp(12));
        root.addView(et,elp);
        Button send=primary("Send");send.setOnClickListener(v->{
            String msg=et.getText().toString().trim();
            boolean ok=false;
            if(!msg.isEmpty()&&IslandService.inst!=null)ok=IslandService.inst.view.sendReply(a,msg);
            Toast.makeText(this,ok?"Reply sent":"Reply failed",Toast.LENGTH_SHORT).show();
            if(ok&&IslandService.inst!=null)IslandService.inst.removeById(a.id);
            IslandService.replyAct=null;finish();});
        root.addView(send);
        Button cancel=secondary("Cancel");cancel.setOnClickListener(v->{IslandService.replyAct=null;finish();});
        root.addView(cancel);
        setContentView(root);
        et.requestFocus();
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
    }
    // v0.65: sticky LIVE preview. mukto 2026-12-19: editing sliders showed
    // nothing (island idle-hidden over settings), so size changes were
    // invisible. This header stays pinned above the scroll list and
    // re-renders from prefs on every slider/toggle/choice change.
    View preview(){
        LinearLayout head=new LinearLayout(this);head.setOrientation(LinearLayout.VERTICAL);
        head.setPadding(dp(16),dp(12),dp(16),dp(8));
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);
        TextView lab=text("LIVE PREVIEW — changes show here instantly",11.5f,0xFF8AB4F8,true);lab.setLetterSpacing(0.08f);
        row.addView(lab,new LinearLayout.LayoutParams(0,-2,1f));
        TextView test=text("Show test island ›",13,0xFF8AB4F8,true);test.setPadding(dp(10),dp(6),dp(2),dp(6));
        test.setOnClickListener(v->startIsland("testpreview"));
        row.addView(test);head.addView(row);
        pvStage=new FrameLayout(this);
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xFF172554,0xFF0F172A,0xFF111827});
        bg.setCornerRadius(dp(24));pvStage.setBackground(bg);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(172));lp.setMargins(0,dp(8),0,dp(4));
        head.addView(pvStage,lp);
        pvCaption=text("",12,0xFF9AA1AD,false);pvCaption.setGravity(Gravity.CENTER);
        head.addView(pvCaption);
        return head;
    }
    int pvAlpha(int pct){return Math.max(0,Math.min(255,Math.round(255*pct/100f)));}
    GradientDrawable pvBg(int cornerDp,int opacityPct,boolean card){
        int theme=prefs.getInt("theme",0);boolean glass=prefs.getBoolean("glass",true);
        int base=!glass?0x000000:theme==1?0x2A2E36:theme==2?0x101114:theme==3?0x14202E:0x000000;
        GradientDrawable g=new GradientDrawable();
        if(theme==4){g=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xFF1A0533,0xFF000000,0xFF03202B});}
        else g.setColor((pvAlpha(opacityPct)<<24)|base);
        g.setCornerRadius(dp(cornerDp));
        int accent=new int[]{0xFF38BDF8,0xFF6EA8FF,0xFF34D399,0xFFFBBF24,0xFFF472B6,0xFFFFFFFF}[Math.max(0,Math.min(5,prefs.getInt("accent_choice",0)))];
        if(prefs.getBoolean("glow",false))g.setStroke(Math.max(1,dp(3f*prefs.getInt("glow_strength",60)/100f)),accent);
        else if(prefs.getBoolean("border",true))g.setStroke(Math.max(1,dp(1)),0x55FFFFFF);
        return g;
    }
    void refreshPreview(){
        if(pvStage==null)return;
        pvStage.removeAllViews();
        float ts=prefs.getInt("text_size",100)/100f;
        int[] presetW={-24,0,28,52,0},presetH={-4,0,4,0,10};
        int pr=Math.max(0,Math.min(4,prefs.getInt("shape_preset",1)));
        int pillW=Math.round((176+(prefs.getBoolean("wide",false)?24:0)+presetW[pr])*prefs.getInt("pill_width",100)/100f);
        int pillH=Math.round((36+presetH[pr])*prefs.getInt("pill_height",100)/100f);
        int stageW=Math.min(getResources().getDisplayMetrics().widthPixels-dp(32),dp(640));
        // compact pill + side bubble, centred as one unit (offset_x shifts it)
        LinearLayout unit=new LinearLayout(this);unit.setOrientation(LinearLayout.HORIZONTAL);unit.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout pill=new LinearLayout(this);pill.setOrientation(LinearLayout.HORIZONTAL);pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(dp(5),dp(4),dp(14),dp(4));
        pill.setBackground(pvBg(prefs.getInt("corner",19),prefs.getInt("opacity",100),false));
        int artSz=Math.max(dp(18),dp(pillH)-dp(10));
        TextView art=text("♪",Math.max(11,15*ts),0xFFFFFFFF,true);art.setGravity(Gravity.CENTER);
        GradientDrawable ag=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xFF0EA5E9,0xFF7C3AED});
        ag.setCornerRadius(dp(Math.max(6,prefs.getInt("corner",19)-5)));art.setBackground(ag);
        pill.addView(art,new LinearLayout.LayoutParams(artSz,artSz));
        TextView pt=text("Preview song",13.5f*ts,0xFFFFFFFF,true);pt.setSingleLine(true);
        pt.setPadding(dp(9),0,0,0);pill.addView(pt,new LinearLayout.LayoutParams(0,-2,1f));
        if(prefs.getBoolean("waveform",true)){
            TextView wv=text("▂▅▇▅▃",13*ts,0xFF38BDF8,true);wv.setPadding(dp(6),0,0,0);pill.addView(wv);}
        unit.addView(pill,new LinearLayout.LayoutParams(dp(pillW),dp(pillH)));
        if(prefs.getBoolean("bubble_show",true)){
            int bs=prefs.getInt("bubble_size",36);
            TextView bub=text("◷",14*ts,0xFFF59E0B,true);bub.setGravity(Gravity.CENTER);
            GradientDrawable bd=new GradientDrawable();bd.setShape(GradientDrawable.OVAL);
            bd.setColor((pvAlpha(prefs.getInt("bubble_opacity",100))<<24));bd.setStroke(Math.max(1,dp(1)),0x55FFFFFF);
            bub.setBackground(bd);
            LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(dp(bs),dp(bs));
            bl.leftMargin=dp(prefs.getInt("bubble_gap",2));unit.addView(bub,bl);
        }
        FrameLayout.LayoutParams up=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL);
        up.topMargin=dp(14)+dp(Math.max(-8,Math.min(30,prefs.getInt("offset_y",0)/2)));
        if(!prefs.getBoolean("auto_center",true))up.leftMargin=dp(prefs.getInt("offset_x",0));
        pvStage.addView(unit,up);
        // expanded card below, scaled like the real card (460dp cap -> fit stage)
        int cardW=Math.min(stageW-dp(24),Math.round(dp(340)*prefs.getInt("card_width",100)/100f));
        LinearLayout cardL=new LinearLayout(this);cardL.setOrientation(LinearLayout.VERTICAL);
        cardL.setPadding(dp(16),dp(12),dp(16),dp(12));
        cardL.setBackground(pvBg(prefs.getInt("card_corner",28),prefs.getInt("card_opacity",100),true));
        LinearLayout cr=new LinearLayout(this);cr.setOrientation(LinearLayout.HORIZONTAL);cr.setGravity(Gravity.CENTER_VERTICAL);
        TextView cart=text("♪",18*ts,0xFFFFFFFF,true);cart.setGravity(Gravity.CENTER);
        GradientDrawable cag=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xFF0EA5E9,0xFF7C3AED});
        cag.setCornerRadius(dp(12));cart.setBackground(cag);
        cr.addView(cart,new LinearLayout.LayoutParams(dp(44),dp(44)));
        LinearLayout ct=new LinearLayout(this);ct.setOrientation(LinearLayout.VERTICAL);ct.setPadding(dp(12),0,0,0);
        ct.addView(text("Preview song",16*ts,0xFFFFFFFF,true));
        ct.addView(text("Preview artist · expanded card",12.5f*ts,0xFFC9CED6,false));
        cr.addView(ct,new LinearLayout.LayoutParams(0,-2,1f));
        cr.addView(text("❚❚",15*ts,0xFFFFFFFF,true));
        cardL.addView(cr);
        if(prefs.getBoolean("waveform",true)){
            TextView seek=text("●━━━━▂▅▇▅▃▂▅━━━━",12*ts,0xFF38BDF8,true);seek.setPadding(0,dp(8),0,0);cardL.addView(seek);}
        FrameLayout.LayoutParams cp2=new FrameLayout.LayoutParams(cardW,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        cp2.bottomMargin=dp(12);pvStage.addView(cardL,cp2);
        if(pvCaption!=null)pvCaption.setText("Pill "+pillW+"×"+pillH+"dp · card "+Math.round(cardW/d)+"dp wide · corner "
            +prefs.getInt("corner",19)+"/"+prefs.getInt("card_corner",28)+"dp · opacity "+prefs.getInt("opacity",100)+"%");
    }
    TextView text(String s,float sp,int color,boolean medium){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(color);
        t.setTypeface(Typeface.create(medium?"sans-serif-medium":"sans-serif",Typeface.NORMAL));return t;
    }
    TextView section(String s){TextView t=text(s,13,0xFF8A919E,true);t.setLetterSpacing(0.08f);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(dp(4),dp(24),0,dp(9));t.setLayoutParams(lp);return t;}
    LinearLayout card(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g=new GradientDrawable();g.setColor(0xFF17191D);g.setCornerRadius(dp(24));g.setStroke(dp(1),0x14FFFFFF);l.setBackground(g);
        l.setPadding(dp(18),dp(6),dp(14),dp(6));return l;}
    View divider(){View v=new View(this);v.setBackgroundColor(0x14FFFFFF);
        v.setLayoutParams(new LinearLayout.LayoutParams(-1,Math.max(1,dp(0.7f))));return v;}
    View actionRow(String title,String sub,View.OnClickListener l){
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0,dp(13),0,dp(13));row.setOnClickListener(l);row.setTag((title+" "+sub).toLowerCase());
        LinearLayout texts=new LinearLayout(this);texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(text(title,16,0xFFFFFFFF,true));texts.addView(text(sub,13,0xFF9AA1AD,false));
        row.addView(texts,new LinearLayout.LayoutParams(0,-2,1f));
        row.addView(text("›",24,0xFF7C838F,false));return row;
    }
    void filterSettings(LinearLayout root,String q){
        for(int i=0;i<root.getChildCount();i++){View v=root.getChildAt(i);
            if(v instanceof LinearLayout&&v.getBackground()!=null){
                LinearLayout card=(LinearLayout)v;boolean any=q.isEmpty();
                for(int j=0;j<card.getChildCount();j++){View row=card.getChildAt(j);
                    Object tag=row.getTag();boolean show=q.isEmpty()||(tag!=null&&tag.toString().contains(q));
                    row.setVisibility(show?View.VISIBLE:View.GONE);if(show)any=true;}
                card.setVisibility(any?View.VISIBLE:View.GONE);}}}
    void backupSettings(){
        try{org.json.JSONObject o=new org.json.JSONObject();
            for(java.util.Map.Entry<String,?> e:prefs.getAll().entrySet())
                if(e.getValue() instanceof Boolean||e.getValue() instanceof Integer)o.put(e.getKey(),e.getValue());
            android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(android.content.ClipData.newPlainText("island-settings",o.toString()));
            Toast.makeText(this,"Settings copied — paste anywhere to save",Toast.LENGTH_LONG).show();
        }catch(Exception e){Toast.makeText(this,"Backup failed: "+e.getMessage(),Toast.LENGTH_LONG).show();}}
    void restoreSettings(){
        try{android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
            String txt=cm.getPrimaryClip().getItemAt(0).coerceToText(this).toString();
            org.json.JSONObject o=new org.json.JSONObject(txt);SharedPreferences.Editor ed=prefs.edit();
            java.util.Iterator<String> it=o.keys();
            while(it.hasNext()){String k=it.next();Object v=o.get(k);
                if(v instanceof Boolean)ed.putBoolean(k,(Boolean)v);else if(v instanceof Integer)ed.putInt(k,(Integer)v);}
            ed.apply();if(IslandService.inst!=null)IslandService.inst.render(true);Toast.makeText(this,"Settings restored",Toast.LENGTH_SHORT).show();recreate();
        }catch(Exception e){Toast.makeText(this,"Restore failed — clipboard has no island backup",Toast.LENGTH_LONG).show();}}
    void addSlider(LinearLayout parent,String title,String sub,String key,int min,int max,int def,String unit){
        if(parent.getChildCount()>0)parent.addView(divider());
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0,dp(11),0,dp(11));row.setTag((title+" "+sub).toLowerCase());
        LinearLayout head=new LinearLayout(this);head.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout texts=new LinearLayout(this);texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(text(title,16,0xFFFFFFFF,true));texts.addView(text(sub,13,0xFF9AA1AD,false));
        head.addView(texts,new LinearLayout.LayoutParams(0,-2,1f));
        int cur=Math.max(min,Math.min(max,prefs.getInt(key,def)));
        TextView val=text(cur+unit,15,0xFF8AB4F8,true);head.addView(val);row.addView(head);
        SeekBar sb=new SeekBar(this);sb.setMax(max-min);sb.setProgress(cur-min);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int pr,boolean u){int v=min+pr;val.setText(v+unit);
                prefs.edit().putInt(key,v).apply();refreshPreview();if(IslandService.inst!=null)IslandService.inst.render(true);}
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){}});
        row.addView(sb);parent.addView(row);}
    void addChoice(LinearLayout parent,String title,String sub,String key,String[] options,int def){
        if(parent.getChildCount()>0)parent.addView(divider());
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0,dp(13),0,dp(13));row.setTag((title+" "+sub).toLowerCase());
        LinearLayout texts=new LinearLayout(this);texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(text(title,16,0xFFFFFFFF,true));texts.addView(text(sub,13,0xFF9AA1AD,false));
        row.addView(texts,new LinearLayout.LayoutParams(0,-2,1f));
        int cur=Math.max(0,Math.min(options.length-1,prefs.getInt(key,def)));
        TextView val=text(options[cur]+"  ›",15,0xFF8AB4F8,true);row.addView(val);
        row.setOnClickListener(v->{int n=(prefs.getInt(key,def)+1)%options.length;
            prefs.edit().putInt(key,n).apply();val.setText(options[n]+"  ›");refreshPreview();
            if(IslandService.inst!=null)IslandService.inst.render(true);});
        parent.addView(row);}
    void addSwitch(LinearLayout parent,String title,String sub,String key,boolean def){
        if(parent.getChildCount()>0)parent.addView(divider());
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0,dp(11),0,dp(11));row.setTag((title+" "+sub).toLowerCase());
        LinearLayout texts=new LinearLayout(this);texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(text(title,16,0xFFFFFFFF,true));texts.addView(text(sub,13,0xFF9AA1AD,false));
        row.addView(texts,new LinearLayout.LayoutParams(0,-2,1f));
        Switch sw=new Switch(this);sw.setChecked(prefs.getBoolean(key,def));
        sw.setOnCheckedChangeListener((v,checked)->{prefs.edit().putBoolean(key,checked).apply();refreshPreview();
            if(IslandService.inst!=null)IslandService.inst.render(true);});
        row.addView(sw);parent.addView(row);
    }
    Button primary(String s){Button b=new Button(this);b.setText(s);b.setTextColor(0xFF071018);b.setTextSize(16);
        b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));b.setAllCaps(false);
        GradientDrawable g=new GradientDrawable();g.setColor(0xFF8AB4F8);g.setCornerRadius(dp(26));b.setBackground(g);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(54));lp.setMargins(0,dp(28),0,dp(10));b.setLayoutParams(lp);return b;}
    Button secondary(String s){Button b=new Button(this);b.setText(s);b.setTextColor(0xFFFFFFFF);b.setTextSize(15);
        b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));b.setAllCaps(false);
        GradientDrawable g=new GradientDrawable();g.setColor(0xFF1D2026);g.setCornerRadius(dp(24));g.setStroke(dp(1),0x1AFFFFFF);b.setBackground(g);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(50));lp.setMargins(0,0,0,dp(10));b.setLayoutParams(lp);return b;}
    protected void onNewIntent(Intent intent){
        super.onNewIntent(intent);setIntent(intent);
        if(intent.getBooleanExtra("reply",false)&&IslandService.replyAct!=null){replyUi();return;}
        if(intent.getBooleanExtra("torch",false)){torchUi();return;}
        String auto=intent.getStringExtra("auto");
        if(auto!=null&&Settings.canDrawOverlays(this))startIsland(auto.equals("start")?null:auto);
    }
    void startIsland(String extra){
        if(!Settings.canDrawOverlays(this)){Toast.makeText(this,"Grant overlay first",Toast.LENGTH_SHORT).show();return;}
        prefs.edit().putBoolean("island_enabled",true).apply();Intent i=new Intent(this,IslandService.class);if(extra!=null)i.putExtra(extra,true);startForegroundService(i);
        Toast.makeText(this,"Island started",Toast.LENGTH_SHORT).show();
    }
}
