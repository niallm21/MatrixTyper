package com.niallm.cubesolver;

import android.app.Activity;
import android.graphics.Color;
import android.opengl.GLSurfaceView;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/**
 * Shows the scanned cube in 3D and walks through the solution move by move.
 */
public class SolveActivity extends Activity {

    public static final String EXTRA_FACELETS = "facelets";
    public static final String EXTRA_SOLUTION = "solution";
    public static final String EXTRA_CLASSES = "classes";

    private CubeRenderer renderer;
    private GLSurfaceView glView;
    private List<MoveUtil.Move> moves;
    private int[] classForFace;
    private String facelets;

    private int nextMove;          // index of the next move to perform
    private boolean playing;
    private boolean busy;          // an animation is in flight
    private boolean goingBack;

    private TextView title, desc, holdHint;
    private Button btnPrev, btnPlay, btnNext;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        facelets = getIntent().getStringExtra(EXTRA_FACELETS);
        String solution = getIntent().getStringExtra(EXTRA_SOLUTION);
        classForFace = getIntent().getIntArrayExtra(EXTRA_CLASSES);
        moves = MoveUtil.parse(solution);

        renderer = new CubeRenderer();
        renderer.setCubeState(facelets, classForFace);
        renderer.listener = new CubeRenderer.MoveListener() {
            @Override
            public void onMoveDone() {
                handler.post(new Runnable() {
                    @Override
                    public void run() { onAnimDone(); }
                });
            }
        };

        glView = new GLSurfaceView(this) {
            private float lx, ly;
            @Override
            public boolean onTouchEvent(MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        lx = e.getX(); ly = e.getY();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        renderer.addOrbit((e.getX() - lx) * 0.35f, (e.getY() - ly) * 0.35f);
                        lx = e.getX(); ly = e.getY();
                        return true;
                }
                return super.onTouchEvent(e);
            }
        };
        glView.setEGLContextClientVersion(2);
        glView.setRenderer(renderer);

        buildUi();
        updateHud();
    }

    private int dp(float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                getResources().getDisplayMetrics());
    }

    private void buildUi() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF0E1017);
        root.addView(glView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // top panel
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.VERTICAL);
        top.setPadding(dp(16), dp(28), dp(16), dp(12));
        top.setBackgroundColor(0xAA0E1017);

        title = new TextView(this);
        title.setTextColor(Color.WHITE);
        title.setTextSize(22);
        title.setGravity(Gravity.CENTER);
        top.addView(title);

        holdHint = new TextView(this);
        holdHint.setTextColor(0xFF9FB4D8);
        holdHint.setTextSize(13);
        holdHint.setGravity(Gravity.CENTER);
        holdHint.setPadding(0, dp(4), 0, 0);
        String uCol = Palette.NAMES[classForFace[0]];
        String fCol = Palette.NAMES[classForFace[2]];
        holdHint.setText("Hold your cube like the model: " + uCol + " centre on top, "
                + fCol + " centre facing you. Drag to look around.");
        top.addView(holdHint);

        root.addView(top, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP));

        // bottom panel
        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.VERTICAL);
        bottom.setPadding(dp(16), dp(12), dp(16), dp(20));
        bottom.setBackgroundColor(0xAA0E1017);

        desc = new TextView(this);
        desc.setTextColor(Color.WHITE);
        desc.setTextSize(16);
        desc.setGravity(Gravity.CENTER);
        desc.setMinLines(2);
        bottom.addView(desc);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, dp(10), 0, 0);

        btnPrev = mkButton("◀ Back");
        btnPlay = mkButton("▶ Play");
        btnNext = mkButton("Next ▶");
        btnPrev.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { stepBack(); }
        });
        btnPlay.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { togglePlay(); }
        });
        btnNext.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { stepForward(); }
        });
        row.addView(btnPrev);
        row.addView(btnPlay);
        row.addView(btnNext);
        bottom.addView(row);

        root.addView(bottom, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM));

        setContentView(root);
    }

    private Button mkButton(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(16);
        b.setAllCaps(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(4), 0, dp(4), 0);
        b.setLayoutParams(lp);
        return b;
    }

    private void updateHud() {
        int n = moves.size();
        if (nextMove >= n) {
            title.setText("Solved!  🎉");
            desc.setText("All " + n + " moves done - your cube should now be solved.\n"
                    + "Use ◀ Back to review, or scan another cube.");
        } else {
            MoveUtil.Move m = moves.get(nextMove);
            title.setText("Move " + (nextMove + 1) + " of " + n + "   —   " + m.notation());
            desc.setText(MoveUtil.describe(m, classForFace));
        }
        btnPrev.setEnabled(!busy && nextMove > 0);
        btnNext.setEnabled(!busy && nextMove < n);
        btnPlay.setEnabled(nextMove < n || playing);
        btnPlay.setText(playing ? "❚❚ Pause" : "▶ Play");
    }

    private void stepForward() {
        if (busy || nextMove >= moves.size()) return;
        MoveUtil.Move m = moves.get(nextMove);
        if (renderer.startMove(m.face, m.amount)) {
            busy = true;
            goingBack = false;
            updateHud();
        }
    }

    private void stepBack() {
        if (busy || nextMove == 0) return;
        playing = false;
        MoveUtil.Move inv = moves.get(nextMove - 1).inverse();
        if (renderer.startMove(inv.face, inv.amount)) {
            busy = true;
            goingBack = true;
            updateHud();
        }
    }

    private void togglePlay() {
        playing = !playing;
        if (playing && !busy) stepForward();
        updateHud();
    }

    private void onAnimDone() {
        busy = false;
        if (goingBack) nextMove--;
        else nextMove++;
        if (nextMove >= moves.size()) playing = false;
        updateHud();
        if (playing) {
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (playing && !busy) stepForward();
                }
            }, 650);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        glView.onResume();
    }

    @Override
    protected void onPause() {
        playing = false;
        glView.onPause();
        super.onPause();
    }
}
