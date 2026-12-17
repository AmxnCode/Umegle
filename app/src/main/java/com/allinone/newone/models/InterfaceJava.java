package com.allinone.newone.models;

import android.webkit.JavascriptInterface;

import com.allinone.newone.activities.CallActivity;

public class InterfaceJava {
    CallActivity callActivity;

    public InterfaceJava(CallActivity callActivity) {
        this.callActivity = callActivity;
    }

    @JavascriptInterface
    public void onPeerConnected(){
        callActivity.onPeerConnected();
    }

    @JavascriptInterface
    public void onTap(){
        callActivity.runOnUiThread(callActivity::toggleControls);
    }
}
