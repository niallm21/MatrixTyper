package com.niallm.cubesolver;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.opengl.GLSurfaceView;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/**
 * Plays one lesson of the "Learn to solve" course: a sequence of info cards,
 * animated demos, tap-along practice, memory quizzes and stopwatch drills.
 */
public class LessonActivity extends Activity {

    public static final String EXTRA_LESSON = "lesson";

    private int lessonIdx;
    private LessonData.Lesson lesson;
    private int stepIdx;

    private CubeRenderer renderer;
    private GLSurfaceView glView;
    private TextView header, stepTitle, stepText, status;
    private LinearLayout controls;
    private final Handler ui = new Handler(Looper.getMainLooper());

    // per-step state
    private List<MoveUtil.Move> demoMoves;
    private int demoIdx;
    private boolean demoPlaying;
    private List<MoveUtil.Move> expected;
    private int inputIdx;
    private boolean inputDone;
    private long drillStart;
    private int drillReps;
    private boolean drillRunning;
    private Button playBtn, continueBtn, repBtn;
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (drillRunning) {
                status.setText(formatTime(SystemClock.uptimeMillis() - drillStart)
                        + "   reps: " + drillReps + "/" + step().reps);
                ui.postDelayed(this, 100);
            }
        }
    };

    private LessonData.Step step() {
        return lesson.steps[stepIdx];
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        lessonIdx = getIntent().getIntExtra(EXTRA_LESSON, 0);
        lesson = LessonData.LESSONS[lessonIdx];

        renderer = new CubeRenderer();
        renderer.speed = 1.4f;
        renderer.listener = new CubeRenderer.MoveListener() {
            @Override
            public void onMoveDone() {
                ui.post(new Runnable() {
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
        enterStep(0);
    }

    private int dp(float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                getResources().getDisplayMetrics());
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0E1017);

        header = new TextView(this);
        header.setTextColor(0xFF9FB4D8);
        header.setTextSize(13);
        header.setGravity(Gravity.CENTER);
        header.setPadding(dp(16), dp(26), dp(16), 0);
        root.addView(header);

        stepTitle = new TextView(this);
        stepTitle.setTextColor(Color.WHITE);
        stepTitle.setTextSize(20);
        stepTitle.setGravity(Gravity.CENTER);
        stepTitle.setPadding(dp(16), dp(2), dp(16), dp(6));
        root.addView(stepTitle);

        root.addView(glView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        ScrollView sv = new ScrollView(this);
        stepText = new TextView(this);
        stepText.setTextColor(0xFFD6E2F5);
        stepText.setTextSize(14);
        stepText.setPadding(dp(20), dp(8), dp(20), dp(8));
        sv.addView(stepText);
        root.addView(sv, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(126)));

        status = new TextView(this);
        status.setTextColor(0xFFFFD866);
        status.setTextSize(16);
        status.setTypeface(Typeface.MONOSPACE);
        status.setGravity(Gravity.CENTER);
        status.setMinLines(1);
        status.setPadding(dp(12), 0, dp(12), dp(2));
        root.addView(status);

        controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.VERTICAL);
        controls.setPadding(dp(10), 0, dp(10), dp(14));
        root.addView(controls);

        setContentView(root);
    }

    // --- step lifecycle ---------------------------------------------------

    private void enterStep(int idx) {
        stepIdx = idx;
        LessonData.Step s = step();
        demoPlaying = false;
        drillRunning = false;
        inputDone = false;
        inputIdx = 0;
        demoIdx = 0;

        header.setText(lesson.title + "  —  step " + (idx + 1) + " of " + lesson.steps.length);
        stepTitle.setText(s.title);
        stepText.setText(s.text);
        status.setText("");

        // cube start state
        List<MoveUtil.Move> setup;
        if (s.setup != null) {
            setup = MoveUtil.parse(s.setup);
        } else if (s.alg != null && s.kind != LessonData.DRILL) {
            setup = MoveUtil.inverse(MoveUtil.parse(s.alg));
        } else {
            setup = MoveUtil.parse("");
        }
        String state = CubeSim.apply(SolverUtil.SOLVED, setup);
        renderer.setCubeState(state, LessonData.LEARN_CLASSES);

        if (s.alg != null) {
            demoMoves = MoveUtil.parse(s.alg);
            expected = MoveUtil.expandQuarters(demoMoves);
        }

        controls.removeAllViews();
        switch (s.kind) {
            case LessonData.INFO:
                addContinueRow(true);
                break;
            case LessonData.DEMO:
                buildDemoControls();
                break;
            case LessonData.TRY:
            case LessonData.QUIZ:
                buildInputControls(s.kind == LessonData.QUIZ);
                break;
            case LessonData.DRILL:
                buildDrillControls();
                break;
        }
    }

    private void nextStep() {
        if (stepIdx + 1 < lesson.steps.length) {
            enterStep(stepIdx + 1);
        } else {
            getSharedPreferences("learn", Context.MODE_PRIVATE).edit()
                    .putBoolean("done_" + lessonIdx, true).apply();
            finish();
        }
    }

    private Button mkBtn(String label, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(15);
        b.setOnClickListener(l);
        return b;
    }

    private LinearLayout row() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER);
        controls.addView(r, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return r;
    }

    private void addTo(LinearLayout r, Button b, float weight) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, weight);
        lp.setMargins(dp(3), 0, dp(3), 0);
        r.addView(b, lp);
    }

    private void addContinueRow(boolean enabled) {
        LinearLayout r = row();
        boolean last = stepIdx + 1 >= lesson.steps.length;
        continueBtn = mkBtn(last ? "Finish lesson  ✓" : "Continue  ▶", new View.OnClickListener() {
            @Override public void onClick(View v) { nextStep(); }
        });
        continueBtn.setEnabled(enabled);
        addTo(r, continueBtn, 1f);
    }

    // --- DEMO -------------------------------------------------------------

    private void buildDemoControls() {
        LinearLayout r = row();
        playBtn = mkBtn("▶ Play", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (demoPlaying) {
                    demoPlaying = false;
                    playBtn.setText("▶ Play");
                } else {
                    if (demoIdx >= demoMoves.size()) restartDemo();
                    demoPlaying = true;
                    playBtn.setText("❚❚ Pause");
                    playNextDemoMove();
                }
            }
        });
        Button replay = mkBtn("↻ Replay", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                restartDemo();
                demoPlaying = true;
                playBtn.setText("❚❚ Pause");
                playNextDemoMove();
            }
        });
        addTo(r, playBtn, 1f);
        addTo(r, replay, 1f);
        addContinueRow(true);
        status.setText(MoveUtil.notation(demoMoves));
    }

    private void restartDemo() {
        demoIdx = 0;
        LessonData.Step s = step();
        List<MoveUtil.Move> setup = s.setup != null
                ? MoveUtil.parse(s.setup) : MoveUtil.inverse(demoMoves);
        renderer.setCubeState(CubeSim.apply(SolverUtil.SOLVED, setup), LessonData.LEARN_CLASSES);
        status.setText(MoveUtil.notation(demoMoves));
    }

    private void playNextDemoMove() {
        if (!demoPlaying || demoIdx >= demoMoves.size()) return;
        MoveUtil.Move m = demoMoves.get(demoIdx);
        if (renderer.startMove(m.face, m.amount)) {
            status.setText(m.notation() + "  (" + (demoIdx + 1) + "/" + demoMoves.size() + ")   "
                    + MoveUtil.describe(m, LessonData.LEARN_CLASSES));
        }
    }

    // --- TRY / QUIZ -------------------------------------------------------

    private void buildInputControls(final boolean quiz) {
        final String[] faces = {"U", "R", "F", "D", "L", "B"};
        for (int rowI = 0; rowI < 2; rowI++) {
            LinearLayout r = row();
            for (int f = 0; f < 6; f++) {
                final int face = f;
                final int amount = rowI == 0 ? 1 : 3;
                Button b = mkBtn(faces[f] + (rowI == 0 ? "" : "'"), new View.OnClickListener() {
                    @Override public void onClick(View v) { onMoveTapped(face, amount); }
                });
                b.setTextSize(14);
                b.setMinWidth(0);
                b.setMinimumWidth(0);
                b.setPadding(0, b.getPaddingTop(), 0, b.getPaddingBottom());
                addTo(r, b, 1f);
            }
        }
        LinearLayout r = row();
        Button restart = mkBtn("↻ Restart", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                inputIdx = 0;
                inputDone = false;
                renderer.setCubeState(
                        CubeSim.apply(SolverUtil.SOLVED, MoveUtil.inverse(MoveUtil.parse(step().alg))),
                        LessonData.LEARN_CLASSES);
                continueBtn.setEnabled(false);
                updateInputStatus(quiz, null);
            }
        });
        addTo(r, restart, 1f);
        if (quiz) {
            Button hint = mkBtn("💡 Hint", new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (inputIdx < expected.size()) {
                        updateInputStatus(true, "hint: next is " + expected.get(inputIdx).notation());
                    }
                }
            });
            addTo(r, hint, 1f);
        }
        addContinueRow(false);
        updateInputStatus(quiz, null);
    }

    private void onMoveTapped(int face, int amount) {
        if (inputDone || expected == null || inputIdx >= expected.size()) return;
        boolean quiz = step().kind == LessonData.QUIZ;
        MoveUtil.Move want = expected.get(inputIdx);
        if (want.face == face && want.amount == amount) {
            if (!renderer.startMove(face, amount)) return; // still animating; ignore tap
            inputIdx++;
            if (inputIdx >= expected.size()) {
                inputDone = true;
                continueBtn.setEnabled(true);
                status.setText("✓ Solved it - nicely done!");
            } else {
                updateInputStatus(quiz, null);
            }
        } else {
            updateInputStatus(quiz, quiz ? "not quite - try again (or Hint)"
                    : "not quite - next move is " + want.notation());
        }
    }

    private void updateInputStatus(boolean quiz, String note) {
        StringBuilder sb = new StringBuilder();
        if (quiz) {
            for (int i = 0; i < expected.size(); i++) sb.append(i < inputIdx ? "●" : "○");
        } else {
            for (int i = 0; i < expected.size(); i++) {
                if (i > 0) sb.append(' ');
                if (i == inputIdx) sb.append('[');
                sb.append(expected.get(i).notation());
                if (i == inputIdx) sb.append(']');
            }
        }
        if (note != null) sb.append("\n").append(note);
        status.setText(sb.toString());
    }

    // --- DRILL ------------------------------------------------------------

    private void buildDrillControls() {
        LinearLayout r = row();
        repBtn = mkBtn("▶ Start", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!drillRunning) {
                    drillRunning = true;
                    drillReps = 0;
                    drillStart = SystemClock.uptimeMillis();
                    repBtn.setText("Rep done!");
                    ui.post(ticker);
                } else {
                    drillReps++;
                    if (drillReps >= step().reps) {
                        drillRunning = false;
                        long total = SystemClock.uptimeMillis() - drillStart;
                        repBtn.setText("▶ Again");
                        finishDrill(total);
                    }
                }
            }
        });
        addTo(r, repBtn, 1f);
        addContinueRow(true);
        long best = getSharedPreferences("learn", Context.MODE_PRIVATE)
                .getLong(drillKey(), 0);
        status.setText(step().reps + " reps of  " + step().alg
                + (best > 0 ? "   best: " + formatTime(best) : ""));
    }

    private String drillKey() {
        return "drill_" + lessonIdx + "_" + stepIdx;
    }

    private void finishDrill(long total) {
        long best = getSharedPreferences("learn", Context.MODE_PRIVATE).getLong(drillKey(), 0);
        String msg = step().reps + " reps in " + formatTime(total);
        if (best == 0 || total < best) {
            getSharedPreferences("learn", Context.MODE_PRIVATE).edit()
                    .putLong(drillKey(), total).apply();
            msg += "  — new best! 🎉";
        } else {
            msg += "  (best: " + formatTime(best) + ")";
        }
        status.setText(msg);
    }

    private static String formatTime(long ms) {
        return String.format(java.util.Locale.US, "%d.%01ds", ms / 1000, (ms % 1000) / 100);
    }

    // --- shared -----------------------------------------------------------

    private void onAnimDone() {
        if (step().kind == LessonData.DEMO && demoPlaying) {
            demoIdx++;
            if (demoIdx >= demoMoves.size()) {
                demoPlaying = false;
                playBtn.setText("▶ Play");
                status.setText("✓ " + MoveUtil.notation(demoMoves) + "   (tap Replay to watch again)");
            } else {
                ui.postDelayed(new Runnable() {
                    @Override
                    public void run() { playNextDemoMove(); }
                }, 420);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        glView.onResume();
    }

    @Override
    protected void onPause() {
        demoPlaying = false;
        drillRunning = false;
        glView.onPause();
        super.onPause();
    }
}
