package com.rethor.collection;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** The collection's front door: a list of the games. Each opens its own start screen (the same
 *  as in the game's own app: setup the first time, then the choice of character or mode). Pick
 *  with the d-pad and A, or a tap. */
public class LauncherActivity extends Activity {
    private static final int RED = 0xFFC0141C, GLOW = 0xFFE0101A, DIM = 0xFF7E7A76;
    private static final Typeface SERIF = Typeface.create(Typeface.SERIF, Typeface.BOLD);

    /** A game: its title, what it holds, and its start screen. */
    private record Game(String title, String sub, Class<? extends Activity> start) {}

    private static final Game[] GAMES = {
        new Game("RESIDENT EVIL 2", "LEON  ·  CLAIRE", com.re2thor.setup.SetupActivity.class),
        new Game("RESIDENT EVIL 3", "NEMESIS  ·  THE MERCENARIES", com.re3thor.setup.SetupActivity.class),
    };

    private final List<TextView[]> rows = new ArrayList<>();
    private int sel;
    private ObjectAnimator pulse;

    private float dp() { return getResources().getDisplayMetrics().density; }

    private TextView text(float sp, int color) {
        TextView t = new TextView(this);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setTypeface(SERIF);
        return t;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        float dp = dp();
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.BLACK);

        TextView head = text(15, DIM);
        head.setLetterSpacing(0.6f);
        head.setText("COLLECTION");
        root.addView(head);
        View rule = new View(this);
        rule.setBackgroundColor(0xA0C0141C);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams((int) (240 * dp), Math.max(1, (int) dp));
        rlp.topMargin = (int) (10 * dp);
        rlp.bottomMargin = (int) (22 * dp);
        root.addView(rule, rlp);

        for (int i = 0; i < GAMES.length; i++) {
            Game g = GAMES[i];
            TextView title = text(30, DIM);
            title.setLetterSpacing(0.22f);
            title.setText(g.title());
            TextView sub = text(13, DIM);
            sub.setLetterSpacing(0.4f);
            sub.setText(g.sub());
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setGravity(Gravity.CENTER);
            row.setPadding((int) (24 * dp), (int) (10 * dp), (int) (24 * dp), (int) (10 * dp));
            row.addView(title);
            row.addView(sub);
            int at = i;
            row.setOnClickListener(v -> { select(at); open(); });
            row.setFocusable(false);                // the pad moves the selection, not focus
            row.setDefaultFocusHighlightEnabled(false);
            root.addView(row);
            rows.add(new TextView[] { title, sub });
        }
        setContentView(root);
        select(0);
        hideBars();
    }

    private void select(int i) {
        sel = i;
        float dp = dp();
        for (int k = 0; k < rows.size(); k++) {
            boolean on = k == sel;
            TextView[] r = rows.get(k);
            r[0].setTextColor(on ? Color.WHITE : DIM);
            r[0].setShadowLayer(on ? 14 * dp : 4 * dp, 0, 0, on ? GLOW : 0xFF000000);
            r[1].setTextColor(on ? RED : 0xFF4A4644);
            r[0].setAlpha(1f);
        }
        if (pulse != null) pulse.cancel();
        pulse = ObjectAnimator.ofFloat(rows.get(sel)[0], View.ALPHA, 1f, 0.72f);
        pulse.setDuration(900);
        pulse.setRepeatCount(ValueAnimator.INFINITE);
        pulse.setRepeatMode(ValueAnimator.REVERSE);
        pulse.start();
    }

    private void open() {
        startActivity(new Intent(this, GAMES[sel].start()));
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
        switch (e.getKeyCode()) {
            case KeyEvent.KEYCODE_DPAD_UP:
                if (down) select((sel + rows.size() - 1) % rows.size());
                return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                if (down) select((sel + 1) % rows.size());
                return true;
            case KeyEvent.KEYCODE_BUTTON_A:
            case KeyEvent.KEYCODE_BUTTON_START:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_DPAD_CENTER:
                if (!down) open();
                return true;
            default:
                return super.dispatchKeyEvent(e);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideBars();
    }

    /** Full screen: the status and navigation bars away, back for a swipe from the edge. */
    private void hideBars() {
        getWindow().setDecorFitsSystemWindows(false);
        WindowInsetsController c = getWindow().getInsetsController();
        if (c == null) return;
        c.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
        c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
    }
}
