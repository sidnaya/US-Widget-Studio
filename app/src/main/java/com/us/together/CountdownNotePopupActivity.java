
package com.us.together;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;

public class CountdownNotePopupActivity extends Activity {

    private int dp(int value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        requestWindowFeature(Window.FEATURE_NO_TITLE);

        if (getWindow() != null) {
            getWindow().setBackgroundDrawableResource(
                    android.R.color.transparent
            );
        }

        setFinishOnTouchOutside(true);

        CountdownStorage storage = new CountdownStorage(this);

        // Get the events belonging to the phone selected
        // as the home-screen widget source.
        ArrayList<CountdownEvent> events =
                storage.getWidgetEvents();

        CountdownEvent selectedEvent = null;

        for (CountdownEvent event : events) {
            if (event.isSelected()) {
                selectedEvent = event;
                break;
            }
        }

        String title = selectedEvent == null
                ? "No event selected"
                : selectedEvent.getTitle();

        String note = selectedEvent == null
                ? "Please select an event in Countdown Manager."
                : selectedEvent.getNote();

        if (note == null || note.trim().isEmpty()) {
            note = "No note added for this event.";
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(20), dp(22), dp(18));
        root.setGravity(Gravity.CENTER_HORIZONTAL);

        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.rgb(83, 59, 43));
        background.setCornerRadius(dp(22));
        root.setBackground(background);

        TextView heading = new TextView(this);
        heading.setText(title);
        heading.setTextColor(Color.WHITE);
        heading.setTextSize(19);
        heading.setTypeface(
                Typeface.create("sans-serif-medium", Typeface.BOLD)
        );
        heading.setGravity(Gravity.CENTER);
        root.addView(heading);

        TextView label = new TextView(this);
        label.setText("YOUR NOTE");
        label.setTextColor(Color.rgb(230, 183, 127));
        label.setTextSize(11);
        label.setLetterSpacing(0.12f);
        label.setPadding(0, dp(16), 0, dp(8));
        root.addView(label);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(false);

        TextView noteText = new TextView(this);
        noteText.setText(note);
        noteText.setTextColor(Color.rgb(245, 235, 225));
        noteText.setTextSize(15);
        noteText.setLineSpacing(dp(5), 1.0f);
        noteText.setPadding(0, dp(4), dp(5), dp(8));

        scrollView.addView(noteText);

        LinearLayout.LayoutParams scrollParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(170)
                );

        root.addView(scrollView, scrollParams);

        Button closeButton = new Button(this);
        closeButton.setText("Close");
        closeButton.setTextColor(Color.rgb(83, 59, 43));
        closeButton.setAllCaps(false);
        closeButton.setOnClickListener(v -> finish());

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(48)
                );

        buttonParams.topMargin = dp(12);
        root.addView(closeButton, buttonParams);

        setContentView(root);

        if (getWindow() != null) {
            getWindow().setLayout(
                    dp(320),
                    dp(330)
            );
        }
    }
}
