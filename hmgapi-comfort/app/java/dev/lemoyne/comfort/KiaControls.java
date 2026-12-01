package dev.lemoyne.comfort;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.Gravity;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.view.View;

/** Native Canvas widgets, using original vector geometry; works without OEM framework. */
final class KiaControls {
    static final class ToggleSwitch extends CompoundButton {
        private final KiaUi k;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF track = new RectF();
        private boolean binding;
        ToggleSwitch(KiaUi theme) {
            super(theme.context);
            k=theme;
            setButtonDrawable((android.graphics.drawable.Drawable)null);
            setBackground(null);
            setClickable(true);
            setFocusable(true);
            setGravity(Gravity.CENTER);
        }
        void bind(boolean on) {
            binding=true;
            try { setChecked(on); } finally { binding=false; }
            invalidate();
        }
        boolean isBinding() {return binding;}
        @Override protected void onDraw(Canvas c) {
            float w=Math.min(getWidth()-k.d(8),k.d(35));
            float h=Math.min(getHeight()-k.d(6),k.d(17));
            if(w<=0||h<=0)return;
            float x=(getWidth()-w)*0.5f,y=(getHeight()-h)*0.5f;
            float r=h*0.5f;
            track.set(x,y,x+w,y+h);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(isChecked()?k.accent:k.line);
            c.drawRoundRect(track,r,r,paint);
            paint.setColor(isChecked()?(k.night?0xfff1edf7:0xffffffff):k.secondary);
            c.drawCircle(isChecked()?x+w-r:x+r,y+r,r-k.d(3),paint);
            if(isFocused()||isPressed()){
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(Math.max(1,k.d(1)));
                paint.setColor(k.text);
                c.drawRoundRect(track,r,r,paint);
                paint.setStyle(Paint.Style.FILL);
            }
        }
    }

    static final class DeviceTile extends LinearLayout {
        private final KiaUi k;
        private final boolean wheel;
        private final TextView label, value;
        private final Indicator indicator;
        DeviceTile(KiaUi theme,String title,boolean wheel) {
            super(theme.context);k=theme;this.wheel=wheel;
            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER);
            setPadding(k.d(2),k.d(2),k.d(2),k.d(2));
            indicator=new Indicator(theme,wheel);
            addView(indicator,new LayoutParams(-1,k.d(44)));
            label=k.label(title,11,k.secondary);label.setGravity(Gravity.CENTER);
            addView(label,new LayoutParams(-1,k.d(17)));
            value=k.label("Unknown",10,k.secondary);value.setGravity(Gravity.CENTER);
            addView(value,new LayoutParams(-1,-2));
        }
        void bind(CabinDisplay state,String detail) {
            String description=state.label(wheel);
            value.setText(description);
            value.setTextColor(state.mode==CabinDisplay.HEAT?k.heat:state.mode==CabinDisplay.VENT?k.cool:k.secondary);
            indicator.bind(state);
            setContentDescription(label.getText()+", "+value.getText()+(detail==null?"":", "+detail));
        }
    }

    private static final class Indicator extends View {
        final KiaUi k; final boolean wheel;
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        final ComfortIcons icon;
        CabinDisplay state;
        Indicator(KiaUi theme,boolean wheel) {
            super(theme.context);k=theme;this.wheel=wheel;
            icon=new ComfortIcons(wheel?ComfortIcons.WHEEL:ComfortIcons.SEAT_OUTLINE,k.secondary);
        }
        void bind(CabinDisplay next){state=next;invalidate();}
        @Override protected void onDraw(Canvas c) {
            int color=state==null?k.secondary:state.mode==CabinDisplay.HEAT?k.heat:
                    state.mode==CabinDisplay.VENT?k.cool:k.secondary;
            int size=Math.min(k.d(32),getHeight()-k.d(10));
            if(size<=0)return;
            int x=(getWidth()-size)/2,y=k.d(1);
            icon.setColor(color);
            icon.setBounds(x,y,x+size,y+size);icon.draw(c);
            int count=wheel?1:3;
            int level=state==null?0:state.level;
            float width=k.d(wheel?17:9),gap=k.d(3);
            float left=(getWidth()-(count*width+(count-1)*gap))*0.5f;
            for(int i=0;i<count;i++){
                paint.setColor(i<level?color:k.line);
                float pos=left+i*(width+gap);
                c.drawRect(pos,y+size+k.d(4),pos+width,y+size+k.d(6),paint);
            }
        }
    }
    /** Compact flat warm-red / neutral / cool-blue spectrum from the approved demo. */
    static final class TemperatureSpectrum extends View {
        private final KiaUi k;
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private ComfortConfig cfg=ComfortConfig.defaults();
        private float ambient=Float.NaN;
        private boolean vent=true,metric;
        TemperatureSpectrum(KiaUi theme){super(theme.context);k=theme;}
        void bind(ComfortConfig next,float temp,boolean vent,boolean metric){
            cfg=next;ambient=temp;this.vent=vent;this.metric=metric;invalidate();
        }
        private float at(float value,float min,float max){
            return Math.max(0,Math.min(1,(value-min)/(max-min)))*getWidth();
        }
        @Override protected void onDraw(Canvas c){
            float min=metric?-20:-5,max=metric?46:115;
            int hh=CabinDisplay.threshold(cfg,0,metric),hm=CabinDisplay.threshold(cfg,1,metric),
                hl=CabinDisplay.threshold(cfg,2,metric),vl=CabinDisplay.threshold(cfg,4,metric),
                vm=CabinDisplay.threshold(cfg,5,metric),vh=CabinDisplay.threshold(cfg,6,metric);
            min=Math.min(min,hh-5);max=Math.max(max,vent?vh+5:hl+5);
            float[] points={0,at(hh,min,max),at(hm,min,max),at(hl,min,max),
                vent?at(vl,min,max):getWidth(),vent?at(vm,min,max):getWidth(),
                vent?at(vh,min,max):getWidth(),getWidth()};
            int neutral=k.night?0xff454552:0xffc9c5d2;
            int[] colors={0xffbd6656,0xffd28b72,0xffe5b69a,neutral,0xff8baed0,0xff5a88bd,0xff3d64a6};
            float top=k.d(7),bottom=k.d(11);
            for(int i=0;i<colors.length;i++){
                p.setColor(cfg.climateEnabled&&(i<4||cfg.ventEnabled)?colors[i]:neutral);
                c.drawRect(points[i],top,points[i+1],bottom,p);
            }
            if(!Float.isNaN(ambient)){
                float x=Math.max(k.d(1),Math.min(getWidth()-k.d(1),at(ambient,min,max)));
                p.setColor(k.text);p.setStrokeWidth(Math.max(1,k.d(1)));
                c.drawLine(x,top-k.d(3),x,bottom+k.d(3),p);
            }
            p.setColor(k.secondary);p.setTextSize(k.d(9));p.setTextAlign(Paint.Align.LEFT);
            c.drawText("Heating",0,k.d(23),p);
            p.setTextAlign(Paint.Align.CENTER);c.drawText("Neutral",getWidth()*0.5f,k.d(23),p);
            if(vent){p.setTextAlign(Paint.Align.RIGHT);c.drawText("Ventilation",getWidth(),k.d(23),p);}
        }
    }
    private KiaControls(){}
}
