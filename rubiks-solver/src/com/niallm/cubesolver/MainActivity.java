package com.niallm.cubesolver;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import cs.min2phase.Search;
import cs.min2phase.Tools;

public class MainActivity extends Activity {

    private static Thread warmup;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private Button btnDemo;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        // Pre-build the solver's pruning tables so solving is instant later.
        if (warmup == null) {
            warmup = new Thread(new Runnable() {
                @Override
                public void run() { Search.init(); }
            });
            warmup.setPriority(Thread.MIN_PRIORITY);
            warmup.start();
        }

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setBackgroundColor(0xFF0E1017);
        col.setPadding(dp(28), dp(56), dp(28), dp(28));

        TextView title = new TextView(this);
        title.setText("🧊 Cube Solver");
        title.setTextSize(32);
        title.setTextColor(Color.WHITE);
        title.setGravity(Gravity.CENTER);
        col.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Photograph each side of your Rubik's cube, then follow the "
                + "3D model step by step until it's solved.");
        sub.setTextSize(15);
        sub.setTextColor(0xFF9FB4D8);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(12), 0, dp(30));
        col.addView(sub);

        Button btnScan = new Button(this);
        btnScan.setText("📷  Scan my cube");
        btnScan.setAllCaps(false);
        btnScan.setTextSize(18);
        btnScan.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, ScanActivity.class));
            }
        });
        col.addView(btnScan, buttonLp());

        Button btnLearn = new Button(this);
        btnLearn.setText("🎓  Learn to solve it yourself");
        btnLearn.setAllCaps(false);
        btnLearn.setTextSize(18);
        btnLearn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, LearnActivity.class));
            }
        });
        col.addView(btnLearn, buttonLp());

        btnDemo = new Button(this);
        btnDemo.setText("🎲  Demo: solve a random cube");
        btnDemo.setAllCaps(false);
        btnDemo.setTextSize(18);
        btnDemo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) { runDemo(); }
        });
        col.addView(btnDemo, buttonLp());

        TextView how = new TextView(this);
        how.setText("\nHow it works\n\n"
                + "1. Scan — you take a photo of each of the 6 faces; the app reads "
                + "the sticker colours (tap any sticker to fix a misread).\n\n"
                + "2. Solve — a fast two-phase algorithm finds a short solution, "
                + "usually around 20 moves.\n\n"
                + "3. Follow — the 3D cube shows every turn. Hold your cube the same "
                + "way as the model, press Next (or Play) and copy each move. Drag the "
                + "model to look around it.");
        how.setTextSize(14);
        how.setTextColor(0xFFB9C6DD);
        how.setPadding(0, dp(10), 0, 0);
        col.addView(how);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.addView(col);
        setContentView(sv);
    }

    private LinearLayout.LayoutParams buttonLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(8), 0, dp(8));
        return lp;
    }

    private int dp(float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                getResources().getDisplayMetrics());
    }

    private void runDemo() {
        btnDemo.setEnabled(false);
        btnDemo.setText("Working…");
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final String facelets = Tools.randomCube();
                    final String solution = SolverUtil.solve(facelets);
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            resetDemoButton();
                            Intent i = new Intent(MainActivity.this, SolveActivity.class);
                            i.putExtra(SolveActivity.EXTRA_FACELETS, facelets);
                            i.putExtra(SolveActivity.EXTRA_SOLUTION, solution);
                            i.putExtra(SolveActivity.EXTRA_CLASSES, new int[]{
                                    Palette.WHITE, Palette.RED, Palette.GREEN,
                                    Palette.YELLOW, Palette.ORANGE, Palette.BLUE});
                            startActivity(i);
                        }
                    });
                } catch (final Exception e) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            resetDemoButton();
                            Toast.makeText(MainActivity.this,
                                    "Demo failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        }).start();
    }

    private void resetDemoButton() {
        btnDemo.setEnabled(true);
        btnDemo.setText("🎲  Demo: solve a random cube");
    }
}
