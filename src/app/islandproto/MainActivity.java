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
    int dp(float v){return (int)(v*d+0.5f);}
    protected void onCreate(Bundle b){
        super.onCreate(b);d=getResources().getDisplayMetrics().density;
        prefs=getSharedPreferences("island",MODE_PRIVATE);
        if(!prefs.contains("v29defaults"))prefs.edit().putBoolean("character",false).putBoolean("wide",false).putBoolean("v29defaults",true).apply();
        if(checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},1);
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(0xFF0B0C0E);
        scroll.setFillViewport(true);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22),dp(28),dp(22),dp(36));
        // centred readable column on tablet landscape, full width on phone
        FrameLayout wrap=new FrameLayout(this);
        int colW=Math.min(getResources().getDisplayMetrics().widthPixels,dp(640));
        FrameLayout.LayoutParams rlp=new FrameLayout.LayoutParams(colW,-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL);
        wrap.addView(root,rlp);scroll.addView(wrap);

        TextView eyebrow=text("ONE UI PORT",12,0xFF8AB4F8,true);eyebrow.setLetterSpacing(0.14f);root.addView(eyebrow);
        TextView title=text("Dynamic Island",34,0xFFFFFFFF,true);title.setPadding(0,dp(4),0,dp(4));root.addView(title);
        TextView sub=text("Live activities in a floating pill. Tap to expand, swipe to cycle.",15,0xFFA7ADB8,false);
        sub.setLineSpacing(0,1.25f);root.addView(sub);

        root.addView(preview());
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
        root.addView(show);

        root.addView(section("Appearance"));
        LinearLayout look=card();
        addSwitch(look,"Frosted glass","Off = pure black card","glass",true);
        addSwitch(look,"Adaptive colour","Tint accents from album art","adaptive",true);
        addSwitch(look,"Waveform","Flowing wave progress, system-wide","waveform",true);
        addSwitch(look,"Character","Little island buddy with emotions","character",false);
        addSwitch(look,"Wide pill","Longer compact island","wide",false);
        root.addView(look);

        Button start=primary("Start island");start.setOnClickListener(v->startIsland(null));root.addView(start);
        Button peek=secondary("Test charging peek");peek.setOnClickListener(v->startIsland("peek"));root.addView(peek);
        Button stop=secondary("Stop island");stop.setOnClickListener(v->stopService(new Intent(this,IslandService.class)));root.addView(stop);
        String ver="";try{ver=getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(Exception ignored){}
        TextView note=text("Native prototype v"+ver+" · ROM build will pre-grant access and suppress the stock capsule.",12.5f,0xFF7C838F,false);
        note.setGravity(Gravity.CENTER);note.setPadding(dp(12),dp(18),dp(12),0);root.addView(note);
        setContentView(scroll);
        String auto=getIntent().getStringExtra("auto");
        if(auto!=null&&Settings.canDrawOverlays(this))startIsland(auto.equals("start")?null:auto);
    }
    View preview(){
        FrameLayout f=new FrameLayout(this);
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xFF172554,0xFF0F172A,0xFF111827});
        bg.setCornerRadius(dp(28));f.setBackground(bg);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(132));lp.setMargins(0,dp(24),0,dp(8));f.setLayoutParams(lp);
        LinearLayout pill=new LinearLayout(this);pill.setOrientation(LinearLayout.HORIZONTAL);pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(dp(6),dp(5),dp(16),dp(5));
        GradientDrawable pg=new GradientDrawable();pg.setColor(0xFF000000);pg.setCornerRadius(dp(24));pg.setStroke(dp(1),0x33FFFFFF);pill.setBackground(pg);
        TextView art=text("♪",20,0xFFFFFFFF,true);art.setGravity(Gravity.CENTER);
        GradientDrawable ag=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xFF0EA5E9,0xFF7C3AED});ag.setCornerRadius(dp(14));art.setBackground(ag);
        pill.addView(art,new LinearLayout.LayoutParams(dp(34),dp(34)));
        TextView wave=text("▂▅▇▅▃",17,0xFF38BDF8,true);wave.setPadding(dp(58),0,0,0);pill.addView(wave);
        FrameLayout.LayoutParams pp=new FrameLayout.LayoutParams(dp(196),dp(46),Gravity.TOP|Gravity.CENTER_HORIZONTAL);pp.topMargin=dp(24);f.addView(pill,pp);
        TextView bubble=text("◷",17,0xFFF59E0B,true);bubble.setGravity(Gravity.CENTER);
        GradientDrawable bgd=new GradientDrawable();bgd.setShape(GradientDrawable.OVAL);bgd.setColor(0xFF000000);bgd.setStroke(dp(1),0x33FFFFFF);bubble.setBackground(bgd);
        FrameLayout.LayoutParams bp=new FrameLayout.LayoutParams(dp(42),dp(42),Gravity.TOP|Gravity.CENTER_HORIZONTAL);bp.topMargin=dp(26);bp.leftMargin=dp(104);f.addView(bubble,bp);
        TextView cap=text("Media  ·  timer waiting",12.5f,0xFFCBD5E1,true);cap.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams cp=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);cp.bottomMargin=dp(18);f.addView(cap,cp);
        return f;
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
        row.setPadding(0,dp(13),0,dp(13));row.setOnClickListener(l);
        LinearLayout texts=new LinearLayout(this);texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(text(title,16,0xFFFFFFFF,true));texts.addView(text(sub,13,0xFF9AA1AD,false));
        row.addView(texts,new LinearLayout.LayoutParams(0,-2,1f));
        row.addView(text("›",24,0xFF7C838F,false));return row;
    }
    void addSwitch(LinearLayout parent,String title,String sub,String key,boolean def){
        if(parent.getChildCount()>0)parent.addView(divider());
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0,dp(11),0,dp(11));
        LinearLayout texts=new LinearLayout(this);texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(text(title,16,0xFFFFFFFF,true));texts.addView(text(sub,13,0xFF9AA1AD,false));
        row.addView(texts,new LinearLayout.LayoutParams(0,-2,1f));
        Switch sw=new Switch(this);sw.setChecked(prefs.getBoolean(key,def));
        sw.setOnCheckedChangeListener((v,checked)->{prefs.edit().putBoolean(key,checked).apply();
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
        String auto=intent.getStringExtra("auto");
        if(auto!=null&&Settings.canDrawOverlays(this))startIsland(auto.equals("start")?null:auto);
    }
    void startIsland(String extra){
        if(!Settings.canDrawOverlays(this)){Toast.makeText(this,"Grant overlay first",Toast.LENGTH_SHORT).show();return;}
        Intent i=new Intent(this,IslandService.class);if(extra!=null)i.putExtra(extra,true);startForegroundService(i);
        Toast.makeText(this,"Island started",Toast.LENGTH_SHORT).show();
    }
}
