
package com.us.together;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.content.Intent;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    int background = Color.rgb(248, 245, 238);
    int brown = Color.rgb(83, 59, 43);
    int cream = Color.WHITE;
    int muted = Color.rgb(145, 132, 119);
    int orange = Color.rgb(192, 133, 78);

    Typeface fontRegular;
    Typeface fontMedium;
    Typeface fontSemiBold;
    Typeface fontExtraBold;

    Handler handler = new Handler();

    TextView clockText;
    TextView dateText;

    Runnable clockRunnable = new Runnable() {
        @Override
        public void run() {
            if (clockText != null) {
                clockText.setText(
                    new SimpleDateFormat(
                        "hh:mm:ss a",
                        Locale.getDefault()
                    ).format(new Date())
                );

                dateText.setText(
                    new SimpleDateFormat(
                        "EEEE, dd MMMM yyyy",
                        Locale.getDefault()
                    ).format(new Date())
                );

                handler.postDelayed(this, 1000);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            fontRegular = getResources().getFont(R.font.manrope_regular);
            fontMedium = getResources().getFont(R.font.manrope_medium);
            fontSemiBold = getResources().getFont(R.font.manrope_semibold);
            fontExtraBold = getResources().getFont(R.font.manrope_extrabold);

        } catch (Exception e) {
            fontRegular = Typeface.create("sans-serif", Typeface.NORMAL);
            fontMedium = Typeface.create("sans-serif-medium", Typeface.NORMAL);
            fontSemiBold = Typeface.create("sans-serif", Typeface.BOLD);
            fontExtraBold = Typeface.create("sans-serif", Typeface.BOLD);
        }

        Window window = getWindow();
        window.setStatusBarColor(background);
        window.setNavigationBarColor(background);
        window.getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        );

        createDashboard();
    }

    int dp(float value) {
        return (int) (value *
                getResources().getDisplayMetrics().density + 0.5f);
    }

    GradientDrawable shape(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER_VERTICAL);
        view.setTypeface(bold ? fontSemiBold : fontRegular);
        return view;
    }

    LinearLayout vertical() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    LinearLayout horizontal() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    void addSpace(LinearLayout layout, int height) {
        View space = new View(this);
        layout.addView(
                space,
                new LinearLayout.LayoutParams(1, dp(height))
        );
    }

    void createDashboard() {

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(background);

        LinearLayout root = vertical();
        root.setPadding(dp(22), dp(45), dp(22), dp(30));
        scroll.addView(root);

        // COUNTER BRAND HEADER
        LinearLayout header = horizontal();
        LinearLayout titleBox = vertical();

        TextView brand = text(
                "Counter", 30, brown, true
        );
        brand.setTypeface(fontExtraBold);
        titleBox.addView(brand);

        titleBox.addView(text(
                "Make every important moment count.",
                13, muted, false
        ));

        header.addView(
                titleBox,
                new LinearLayout.LayoutParams(0, -2, 1)
        );

        TextView logo = text("⌛", 27, cream, true);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(shape(brown, 16));

        header.addView(
                logo,
                new LinearLayout.LayoutParams(dp(52), dp(52))
        );

        root.addView(header);
        addSpace(root, 35);

        // WELCOME
        root.addView(text("Good day! 👋", 25, brown, true));
        root.addView(text(
                "Your time. Your moments. Your Counter.",
                14, muted, false
        ));

        addSpace(root, 22);

        // DIGITAL CLOCK
        LinearLayout clockCard = vertical();
        clockCard.setPadding(
                dp(22), dp(22), dp(22), dp(22));
        clockCard.setBackground(shape(brown, 22));

        clockCard.addView(text(
                "YOUR DIGITAL CLOCK",
                12,
                Color.rgb(224, 205, 185),
                true
        ));

        addSpace(clockCard, 14);

        clockText = text("00:00:00 AM", 35, cream, true);
        clockText.setTypeface(fontExtraBold);
        clockCard.addView(clockText);

        addSpace(clockCard, 8);

        dateText = text(
                "Loading date...",
                14,
                Color.rgb(224, 205, 185),
                false
        );

        dateText.setTypeface(fontMedium);
        clockCard.addView(dateText);

        root.addView(clockCard);
        addSpace(root, 27);

        // WIDGET SECTION
        root.addView(text("MY COUNTERS", 18, brown, true));
        root.addView(text(
                "Simple tools for your everyday life",
                13, muted, false
        ));

        addSpace(root, 16);

        // CONNECT DEVICES
        LinearLayout connectionCard = vertical();
        connectionCard.setPadding(
                dp(18), dp(18), dp(18), dp(18));
        connectionCard.setBackground(shape(cream, 20));

        connectionCard.addView(text(
                "⌁  Connect Devices",
                19, brown, true
        ));

        addSpace(connectionCard, 6);

        connectionCard.addView(text(
                "Connect two phones with a private invitation code.",
                13, muted, false
        ));

        addSpace(connectionCard, 14);

        Button connectButton = makeButton(
                "Connect Two Phones", brown
        );

        connectionCard.addView(
                connectButton,
                new LinearLayout.LayoutParams(-1, dp(48))
        );

        connectButton.setOnClickListener(v -> {
            startActivity(new Intent(
                    MainActivity.this,
                    RoomActivity.class
            ));
        });

        root.addView(connectionCard);
        addSpace(root, 18);

        // COUNTDOWN MANAGER
        LinearLayout countdownCard = vertical();
        countdownCard.setPadding(
                dp(18), dp(18), dp(18), dp(18));
        countdownCard.setBackground(shape(cream, 20));

        countdownCard.addView(text(
                "⌛  Countdown Manager",
                19, brown, true
        ));

        addSpace(countdownCard, 6);

        countdownCard.addView(text(
                "Save important dates and count every moment.",
                13, muted, false
        ));

        addSpace(countdownCard, 14);

        Button countdownButton = makeButton(
                "Open Countdown Manager", orange
        );

        countdownCard.addView(
                countdownButton,
                new LinearLayout.LayoutParams(-1, dp(48))
        );

        countdownButton.setOnClickListener(v -> {
            startActivity(new Intent(
                    MainActivity.this,
                    CountdownActivity.class
            ));
        });

        root.addView(countdownCard);

        addSpace(root, 28);

        // FOOTER
        TextView footer = text(
                "COUNTER  •  VERSION 1.0",
                12, muted, true
        );

        footer.setGravity(Gravity.CENTER);
        root.addView(footer);

        setContentView(scroll);
        handler.post(clockRunnable);
    }

    Button makeButton(String label, int color) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(15);
        button.setTypeface(fontMedium);
        button.setTextColor(cream);
        button.setAllCaps(false);
        button.setBackground(shape(color, 12));
        return button;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(clockRunnable);
    }
}
