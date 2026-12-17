package com.allinone.newone.activities;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;

import com.allinone.newone.R;
import com.allinone.newone.databinding.ActivityConnectingBinding;
import com.allinone.newone.utils.SelfPreview;
import com.google.firebase.database.ServerValue;
import com.bumptech.glide.Glide;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;

public class ConnectingActivity extends AppCompatActivity {
    ActivityConnectingBinding binding;
    FirebaseAuth auth;
    FirebaseDatabase database;
    boolean isOkay = false;
    String myUid;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityConnectingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        auth = FirebaseAuth.getInstance();
        database = FirebaseDatabase.getInstance();

        String profile = getIntent().getStringExtra("profile");
        Glide.with(this)
                .load(profile)
                .into(binding.profile);

        String username = auth.getUid();
        myUid = username;
        binding.cancelBtn.setOnClickListener(v -> finish());

        // Load who this user blocked (or was blocked by) so we never match them again.
        database.getReference().child("blocks").child(username)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull @NotNull DataSnapshot snapshot) {
                        Set<String> blocked = new HashSet<>();
                        for (DataSnapshot c : snapshot.getChildren()) blocked.add(c.getKey());
                        findMatch(username, blocked);
                    }

                    @Override
                    public void onCancelled(@NonNull @NotNull DatabaseError error) {
                        findMatch(username, new HashSet<>());
                    }
                });
    }

    void findMatch(String username, Set<String> blocked) {
        // ponytail: scans the first 20 open rooms only; move matching server-side if the queue grows.
        database.getReference().child("users")
                .orderByChild("status")
                .equalTo(0).limitToFirst(20)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull @NotNull DataSnapshot snapshot) {
                        DataSnapshot match = null;
                        for (DataSnapshot c : snapshot.getChildren()) {
                            if (!c.getKey().equals(username) && !blocked.contains(c.getKey())) {
                                match = c;
                                break;
                            }
                        }
                        if(match != null) {
                            isOkay = true;
                            // Room Available
                            { DataSnapshot childSnap = match;
                                database.getReference()
                                        .child("users")
                                        .child(childSnap.getKey())
                                        .child("incoming")
                                        .setValue(username);
                                database.getReference()
                                        .child("users")
                                        .child(childSnap.getKey())
                                        .child("status")
                                        .setValue(1);
                                Intent intent = new Intent(ConnectingActivity.this, CallActivity.class);
                                String incoming = childSnap.child("incoming").getValue(String.class);
                                String createdBy = childSnap.child("createdBy").getValue(String.class);
                                boolean isAvailable = childSnap.child("isAvailable").getValue(Boolean.class);
                                intent.putExtra("username", username);
                                intent.putExtra("incoming", incoming);
                                intent.putExtra("createdBy", createdBy);
                                intent.putExtra("isAvailable", isAvailable);
                                startActivity(intent);
                                finish();
                            }
                        } else {
                            // Not Available

                            HashMap<String, Object> room = new HashMap<>();
                            room.put("incoming", username);
                            room.put("createdBy", username);
                            room.put("isAvailable", true);
                            room.put("status", 0);

                            database.getReference()
                                    .child("users")
                                    .child(username)
                                    .setValue(room).addOnSuccessListener(new OnSuccessListener<Void>() {
                                        @Override
                                        public void onSuccess(Void unused) {
                                            database.getReference()
                                                    .child("users")
                                                    .child(username).addValueEventListener(new ValueEventListener() {
                                                        @Override
                                                        public void onDataChange(@NonNull @NotNull DataSnapshot snapshot) {
                                                            if(snapshot.child("status").exists()) {
                                                                if(snapshot.child("status").getValue(Integer.class) == 1) {

                                                                    if(isOkay)
                                                                        return;

                                                                    isOkay = true;
                                                                    Intent intent = new Intent(ConnectingActivity.this, CallActivity.class);
                                                                    String incoming = snapshot.child("incoming").getValue(String.class);
                                                                    String createdBy = snapshot.child("createdBy").getValue(String.class);
                                                                    boolean isAvailable = snapshot.child("isAvailable").getValue(Boolean.class);
                                                                    intent.putExtra("username", username);
                                                                    intent.putExtra("incoming", incoming);
                                                                    intent.putExtra("createdBy", createdBy);
                                                                    intent.putExtra("isAvailable", isAvailable);
                                                                    startActivity(intent);
                                                                    finish();
                                                                }
                                                            }
                                                        }

                                                        @Override
                                                        public void onCancelled(@NonNull @NotNull DatabaseError error) {

                                                        }
                                                    });
                                        }
                                    });

                        }
                    }

                    @Override
                    public void onCancelled(@NonNull @NotNull DatabaseError error) {

                    }
                });
    }

    @Override
    protected void onResume() {
        super.onResume();
        SelfPreview.start(this, binding.selfPreview);
    }

    @Override
    protected void onPause() {
        super.onPause();
        SelfPreview.stop(this); // free the camera before the call opens it
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (!isOkay && myUid != null) {
            // Left before a match: remove our waiting room and give the coins back.
            database.getReference().child("users").child(myUid).removeValue();
            database.getReference().child("profiles").child(myUid).child("coins").setValue(ServerValue.increment(5));
        }
    }
}
