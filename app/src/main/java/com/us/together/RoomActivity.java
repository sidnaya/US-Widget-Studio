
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
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.WriteBatch;

import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class RoomActivity extends Activity {

    private final int background = Color.rgb(248, 245, 238);
    private final int brown = Color.rgb(83, 59, 43);
    private final int cream = Color.WHITE;
    private final int muted = Color.rgb(145, 132, 119);
    private final int orange = Color.rgb(192, 133, 78);

    private static final String PREFS = "US_CONNECTION";
    private static final String CODE_KEY = "invitation_code";

    private static final String CODE_ALPHABET =
            "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private static final int CODE_LENGTH = 6;

    private static final SecureRandom RANDOM = new SecureRandom();

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private TextView statusText;
    private TextView codeText;
    private TextView connectionsCount;

    private Button createButton;
    private Button joinButton;
    private Button shareButton;

    private LinearLayout connectionsContainer;

    private String currentInviteCode = "";

    private ListenerRegistration connectionListener;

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

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setBackgroundColor(background);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(30), dp(22), dp(30));

        scrollView.addView(root);

        TextView heading = makeText(
                "Connect Devices ❤️", 27, brown, true);
        root.addView(heading);

        TextView subtitle = makeText(
                "Connect multiple phones and view each other's events.",
                14, muted, false);
        root.addView(subtitle);

        addSpace(root, 24);

        // Invitation card

        LinearLayout inviteCard = new LinearLayout(this);
        inviteCard.setOrientation(LinearLayout.VERTICAL);
        inviteCard.setPadding(dp(20), dp(20), dp(20), dp(20));
        inviteCard.setBackground(shape(cream, 20));

        inviteCard.addView(makeText(
                "YOUR INVITATION", 13, muted, true));

        addSpace(inviteCard, 10);

        statusText = makeText(
                "Connecting to Firebase...",
                15, brown, true);

        inviteCard.addView(statusText);

        addSpace(inviteCard, 16);

        createButton = makeButton(
                "Create Invitation Code", orange);

        inviteCard.addView(
                createButton,
                new LinearLayout.LayoutParams(-1, dp(50))
        );

        createButton.setOnClickListener(v -> createInvitation());

        addSpace(inviteCard, 10);

        joinButton = makeButton(
                "Join With Invitation Code", brown);

        inviteCard.addView(
                joinButton,
                new LinearLayout.LayoutParams(-1, dp(50))
        );

        joinButton.setOnClickListener(v -> showJoinDialog());

        addSpace(inviteCard, 16);

        codeText = makeText(
                "Your invitation code will appear here.",
                16, brown, true);

        codeText.setGravity(Gravity.CENTER);
        codeText.setPadding(dp(10), dp(18), dp(10), dp(18));
        codeText.setBackground(shape(background, 12));

        inviteCard.addView(
                codeText,
                new LinearLayout.LayoutParams(-1, -2)
        );

        addSpace(inviteCard, 10);

        shareButton = makeButton(
                "Share Invitation Code", muted);

        inviteCard.addView(
                shareButton,
                new LinearLayout.LayoutParams(-1, dp(48))
        );

        shareButton.setEnabled(false);
        shareButton.setOnClickListener(v -> shareCode());

        root.addView(inviteCard);

        addSpace(root, 25);

        // Connected phones heading

        connectionsCount = makeText(
                "CONNECTED PHONES (0)", 14, brown, true);

        root.addView(connectionsCount);

        addSpace(root, 12);

        // Connected phones list

        connectionsContainer = new LinearLayout(this);
        connectionsContainer.setOrientation(LinearLayout.VERTICAL);

        root.addView(
                connectionsContainer,
                new LinearLayout.LayoutParams(-1, -2)
        );

        showEmptyConnections();

        addSpace(root, 20);

        TextView information = makeText(
                "Each phone keeps its own events private. "
                        + "Connected phones can view events, "
                        + "but cannot edit or delete them.",
                13, muted, false);

        root.addView(information);

        setContentView(scrollView);
    }

    private void addSpace(LinearLayout layout, int height) {
        View space = new View(this);

        layout.addView(
                space,
                new LinearLayout.LayoutParams(1, dp(height))
        );
    }

    private void authenticateUser() {

        if (auth.getCurrentUser() != null) {
            onUserReady();
            return;
        }

        auth.signInAnonymously()
                .addOnSuccessListener(result -> onUserReady())
                .addOnFailureListener(error -> {

                    statusText.setText("Firebase login failed.");

                    Toast.makeText(
                            this,
                            error.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    private void onUserReady() {

        statusText.setText("Your phone is ready to connect.");

        loadSavedInvitation();
        listenForConnections();
    }

    private String generateCode() {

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

    // CREATE INVITATION

    private void createInvitation() {

        if (auth.getCurrentUser() == null) {
            Toast.makeText(
                    this,
                    "Please wait for Firebase login.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        setLoading(true);
        statusText.setText("Creating invitation...");

        createInvitationAttempt();
    }

    private void createInvitationAttempt() {

        String uid = auth.getCurrentUser().getUid();
        String code = generateCode();

        DocumentReference invitationRef =
                db.collection("invitations").document(code);

        Map<String, Object> invitation = new HashMap<>();
        invitation.put("ownerUid", uid);
        invitation.put("createdAt", FieldValue.serverTimestamp());

        db.runTransaction(transaction -> {

            DocumentSnapshot existing = transaction.get(invitationRef);

            if (existing.exists()) {
                return false;
            }

            transaction.set(invitationRef, invitation);

            return true;

        }).addOnSuccessListener(created -> {

            if (!created) {
                createInvitationAttempt();
                return;
            }

            currentInviteCode = code;

            getSharedPreferences(PREFS, MODE_PRIVATE)
                    .edit()
                    .putString(CODE_KEY, code)
                    .apply();

            showInvitationCode();

            statusText.setText("Invitation created successfully.");

            setLoading(false);

        }).addOnFailureListener(error -> {

            statusText.setText("Could not create invitation.");

            Toast.makeText(
                    this,
                    error.getMessage(),
                    Toast.LENGTH_LONG
            ).show();

            setLoading(false);
        });
    }

    private void loadSavedInvitation() {

        currentInviteCode = getSharedPreferences(
                PREFS, MODE_PRIVATE
        ).getString(CODE_KEY, "");

        if (currentInviteCode == null) {
            currentInviteCode = "";
        }

        if (!currentInviteCode.isEmpty()) {
            showInvitationCode();
        }
    }

    private void showInvitationCode() {

        codeText.setText(
                "YOUR INVITATION CODE\n\n" + currentInviteCode
        );

        shareButton.setEnabled(true);
        shareButton.setBackground(shape(orange, 12));
    }

    // SHARE INVITATION

    private void shareCode() {

        if (currentInviteCode.isEmpty()) {
            return;
        }

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");

        shareIntent.putExtra(
                Intent.EXTRA_TEXT,
                "Connect with me on Counter ❤️\n\n"
                        + "My invitation code: "
                        + currentInviteCode
        );

        startActivity(Intent.createChooser(
                shareIntent,
                "Share Counter invitation"
        ));
    }

    // JOIN INVITATION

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
                .setTitle("Join a Phone")
                .setMessage("Enter the invitation code shared with you.")
                .setView(input)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Connect", (dialog, which) -> {

                    String code = input.getText()
                            .toString()
                            .trim()
                            .toUpperCase(Locale.US);

                    joinInvitation(code);
                })
                .show();
    }

    private void joinInvitation(String code) {

        if (auth.getCurrentUser() == null) {
            return;
        }

        if (code.length() != CODE_LENGTH) {
            showMessage("Code must contain exactly 6 characters.");
            return;
        }

        for (int i = 0; i < code.length(); i++) {
            if (CODE_ALPHABET.indexOf(code.charAt(i)) < 0) {
                showMessage("Invalid invitation code.");
                return;
            }
        }

        setLoading(true);
        statusText.setText("Checking invitation...");

        String myUid = auth.getCurrentUser().getUid();

        db.collection("invitations")
                .document(code)
                .get()
                .addOnSuccessListener(invitationDocument -> {

                    if (!invitationDocument.exists()) {
                        showMessage("Invitation code not found.");
                        return;
                    }

                    String ownerUid =
                            invitationDocument.getString("ownerUid");

                    if (ownerUid == null || ownerUid.isEmpty()) {
                        showMessage("Invalid invitation information.");
                        return;
                    }

                    if (ownerUid.equals(myUid)) {
                        showMessage("You cannot connect to your own phone.");
                        return;
                    }

                    createConnectionPair(myUid, ownerUid, code);
                })
                .addOnFailureListener(error -> {

                    showMessage(
                            "Could not check invitation: "
                                    + error.getMessage()
                    );
                });
    }

    private void createConnectionPair(
            String myUid, String peerUid, String code) {

        DocumentReference myConnection =
                db.collection("users")
                        .document(myUid)
                        .collection("connections")
                        .document(peerUid);

        DocumentReference peerConnection =
                db.collection("users")
                        .document(peerUid)
                        .collection("connections")
                        .document(myUid);

        myConnection.get()
                .addOnSuccessListener(myDocument -> {

                    peerConnection.get()
                            .addOnSuccessListener(peerDocument -> {

                                if (myDocument.exists()
                                        && peerDocument.exists()) {

                                    showMessage("These phones are already connected.");
                                    return;
                                }

                                if (myDocument.exists()
                                        || peerDocument.exists()) {

                                    showMessage(
                                            "An incomplete connection already exists. "
                                                    + "Please contact support."
                                    );
                                    return;
                                }

                                WriteBatch batch = db.batch();

                                Map<String, Object> first = new HashMap<>();
                                first.put("ownerUid", myUid);
                                first.put("peerUid", peerUid);
                                first.put("inviteCode", code);
                                first.put(
                                        "createdAt",
                                        FieldValue.serverTimestamp()
                                );

                                Map<String, Object> second = new HashMap<>();
                                second.put("ownerUid", peerUid);
                                second.put("peerUid", myUid);
                                second.put("inviteCode", code);
                                second.put(
                                        "createdAt",
                                        FieldValue.serverTimestamp()
                                );

                                batch.set(myConnection, first);
                                batch.set(peerConnection, second);

                                batch.commit()
                                        .addOnSuccessListener(result -> {

                                            statusText.setText(
                                                    "Phone connected successfully!"
                                            );

                                            setLoading(false);

                                            Toast.makeText(
                                                    this,
                                                    "Phone connected ❤️",
                                                    Toast.LENGTH_LONG
                                            ).show();
                                        })
                                        .addOnFailureListener(error -> {

                                            showMessage(
                                                    "Connection failed: "
                                                            + error.getMessage()
                                            );
                                        });
                            })
                            .addOnFailureListener(error ->
                                    showMessage(error.getMessage()));
                })
                .addOnFailureListener(error ->
                        showMessage(error.getMessage()));
    }

    // LISTEN TO CONNECTED PHONES

    private void listenForConnections() {

        if (auth.getCurrentUser() == null) {
            return;
        }

        String uid = auth.getCurrentUser().getUid();

        if (connectionListener != null) {
            connectionListener.remove();
        }

        connectionListener = db.collection("users")
                .document(uid)
                .collection("connections")
                .addSnapshotListener((snapshot, error) -> {

                    if (error != null) {
                        statusText.setText(
                                "Could not load connected phones."
                        );
                        return;
                    }

                    if (snapshot == null) {
                        return;
                    }

                    connectionsContainer.removeAllViews();

                    int count = snapshot.size();

                    connectionsCount.setText(
                            "CONNECTED PHONES (" + count + ")"
                    );

                    if (count == 0) {
                        showEmptyConnections();
                        return;
                    }

                    for (DocumentSnapshot document : snapshot.getDocuments()) {

                        String peerUid = document.getString("peerUid");

                        if (peerUid == null || peerUid.isEmpty()) {
                            peerUid = document.getId();
                        }

                        addConnectionCard(peerUid);
                    }
                });
    }

    private void showEmptyConnections() {

        connectionsContainer.removeAllViews();

        LinearLayout emptyCard = new LinearLayout(this);
        emptyCard.setOrientation(LinearLayout.VERTICAL);
        emptyCard.setPadding(dp(18), dp(20), dp(18), dp(20));
        emptyCard.setBackground(shape(cream, 16));

        TextView emptyText = makeText(
                "No phones connected yet.\n"
                        + "Create an invitation code or join another phone.",
                14, muted, false
        );

        emptyCard.addView(emptyText);

        connectionsContainer.addView(
                emptyCard,
                new LinearLayout.LayoutParams(-1, -2)
        );
    }

    private void addConnectionCard(String peerUid) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.setBackground(shape(cream, 16));

        TextView name = makeText(
                "Connected Phone",
                17, brown, true
        );

        card.addView(name);

        addSpace(card, 5);

        String shortUid = peerUid.length() > 12
                ? peerUid.substring(0, 12) + "..."
                : peerUid;

        TextView details = makeText(
                "Device ID: " + shortUid,
                12, muted, false
        );

        card.addView(details);

        addSpace(card, 14);

        Button viewButton = makeButton(
                "View Events", orange
        );

        card.addView(
                viewButton,
                new LinearLayout.LayoutParams(-1, dp(45))
        );

        viewButton.setOnClickListener(v -> openPeerEvents(peerUid));

        addSpace(card, 8);

        Button disconnectButton = makeButton(
                "Disconnect Phone", brown
        );

        card.addView(
                disconnectButton,
                new LinearLayout.LayoutParams(-1, dp(45))
        );

        disconnectButton.setOnClickListener(
                v -> confirmDisconnect(peerUid)
        );

        connectionsContainer.addView(
                card,
                new LinearLayout.LayoutParams(-1, -2)
        );

        addSpace(connectionsContainer, 12);
    }

    // OPEN A CONNECTED PHONE'S EVENTS

    private void openPeerEvents(String peerUid) {

        Intent intent = new Intent(
                RoomActivity.this,
                CountdownActivity.class
        );

        intent.putExtra("peer_uid", peerUid);
        intent.putExtra("read_only", true);

        startActivity(intent);
    }

    // DISCONNECT ONE PHONE

    private void confirmDisconnect(String peerUid) {

        new AlertDialog.Builder(this)
                .setTitle("Disconnect Phone?")
                .setMessage(
                        "This will remove the connection between these "
                                + "two phones. Other connections will remain."
                )
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Disconnect", (dialog, which) ->
                        disconnectPhone(peerUid))
                .show();
    }

    private void disconnectPhone(String peerUid) {

        if (auth.getCurrentUser() == null) {
            return;
        }

        String myUid = auth.getCurrentUser().getUid();

        DocumentReference myConnection =
                db.collection("users")
                        .document(myUid)
                        .collection("connections")
                        .document(peerUid);

        DocumentReference peerConnection =
                db.collection("users")
                        .document(peerUid)
                        .collection("connections")
                        .document(myUid);

        WriteBatch batch = db.batch();

        batch.delete(myConnection);
        batch.delete(peerConnection);

        batch.commit()
                .addOnSuccessListener(result -> {

                    Toast.makeText(
                            this,
                            "Phone disconnected.",
                            Toast.LENGTH_SHORT
                    ).show();
                })
                .addOnFailureListener(error -> {

                    Toast.makeText(
                            this,
                            "Could not disconnect: " + error.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    // GENERAL HELPERS

    private void showMessage(String message) {

        statusText.setText(message);
        setLoading(false);

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    private void setLoading(boolean loading) {

        createButton.setEnabled(!loading);
        joinButton.setEnabled(!loading);

        createButton.setAlpha(loading ? 0.5f : 1f);
        joinButton.setAlpha(loading ? 0.5f : 1f);
    }

    @Override
    protected void onDestroy() {

        if (connectionListener != null) {
            connectionListener.remove();
            connectionListener = null;
        }

        super.onDestroy();
    }
}
