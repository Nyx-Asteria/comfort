package dev.lemoyne.comfort;

import android.app.Activity;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Six native pages. UI only edits ComfortConfig or requests the existing manual climate check. */
public final class MainActivity extends Activity implements ComfortEngine.Listener {
    private static final String[] PAGES = {"General", "Seat Heating", "Seat Ventilation",
            "Steering Wheel", "Passenger Settings", "Advanced"};
    private static final String[] POLICIES = {ComfortConfig.POLICY_OFF,
            ComfortConfig.POLICY_LOWER, ComfortConfig.POLICY_MATCH};
    private static final String[] POLICY_LABELS = {"Off", "−1 step", "Match"};
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final List<Runnable> bindings = new ArrayList<Runnable>();
    private ComfortEngine engine;
    private ComfortEngine.Snapshot snapshot;
    private ComfortConfig current = ComfortConfig.defaults();
    private KiaUi k;
    private int page;
    private boolean resumed;
    private final TextView[] nav = new TextView[PAGES.length];
    private final View[] panes = new View[PAGES.length];

    @Override protected void onCreate(Bundle state) {
        k = new KiaUi(this);
        setTheme(k.night ? android.R.style.Theme_Holo_NoActionBar
                : android.R.style.Theme_Holo_Light_NoActionBar);
        super.onCreate(state);
        if (state != null) page = ComfortConfig.clamp(state.getInt("page",0),0,PAGES.length-1);
        startService(new Intent(this, ComfortService.class).setAction(ComfortService.ACTION_ENSURE_RUNNING));
        engine = ComfortEngine.getInstance(this);
        snapshot = engine.snapshot();
        current = snapshot.config;
        engine.ensureStarted();
        build();
    }
    @Override protected void onSaveInstanceState(Bundle state) {
        state.putInt("page",page);
        super.onSaveInstanceState(state);
    }
    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        engine.setUiForeground(true);
        engine.addListener(this);
        engine.requestSettingsReload();
    }
    @Override protected void onPause() {
        resumed = false;
        engine.flushPendingSettingsSave();
        engine.setUiForeground(false);
        engine.removeListener(this);
        super.onPause();
    }
    @Override public void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
        k = new KiaUi(this);
        build();
    }
    @Override public void onStateUpdated(final ComfortEngine.Snapshot next) {
        ui.post(new Runnable() {
            @Override public void run() {
                if (!resumed || isFinishing()) return;
                snapshot = next;
                if (next.configSeq >= engine.getConfigSeq()) current = next.config;
                refresh();
            }
        });
    }
    private void save(ComfortConfig next) {
        current = next;
        engine.applyUserConfig(next);
        refresh();
    }
    private int d(float value) { return k.d(value); }
    private LinearLayout column() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        return c;
    }
    private LinearLayout row() {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        return r;
    }
    private TextView button(String label, View.OnClickListener listener) {
        TextView v = k.label(label, 15, k.text);
        v.setGravity(Gravity.CENTER);
        v.setPadding(d(9),0,d(9),0);
        v.setBackground(k.press(k.panel,true));
        v.setFocusable(true);
        v.setOnClickListener(listener);
        return v;
    }
    private void bind(Runnable r) { bindings.add(r); }
    private void refresh() {
        if (!snapshot.seatCaps.isFrontVentSupported() && page == 2) page = 0;
        for (int i=0;i<PAGES.length;i++) {
            nav[i].setVisibility(i==2 && !snapshot.seatCaps.isFrontVentSupported() ? View.GONE : View.VISIBLE);
            nav[i].setBackground(k.press(i==page ? k.selected : Color.TRANSPARENT,false));
            nav[i].setTextColor(i==page ? k.text : k.secondary);
            panes[i].setVisibility(i==page ? View.VISIBLE : View.GONE);
        }
        for (Runnable r : bindings) r.run();
    }
    private void build() {
        bindings.clear();
        ComfortTheme.apply(this); // reuse only original seasonal spectrum drawing
        LinearLayout root = column();
        root.setBackground(k.background());
        // OEM SystemUI owns the status bar: do not request fullscreen, overlay or immersive flags.
        FrameLayout header = new FrameLayout(this);
        TextView title = k.label("Comfort", 22, k.text);
        title.setGravity(Gravity.CENTER);
        header.addView(title,new FrameLayout.LayoutParams(-1,-1));
        TextView back = button("‹",new View.OnClickListener(){public void onClick(View v){finish();}});
        back.setContentDescription("Back");
        FrameLayout.LayoutParams backParams = new FrameLayout.LayoutParams(d(48),d(40),Gravity.LEFT|Gravity.CENTER_VERTICAL);
        backParams.leftMargin=d(10);
        header.addView(back,backParams);
        root.addView(header,new LinearLayout.LayoutParams(-1,d(46)));
        divider(root);
        LinearLayout body = row();
        body.setGravity(Gravity.TOP);
        LinearLayout rail = column();
        rail.setPadding(d(5),d(4),d(5),d(4));
        for (int i=0;i<PAGES.length;i++) {
            final int index=i;
            TextView n = k.label(PAGES[i],16,k.secondary);
            n.setPadding(d(14),0,d(6),0);
            n.setFocusable(true);
            n.setOnClickListener(new View.OnClickListener(){public void onClick(View v){page=index;refresh();}});
            nav[i]=n;
            rail.addView(n,new LinearLayout.LayoutParams(-1,d(43)));
        }
        ScrollView railScroll = new ScrollView(this);
        railScroll.setVerticalScrollBarEnabled(false);
        railScroll.addView(rail,new ScrollView.LayoutParams(-1,-2));
        body.addView(railScroll,new LinearLayout.LayoutParams(0,-1,29f));
        View edge=new View(this); edge.setBackgroundColor(k.line);
        body.addView(edge,new LinearLayout.LayoutParams(Math.max(1,d(0.7f)),-1));
        FrameLayout stage=new FrameLayout(this);
        for(int i=0;i<PAGES.length;i++){
            LinearLayout content=column();
            content.setPadding(d(16),d(7),d(28),d(10));
            populate(content,i);
            ScrollView scroll=new ScrollView(this);
            scroll.setVerticalScrollBarEnabled(false);
            scroll.setFillViewport(false);
            scroll.addView(content,new ScrollView.LayoutParams(-1,-2));
            stage.addView(scroll,new FrameLayout.LayoutParams(-1,-1));
            panes[i]=scroll;
        }
        body.addView(stage,new LinearLayout.LayoutParams(0,-1,71f));
        root.addView(body,new LinearLayout.LayoutParams(-1,0,1f));
        setContentView(root);
        refresh();
    }
    private void divider(LinearLayout parent) {
        View v=new View(this);v.setBackgroundColor(k.line);
        parent.addView(v,new LinearLayout.LayoutParams(-1,Math.max(1,d(0.65f))));
    }
    private LinearLayout setting(LinearLayout parent,String title,String sub) {
        LinearLayout r=row();
        r.setMinimumHeight(d(47));
        r.setPadding(0,d(5),0,d(5));
        LinearLayout labels=column();
        labels.addView(k.label(title,16,k.text));
        if(sub!=null) labels.addView(k.label(sub,12,k.secondary));
        r.addView(labels,new LinearLayout.LayoutParams(0,-2,1f));
        parent.addView(r,new LinearLayout.LayoutParams(-1,-2));
        divider(parent);
        return r;
    }
    private interface Toggle { boolean value(); void change(boolean value); }
    private void toggle(LinearLayout parent,String title,String sub,final Toggle model) {
        LinearLayout r=setting(parent,title,sub);
        final TextView control=button("",new View.OnClickListener(){public void onClick(View v){model.change(!model.value());}});
        control.setContentDescription(title);
        r.addView(control,new LinearLayout.LayoutParams(d(72),d(36)));
        bind(new Runnable(){public void run(){boolean on=model.value();control.setText(on?"On":"Off");
            control.setBackground(k.press(on?k.selected:k.panel,true));control.setTextColor(on?k.accent:k.secondary);}});
    }
    private interface NumberModel { String value(); void step(int delta); boolean enabled(); }
    private void stepper(LinearLayout parent,String title,String sub,final NumberModel model) {
        LinearLayout r=setting(parent,title,sub);
        final TextView minus=button("−",new View.OnClickListener(){public void onClick(View v){if(model.enabled())model.step(-1);}});
        final TextView value=k.label("",16,k.text);value.setGravity(Gravity.CENTER);
        final TextView plus=button("+",new View.OnClickListener(){public void onClick(View v){if(model.enabled())model.step(1);}});
        minus.setContentDescription("Decrease "+title);plus.setContentDescription("Increase "+title);
        r.addView(minus,new LinearLayout.LayoutParams(d(37),d(36)));
        r.addView(value,new LinearLayout.LayoutParams(d(68),d(36)));
        r.addView(plus,new LinearLayout.LayoutParams(d(37),d(36)));
        bind(new Runnable(){public void run(){value.setText(model.value());boolean on=model.enabled();
            minus.setEnabled(on);plus.setEnabled(on);value.setAlpha(on?1f:0.45f);minus.setAlpha(on?1f:0.45f);plus.setAlpha(on?1f:0.45f);}});
    }
    private int threshold(int i) {
        int[] values=snapshot.metricUnits?new int[]{current.heatHighC,current.heatMedC,current.heatLowC,current.wheelC,current.ventLowC,current.ventMedC,current.ventHighC}
                :new int[]{current.heatHighF,current.heatMedF,current.heatLowF,current.wheelF,current.ventLowF,current.ventMedF,current.ventHighF};
        return values[i];
    }
    private void thresholdRow(LinearLayout parent,String title,String sub,final int index) {
        stepper(parent,title,sub,new NumberModel(){
            public String value(){return threshold(index)+(snapshot.metricUnits?"°C":"°F");}
            public void step(int delta){save(current.withAdjustedThreshold(index,delta,snapshot.metricUnits));}
            public boolean enabled(){return index==3?current.wheelEnabled:index>=4?current.ventEnabled:true;}
        });
    }
    private void info(LinearLayout parent,String title,final Value value) {
        LinearLayout r=setting(parent,title,null);
        final TextView label=k.label("",15,k.secondary);
        r.addView(label,new LinearLayout.LayoutParams(-2,-2));
        bind(new Runnable(){public void run(){label.setText(value.get());}});
    }
    private interface Value { String get(); }
    private String ambient() {
        float temp=snapshot.metricUnits?ComfortPolicy.readAmbientC(snapshot.readings):ComfortPolicy.readAmbientF(snapshot.readings);
        return Float.isNaN(temp)?"Unavailable":ComfortPolicy.formatTenths(temp)+(snapshot.metricUnits?"°C":"°F");
    }
    private String occupancy() {
        return !snapshot.passengerPresence.available?"Unknown":snapshot.passengerPresence.occupied?"Occupied":"Empty";
    }
    private String seat(String name) {
        Map<String,String> r=snapshot.readings;
        String combined=r.get("seat_state."+name);
        try { int raw=Integer.parseInt(combined);
            if(raw==2)return "Off";
            if(raw>=3&&raw<=5)return "Ventilation  "+bars(raw-2);
            if(raw>=6&&raw<=8)return "Heating  "+bars(raw-5);
        } catch(Exception ignored){}
        String heat=r.get("seat_heat."+name),vent=r.get("seat_vent."+name);
        try {int level=Integer.parseInt(heat);if(level>0&&level<=3)return "Heating  "+bars(level);}catch(Exception ignored){}
        try {int level=Integer.parseInt(vent);if(level>0&&level<=3)return "Ventilation  "+bars(level);}catch(Exception ignored){}
        return "0".equals(heat)&&("0".equals(vent)||name.startsWith("rear_")||!snapshot.seatCaps.isFrontVentSupported())?"Off":"Unknown";
    }
    private static String bars(int level){return level==1?"▮▯▯":level==2?"▮▮▯":"▮▮▮";}
    private String wheel(){String w=snapshot.readings.get("wheel_heat");return "1".equals(w)?"On":"0".equals(w)?"Off":"Unknown";}
    private void policyRow(LinearLayout parent,String title,final int which) {
        final LinearLayout r=setting(parent,title,null);
        final TextView[] choices=new TextView[3];
        for(int i=0;i<3;i++){
            final String selected=POLICIES[i];
            choices[i]=button(POLICY_LABELS[i],new View.OnClickListener(){public void onClick(View v){
                save(which==0?current.withPassengerPolicy(selected):which==1?current.withRearLeftPolicy(selected):current.withRearRightPolicy(selected));
            }});
            r.addView(choices[i],new LinearLayout.LayoutParams(d(64),d(36)));
        }
        bind(new Runnable(){public void run(){
            String policy=which==0?current.passengerPolicy:which==1?current.rearLeftPolicy:current.rearRightPolicy;
            for(int i=0;i<3;i++){boolean active=POLICIES[i].equals(policy);choices[i].setBackground(k.press(active?k.selected:k.panel,true));choices[i].setTextColor(active?k.accent:k.secondary);}
            r.setVisibility(which==1&&!snapshot.seatCaps.isRearLeftHeatSupported()||which==2&&!snapshot.seatCaps.isRearRightHeatSupported()?View.GONE:View.VISIBLE);
        }});
    }
    private void populate(LinearLayout parent,int index) {
        switch(index) {
        case 0:
            final TextView temp=k.label("",30,k.text);parent.addView(temp,new LinearLayout.LayoutParams(-1,d(41)));
            bind(new Runnable(){public void run(){temp.setText("Outside  "+ambient());}});
            info(parent,"Driver seat",new Value(){public String get(){return seat("driver");}});
            info(parent,"Passenger seat",new Value(){public String get(){return seat("passenger")+" · "+occupancy();}});
            info(parent,"Steering wheel",new Value(){public String get(){return wheel();}});
            final ComfortWidgets.SpectrumBarView spectrum=new ComfortWidgets.SpectrumBarView(this);
            parent.addView(spectrum,new LinearLayout.LayoutParams(-1,-2));
            bind(new Runnable(){public void run(){spectrum.update(current,ComfortPolicy.readAmbientF(snapshot.readings),
                    ComfortPolicy.readAmbientC(snapshot.readings),snapshot.seatCaps.isFrontVentSupported(),snapshot.metricUnits);}});
            toggle(parent,"Automatic climate","Apply seat and wheel comfort on vehicle start",new Toggle(){public boolean value(){return current.climateEnabled;}public void change(boolean v){save(current.withClimateEnabled(v));}});
            toggle(parent,"Activation notice",null,new Toggle(){public boolean value(){return current.toastOnApply;}public void change(boolean v){save(current.withToastOnApply(v));}});
            parent.addView(button("Run climate check",new View.OnClickListener(){public void onClick(View v){engine.triggerClimateNow();}}),new LinearLayout.LayoutParams(-1,d(38)));
            final TextView status=k.label("",12,k.secondary);status.setPadding(0,d(7),0,0);
            parent.addView(status);
            bind(new Runnable(){public void run(){status.setText((snapshot.connected?"HMG-API connected":"HMG-API unavailable")+" · "+snapshot.lastClimateStatus);}});
            break;
        case 1:
            thresholdRow(parent,"High","At or below",0);
            thresholdRow(parent,"Medium","At or below",1);
            thresholdRow(parent,"Low","At or below",2);
            info(parent,"Outside temperature",new Value(){public String get(){return ambient();}});
            break;
        case 2:
            toggle(parent,"Automatic seat ventilation",null,new Toggle(){public boolean value(){return current.ventEnabled;}public void change(boolean v){save(current.withVentEnabled(v));}});
            thresholdRow(parent,"High","At or above",6);
            thresholdRow(parent,"Medium","At or above",5);
            thresholdRow(parent,"Low","At or above",4);
            break;
        case 3:
            toggle(parent,"Automatic steering wheel heat",null,new Toggle(){public boolean value(){return current.wheelEnabled;}public void change(boolean v){save(current.withWheelEnabled(v));}});
            thresholdRow(parent,"Activation temperature","At or below",3);
            info(parent,"Outside temperature",new Value(){public String get(){return ambient();}});
            info(parent,"Steering wheel",new Value(){public String get(){return wheel();}});
            break;
        case 4:
            policyRow(parent,"Front passenger seat",0);
            toggle(parent,"Only when occupied","Include passengers who board after startup",new Toggle(){public boolean value(){return current.passengerAutoDetect;}public void change(boolean v){save(current.withPassengerAutoDetect(v));}});
            info(parent,"Occupancy",new Value(){public String get(){return occupancy();}});
            policyRow(parent,"Rear left seat heat",1);
            policyRow(parent,"Rear right seat heat",2);
            break;
        case 5:
            toggle(parent,"Temperature watchdog","Reevaluate when the outside temperature changes",new Toggle(){public boolean value(){return current.watchdogEnabled;}public void change(boolean v){save(current.withWatchdog(v,current.watchdogMinutes));}});
            stepper(parent,"Check interval","1–10 minutes",new NumberModel(){public String value(){return current.watchdogMinutes+" min";}public void step(int delta){save(current.withWatchdog(current.watchdogEnabled,current.watchdogMinutes+delta));}public boolean enabled(){return current.watchdogEnabled;}});
            info(parent,"Manual adjustments",new Value(){public String get(){return "Preserved when observed";}});
            parent.addView(button("Reset temperature thresholds",new View.OnClickListener(){public void onClick(View v){save(current.withDefaultThresholds());}}),new LinearLayout.LayoutParams(-1,d(38)));
            break;
        default: break;
        }
    }
}
