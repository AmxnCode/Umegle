package com.allinone.newone.activities;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

import com.allinone.newone.R;
import com.google.firebase.auth.FirebaseAuth;

public class WelcomeActivity extends AppCompatActivity {
    static final String RULES =
            "Umegle is only for adults aged 18 or older.\n\n"
            + "Community rules:\n"
            + "• No nudity or sexual content\n"
            + "• No harassment, hate or bullying\n"
            + "• No violence, threats or illegal activity\n"
            + "• No spam or scams\n\n"
            + "Use Report or Block on any call to remove a user. Reported accounts are reviewed and can be banned.";

    FirebaseAuth auth;
    SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_welcome);

        auth = FirebaseAuth.getInstance();
        prefs = getSharedPreferences("umegle", MODE_PRIVATE);

        if (auth.getCurrentUser() != null) {
            if (prefs.getBoolean("age_ok", false)) goToNextActivity();
            else showAgeGate();
        }

        findViewById(R.id.getStarted).setOnClickListener(view -> {
            if (prefs.getBoolean("age_ok", false)) goToNextActivity();
            else showAgeGate();
        });
    }

    void showAgeGate() {
        new AlertDialog.Builder(this)
                .setTitle("Are you 18 or older?")
                .setMessage(RULES)
                .setCancelable(false)
                .setPositiveButton("I am 18+ and agree", (d, w) -> {
                    prefs.edit().putBoolean("age_ok", true).apply();
                    goToNextActivity();
                })
                .setNegativeButton("I am under 18", (d, w) -> finishAffinity())
                .show();
    }

    void goToNextActivity() {
        startActivity(new Intent(WelcomeActivity.this, LoginActivity.class));
        finish();
    }
}
