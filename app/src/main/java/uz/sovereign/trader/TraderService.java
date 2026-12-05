package uz.sovereign.trader;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;

public class TraderService extends AccessibilityService {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private String lastExecutedId = "";
    private final String API_URL = "https://onrender.com";

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        pollLoop();
    }

    private void pollLoop() {
        new Thread(() -> {
            try {
                SharedPreferences sp = getSharedPreferences("SOV_PREFS", MODE_PRIVATE);
                if (sp.getBoolean("AUTO_ON", false)) {
                    URL url = new URL(API_URL);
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

                    if (!id.equals("0") && !id.equals(lastExecutedId) && (action.equals("BUY") || action.equals("SELL"))) {
                        lastExecutedId = id;
                        handler.post(() -> clickMt5Order(action));
                    }
                }
            } catch (Exception ignored) {}
            handler.postDelayed(this::pollLoop, 3000);
        }).start();
    }

    private void clickMt5Order(String action) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;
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
