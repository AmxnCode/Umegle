package com.allinone.newone.activities;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.allinone.newone.R;
import com.allinone.newone.databinding.ActivityCallBinding;
import com.allinone.newone.models.InterfaceJava;
import com.allinone.newone.models.Safety;
import com.allinone.newone.models.User;
import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class CallActivity extends AppCompatActivity {
    ActivityCallBinding binding;
    String uniqueId = "";
    FirebaseAuth auth;
    String username = "";
    String friendsUsername = "";

    boolean isPeerConnected = false;

    DatabaseReference firebaseRef;

    boolean isAudio = true;
    boolean isVideo = true;
    String createdBy;

    boolean pageExit = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCallBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());


        auth = FirebaseAuth.getInstance();
        firebaseRef = FirebaseDatabase.getInstance().getReference().child("users");

        username = getIntent().getStringExtra("username");
        String incoming = getIntent().getStringExtra("incoming");
        createdBy = getIntent().getStringExtra("createdBy");

//        friendsUsername = "";
//
//        if(incoming.equalsIgnoreCase(friendsUsername))
//            friendsUsername = incoming;

        friendsUsername = incoming;

        setupWebView();

        binding.micBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                isAudio = !isAudio;
                callJavaScriptFunction("javascript:toggleAudio(\""+isAudio+"\")");
                setOff(binding.micBtn, !isAudio, R.drawable.ic_mic, R.drawable.ic_mic_off);
            }
        });

        binding.videoBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                isVideo = !isVideo;
                callJavaScriptFunction("javascript:toggleVideo(\""+isVideo+"\")");
                setOff(binding.videoBtn, !isVideo, R.drawable.ic_videocam, R.drawable.ic_videocam_off);
            }
        });

        binding.switchCamBtn.setOnClickListener(v -> callJavaScriptFunction("javascript:switchCamera()"));

        binding.endCall.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                finish();
            }
        });

        binding.safetyBtn.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setItems(new String[]{"Report this person", "Block this person"}, (d, which) -> {
                    if (which == 0) showReport(); else showBlock();
                })
                .show());

        binding.nextBtn.setOnClickListener(v -> goNext());


    }

    void setupWebView() {
        binding.webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(PermissionRequest request) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    request.grant(request.getResources());
                }
            }
        });

        binding.webView.getSettings().setJavaScriptEnabled(true);
        binding.webView.getSettings().setMediaPlaybackRequiresUserGesture(false);
        binding.webView.addJavascriptInterface(new InterfaceJava(this), "Android");

        loadVideoCall();
    }

    public void loadVideoCall() {
        String filePath = "file:android_asset/call.html";
        binding.webView.loadUrl(filePath);

        binding.webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                initializePeer();
            }
        });
    }


    void initializePeer() {
        uniqueId = getUniqueId();

        callJavaScriptFunction("javascript:init(\"" + uniqueId + "\")");

        if(createdBy.equalsIgnoreCase(username)) {
            if(pageExit)
                return;
            firebaseRef.child(username).child("connId").setValue(uniqueId);
            firebaseRef.child(username).child("isAvailable").setValue(true);

            onConnected();

            FirebaseDatabase.getInstance().getReference()
                    .child("profiles")
                    .child(friendsUsername)
                    .addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull @NotNull DataSnapshot snapshot) {
                            if (isDestroyed()) return; // Glide crashes on a closed screen
                            User user = snapshot.getValue(User.class);

                            Glide.with(CallActivity.this).load(user.getProfile())
                                    .into(binding.profile);
                            binding.name.setText(user.getName());

                        }

                        @Override
                        public void onCancelled(@NonNull @NotNull DatabaseError error) {

                        }
                    });

        } else {
            new Handler().postDelayed(new Runnable() {
                @Override
                public void run() {
                    friendsUsername = createdBy;
                    FirebaseDatabase.getInstance().getReference()
                            .child("profiles")
                            .child(friendsUsername)
                            .addListenerForSingleValueEvent(new ValueEventListener() {
                                @Override
                                public void onDataChange(@NonNull @NotNull DataSnapshot snapshot) {
                                    if (isDestroyed()) return; // Glide crashes on a closed screen
                                    User user = snapshot.getValue(User.class);

                                    Glide.with(CallActivity.this).load(user.getProfile())
                                            .into(binding.profile);
                                    binding.name.setText(user.getName());
        
                                }

                                @Override
                                public void onCancelled(@NonNull @NotNull DatabaseError error) {

                                }
                            });
                    FirebaseDatabase.getInstance().getReference()
                            .child("users")
                            .child(friendsUsername)
                            .child("connId")
                            .addListenerForSingleValueEvent(new ValueEventListener() {
                                @Override
                                public void onDataChange(@NonNull @NotNull DataSnapshot snapshot) {
                                    if(snapshot.getValue() != null) {
                                        sendCallRequest();
                                    }
                                }

                                @Override
                                public void onCancelled(@NonNull @NotNull DatabaseError error) {

                                }
                            });
                }
            }, 3000);
        }

    }

    String otherUid() {
        return createdBy.equalsIgnoreCase(username) ? getIntent().getStringExtra("incoming") : createdBy;
    }

    public void onPeerConnected(){
        isPeerConnected = true;
    }

    void sendCallRequest(){
        if(!isPeerConnected) {
            Toast.makeText(this, "You are not connected. Please check your internet.", Toast.LENGTH_SHORT).show();
            return;
        }

        listenConnId();
    }

    void listenConnId() {
        firebaseRef.child(friendsUsername).child("connId").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull @NotNull DataSnapshot snapshot) {
                if(snapshot.getValue() == null)
                    return;

                onConnected();
                String connId = snapshot.getValue(String.class);
                callJavaScriptFunction("javascript:startCall(\""+connId+"\")");
            }

            @Override
            public void onCancelled(@NonNull @NotNull DatabaseError error) {

            }
        });
    }

    void callJavaScriptFunction(String function){
        binding.webView.post(new Runnable() {
            @Override
            public void run() {
                binding.webView.evaluateJavascript(function, null);
            }
        });
    }

    String getUniqueId(){
        return UUID.randomUUID().toString();
    }

    /** Off state looks like WhatsApp: white circle, dark icon. */
    void setOff(android.widget.ImageView b, boolean off, int onIcon, int offIcon) {
        b.setImageResource(off ? offIcon : onIcon);
        b.setBackgroundResource(off ? R.drawable.circle_white : R.drawable.circle_glass);
        b.setImageTintList(android.content.res.ColorStateList.valueOf(off ? 0xFF0B0B12 : 0xFFFFFFFF));
    }

    void showReport() {
        new AlertDialog.Builder(this)
                .setTitle("Report this person")
                .setItems(Safety.REPORT_REASONS, (d, which) -> {
                    Safety.report(username, otherUid(), Safety.REPORT_REASONS[which]);
                    Toast.makeText(this, "Thanks. We will review this report. You won't be matched with this person again.", Toast.LENGTH_LONG).show();
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    void showBlock() {
        new AlertDialog.Builder(this)
                .setTitle("Block this person?")
                .setMessage("The call will end and you won't be matched with them again.")
                .setPositiveButton("Block", (d, w) -> {
                    Safety.block(username, otherUid());
                    Toast.makeText(this, "Blocked", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    boolean connected = false;
    long startedAt;
    final Handler timer = new Handler();
    ValueEventListener roomListener;

    void onConnected() {
        if (connected) return;
        connected = true;
        binding.loadingGroup.setVisibility(View.GONE);
        binding.controls.setVisibility(View.VISIBLE);
        startedAt = System.currentTimeMillis();
        timer.post(new Runnable() {
            @Override
            public void run() {
                long s = (System.currentTimeMillis() - startedAt) / 1000;
                binding.timer.setText(String.format(java.util.Locale.US, "%02d:%02d", s / 60, s % 60));
                timer.postDelayed(this, 1000);
            }
        });
        // The room is deleted when either person leaves: end the call here too.
        roomListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull @NotNull DataSnapshot snapshot) {
                if (!snapshot.exists() && !pageExit) {
                    Toast.makeText(CallActivity.this, "The other person left the chat", Toast.LENGTH_SHORT).show();
                    finish();
                }
            }

            @Override
            public void onCancelled(@NonNull @NotNull DatabaseError error) {
            }
        };
        firebaseRef.child(createdBy).addValueEventListener(roomListener);
    }

    /** Tap on the video shows or hides the buttons. */
    public void toggleControls() {
        if (!connected) return;
        binding.controls.setVisibility(binding.controls.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
    }

    /** Skip to a new person: uses 5 coins, like starting from home. */
    void goNext() {
        DatabaseReference me = FirebaseDatabase.getInstance().getReference().child("profiles").child(username);
        me.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull @NotNull DataSnapshot snapshot) {
                User u = snapshot.getValue(User.class);
                if (u == null) return;
                leaveRoom();
                if (u.getCoins() >= 5) {
                    me.child("coins").setValue(u.getCoins() - 5);
                    android.content.Intent i = new android.content.Intent(CallActivity.this, ConnectingActivity.class);
                    i.putExtra("profile", u.getProfile());
                    startActivity(i);
                } else {
                    Toast.makeText(CallActivity.this, "Not enough coins. Watch a short video to get more.", Toast.LENGTH_LONG).show();
                    startActivity(new android.content.Intent(CallActivity.this, RewardActivity.class));
                }
                finish();
            }

            @Override
            public void onCancelled(@NonNull @NotNull DatabaseError error) {
            }
        });
    }

    boolean roomLeft = false;

    void leaveRoom() {
        if (roomLeft) return;
        roomLeft = true;
        pageExit = true;
        if (roomListener != null) firebaseRef.child(createdBy).removeEventListener(roomListener);
        // Done before a new search starts, so it can't delete the new room.
        firebaseRef.child(createdBy).setValue(null);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        timer.removeCallbacksAndMessages(null);
        leaveRoom();
        binding.webView.destroy(); // stop camera and mic right away
    }
}