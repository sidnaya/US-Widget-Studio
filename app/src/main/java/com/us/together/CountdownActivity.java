
package com.us.together;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;
import java.util.UUID;

public class CountdownActivity extends Activity {

    private final int background = Color.rgb(248, 245, 238);
    private final int brown = Color.rgb(83, 59, 43);
    private final int cream = Color.WHITE;
    private final int muted = Color.rgb(145, 132, 119);
    private final int orange = Color.rgb(192, 133, 78);

    private CountdownStorage storage;

    private LinearLayout eventList;
    private TextView heading;
    private TextView subtitle;
    private TextView sectionTitle;
    private Button addButton;
    private Button widgetSourceButton;

    private String selectedDate = LocalDate.now().toString();

    private String myUid = "";
    private String peerUid = "";
    private String displayedUid = "";

    private boolean readOnly = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        storage = new CountdownStorage(this);

        peerUid = getIntent().getStringExtra("peer_uid");
        readOnly = getIntent().getBooleanExtra("read_only", false);

        if (peerUid == null) {
            peerUid = "";
        }

        createScreen();

        if (readOnly && !peerUid.isEmpty()) {
            startPeerMode();
        } else {
            startMyMode();
        }
    }

    private int dp(float value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private TextView makeText(
            String value, int size, int color, boolean bold) {

        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setGravity(Gravity.CENTER_VERTICAL);

        text.setTypeface(
                Typeface.create(
                        bold ? "sans-serif-medium" : "sans-serif",
                        Typeface.NORMAL
                )
        );

        return text;
    }

    private Button makeButton(String value, int color) {
        Button button = new Button(this);
        button.setText(value);
        button.setTextSize(15);
        button.setTextColor(cream);
        button.setAllCaps(false);
        button.setTypeface(
                Typeface.create("sans-serif-medium", Typeface.NORMAL)
        );
        button.setBackground(shape(color, 12));
        return button;
    }

    private void createScreen() {

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(background);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(25), dp(20), dp(30));

        scroll.addView(root);

        heading = makeText(
                "Countdowns", 27, brown, true);
        root.addView(heading);

        subtitle = makeText(
                "Make every important moment count.",
                14, muted, false);
        root.addView(subtitle);

        addSpace(root, 20);

        widgetSourceButton = makeButton(
                "Use this phone's events on widget", brown);

        root.addView(
                widgetSourceButton,
                new LinearLayout.LayoutParams(-1, dp(48))
        );

        widgetSourceButton.setOnClickListener(v ->
                chooseWidgetSource()
        );

        addSpace(root, 18);

        addButton = makeButton(
                "+  Add New Countdown", orange);

        root.addView(
                addButton,
                new LinearLayout.LayoutParams(-1, dp(52))
        );

        addButton.setOnClickListener(v -> showAddDialog());

        addSpace(root, 25);

        sectionTitle = makeText(
                "MY SAVED EVENTS", 16, brown, true);

        root.addView(sectionTitle);

        root.addView(makeText(
                "Select the events you want on your widget.",
                13, muted, false));

        addSpace(root, 15);

        eventList = new LinearLayout(this);
        eventList.setOrientation(LinearLayout.VERTICAL);

        root.addView(eventList);

        setContentView(scroll);
    }

    private void addSpace(LinearLayout layout, int height) {
        View space = new View(this);

        layout.addView(
                space,
                new LinearLayout.LayoutParams(1, dp(height))
        );
    }

    // ---------------------------------------
    // MY PHONE MODE
    // ---------------------------------------

    private void startMyMode() {

        if (storage.getCurrentUid() == null) {
            Toast.makeText(
                    this,
                    "Please wait for Firebase login.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        myUid = storage.getCurrentUid();
        displayedUid = myUid;

        readOnly = false;

        heading.setText("My Countdowns ❤️");
        subtitle.setText("Manage your own special dates.");
        sectionTitle.setText("MY SAVED EVENTS");

        addButton.setVisibility(View.VISIBLE);

        storage.startSync(new CountdownStorage.SyncCallback() {

            @Override
            public void onChanged() {
                if (!isFinishing()) {
                    refreshEvents();
                    refreshCountdownWidgets();
                    refreshWidgetSourceButton();
                }
            }

            @Override
            public void onError(String message) {
                if (!isFinishing()) {
                    Toast.makeText(
                            CountdownActivity.this,
                            message,
                            Toast.LENGTH_LONG
                    ).show();
                }
            }
        });

        refreshEvents();
        refreshWidgetSourceButton();
    }

    // ---------------------------------------
    // CONNECTED PHONE MODE
    // ---------------------------------------

    private void startPeerMode() {

        if (storage.getCurrentUid() == null) {
            Toast.makeText(
                    this,
                    "Please wait for Firebase login.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        myUid = storage.getCurrentUid();
        displayedUid = peerUid;

        readOnly = true;

        heading.setText("Connected Phone ❤️");
        subtitle.setText(
                "You are viewing another phone's countdowns."
        );

        sectionTitle.setText("THEIR SAVED EVENTS");

        addButton.setVisibility(View.GONE);

        widgetSourceButton.setText(
                "Use this phone's events on widget"
        );

        storage.startPeerSync(peerUid, () -> {

            if (!isFinishing()) {
                refreshEvents();
                refreshCountdownWidgets();
                refreshWidgetSourceButton();
            }
        });

        refreshEvents();
        refreshWidgetSourceButton();
    }

    // ---------------------------------------
    // WIDGET SOURCE
    // ---------------------------------------

    private void chooseWidgetSource() {

        if (displayedUid == null || displayedUid.isEmpty()) {
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Use these events on your widget?")
                .setMessage(
                        "The home-screen widget on this phone will "
                                + "use the selected countdown belonging "
                                + "to this phone."
                )
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Use This Phone", (dialog, which) -> {

                    storage.setWidgetSourceUid(displayedUid);

                    refreshWidgetSourceButton();
                    refreshCountdownWidgets();

                    Toast.makeText(
                            this,
                            "Widget source updated.",
                            Toast.LENGTH_SHORT
                    ).show();
                })
                .show();
    }

    private void refreshWidgetSourceButton() {

        if (widgetSourceButton == null
                || displayedUid == null
                || displayedUid.isEmpty()) {
            return;
        }

        String sourceUid = storage.getWidgetSourceUid();

        if (displayedUid.equals(sourceUid)) {
            widgetSourceButton.setText(
                    "✓ This phone is the widget source"
            );
        } else {
            widgetSourceButton.setText(
                    "Use this phone's events on widget"
            );
        }
    }

    // ---------------------------------------
    // ADD COUNTDOWN
    // ---------------------------------------

    private void showAddDialog() {

        if (readOnly) {
            return;
        }

        selectedDate = LocalDate.now().toString();

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(10), dp(20), dp(5));

        EditText titleInput = new EditText(this);
        titleInput.setSingleLine(true);
        titleInput.setTextColor(brown);
        titleInput.setHint("Event name (e.g. PSI Exams)");

        form.addView(titleInput);

        addSpace(form, 10);

        Button dateButton = makeButton(
                "Choose event date", brown);

        form.addView(
                dateButton,
                new LinearLayout.LayoutParams(-1, dp(48))
        );

        dateButton.setOnClickListener(v -> {

            Calendar calendar = Calendar.getInstance();

            DatePickerDialog picker = new DatePickerDialog(
                    this,
                    (view, year, month, day) -> {

                        selectedDate = String.format(
                                Locale.US,
                                "%04d-%02d-%02d",
                                year, month + 1, day
                        );

                        dateButton.setText(
                                "Date: " + selectedDate
                        );
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH)
            );

            picker.show();
        });

        addSpace(form, 10);

        EditText noteInput = new EditText(this);
        noteInput.setTextColor(brown);
        noteInput.setHint("Personal note (optional)");
        noteInput.setMinLines(2);
        noteInput.setGravity(Gravity.TOP);

        form.addView(noteInput);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Create Countdown")
                .setView(form)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", null)
                .create();

        dialog.setOnShowListener(v -> {

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(button -> {

                        String title = titleInput.getText()
                                .toString().trim();

                        if (title.isEmpty()) {
                            titleInput.setError(
                                    "Please enter an event name");
                            return;
                        }

                        CountdownEvent event =
                                new CountdownEvent(
                                        UUID.randomUUID().toString(),
                                        title,
                                        selectedDate,
                                        noteInput.getText()
                                                .toString().trim(),
                                        true
                                );

                        storage.addEvent(event);

                        dialog.dismiss();

                        Toast.makeText(
                                this,
                                "Countdown saved!",
                                Toast.LENGTH_SHORT
                        ).show();
                    });
        });

        dialog.show();
    }

    // ---------------------------------------
    // REFRESH EVENTS
    // ---------------------------------------

    private void refreshEvents() {

        if (eventList == null
                || displayedUid == null
                || displayedUid.isEmpty()) {
            return;
        }

        eventList.removeAllViews();

        ArrayList<CountdownEvent> events =
                storage.getEventsForUser(displayedUid);

        if (events == null) {
            events = new ArrayList<>();
        }

        if (events.isEmpty()) {

            TextView empty = makeText(
                    readOnly
                            ? "No countdowns are available for this phone yet."
                            : "No countdowns yet. Add your first event!",
                    14,
                    muted,
                    false
            );

            empty.setPadding(
                    dp(15), dp(25), dp(15), dp(25)
            );

            eventList.addView(empty);
            return;
        }

        for (CountdownEvent event : events) {
            addEventCard(event);
        }
    }

    // ---------------------------------------
    // EVENT CARD
    // ---------------------------------------

    private void addEventCard(CountdownEvent event) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(17), dp(15), dp(17), dp(15));
        card.setBackground(shape(cream, 18));

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(-1, -2);

        cardParams.bottomMargin = dp(13);

        eventList.addView(card, cardParams);

        TextView title = makeText(
                event.getTitle(), 19, brown, true);

        card.addView(title);

        addSpace(card, 8);

        TextView countdown = makeText(
                getDaysText(event.getDate()),
                25, orange, true
        );

        card.addView(countdown);

        addSpace(card, 5);

        TextView date = makeText(
                "Event date: " + event.getDate(),
                13, muted, false
        );

        card.addView(date);

        if (event.getNote() != null
                && !event.getNote().isEmpty()) {

            addSpace(card, 5);

            TextView note = makeText(
                    "Note: " + event.getNote(),
                    14, brown, false
            );

            card.addView(note);
        }

        if (readOnly) {

            addSpace(card, 10);

            TextView readOnlyLabel = makeText(
                    "VIEW ONLY  •  You cannot edit this event",
                    12, muted, true
            );

            card.addView(readOnlyLabel);

            return;
        }

        addSpace(card, 10);

        CheckBox checkbox = new CheckBox(this);
        checkbox.setText("Show on home-screen widget");
        checkbox.setTextColor(brown);
        checkbox.setTextSize(13);
        checkbox.setChecked(event.isSelected());

        card.addView(checkbox);

        checkbox.setOnCheckedChangeListener(
                (button, checked) -> {

                    event.setSelected(checked);
                    storage.updateEvent(event);
                    refreshCountdownWidgets();
                }
        );

        addSpace(card, 5);

        Button deleteButton = makeButton(
                "Delete Event", brown);

        card.addView(
                deleteButton,
                new LinearLayout.LayoutParams(-1, dp(42))
        );

        deleteButton.setOnClickListener(v -> {

            new AlertDialog.Builder(this)
                    .setTitle("Delete Countdown?")
                    .setMessage(
                            "Are you sure you want to delete "
                                    + event.getTitle() + "?"
                    )
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Delete", (dialog, which) -> {

                        storage.deleteEvent(event.getId());

                        refreshCountdownWidgets();
                        refreshEvents();

                        Toast.makeText(
                                this,
                                "Event deleted",
                                Toast.LENGTH_SHORT
                        ).show();
                    })
                    .show();
        });
    }

    // ---------------------------------------
    // DAYS CALCULATION
    // ---------------------------------------

    private String getDaysText(String date) {

        try {
            LocalDate eventDate = LocalDate.parse(date);
            LocalDate today = LocalDate.now();

            long days = ChronoUnit.DAYS.between(
                    today, eventDate
            );

            if (days > 1) {
                return days + " days left";
            } else if (days == 1) {
                return "1 day left";
            } else if (days == 0) {
                return "Today!";
            } else if (days == -1) {
                return "1 day ago";
            } else {
                return Math.abs(days) + " days ago";
            }

        } catch (Exception e) {
            return "Date unavailable";
        }
    }

    // ---------------------------------------
    // UPDATE HOME-SCREEN WIDGETS
    // ---------------------------------------

    private void refreshCountdownWidgets() {

        android.appwidget.AppWidgetManager manager =
                android.appwidget.AppWidgetManager.getInstance(this);

        android.content.ComponentName provider =
                new android.content.ComponentName(
                        this,
                        CountdownWidgetProvider.class
                );

        int[] widgetIds = manager.getAppWidgetIds(provider);

        for (int id : widgetIds) {
            CountdownWidgetProvider.updateWidget(
                    this, manager, id
            );
        }
    }

    @Override
    protected void onDestroy() {

        if (storage != null) {
            storage.stopSync();
        }

        super.onDestroy();
    }
}
