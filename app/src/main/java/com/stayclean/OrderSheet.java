package com.stayclean;

import android.app.Activity;
import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Bottom sheet for the weekly order limit: one number, two buttons. */
final class OrderSheet {
    private final Activity act;
    private final Runnable onSaved;
    private FrameLayout scrim;
    private LinearLayout sheet;
    private TextView number;
    private int value;
    private boolean closing;

    OrderSheet(Activity act, Runnable onSaved) { this.act = act; this.onSaved = onSaved; }

    boolean isOpen() { return scrim != null && !closing; }

    /** The sheet's own surface: solid enough to read on, with the same lit rim as the cards. */
    static android.graphics.drawable.Drawable surface(Context c) {
        android.graphics.drawable.GradientDrawable base = new android.graphics.drawable.GradientDrawable();
        base.setColor(0xFF121317);
        base.setCornerRadius(Glass.dp(c, 32));
        return new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{base, new Glass.Pane(c, 32)});
    }

    void show() {
        if (scrim != null) return;
        final Context c = act;
        OrderRules.State s = Orders.state(c);
        value = s.nextLimit > 0 ? s.nextLimit : s.limit;

        scrim = new FrameLayout(c);
        scrim.setBackgroundColor(0xB3000000);
        scrim.setClickable(true);
        scrim.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { dismiss(); } });

        sheet = new LinearLayout(c);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setBackground(surface(c));
        sheet.setClickable(true);
        sheet.setPadding(Glass.dp(c, 24), Glass.dp(c, 24), Glass.dp(c, 24), Glass.dp(c, 24));
        sheet.addView(Glass.text(c, "Food orders a week", R.font.inter_semibold, 19, Glass.TEXT));

        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView minus = Glass.button(c, "−", false, new Runnable() { @Override public void run() { step(-1); } });
        minus.setTextSize(24);
        minus.setContentDescription("One fewer");
        TextView plus = Glass.button(c, "+", false, new Runnable() { @Override public void run() { step(1); } });
        plus.setTextSize(24);
        plus.setContentDescription("One more");
        number = Glass.text(c, String.valueOf(value), R.font.inter_light, 64, Glass.TEXT);
        number.setGravity(Gravity.CENTER);
        row.addView(minus, new LinearLayout.LayoutParams(Glass.dp(c, 64), Glass.dp(c, 64)));
        row.addView(number, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(plus, new LinearLayout.LayoutParams(Glass.dp(c, 64), Glass.dp(c, 64)));
        sheet.addView(row, Glass.fill(c, 20));

        TextView note = Glass.text(c, "Fewer applies now. More starts next Monday. One extra order can be opened with a written reason, "
                + "and no week goes past " + OrderRules.MAX_LIMIT + ".", R.font.inter_regular, 13, Glass.MUTED);
        note.setLayoutParams(Glass.wrap(c, 18));
        sheet.addView(note);
        sheet.addView(Glass.button(c, "Save", true, new Runnable() { @Override public void run() { save(); } }), Glass.fill(c, 22));

        FrameLayout.LayoutParams sl = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        int m = Glass.dp(c, 8);
        sl.setMargins(m, 0, m, m);
        scrim.addView(sheet, sl);
        ((ViewGroup) act.findViewById(android.R.id.content)).addView(scrim,
                new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        scrim.setAlpha(0f);
        scrim.animate().alpha(1f).setDuration(260).start();
        sheet.setTranslationY(Glass.dp(c, 320));
        sheet.animate().translationY(0).setDuration(440).setInterpolator(Glass.EASE).start();
    }

    private void step(int d) {
        value = OrderRules.clamp(value + d);
        number.setText(String.valueOf(value));
    }

    private void save() {
        boolean now = Orders.setLimit(act, value);
        if (!now) android.widget.Toast.makeText(act, value + " a week starts on Monday.", android.widget.Toast.LENGTH_LONG).show();
        dismiss();
        if (onSaved != null) act.getWindow().getDecorView().postDelayed(onSaved, 360);
    }

    void dismiss() {
        if (scrim == null || closing) return;
        closing = true;
        final FrameLayout s = scrim;
        s.animate().alpha(0f).setDuration(260).start();
        sheet.animate().translationY(sheet.getHeight()).setDuration(300).setInterpolator(Glass.EASE)
                .withEndAction(new Runnable() { @Override public void run() { remove(s); } }).start();
    }

    void abort() { if (scrim != null) remove(scrim); }

    private void remove(FrameLayout s) {
        try { ((ViewGroup) s.getParent()).removeView(s); } catch (Throwable ignored) {}
        scrim = null; sheet = null; closing = false;
    }
}
