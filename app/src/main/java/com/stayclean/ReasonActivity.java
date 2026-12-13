package com.stayclean;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** One more order, for a real reason: write it in a full sentence, then slide. */
public class ReasonActivity extends Activity {
    private EditText field;
    private TextView hint;
    private SlideConfirm slide;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Glass.BG);
        getWindow().setNavigationBarColor(Glass.BG);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        Glass.furnish(sv);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Glass.dp(this, 28), Glass.dp(this, 72), Glass.dp(this, 28), Glass.dp(this, 32));
        sv.addView(col, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        col.addView(Glass.text(this, "What makes this one needed?", R.font.inter_semibold, 27, Glass.TEXT));
        TextView sub = Glass.text(this, "A guest, a late shift, being unwell, nothing at home. Say it in a full sentence, "
                + "as you would to a friend. It stays on this phone.", R.font.inter_regular, 15, Glass.MUTED);
        sub.setLayoutParams(Glass.wrap(this, 12));
        col.addView(sub);

        field = new EditText(this);
        field.setBackground(new Glass.Pane(this, 24));
        field.setPadding(Glass.dp(this, 18), Glass.dp(this, 16), Glass.dp(this, 18), Glass.dp(this, 16));
        field.setTextColor(Glass.TEXT);
        field.setHintTextColor(Glass.FAINT);
        field.setHint("Today I need to order because…");
        field.setTextSize(16);
        field.setMinLines(4);
        field.setGravity(Gravity.TOP | Gravity.START);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        try { field.setTypeface(getResources().getFont(R.font.inter_regular)); } catch (Throwable ignored) {}
        col.addView(field, Glass.fill(this, 24));

        hint = Glass.text(this, "", R.font.inter_regular, 13, Glass.FAINT);
        hint.setLayoutParams(Glass.wrap(this, 10));
        col.addView(hint);

        View space = new View(this);
        col.addView(space, new LinearLayout.LayoutParams(1, 0, 1f));

        slide = new SlideConfirm(this, "Slide for one more order", new Runnable() { @Override public void run() { unlock(); } });
        col.addView(slide, Glass.fill(this, 28));
        TextView no = Glass.button(this, "Actually, I’ll pass", false, new Runnable() { @Override public void run() { finish(); } });
        col.addView(no, Glass.fill(this, 12));
        setContentView(sv);

        field.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { check(); }
            @Override public void afterTextChanged(Editable e) {}
        });
        check();
    }

    @Override protected void onStart() {
        super.onStart();
        OrderGate.ownScreen = true;
        OrderGate.hide();
    }

    @Override protected void onStop() {
        OrderGate.ownScreen = false;
        super.onStop();
    }

    private void check() {
        boolean ok = OrderRules.reasonIsSpecific(field.getText());
        hint.setText(ok ? "Thank you. Slide when you’re sure." : "A little more detail, a full sentence or two.");
        hint.setTextColor(ok ? Glass.AMBER : Glass.FAINT);
        slide.setAlpha(ok ? 1f : 0.45f);
    }

    private void unlock() {
        if (!OrderRules.reasonIsSpecific(field.getText())) {
            slide.reset();
            Toast.makeText(this, "Tell it a little more fully first.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (Orders.verdict(this) != OrderRules.Verdict.NEEDS_REASON) { finish(); return; }
        Orders.unlockWithReason(this, field.getText().toString().trim());
        Toast.makeText(this, "Open for one order, for 30 minutes.", Toast.LENGTH_LONG).show();
        finish();
    }
}
