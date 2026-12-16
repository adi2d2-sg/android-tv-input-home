package com.gathin.tvhome;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.tv.TvContract;
import android.media.tv.TvInputInfo;
import android.media.tv.TvInputManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** An input-first Home. Only public TV input APIs; no network or background work. */
public final class MainActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<TvInputInfo> inputs = new ArrayList<>();
    private final List<LinearLayout> cards = new ArrayList<>();
    private final List<TextView> statuses = new ArrayList<>();
    private TvInputManager manager;
    private SharedPreferences prefs;
    private LinearLayout row;
    private TextView clock, date, detail, settings, arcVolume;
    private String lastId;
    private boolean registered;
    private boolean resumed;
    private int bootAttempts;
    private final Runnable bootInput = new Runnable() {
        public void run() {
            if (!resumed || prefs.getInt("handled_boot", -1) == BootReceiver.bootCount(MainActivity.this)) return;
            for (TvInputInfo input : inputs) {
                if (input.getId().endsWith("/HW1413744384")) {
                    switchTo(input);
                    return;
                }
            }
            if (++bootAttempts < 30) handler.postDelayed(this, 1000);
        }
    };
    private final Runnable tick = new Runnable() {
        public void run() {
            Date now = new Date();
            clock.setText(new SimpleDateFormat("h:mm", Locale.getDefault()).format(now));
            date.setText(new SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(now));
            handler.postDelayed(this, 30000);
        }
    };
    private final TvInputManager.TvInputCallback callback = new TvInputManager.TvInputCallback() {
        @Override public void onInputAdded(String id) { loadInputs(); }
        @Override public void onInputRemoved(String id) { loadInputs(); }
        @Override public void onInputUpdated(String id) { loadInputs(); }
        @Override public void onInputStateChanged(String id, int state) { updateStatuses(); }
    };
    private static final int INK = Color.rgb(247,234,212), MUTED = Color.rgb(194,174,153);
    private int dp(float n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private TextView text(String value, float size, int color) {
        TextView v = new TextView(this); v.setText(value); v.setTextSize(size); v.setTextColor(color);
        v.setFontFeatureSettings("kern"); return v;
    }
    private GradientDrawable surface(int color, int stroke, float radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius));
        if (stroke != 0) d.setStroke(dp(2), stroke); return d;
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setSystemUiVisibility(5894);
        prefs = getSharedPreferences("inputs_home", MODE_PRIVATE);
        lastId = prefs.getString("last_input", "");
        manager = (TvInputManager)getSystemService(TV_INPUT_SERVICE);
        FrameLayout root = new FrameLayout(this);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Color.rgb(65,46,35),Color.rgb(35,28,24),Color.rgb(24,23,21)}));
        setContentView(root);
        LinearLayout page = new LinearLayout(this); page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(48),dp(30),dp(48),dp(27));
        root.addView(page,new FrameLayout.LayoutParams(-1,-1));

        LinearLayout header = new LinearLayout(this); header.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = text("H O M E  /  I N P U T S",12,MUTED);
        header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        arcVolume = text("ARC Volume",13,INK);
        arcVolume.setGravity(Gravity.CENTER);
        arcVolume.setPadding(dp(18),dp(10),dp(18),dp(10));
        arcVolume.setId(View.generateViewId());
        arcVolume.setBackground(surface(0x203f342d,0,30));
        arcVolume.setFocusable(true);
        arcVolume.setOnFocusChangeListener((v,f)->v.setBackground(surface(f?0xff66503d:0x203f342d,f?0xffddba88:0,30)));
        arcVolume.setOnClickListener(v->openArcVolume());
        LinearLayout.LayoutParams arcParams = new LinearLayout.LayoutParams(-2,-2);
        arcParams.rightMargin = dp(10);
        header.addView(arcVolume,arcParams);
        settings = text("Settings",13,INK); settings.setGravity(Gravity.CENTER);
        settings.setPadding(dp(18),dp(10),dp(18),dp(10)); settings.setId(View.generateViewId());
        settings.setBackground(surface(0x203f342d,0,30)); settings.setFocusable(true);
        settings.setOnFocusChangeListener((v,f)->v.setBackground(surface(f?0xff66503d:0x203f342d,f?0xffddba88:0,30)));
        settings.setOnClickListener(v->openSettings()); header.addView(settings);
        settings.setNextFocusLeftId(arcVolume.getId());
        arcVolume.setNextFocusRightId(settings.getId());
        page.addView(header);

        LinearLayout intro = new LinearLayout(this); intro.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout heading = new LinearLayout(this); heading.setOrientation(LinearLayout.VERTICAL);
        TextView title = text("Choose your input.",36,INK); title.setTypeface(Typeface.create("sans-serif-light",Typeface.NORMAL));
        heading.addView(title); TextView subtitle = text("One click to where you want to be.",14,MUTED);
        subtitle.setPadding(0,dp(9),0,0); heading.addView(subtitle);
        intro.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout time = new LinearLayout(this); time.setOrientation(LinearLayout.VERTICAL); time.setGravity(Gravity.END);
        clock=text("",34,INK); clock.setTypeface(Typeface.create("sans-serif-light",Typeface.NORMAL)); time.addView(clock);
        date=text("",12,MUTED); time.addView(date); intro.addView(time);
        LinearLayout.LayoutParams introParams=new LinearLayout.LayoutParams(-1,0,1);
        introParams.topMargin=dp(18); page.addView(intro,introParams);

        row=new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
        row.setClipChildren(false); row.setClipToPadding(false); page.setClipChildren(false); page.setClipToPadding(false);
        page.addView(row,new LinearLayout.LayoutParams(-1,dp(190)));
        detail=text("",13,MUTED); detail.setPadding(dp(3),dp(22),0,0);
        page.addView(detail,new LinearLayout.LayoutParams(-1,dp(60)));
        LinearLayout footer=new LinearLayout(this); footer.setGravity(Gravity.BOTTOM);
        TextView hint=text("\u2190  \u2192   Choose      OK   Switch",12,MUTED);
        footer.addView(hint,new LinearLayout.LayoutParams(0,-2,1));
        footer.addView(text("Your screen. Your choice.",12,MUTED));
        page.addView(footer,new LinearLayout.LayoutParams(-1,0,.35f));
        loadInputs();
    }
    private String label(TvInputInfo info) {
        CharSequence custom=info.loadCustomLabel(this);
        String value=custom!=null?custom.toString():String.valueOf(info.loadLabel(this));
        return value==null || value.equals("null") || value.trim().isEmpty() ? (info.isPassthroughInput()?"Input":"Live TV") : value;
    }
    private String kind(TvInputInfo info) {
        if (!info.isPassthroughInput()) return "LIVE TV";
        return info.getType()==TvInputInfo.TYPE_HDMI ? "HDMI" : "AV";
    }
    private void loadInputs() {
        String focused="";
        for(int i=0;i<cards.size();i++) if(cards.get(i).hasFocus()) focused=inputs.get(i).getId();
        boolean settingsFocused=settings.hasFocus();
        boolean arcFocused=arcVolume.hasFocus();
        List<TvInputInfo> fresh=new ArrayList<>();
        try { if(manager!=null) for(TvInputInfo info:manager.getTvInputList())
            if(info.getParentId()==null && "com.tcl.tvinput".equals(info.getServiceInfo().packageName)) fresh.add(info); } catch(RuntimeException ignored) { }
        fresh.sort(Comparator.comparingInt((TvInputInfo i)->i.getType()==TvInputInfo.TYPE_HDMI?0:i.isPassthroughInput()?1:2)
                .thenComparing(this::label));
        inputs.clear(); inputs.addAll(fresh); row.removeAllViews(); cards.clear(); statuses.clear();
        for(int i=0;i<inputs.size();i++) {
            TvInputInfo info=inputs.get(i); final int index=i;
            LinearLayout card=new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(21),dp(18),dp(21),dp(18)); card.setId(View.generateViewId());
            card.setFocusable(true); card.setClickable(true); card.setClipChildren(false);
            LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(0,-1,1);
            cp.leftMargin=i==0?0:dp(13); row.addView(card,cp); cards.add(card);
            LinearLayout top=new LinearLayout(this); top.setGravity(Gravity.CENTER_VERTICAL);
            SourceIcon icon=new SourceIcon(info.isPassthroughInput(),info.getType()==TvInputInfo.TYPE_HDMI);
            top.addView(icon,new LinearLayout.LayoutParams(dp(38),dp(34)));
            TextView tag=text(kind(info),10,MUTED); tag.setGravity(Gravity.END);
            top.addView(tag,new LinearLayout.LayoutParams(0,-2,1)); card.addView(top);
            Space space=new Space(this); card.addView(space,new LinearLayout.LayoutParams(1,0,1));
            TextView name=text(label(info),24,INK); name.setSingleLine(true); name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            card.addView(name); TextView status=text("",11,MUTED); status.setPadding(0,dp(8),0,0);
            statuses.add(status); card.addView(status); card.setBackground(surface(0xff40362e,0,18));
            card.setOnFocusChangeListener((v,f)->{
                v.setBackground(surface(f?0xff70563c:0xff40362e,f?0xffe8c798:0,18));
                v.animate().scaleX(f?1.035f:1f).scaleY(f?1.035f:1f).setDuration(140).start();
                if(f) {
                    settings.setNextFocusDownId(v.getId());
                    arcVolume.setNextFocusDownId(v.getId());
                    detail.setText(label(info)+"  \u00b7  Press OK to switch"+(info.getId().equals(lastId)?"  \u00b7  Last used":""));
                }
            });
            card.setOnClickListener(v->switchTo(info));
            card.setNextFocusUpId(settings.getId()); card.setNextFocusDownId(card.getId());
            card.setContentDescription(label(info)+", "+kind(info));
        }
        updateStatuses();
        for(int i=0;i<cards.size();i++) {
            cards.get(i).setNextFocusLeftId(cards.get(Math.max(0,i-1)).getId());
            cards.get(i).setNextFocusRightId(cards.get(Math.min(cards.size()-1,i+1)).getId());
        }
        if(cards.isEmpty()) {
            TextView fallback=text("Open input menu",22,INK); fallback.setFocusable(true); fallback.setPadding(dp(28),dp(28),dp(28),dp(28));
            fallback.setBackground(surface(0xff70563c,0xffe8c798,18)); fallback.setOnClickListener(v->sourceMenu()); row.addView(fallback);
            settings.requestFocus(); detail.setText("The TV is still discovering its inputs.");
        } else {
            int at=0; String desired=focused.isEmpty()?lastId:focused;
            for(int i=0;i<inputs.size();i++) if(inputs.get(i).getId().equals(desired)) at=i;
            settings.setNextFocusDownId(cards.get(at).getId());
            arcVolume.setNextFocusDownId(cards.get(at).getId());
            if (arcFocused) arcVolume.requestFocus();
            else if (settingsFocused) settings.requestFocus();
            else cards.get(at).requestFocus();
        }
    }
    private void updateStatuses() {
        for(int i=0;i<inputs.size();i++) {
            TvInputInfo info=inputs.get(i); String status="Available";
            if(info.isPassthroughInput() && info.getType()==TvInputInfo.TYPE_HDMI) {
                try { int state=manager.getInputState(info.getId());
                    status=state==TvInputManager.INPUT_STATE_CONNECTED?"Connected":state==TvInputManager.INPUT_STATE_DISCONNECTED?"No signal":"Standby";
                } catch(RuntimeException e) { status="Select to open"; }
            }
            if(info.getId().equals(lastId)) status+="  \u00b7  Last used";
            statuses.get(i).setText(status);
        }
    }
    private void switchTo(TvInputInfo info) {
        Intent intent;
        if(info.isPassthroughInput()) intent=new Intent(Intent.ACTION_VIEW)
                .setDataAndType(TvContract.buildChannelUriForPassthroughInput(info.getId()),"vnd.android.cursor.item/channel")
                .setPackage("com.tcl.tv");
        else intent=getPackageManager().getLeanbackLaunchIntentForPackage("com.tcl.tv");
        if(intent==null) { sourceMenu(); return; }
        try {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            prefs.edit().putInt("handled_boot", BootReceiver.bootCount(this)).apply();
            lastId=info.getId(); prefs.edit().putString("last_input",lastId).apply();
        } catch(RuntimeException e) { sourceMenu(); }
    }
    private void sourceMenu() {
        try { startService(new Intent("com.tcl.insrc.SHOW_WINDOW").setComponent(new ComponentName("com.tcl.tv","com.tcl.sourcemenu.insrc.ShowWindowService"))); }
        catch(RuntimeException e) { Toast.makeText(this,"Use the remote's Inputs button to open the TV input menu.",Toast.LENGTH_LONG).show(); }
    }
    private void openArcVolume() {
        Intent intent = new Intent().setComponent(new ComponentName(
                "local.arcvolume", "local.arcvolume.MainActivity"));
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(this, "ARC Volume is unavailable", Toast.LENGTH_SHORT).show();
        }
    }

    private void openSettings() {
        try { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
        catch(RuntimeException e) { Toast.makeText(this,"Settings unavailable",Toast.LENGTH_SHORT).show(); }
    }
    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        if(manager!=null && !registered) { manager.registerCallback(callback,handler); registered=true; }
        handler.removeCallbacks(tick); tick.run(); loadInputs();
        handler.removeCallbacks(bootInput);
        bootAttempts = 0;
        if (prefs.getInt("handled_boot", -1) != BootReceiver.bootCount(this)) handler.postDelayed(bootInput, 1500);
    }
    @Override protected void onPause() {
        resumed = false;
        handler.removeCallbacks(bootInput);
        handler.removeCallbacks(tick);
        if(manager!=null && registered) { manager.unregisterCallback(callback); registered=false; }
        super.onPause();
    }
    @Override public void onBackPressed() { if(!cards.isEmpty()) cards.get(0).requestFocus(); }
    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        // A real interaction cancels this boot's automatic source selection.
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            handler.removeCallbacks(bootInput);
            prefs.edit().putInt("handled_boot", BootReceiver.bootCount(this)).apply();
        }
        return super.dispatchKeyEvent(event);
    }
    @Override public boolean onKeyUp(int code,KeyEvent event) {
        if(code==KeyEvent.KEYCODE_MENU) { openSettings(); return true; }
        return super.onKeyUp(code,event);
    }
    private final class SourceIcon extends View {
        final boolean passthrough,hdmi; final Paint p=new Paint(3);
        SourceIcon(boolean pass,boolean hd) { super(MainActivity.this); passthrough=pass; hdmi=hd; }
        @Override protected void onDraw(Canvas c) {
            super.onDraw(c); c.save(); c.scale(getWidth()/40f,getHeight()/36f);
            p.setColor(0xffe7c89e); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.8f); p.setStrokeJoin(Paint.Join.ROUND);
            if(hdmi) {
                Path path=new Path(); path.moveTo(5,10);path.lineTo(35,10);path.lineTo(35,21);path.lineTo(29,27);path.lineTo(11,27);path.lineTo(5,21);path.close(); c.drawPath(path,p);
                for(int x=12;x<=28;x+=4)c.drawLine(x,15,x,21,p);
            } else if(passthrough) {
                for(int x=8;x<=32;x+=12) { c.drawCircle(x,18,4,p); c.drawCircle(x,18,.6f,p); }
            } else {
                c.drawRoundRect(5,10,35,30,3,3,p); c.drawLine(20,10,12,3,p);c.drawLine(20,10,28,3,p);
                c.drawLine(14,34,26,34,p);
            }
            c.restore();
        }
    }
}
