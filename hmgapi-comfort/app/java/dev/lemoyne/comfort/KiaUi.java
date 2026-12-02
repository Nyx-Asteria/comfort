package dev.lemoyne.comfort;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.graphics.drawable.Drawable;
import android.util.StateSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.TextView;

/** Native API 19 Kia-style presentation tokens; no OEM code or bundled firmware assets. */
final class KiaUi {
    final Context context;
    final boolean night;
    final int text, secondary, line, panel, selected, accent, heat, cool;
    final float scale;
    KiaUi(Context c) {
        context = c;
        night = ComfortUiBackendFactory.forceDark() || (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                != Configuration.UI_MODE_NIGHT_NO;
        float widthDp = c.getResources().getDisplayMetrics().widthPixels /
                c.getResources().getDisplayMetrics().density;
        scale = Math.max(0.8f, Math.min(2.0f, widthDp / 960f));
        text = night ? 0xffeeeeF2 : 0xff292833;
        secondary = night ? 0xffb5b3c1 : 0xff5c5968;
        line = night ? 0xff42414d : 0xffc9c6d1;
        panel = night ? 0xff1c1c25 : 0xffeeedf3;
        selected = night ? 0xff383247 : 0xffd8d1e8;
        accent = night ? 0xffad9acb : 0xff655181;
        heat = night ? 0xfff0a063 : 0xffa54b15;
        cool = night ? 0xff81c7e4 : 0xff126c97;
    }
    int d(float n) { return Math.round(n * scale * context.getResources().getDisplayMetrics().density); }
    TextView label(String value, float size, int color) {
        TextView v = new TextView(context);
        v.setText(value);
        v.setTextColor(color);
        v.setTextSize(TypedValue.COMPLEX_UNIT_PX, d(size));
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setIncludeFontPadding(false);
        return v;
    }
    Drawable background() {
        // Exact OEM background is a follow-up, after resource ID and asset access are verified.
        return new GradientDrawable(GradientDrawable.Orientation.TL_BR, night
                ? new int[]{0xff15171e, 0xff262331}
                : new int[]{0xfff6f5f8, 0xffe5e2eb});
    }
    Drawable shape(int color, boolean outline) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(d(2));
        if (outline) g.setStroke(Math.max(1,d(0.7f)),line);
        return g;
    }
    Drawable press(int color, boolean outline) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed}, shape(selected, outline));
        states.addState(new int[]{android.R.attr.state_focused}, shape(selected, outline));
        states.addState(StateSet.WILD_CARD, shape(color, outline));
        return states;
    }
}
