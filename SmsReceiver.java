package com.merapaisa.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.telephony.SmsMessage;

import androidx.core.app.NotificationCompat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SmsReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            if (intent == null || !"android.provider.Telephony.SMS_RECEIVED".equals(intent.getAction())) {
                return;
            }
            Bundle extras = intent.getExtras();
            if (extras == null) {
                return;
            }
            Object[] pdus = (Object[]) extras.get("pdus");
            if (pdus == null || pdus.length == 0) {
                return;
            }
            String format = extras.getString("format");
            StringBuilder sb = new StringBuilder();
            for (Object pdu : pdus) {
                SmsMessage m = (Build.VERSION.SDK_INT >= 23 && format != null)
                    ? SmsMessage.createFromPdu((byte[]) pdu, format)
                    : SmsMessage.createFromPdu((byte[]) pdu);
                if (m != null && m.getMessageBody() != null) {
                    sb.append(m.getMessageBody());
                }
            }
            String body = sb.toString();
            String low = body.toLowerCase();

            boolean hasMoney = low.contains("rs") || low.contains("inr") || body.contains("\u20B9");
            boolean isDebit = low.contains("debited") || low.contains("spent") || low.contains("paid")
                || low.contains("sent") || low.contains("withdrawn") || low.contains("purchase");
            boolean isCredit = low.contains("credited") || low.contains("received") || low.contains("deposited");
            if (!hasMoney || !(isDebit || isCredit)) {
                return;
            }

            SharedPreferences sp = context.getSharedPreferences("sms_q", 0);
            JSONArray arr;
            try {
                arr = new JSONArray(sp.getString("q", "[]"));
            } catch (Exception e) {
                arr = new JSONArray();
            }
            JSONObject o = new JSONObject();
            o.put("body", body);
            o.put("t", System.currentTimeMillis());
            arr.put(o);
            JSONArray keep = new JSONArray();
            int start = Math.max(0, arr.length() - 50);
            for (int i = start; i < arr.length(); i++) {
                keep.put(arr.get(i));
            }
            sp.edit().putString("q", keep.toString()).apply();

            String amt = "";
            Matcher mt = Pattern.compile("(?:rs\\.?|inr|\u20B9)\\s*([\\d,]+(?:\\.\\d{1,2})?)", Pattern.CASE_INSENSITIVE).matcher(body);
            if (mt.find()) {
                amt = "\u20B9" + mt.group(1);
            }
            boolean debit = isDebit && !(isCredit && low.indexOf("credited") < low.indexOf("debited"));
            String title = (debit ? "Kharcha mila " : "Paisa aaya ") + amt;

            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch = new NotificationChannel("sms_money", "Bank SMS", NotificationManager.IMPORTANCE_DEFAULT);
                nm.createNotificationChannel(ch);
            }
            Intent li = new Intent(context, MainActivity.class);
            li.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            PendingIntent pi = PendingIntent.getActivity(context, 0, li, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            Notification n = new NotificationCompat.Builder(context, "sms_money")
                .setSmallIcon(R.drawable.ic_stat_icon)
                .setContentTitle(title)
                .setContentText("Dabao aur Mera Paisa me confirm karo")
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build();
            nm.notify((int) (System.currentTimeMillis() % 100000), n);
        } catch (Exception e) {
            // chup-chaap ignore, SMS receiver kabhi crash nahi karna chahiye
        }
    }
}
