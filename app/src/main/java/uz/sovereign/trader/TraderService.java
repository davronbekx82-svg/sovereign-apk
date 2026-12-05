package uz.sovereign.trader;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TraderService extends AccessibilityService {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private String lastExecutedId = "";
    private double lastBalance = 0.0;
    private final String API_URL = "https://onrender.com";

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        pollLoop();
    }

    private void scanBalance(AccessibilityNodeInfo node) {
        if (node == null) return;
        if (node.getText() != null) {
            String t = node.getText().toString().replace(",", "").trim();
            Matcher m = Pattern.compile("^\\d+(\\.\\d{1,2})?$").matcher(t);
            if (m.matches()) {
                try {
                    double v = Double.parseDouble(t);
                    if (v > 0.5 && v < 1000000.0) lastBalance = v;
                } catch (Exception ignored) {}
            }
        }
        for (int i = 0; i < node.getChildCount(); i++) scanBalance(node.getChild(i));
    }

    private void collectEditFields(AccessibilityNodeInfo node, List<AccessibilityNodeInfo> list) {
        if (node == null) return;
        if (node.isEditable()) list.add(node);
        for (int i = 0; i < node.getChildCount(); i++) collectEditFields(node.getChild(i), list);
    }

    private void pollLoop() {
        new Thread(() -> {
            try {
                AccessibilityNodeInfo root = getRootInActiveWindow();
                if (root != null) scanBalance(root);

                SharedPreferences sp = getSharedPreferences("SOV_PREFS", MODE_PRIVATE);
                if (sp.getBoolean("AUTO_ON", false)) {
                    URL url = new URL(API_URL + "?bal=" + lastBalance);
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setConnectTimeout(5000);
                    conn.setReadTimeout(5000);
                    BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line);
                    br.close();

                    JSONObject obj = new JSONObject(sb.toString());
                    String id = obj.optString("id", "0");
                    String action = obj.optString("action", "WAIT");
                    String lot = String.valueOf(obj.optDouble("lot", 0.01));
                    String sl = String.valueOf(obj.optDouble("sl", 0.0));
                    String[] tps = new String[]{
                        String.valueOf(obj.optDouble("tp1", 0.0)),
                        String.valueOf(obj.optDouble("tp2", 0.0)),
                        String.valueOf(obj.optDouble("tp3", 0.0))
                    };
                    int orders = obj.optInt("orders", 2);

                    if (!id.equals("0") && !id.equals(lastExecutedId) && (action.equals("BUY") || action.equals("SELL"))) {
                        lastExecutedId = id;
                        for (int k = 0; k < orders; k++) {
                            final String curTp = tps[Math.min(k, 2)];
                            handler.postDelayed(() -> executeMt5Order(action, lot, sl, curTp), k * 900L);
                        }
                    }
                }
            } catch (Exception ignored) {}
            handler.postDelayed(this::pollLoop, 3000);
        }).start();
    }

    private void setFieldText(AccessibilityNodeInfo node, String val) {
        Bundle args = new Bundle();
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, val);
        node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args);
    }

    private void executeMt5Order(String action, String lot, String sl, String tp) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;
        List<AccessibilityNodeInfo> edits = new ArrayList<>();
        collectEditFields(root, edits);
        if (edits.size() >= 1) setFieldText(edits.get(0), lot);
        if (edits.size() >= 2) setFieldText(edits.get(1), sl);
        if (edits.size() >= 3) setFieldText(edits.get(2), tp);

        List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByText(action);
        if (nodes != null) {
            for (AccessibilityNodeInfo node : nodes) {
                if (node.isClickable()) {
                    node.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                    break;
                } else if (node.getParent() != null && node.getParent().isClickable()) {
                    node.getParent().performAction(AccessibilityNodeInfo.ACTION_CLICK);
                    break;
                }
            }
        }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {}

    @Override
    public void onInterrupt() {}
}
