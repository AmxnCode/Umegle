package com.allinone.newone.models;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;

import java.util.HashMap;

/** Report and block. Reports land in /reports for manual review; set profiles/{uid}/banned = true to ban. */
public class Safety {
    public static final String[] REPORT_REASONS = {
            "Nudity or sexual content",
            "Harassment, hate or bullying",
            "Looks under 18",
            "Violence or threats",
            "Spam or scam",
            "Other"
    };

    // Written both ways so neither user is matched with the other again.
    public static void block(String me, String other) {
        DatabaseReference blocks = FirebaseDatabase.getInstance().getReference().child("blocks");
        blocks.child(me).child(other).setValue(true);
        blocks.child(other).child(me).setValue(true);
    }

    public static void report(String me, String other, String reason) {
        HashMap<String, Object> report = new HashMap<>();
        report.put("reporter", me);
        report.put("reported", other);
        report.put("reason", reason);
        report.put("time", ServerValue.TIMESTAMP);
        FirebaseDatabase.getInstance().getReference().child("reports").push().setValue(report);
        block(me, other);
    }
}
