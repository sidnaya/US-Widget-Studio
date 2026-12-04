
package com.us.together;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class RoomActivity extends Activity {

    private final int background = Color.rgb(248, 245, 238);
    private final int brown = Color.rgb(83, 59, 43);
    private final int cream = Color.WHITE;
    private final int muted = Color.rgb(145, 132, 119);
    private final int orange = Color.rgb(192, 133, 78);

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private TextView statusText;
    private TextView codeText;
    private Button createButton;
    private Button joinButton;
    private Button shareButton;

    private String currentRoomId = "";

    private static final String PREFS = "US_CONNECTION";
    private static final String ROOM_KEY = "room_id";

    // 32 safe characters, excluding O, 0, I and 1.
    private static final String CODE_ALPHABET =
            "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private static final int CODE_LENGTH = 6;

    private static final SecureRandom RANDOM = new SecureRandom();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        createScreen();
        authenticateUser();
    }

    private int dp(float value) {
        return (int) (value *
                getResources().getDisplayMetrics().density + 0.5f);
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

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(30), dp(22), dp(25));
        root.setBackgroundColor(background);

        TextView heading = makeText(
                "Connect Together ❤️", 27, brown, true);
        root.addView(heading);

        TextView subtitle = makeText(
                "Connect two phones and share your special dates.",
                14, muted, false);
        root.addView(subtitle);

        addSpace(root, 25);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(20), dp(20), dp(20), dp(20));
        card.setBackground(shape(cream, 20));

        card.addView(makeText(
                "YOUR PRIVATE CONNECTION",
                13, muted, true));

        addSpace(card, 12);

        statusText = makeText(
                "Connecting to Firebase...",
                16, brown, true);

        card.addView(statusText);

        addSpace(card, 18);

        createButton = makeButton(
                "Create Private Room", orange);

        card.addView(createButton,
                new LinearLayout.LayoutParams(-1, dp(50)));

        createButton.setOnClickListener(v -> createRoom());

        addSpace(card, 12);

        joinButton = makeButton(
                "Join Existing Room", brown);

        card.addView(joinButton,
                new LinearLayout.LayoutParams(-1, dp(50)));

        joinButton.setOnClickListener(v -> showJoinDialog());

        addSpace(card, 18);

        codeText = makeText(
                "Your 6-character invitation code will appear here.",
                15, brown, true);

        codeText.setGravity(Gravity.CENTER);
        codeText.setPadding(dp(10), dp(15), dp(10), dp(15));
        codeText.setBackground(shape(background, 12));

        card.addView(codeText,
                new LinearLayout.LayoutParams(-1, -2));

        addSpace(card, 12);

        shareButton = makeButton(
                "Copy / Share Invitation Code", muted);

        card.addView(shareButton,
                new LinearLayout.LayoutParams(-1, dp(48)));

        shareButton.setOnClickListener(v -> shareCode());
        shareButton.setEnabled(false);

        root.addView(card);

        addSpace(root, 18);

        TextView information = makeText(
                "Only two people can join one private room. "
                + "Keep your invitation code private.",
                13, muted, false);

        root.addView(information);

        setContentView(root);
    }

    private void addSpace(LinearLayout layout, int height) {
        View space = new View(this);
        layout.addView(space,
                new LinearLayout.LayoutParams(1, dp(height)));
    }

    private void authenticateUser() {

        if (auth.getCurrentUser() != null) {
            checkSavedRoom();
            return;
        }

        auth.signInAnonymously()
                .addOnSuccessListener(result -> checkSavedRoom())
                .addOnFailureListener(error -> {
                    statusText.setText(
                            "Firebase login failed. Check internet connection."
                    );
                    Toast.makeText(
                            this,
                            error.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    // Generate exactly 6 random characters.
    private String generateRoomCode() {

        StringBuilder code = new StringBuilder();

        for (int i = 0; i < CODE_LENGTH; i++) {
            code.append(
                    CODE_ALPHABET.charAt(
                            RANDOM.nextInt(CODE_ALPHABET.length())
                    )
            );
        }

        return code.toString();
    }

    private void createRoom() {

        if (auth.getCurrentUser() == null) {
            Toast.makeText(
                    this,
                    "Please wait for Firebase login.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        setLoading(true);
        statusText.setText("Creating your private room...");

        String uid = auth.getCurrentUser().getUid();
        String roomId = generateRoomCode();

        Map<String, Object> room = new HashMap<>();

        room.put("ownerUid", uid);

        ArrayList<String> members = new ArrayList<>();
        members.add(uid);

        room.put("members", members);
        room.put("createdAt", FieldValue.serverTimestamp());

        // Check for an existing code before creating the room.
        db.runTransaction(transaction -> {

            com.google.firebase.firestore.DocumentReference roomRef =
                    db.collection("rooms").document(roomId);

            DocumentSnapshot existing = transaction.get(roomRef);

            if (existing.exists()) {
                return false;
            }

            transaction.set(roomRef, room);
            return true;

        }).addOnSuccessListener(created -> {

            if (!created) {
                // Very unlikely collision: generate another code.
                createRoom();
                return;
            }

            saveRoom(roomId);
            showConnectedRoom(roomId, 1);
            setLoading(false);

        }).addOnFailureListener(error -> {

            statusText.setText("Room creation failed.");

            Toast.makeText(
                    this,
                    error.getMessage(),
                    Toast.LENGTH_LONG
            ).show();

            setLoading(false);
        });
    }

    private void showJoinDialog() {

        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setHint("Enter 6-character code");
        input.setTextColor(brown);
        input.setTextSize(18);
        input.setInputType(
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
        );
        input.setFilters(new InputFilter[]{
                new InputFilter.LengthFilter(CODE_LENGTH)
        });

        new AlertDialog.Builder(this)
                .setTitle("Join Private Room")
                .setMessage("Enter the 6-character invitation code.")
                .setView(input)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Join", (dialog, which) -> {

                    String code = input.getText()
                            .toString()
                            .trim()
                            .toUpperCase(Locale.US);

                    joinRoom(code);
                })
                .show();
    }

    private void joinRoom(String roomId) {

        if (auth.getCurrentUser() == null) {
            Toast.makeText(
                    this,
                    "Please wait for Firebase login.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        if (roomId.length() != CODE_LENGTH) {
            Toast.makeText(
                    this,
                    "Code must contain exactly 6 characters.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        for (int i = 0; i < roomId.length(); i++) {
            if (CODE_ALPHABET.indexOf(roomId.charAt(i)) < 0) {
                Toast.makeText(
                        this,
                        "Invalid invitation code.",
                        Toast.LENGTH_LONG
                ).show();
                return;
            }
        }

        setLoading(true);
        statusText.setText("Checking invitation code...");

        String uid = auth.getCurrentUser().getUid();

        com.google.firebase.firestore.DocumentReference roomRef =
                db.collection("rooms").document(roomId);

        // Transaction prevents two people joining the last available
        // place at the same time.
        db.runTransaction(transaction -> {

            DocumentSnapshot document = transaction.get(roomRef);

            if (!document.exists()) {
                return -1;
            }

            List<String> existingMembers =
                    (List<String>) document.get("members");

            if (existingMembers == null) {
                return -2;
            }

            ArrayList<String> members =
                    new ArrayList<>(existingMembers);

            if (members.contains(uid)) {
                return members.size();
            }

            if (members.size() >= 2) {
                return -3;
            }

            members.add(uid);

            transaction.update(roomRef, "members", members);

            return members.size();

        }).addOnSuccessListener(memberCount -> {

            if (memberCount == -1) {
                showJoinError("Room not found. Check the code.");
                return;
            }

            if (memberCount == -2) {
                showJoinError("Invalid room information.");
                return;
            }

            if (memberCount == -3) {
                showJoinError(
                        "This room already has two members."
                );
                return;
            }

            saveRoom(roomId);
            showConnectedRoom(roomId, memberCount);
            setLoading(false);

        }).addOnFailureListener(error -> {

            showJoinError(
                    "Could not join the room. "
                            + error.getMessage()
            );
        });
    }

    private void showJoinError(String message) {

        statusText.setText(message);
        setLoading(false);

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    private void saveRoom(String roomId) {

        getSharedPreferences(PREFS, MODE_PRIVATE)
                .edit()
                .putString(ROOM_KEY, roomId)
                .apply();
    }

    private void checkSavedRoom() {

        String savedRoom = getSharedPreferences(
                PREFS, MODE_PRIVATE
        ).getString(ROOM_KEY, "");

        if (savedRoom == null || savedRoom.isEmpty()) {
            statusText.setText("Not connected yet.");
            setLoading(false);
            return;
        }

        String uid = auth.getCurrentUser().getUid();

        db.collection("rooms")
                .document(savedRoom)
                .get()
                .addOnSuccessListener(document -> {

                    if (!document.exists()) {
                        clearSavedRoom();
                        statusText.setText("Room no longer exists.");
                        setLoading(false);
                        return;
                    }

                    List<String> members =
                            (List<String>) document.get("members");

                    if (members == null || !members.contains(uid)) {
                        clearSavedRoom();
                        statusText.setText(
                                "This phone is not a room member."
                        );
                        setLoading(false);
                        return;
                    }

                    showConnectedRoom(savedRoom, members.size());
                    setLoading(false);
                })
                .addOnFailureListener(error -> {
                    statusText.setText(
                            "Could not check your saved connection."
                    );
                    setLoading(false);
                });
    }

    private void showConnectedRoom(String roomId, int memberCount) {

        currentRoomId = roomId;

        statusText.setText(
                "Connected! " + memberCount + " of 2 people joined."
        );

        codeText.setText(
                "YOUR PRIVATE INVITATION CODE\n\n" + roomId
        );

        shareButton.setEnabled(true);
        shareButton.setBackground(shape(orange, 12));

        createButton.setEnabled(false);
        joinButton.setEnabled(false);
    }

    private void shareCode() {

        if (currentRoomId == null || currentRoomId.trim().isEmpty()) {
            Toast.makeText(
                    this,
                    "No invitation code available",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(
                Intent.EXTRA_TEXT,
                currentRoomId.trim()
        );

        startActivity(Intent.createChooser(
                shareIntent,
                "Share invitation code"
        ));
    }

    private void clearSavedRoom() {

        getSharedPreferences(PREFS, MODE_PRIVATE)
                .edit()
                .remove(ROOM_KEY)
                .apply();

        currentRoomId = "";

        shareButton.setEnabled(false);
        createButton.setEnabled(true);
        joinButton.setEnabled(true);
    }

    private void setLoading(boolean loading) {

        boolean connected = !currentRoomId.isEmpty();

        createButton.setEnabled(!loading && !connected);
        joinButton.setEnabled(!loading && !connected);
    }
}
