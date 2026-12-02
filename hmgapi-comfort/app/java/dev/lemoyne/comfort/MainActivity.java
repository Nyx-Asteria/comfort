package dev.lemoyne.comfort;

import android.app.Activity;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Six native pages. UI only edits ComfortConfig or requests the existing manual climate check. */
public final class MainActivity extends Activity implements ComfortUiBackend.Listener {
    private static final String[] PAGES = {"General", "Seat Heating", "Seat Ventilation",
            "Steering Wheel", "Passenger Settings", "Advanced"};
    private static final String[] POLICIES = {ComfortConfig.POLICY_OFF,
            ComfortConfig.POLICY_LOWER, ComfortConfig.POLICY_MATCH};
    private static final String[] POLICY_LABELS = {"Off", "−1 step", "Match"};
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final List<Runnable> bindings = new ArrayList<Runnable>();
    private ComfortUiBackend engine;
    private ComfortUiBackend.Snapshot snapshot;
    private ComfortConfig current = ComfortConfig.defaults();
    private KiaUi k;
    private int page;
    private boolean resumed;
    private final TextView[] nav = new TextView[PAGES.length];
    private final View[] navRows = new View[PAGES.length];
    private final View[] navMarkers = new View[PAGES.length];
    private final ComfortIcons[] navIcons = new ComfortIcons[PAGES.length];
    private static final int[] NAV_ICONS = {ComfortIcons.CLOCK, ComfortIcons.SEAT_WAVE,
            ComfortIcons.SEAT_VENT, ComfortIcons.WHEEL, ComfortIcons.PERSON, ComfortIcons.SLIDERS};
    private final View[] panes = new View[PAGES.length];

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) page = ComfortConfig.clamp(state.getInt("page",0),0,PAGES.length-1);
        engine = ComfortUiBackendFactory.open(this);
        snapshot = engine.snapshot();
        current = snapshot.config;
        rebuildTheme();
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
        rebuildTheme();
    }
    @Override public void onStateUpdated(final ComfortUiBackend.Snapshot next) {
        ui.post(new Runnable() {
            @Override public void run() {
                if (!resumed || isFinishing()) return;
                snapshot = next;
                if (next.configSeq >= engine.getConfigSeq()) current = next.config;
                refreshThemeOrViews();
            }
        });
    }
    private void save(ComfortConfig next) {
        current = next;
        engine.applyUserConfig(next);
        refreshThemeOrViews();
    }
    private void refreshThemeOrViews() {
        if (!k.palette.id.equals(current.appTheme)) rebuildTheme();
        else refresh();
    }
    private void rebuildTheme() {
        k = new KiaUi(this, current.appTheme);
        setTheme(k.night ? android.R.style.Theme_Holo_NoActionBar : android.R.style.Theme_Holo_Light_NoActionBar);
        build();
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
            navRows[i].setVisibility(i==2 && !snapshot.seatCaps.isFrontVentSupported() ? View.GONE : View.VISIBLE);
            navRows[i].setBackground(k.press(i==page ? k.selected : Color.TRANSPARENT,false));
            navMarkers[i].setBackgroundColor(i==page?k.accent:Color.TRANSPARENT);
            nav[i].setTextColor(i==page ? k.text : k.secondary);
            navIcons[i].setColor(i==page?k.text:k.secondary);
            panes[i].setVisibility(i==page ? View.VISIBLE : View.GONE);
        }
        for (Runnable r : bindings) r.run();
    }
    private void build() {
        bindings.clear();
        ComfortTheme.apply(this);
        LinearLayout root = column();
        root.setBackground(k.background());
        // OEM SystemUI owns the status bar: do not request fullscreen, overlay or immersive flags.
        FrameLayout header = new FrameLayout(this);
        TextView title = k.label("Comfort", 18, k.text);
        title.setGravity(Gravity.CENTER);
        header.addView(title,new FrameLayout.LayoutParams(-1,-1));
        root.addView(header,new LinearLayout.LayoutParams(-1,d(32)));
        divider(root);
        LinearLayout body = row();
        body.setGravity(Gravity.TOP);
        LinearLayout rail = column();
        for (int i=0;i<PAGES.length;i++) {
            final int index=i;
            LinearLayout group=column();
            navRows[i]=group;
            LinearLayout line=row();
            View marker=new View(this);
            navMarkers[i]=marker;
            line.addView(marker,new LinearLayout.LayoutParams(d(2),-1));
            View iconView=new View(this);
            navIcons[i]=new ComfortIcons(NAV_ICONS[i],k.secondary);
            iconView.setBackground(navIcons[i]);
            LinearLayout.LayoutParams iconParams=new LinearLayout.LayoutParams(d(17),d(17));
            iconParams.setMargins(d(11),0,d(9),0);
            line.addView(iconView,iconParams);
            TextView n=k.label(PAGES[i],14,k.secondary);
            nav[i]=n;
            line.addView(n,new LinearLayout.LayoutParams(0,-1,1f));
            group.addView(line,new LinearLayout.LayoutParams(-1,d(38)));
            divider(group);
            group.setContentDescription(PAGES[i]);
            group.setFocusable(true);
            group.setOnClickListener(new View.OnClickListener(){public void onClick(View v){page=index;refresh();}});
            rail.addView(group,new LinearLayout.LayoutParams(-1,-2));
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
            content.setPadding(d(12),d(7),d(14),d(8));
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
        r.setMinimumHeight(d(40));
        r.setPadding(0,d(5),0,d(5));
        LinearLayout labels=column();
        labels.addView(k.label(title,14,k.text));
        if(sub!=null) labels.addView(k.label(sub,11,k.secondary));
        r.addView(labels,new LinearLayout.LayoutParams(0,-2,1f));
        parent.addView(r,new LinearLayout.LayoutParams(-1,-2));
        divider(parent);
        return r;
    }
    private interface Toggle { boolean value(); void change(boolean value); }
    private void toggle(LinearLayout parent,String title,String sub,final Toggle model) {
        LinearLayout r=setting(parent,title,sub);
        final KiaControls.ToggleSwitch control=new KiaControls.ToggleSwitch(k);
        control.setContentDescription(title);
        control.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){
            public void onCheckedChanged(CompoundButton button,boolean checked){
                if(!control.isBinding())model.change(checked);
            }});
        r.addView(control,new LinearLayout.LayoutParams(d(56),d(30)));
        bind(new Runnable(){public void run(){control.bind(model.value());}});
    }
    private interface NumberModel { String value(); void step(int delta); boolean enabled(); boolean canStep(int delta); }
    private void stepper(LinearLayout parent,String title,String sub,final NumberModel model) {
        LinearLayout r=setting(parent,title,sub);
        final TextView minus=button("−",new View.OnClickListener(){public void onClick(View v){if(model.enabled()&&model.canStep(-1))model.step(-1);}});
        final TextView value=k.label("",16,k.text);value.setGravity(Gravity.CENTER);
        final TextView plus=button("+",new View.OnClickListener(){public void onClick(View v){if(model.enabled()&&model.canStep(1))model.step(1);}});
        minus.setContentDescription("Decrease "+title);plus.setContentDescription("Increase "+title);
        r.addView(minus,new LinearLayout.LayoutParams(d(37),d(36)));
        r.addView(value,new LinearLayout.LayoutParams(d(68),d(36)));
        r.addView(plus,new LinearLayout.LayoutParams(d(37),d(36)));
        bind(new Runnable(){public void run(){value.setText(model.value());boolean on=model.enabled();
            boolean down=on&&model.canStep(-1),up=on&&model.canStep(1);
            minus.setEnabled(down);plus.setEnabled(up);value.setAlpha(on?1f:0.45f);
            minus.setAlpha(down?1f:0.45f);plus.setAlpha(up?1f:0.45f);}});
    }
    private int threshold(int i) {return CabinDisplay.threshold(current,i,snapshot.metricUnits);}
    private void thresholdRow(LinearLayout parent,String title,String sub,final int index) {
        stepper(parent,title,sub,new NumberModel(){
            public String value(){return threshold(index)+(snapshot.metricUnits?"°C":"°F");}
            public void step(int delta){save(current.withAdjustedThreshold(index,delta,snapshot.metricUnits));}
            public boolean enabled(){return index==3?current.wheelEnabled:index>=4?current.ventEnabled:true;}
            public boolean canStep(int delta){return CabinDisplay.canStep(current,index,delta,snapshot.metricUnits);}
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
    private String wheel(){return CabinDisplay.wheel(snapshot.readings).label(true);}
    private KiaControls.DeviceTile tile(LinearLayout parent,String title,final String key,final boolean wheel,final boolean rear) {
        final KiaControls.DeviceTile tile=new KiaControls.DeviceTile(k,title,wheel);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1f);
        lp.setMargins(d(2),0,d(2),0);
        parent.addView(tile,lp);
        bind(new Runnable(){public void run(){
            boolean vent=!rear&&snapshot.seatCaps.isFrontVentSupported();
            CabinDisplay state=wheel?CabinDisplay.wheel(snapshot.readings):CabinDisplay.seat(snapshot.readings,key,vent);
            tile.bind(state,"passenger".equals(key)?occupancy():null);
            tile.setVisibility(rear&&("rear_left".equals(key)?!snapshot.seatCaps.isRearLeftHeatSupported():
                    !snapshot.seatCaps.isRearRightHeatSupported())?View.GONE:View.VISIBLE);
        }});
        return tile;
    }
    private void policyRow(LinearLayout parent,String title,final int which) {
        final LinearLayout group=column();
        parent.addView(group,new LinearLayout.LayoutParams(-1,-2));
        final LinearLayout r=setting(group,title,null);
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
            group.setVisibility(which==1&&!snapshot.seatCaps.isRearLeftHeatSupported()||which==2&&!snapshot.seatCaps.isRearRightHeatSupported()?View.GONE:View.VISIBLE);
        }});
    }
    private void themeSelector(LinearLayout parent) {
        LinearLayout r=setting(parent,"Application theme","Appearance only");
        final String[] ids={AppTheme.KIA,AppTheme.HYUNDAI_LIGHT,AppTheme.HYUNDAI_DARK};
        final String[] labels={"Kia","Hyundai Light","Hyundai Dark"};
        final TextView[] choices=new TextView[ids.length];
        for(int i=0;i<ids.length;i++){
            final String id=ids[i];
            choices[i]=button(labels[i],new View.OnClickListener(){public void onClick(View v){
                if(!id.equals(current.appTheme))save(current.withAppTheme(id));
            }});
            choices[i].setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,d(12));
            r.addView(choices[i],new LinearLayout.LayoutParams(d(i==0?55:103),d(36)));
        }
        bind(new Runnable(){public void run(){
            for(int i=0;i<ids.length;i++){
                boolean active=ids[i].equals(current.appTheme);
                choices[i].setSelected(active);
                choices[i].setContentDescription(labels[i]+(active?", selected":""));
                choices[i].setBackground(k.press(active?k.selected:k.panel,true));
                choices[i].setTextColor(active?k.accent:k.secondary);
            }
        }});
    }
    private void populate(LinearLayout parent,int index) {
        switch(index) {
        case 0:
            LinearLayout overview=row();
            overview.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout weather=column();
            weather.setPadding(0,0,d(9),0);
            weather.addView(k.label("Outside temperature",11,k.secondary));
            final TextView temp=k.label("",30,k.text);
            weather.addView(temp,new LinearLayout.LayoutParams(-1,d(34)));
            final TextView power=k.label("",11,k.secondary);
            weather.addView(power,new LinearLayout.LayoutParams(-1,d(17)));
            bind(new Runnable(){public void run(){
                String reading=ambient();
                boolean expanded=snapshot.seatCaps.isRearLeftHeatSupported()||snapshot.seatCaps.isRearRightHeatSupported();
                temp.setText(reading);
                temp.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,d(expanded&&!"Unavailable".equals(reading)?55:30));
                ViewGroup.LayoutParams lp=temp.getLayoutParams();
                int height=d(expanded?59:34);
                if(lp.height!=height){lp.height=height;temp.setLayoutParams(lp);}
                String ignition=snapshot.cabinState.ignOn==1?"Ignition on":
                        snapshot.cabinState.ignOn==0?"Ignition standby":"Ignition unknown";
                power.setText(ignition+" · "+(snapshot.connected?"HMG-API":"Disconnected"));
            }});
            final KiaControls.TemperatureSpectrum spectrum=new KiaControls.TemperatureSpectrum(k);
            weather.addView(spectrum,new LinearLayout.LayoutParams(-1,d(39)));
            bind(new Runnable(){public void run(){spectrum.bind(current,
                    snapshot.metricUnits?ComfortPolicy.readAmbientC(snapshot.readings):ComfortPolicy.readAmbientF(snapshot.readings),
                    snapshot.seatCaps.isFrontVentSupported(),snapshot.metricUnits);}});
            overview.addView(weather,new LinearLayout.LayoutParams(0,-2,42f));
            LinearLayout indicators=column();
            LinearLayout front=row();
            tile(front,"Driver","driver",false,false);
            tile(front,"Passenger","passenger",false,false);
            tile(front,"Wheel","wheel",true,false);
            indicators.addView(front,new LinearLayout.LayoutParams(-1,-2));
            final LinearLayout rear=row();
            final View leftSpace=new View(this),rightSpace=new View(this);
            rear.addView(leftSpace,new LinearLayout.LayoutParams(0,0,0.5f));
            tile(rear,"Rear left","rear_left",false,true);
            tile(rear,"Rear right","rear_right",false,true);
            rear.addView(rightSpace,new LinearLayout.LayoutParams(0,0,0.5f));
            indicators.addView(rear,new LinearLayout.LayoutParams(-1,-2));
            overview.addView(indicators,new LinearLayout.LayoutParams(0,-2,58f));
            parent.addView(overview,new LinearLayout.LayoutParams(-1,-2));
            bind(new Runnable(){public void run(){
                boolean left=snapshot.seatCaps.isRearLeftHeatSupported(),right=snapshot.seatCaps.isRearRightHeatSupported();
                rear.setVisibility(left||right?View.VISIBLE:View.GONE);
                float weight=left&&right?0.5f:1f;
                for(View space:new View[]{leftSpace,rightSpace}){
                    LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)space.getLayoutParams();
                    if(lp.weight!=weight){lp.weight=weight;space.setLayoutParams(lp);}
                }
            }});
            divider(parent);
            toggle(parent,"Automatic climate comfort","Apply initial seat and wheel settings",new Toggle(){public boolean value(){return current.climateEnabled;}public void change(boolean v){save(current.withClimateEnabled(v));}});
            toggle(parent,"Show activation notification",null,new Toggle(){public boolean value(){return current.toastOnApply;}public void change(boolean v){save(current.withToastOnApply(v));}});
            LinearLayout footer=row();
            final TextView status=k.label("",12,k.secondary);
            status.setPadding(0,0,d(6),0);
            footer.addView(status,new LinearLayout.LayoutParams(0,-2,1f));
            bind(new Runnable(){public void run(){status.setText(snapshot.lastClimateStatus);}});
            footer.addView(button("Run Climate Check",new View.OnClickListener(){public void onClick(View v){engine.triggerClimateNow();}}),new LinearLayout.LayoutParams(d(148),d(32)));
            parent.addView(footer,new LinearLayout.LayoutParams(-1,d(40)));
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
            themeSelector(parent);
            toggle(parent,"Temperature watchdog","Adjust levels and switch off as temperature changes",new Toggle(){public boolean value(){return current.watchdogEnabled;}public void change(boolean v){save(current.withWatchdog(v,current.watchdogMinutes));}});
            stepper(parent,"Check interval","1–10 minutes",new NumberModel(){public String value(){return current.watchdogMinutes+" min";}public void step(int delta){save(current.withWatchdog(current.watchdogEnabled,current.watchdogMinutes+delta));}public boolean enabled(){return current.watchdogEnabled;}public boolean canStep(int delta){return current.watchdogMinutes+delta>=1&&current.watchdogMinutes+delta<=10;}});
            info(parent,"Watchdog status",new Value(){public String get(){return !current.watchdogEnabled?"Disabled":!current.climateEnabled?"Auto climate off":snapshot.watchdogState;}});
            info(parent,"Last scheduled check",new Value(){public String get(){return current.watchdogEnabled&&current.climateEnabled?snapshot.watchdogLastCheck:"Not yet";}});
            final TextView outcome=k.label("",13,k.secondary);
            outcome.setPadding(0,d(6),0,d(6));
            parent.addView(outcome,new LinearLayout.LayoutParams(-1,-2));
            bind(new Runnable(){public void run(){outcome.setText("Result: "+(current.watchdogEnabled&&current.climateEnabled?snapshot.watchdogResult:"Not running"));}});
            info(parent,"Watchdog control",new Value(){public String get(){return "Temperature takes priority";}});
            toggle(parent,"Diagnostic logging","Optional troubleshooting messages; off by default",new Toggle(){public boolean value(){return current.diagnosticsEnabled;}public void change(boolean v){save(current.withDiagnostics(v));}});
            parent.addView(button("Export diagnostic logs to USB",new View.OnClickListener(){public void onClick(View v){
                engine.exportDiagnostics(new ComfortUiBackend.ExportResult(){public void complete(final String message){
                    ui.post(new Runnable(){public void run(){if(!isFinishing())android.widget.Toast.makeText(MainActivity.this,message,android.widget.Toast.LENGTH_LONG).show();}});
                }});
            }}),new LinearLayout.LayoutParams(-1,d(38)));
            parent.addView(button("Reset temperature thresholds",new View.OnClickListener(){public void onClick(View v){save(current.withDefaultThresholds());}}),new LinearLayout.LayoutParams(-1,d(38)));
            break;
        default: break;
        }
    }
}
