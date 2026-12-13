package com.stayclean;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** What is shown when something was stopped: the line to push with, the slider, and the gold afterwards. */
final class RiseView {
    private RiseView() {}

    /**
     * @param top    what sits at the top of the screen (why we are here)
     * @param line   {before, after}
     * @param other  an extra choice under the slider, or null. It goes once the slide is done.
     * @param done   the Done button, shown only after the slide
     */
    static View build(final Context c, View[] top, final String[] line, String slide, final View other, final Runnable done) {
        FrameLayout root = new FrameLayout(c);
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(Glass.dp(c, 28), Glass.dp(c, 72), Glass.dp(c, 28), Glass.dp(c, other == null ? 96 : 40));
        col.setClickable(true);
        Glass.furnish(col);
        for (View v : top) col.addView(v);
        col.addView(new View(c), new LinearLayout.LayoutParams(1, 0, 1f));

        final MorphText words = new MorphText(c, line[0], line[1]);
        col.addView(words, Glass.fill(c, 0));

        FrameLayout slot = new FrameLayout(c);
        col.addView(slot, Glass.fill(c, 26));
        final TextView close = Glass.button(c, "Done", false, done);
        close.setVisibility(View.INVISIBLE);
        final EdgeLight light = new EdgeLight(c);
        final SlideRise[] slider = {null};
        slider[0] = new SlideRise(c, slide, new Runnable() {
            @Override public void run() {
                light.brush();
                Rise.stay();
                boolean motion = Glass.motion();
                words.postDelayed(new Runnable() { @Override public void run() { words.morph(); } }, motion ? 260 : 0);
                if (other != null) {
                    other.setEnabled(false);
                    other.setClickable(false);
                    other.animate().alpha(0f).setDuration(motion ? 300 : 0).start();
                }
                slider[0].animate().alpha(0f).setStartDelay(motion ? 800 : 0).setDuration(motion ? 600 : 0)
                        .withEndAction(new Runnable() { @Override public void run() { slider[0].setVisibility(View.INVISIBLE); } }).start();
                close.setVisibility(View.VISIBLE);
                close.setAlpha(0f);
                close.animate().alpha(1f).setStartDelay(motion ? 2000 : 0).setDuration(motion ? 700 : 0).start();
            }
        });
        FrameLayout.LayoutParams mid = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        close.setMinWidth(Glass.dp(c, 140));
        slot.addView(close, mid);
        slot.addView(slider[0], new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (other != null) col.addView(other, Glass.fill(c, 14));

        root.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(light, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return root;
    }
}
