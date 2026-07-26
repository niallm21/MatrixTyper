package com.niallm.cubesolver;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** The "Learn to solve" course index: eight lessons with completion ticks. */
public class LearnActivity extends Activity {

    private LinearLayout list;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(0xFF0E1017);
        col.setPadding(dp(20), dp(40), dp(20), dp(20));

        TextView title = new TextView(this);
        title.setText("🎓 Learn to solve");
        title.setTextSize(26);
        title.setTextColor(Color.WHITE);
        title.setGravity(Gravity.CENTER);
        col.addView(title);

        TextView sub = new TextView(this);
        sub.setText("The beginner method, one stage at a time: watch it on the 3D cube, "
                + "tap it out yourself, recall it from memory, then drill it for speed. "
                + "Do the lessons in order - each builds on the last.");
        sub.setTextSize(14);
        sub.setTextColor(0xFF9FB4D8);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(8), 0, dp(16));
        col.addView(sub);

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        col.addView(list);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.addView(col);
        setContentView(sv);
    }

    @Override
    protected void onResume() {
        super.onResume();
        rebuildList();
    }

    private void rebuildList() {
        list.removeAllViews();
        SharedPreferences prefs = getSharedPreferences("learn", Context.MODE_PRIVATE);
        for (int i = 0; i < LessonData.LESSONS.length; i++) {
            final int idx = i;
            LessonData.Lesson l = LessonData.LESSONS[i];
            boolean done = prefs.getBoolean("done_" + i, false);

            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setBackgroundColor(done ? 0xFF15251A : 0xFF171B26);
            item.setPadding(dp(16), dp(12), dp(16), dp(12));
            item.setClickable(true);
            item.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Intent in = new Intent(LearnActivity.this, LessonActivity.class);
                    in.putExtra(LessonActivity.EXTRA_LESSON, idx);
                    startActivity(in);
                }
            });

            TextView t = new TextView(this);
            t.setText((i + 1) + ". " + l.title + (done ? "   ✓" : ""));
            t.setTextSize(17);
            t.setTextColor(done ? 0xFF7BD98F : Color.WHITE);
            item.addView(t);

            TextView s = new TextView(this);
            s.setText(l.subtitle);
            s.setTextSize(13);
            s.setTextColor(0xFF8DA0BF);
            item.addView(s);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 0, dp(8));
            list.addView(item, lp);
        }
    }

    private int dp(float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                getResources().getDisplayMetrics());
    }
}
