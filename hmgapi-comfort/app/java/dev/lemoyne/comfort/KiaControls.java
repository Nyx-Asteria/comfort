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
            float w=Math.min(getWidth()-k.d(10),k.d(48));
            float h=Math.min(getHeight()-k.d(6),k.d(24));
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
            setPadding(k.d(5),k.d(4),k.d(5),k.d(4));
            setBackground(k.shape(k.panel,true));
            label=k.label(title,13,k.text);label.setGravity(Gravity.CENTER);
            addView(label,new LayoutParams(-1,k.d(20)));
            indicator=new Indicator(theme,wheel);
            addView(indicator,new LayoutParams(-1,k.d(36)));
            value=k.label("Unknown",12,k.secondary);value.setGravity(Gravity.CENTER);
            addView(value,new LayoutParams(-1,k.d(20)));
        }
        void bind(CabinDisplay state,String detail) {
            String description=state.label(wheel);
            value.setText(detail==null?description:description+" · "+detail);
            value.setTextColor(state.mode==CabinDisplay.HEAT?k.heat:state.mode==CabinDisplay.VENT?k.cool:k.secondary);
            indicator.bind(state);
            setContentDescription(label.getText()+", "+value.getText());
        }
    }

    private static final class Indicator extends View {
        final KiaUi k; final boolean wheel;
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        final ComfortIcons icon;
        CabinDisplay state;
        Indicator(KiaUi theme,boolean wheel) {
            super(theme.context);k=theme;this.wheel=wheel;
            icon=new ComfortIcons(wheel?ComfortIcons.WHEEL:ComfortIcons.SEAT_WAVE,k.secondary);
        }
        void bind(CabinDisplay next){state=next;invalidate();}
        @Override protected void onDraw(Canvas c) {
            int color=state==null?k.secondary:state.mode==CabinDisplay.HEAT?k.heat:
                    state.mode==CabinDisplay.VENT?k.cool:k.secondary;
            int size=Math.min(k.d(28),getHeight()-k.d(2));
            if(size<=0)return;
            int total=wheel?size:size+k.d(30);
            int x=(getWidth()-total)/2;
            int y=(getHeight()-size)/2;
            icon.setColor(color);
            icon.setBounds(x,y,x+size,y+size);icon.draw(c);
            // Wheel has exactly one on/off indicator, never three heat stages.
            if(wheel)return;
            int level=state==null?0:state.level;
            float left=x+size+k.d(5);
            for(int i=0;i<3;i++){
                paint.setColor(i<level?color:k.line);
                float top=y+size-(i+1)*k.d(6);
                c.drawRect(left+i*k.d(7),top,left+i*k.d(7)+k.d(4),y+size,paint);
            }
        }
    }
    private KiaControls(){}
}
