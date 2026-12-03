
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
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.content.SharedPreferences;
import android.content.Intent;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    int background = Color.rgb(248, 245, 238);
    int brown = Color.rgb(83, 59, 43);
    int cream = Color.rgb(255, 255, 255);
    int muted = Color.rgb(145, 132, 119);
    int orange = Color.rgb(192, 133, 78);

    Typeface fontRegular;
    Typeface fontMedium;
    Typeface fontSemiBold;
    Typeface fontExtraBold;

    Handler handler = new Handler();
    TextView clockText, dateText, counterText;
    EditText noteInput;
    SharedPreferences prefs;
    int count = 0;

    Runnable clockRunnable = new Runnable() {
        @Override
        public void run() {
            if (clockText != null) {
                clockText.setText(
                    new SimpleDateFormat("hh:mm:ss a",
                    Locale.getDefault()).format(new Date())
                );

                dateText.setText(
                    new SimpleDateFormat("EEEE, dd MMMM yyyy",
                    Locale.getDefault()).format(new Date())
                );

                handler.postDelayed(this, 1000);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        prefs = getSharedPreferences("US_WIDGET_DATA", MODE_PRIVATE);
        count = prefs.getInt("counter", 0);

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
        layout.addView(space,
                new LinearLayout.LayoutParams(1, dp(height)));
    }

    void createDashboard() {

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(background);

        LinearLayout root = vertical();
        root.setPadding(dp(20), dp(25), dp(20), dp(30));
        scroll.addView(root);

        // HEADER
        LinearLayout header = horizontal();
        LinearLayout titleBox = vertical();

        titleBox.addView(text(
                "US TOGETHER", 23, brown, true));

        titleBox.addView(text(
                "Your personal widget space", 13, muted, false));

        header.addView(titleBox,
                new LinearLayout.LayoutParams(0, -2, 1));

        TextView logo = text("US", 19, cream, true);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(shape(brown, 16));

        header.addView(logo,
                new LinearLayout.LayoutParams(dp(48), dp(48)));

        root.addView(header);
        addSpace(root, 30);

        // WELCOME
        root.addView(text("Good day! 👋", 25, brown, true));
        root.addView(text(
                "Make every moment count.", 14, muted, false));

        addSpace(root, 22);

        // CLOCK CARD
        LinearLayout clockCard = vertical();
        clockCard.setPadding(dp(22), dp(22), dp(22), dp(22));
        clockCard.setBackground(shape(brown, 22));

        clockCard.addView(text(
                "YOUR DIGITAL CLOCK", 12,
                Color.rgb(224, 205, 185), true));

        addSpace(clockCard, 14);

        clockText = text("00:00:00 AM", 35, cream, true);
        clockText.setTypeface(fontExtraBold);
        clockCard.addView(clockText);

        addSpace(clockCard, 8);

        dateText = text("Loading date...", 14,
                Color.rgb(224, 205, 185), false);
        dateText.setTypeface(fontMedium);
        clockCard.addView(dateText);

        root.addView(clockCard);
        addSpace(root, 27);

        // WIDGET SECTION
        root.addView(text("MY WIDGETS", 18, brown, true));
        root.addView(text(
                "Simple tools for your everyday life",
                13, muted, false));

        addSpace(root, 16);

        // CONNECT PARTNER CARD
        LinearLayout connectionCard = vertical();
        connectionCard.setPadding(
                dp(18), dp(18), dp(18), dp(18));
        connectionCard.setBackground(shape(cream, 20));

        connectionCard.addView(text(
                "❤️  Connect Partner", 19, brown, true));

        addSpace(connectionCard, 6);

        connectionCard.addView(text(
                "Connect two phones with a private invitation code.",
                13, muted, false));

        addSpace(connectionCard, 14);

        Button connectButton = makeButton(
                "Connect Two Phones", brown);

        connectionCard.addView(connectButton,
                new LinearLayout.LayoutParams(-1, dp(48)));

        connectButton.setOnClickListener(v -> {
            startActivity(new Intent(
                    MainActivity.this,
                    RoomActivity.class
            ));
        });

        root.addView(connectionCard);
        addSpace(root, 18);

        // COUNTDOWN MANAGER CARD
        LinearLayout countdownCard = vertical();
        countdownCard.setPadding(
                dp(18), dp(18), dp(18), dp(18));
        countdownCard.setBackground(shape(cream, 20));

        countdownCard.addView(text(
                "💕  Shared Countdowns", 19, brown, true));

        addSpace(countdownCard, 6);

        countdownCard.addView(text(
                "Save important dates and count every moment.",
                13, muted, false));

        addSpace(countdownCard, 14);

        Button countdownButton = makeButton(
                "Open Countdown Manager", orange);

        countdownCard.addView(countdownButton,
                new LinearLayout.LayoutParams(-1, dp(48)));

        countdownButton.setOnClickListener(v -> {
            startActivity(new Intent(
                    MainActivity.this,
                    CountdownActivity.class
            ));
        });

        root.addView(countdownCard);
        addSpace(root, 18);

        // NOTES CARD
        LinearLayout notesCard = vertical();
        notesCard.setPadding(
                dp(18), dp(18), dp(18), dp(18));
        notesCard.setBackground(shape(cream, 20));

        notesCard.addView(text(
                "📝  Quick Notes", 19, brown, true));

        addSpace(notesCard, 12);

        noteInput = new EditText(this);
        noteInput.setTextSize(15);
        noteInput.setTypeface(fontRegular);
        noteInput.setTextColor(brown);
        noteInput.setHint("Write your ideas here...");
        noteInput.setGravity(Gravity.TOP | Gravity.START);
        noteInput.setMinLines(3);
        noteInput.setPadding(
                dp(12), dp(12), dp(12), dp(12));
        noteInput.setBackground(shape(background, 12));
        noteInput.setText(
                prefs.getString("saved_note", ""));

        notesCard.addView(noteInput,
                new LinearLayout.LayoutParams(-1, dp(110)));

        addSpace(notesCard, 12);

        Button saveButton = makeButton("Save Notes", orange);

        notesCard.addView(saveButton,
                new LinearLayout.LayoutParams(-1, dp(48)));

        saveButton.setOnClickListener(v -> {
            prefs.edit().putString(
                    "saved_note",
                    noteInput.getText().toString()
            ).apply();

            android.widget.Toast.makeText(
                    this,
                    "Notes saved successfully!",
                    android.widget.Toast.LENGTH_SHORT
            ).show();
        });

        root.addView(notesCard);
        addSpace(root, 18);

        // NUMBER COUNTER CARD
        LinearLayout counterCard = vertical();
        counterCard.setPadding(
                dp(18), dp(18), dp(18), dp(18));
        counterCard.setBackground(shape(cream, 20));

        counterCard.addView(text(
                "🔢  Number Counter", 19, brown, true));

        addSpace(counterCard, 16);

        counterText = text(
                String.valueOf(count), 38, brown, true);

        counterText.setTypeface(fontExtraBold);
        counterText.setGravity(Gravity.CENTER);

        counterCard.addView(counterText,
                new LinearLayout.LayoutParams(-1, dp(65)));

        addSpace(counterCard, 12);

        LinearLayout buttons = horizontal();

        Button minus = makeButton("−", brown);
        Button reset = makeButton("Reset", muted);
        Button plus = makeButton("+", orange);

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(0, dp(48), 1);

        buttonParams.setMargins(dp(4), 0, dp(4), 0);

        buttons.addView(minus, buttonParams);
        buttons.addView(reset, buttonParams);
        buttons.addView(plus, buttonParams);

        minus.setOnClickListener(v -> updateCounter(-1));
        plus.setOnClickListener(v -> updateCounter(1));

        reset.setOnClickListener(v -> {
            count = 0;
            saveCounter();
        });

        counterCard.addView(buttons);
        root.addView(counterCard);

        addSpace(root, 25);

        // FOOTER
        TextView footer = text(
                "US TOGETHER  •  VERSION 1.0",
                12, muted, true);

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

    void updateCounter(int change) {
        count += change;

        if (count < 0) {
            count = 0;
        }

        saveCounter();
    }

    void saveCounter() {
        prefs.edit().putInt("counter", count).apply();
        counterText.setText(String.valueOf(count));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(clockRunnable);
    }
}
