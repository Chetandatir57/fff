package com.merapaisa.app;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;

import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;

@CapacitorPlugin(
    name = "PhoneBridge",
    permissions = {
        @Permission(alias = "sms", strings = { Manifest.permission.RECEIVE_SMS })
    }
)
public class PhoneBridge extends Plugin {

    @PluginMethod
    public void getPending(PluginCall call) {
        SharedPreferences sp = getContext().getSharedPreferences("sms_q", 0);
        String raw = sp.getString("q", "[]");
        JSObject res = new JSObject();
        try {
            res.put("items", new JSArray(raw));
        } catch (Exception e) {
            res.put("items", new JSArray());
        }
        call.resolve(res);
    }

    @PluginMethod
    public void clearPending(PluginCall call) {
        getContext().getSharedPreferences("sms_q", 0).edit().putString("q", "[]").apply();
        call.resolve();
    }

    @PluginMethod
    public void openUpi(PluginCall call) {
        String url = call.getString("url", "");
        String pkg = call.getString("pkg", "");
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            if (pkg != null && pkg.length() > 0) {
                i.setPackage(pkg);
            }
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(i);
            call.resolve();
        } catch (Exception e) {
            call.reject("app nahi mila");
        }
    }

    @PluginMethod
    public void openApp(PluginCall call) {
        String pkg = call.getString("pkg", "");
        try {
            Intent i = getContext().getPackageManager().getLaunchIntentForPackage(pkg);
            if (i == null) {
                call.reject("app nahi mila");
                return;
            }
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(i);
            call.resolve();
        } catch (Exception e) {
            call.reject("app nahi mila");
        }
    }
}
