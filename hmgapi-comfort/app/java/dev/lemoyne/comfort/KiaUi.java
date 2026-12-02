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
    final AppTheme.Palette palette;
    KiaUi(Context c, String theme) {
        context = c;
        boolean systemNight = ComfortUiBackendFactory.forceDark() || (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                != Configuration.UI_MODE_NIGHT_NO;
        palette = AppTheme.resolve(theme, systemNight);
        night = palette.night;
        float widthDp = c.getResources().getDisplayMetrics().widthPixels /
                c.getResources().getDisplayMetrics().density;
        scale = Math.max(0.8f, Math.min(2.0f, widthDp / 960f));
        text=palette.text; secondary=palette.secondary; line=palette.line; panel=palette.panel;
        selected=palette.selected; accent=palette.accent; heat=palette.heat; cool=palette.cool;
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
        return new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{palette.backgroundStart, palette.backgroundEnd});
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
