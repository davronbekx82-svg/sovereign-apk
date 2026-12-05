package uz.sovereign.trader;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        SharedPreferences sp = getSharedPreferences("SOV_PREFS", MODE_PRIVATE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 64, 48, 48);

        TextView title = new TextView(this);
        title.setText("🤖 SOVEREIGN MT5 AUTO-TRADER\n(1-Server AI -> MetaTrader 5)");
        title.setTextSize(20);
        root.addView(title);

        TextView status = new TextView(this);
        boolean isOn = sp.getBoolean("AUTO_ON", false);
        status.setText(isOn ? "\n🟢 HOLAT: AVTO-SAVDO YOQILGAN\n" : "\n🔴 HOLAT: O'CHIRILGAN\n");
        status.setTextSize(16);
        root.addView(status);

        Button btnAcc = new Button(this);
        btnAcc.setText("1️⃣ Accessibility Ruxsatini Yoqish");
        btnAcc.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        root.addView(btnAcc);

        Button btnOvr = new Button(this);
        btnOvr.setText("2️⃣ Ekran Ustidan Ko'rinish Ruxsati");
        btnOvr.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))));
        root.addView(btnOvr);

        Button btnToggle = new Button(this);
        btnToggle.setText(isOn ? "⏹️ AVTO-ROBOTNI TO'XTATISH" : "▶️ AVTO-ROBOTNI ISHGA TUSHIRISH");
        btnToggle.setOnClickListener(v -> {
            boolean next = !sp.getBoolean("AUTO_ON", false);
            sp.edit().putBoolean("AUTO_ON", next).apply();
            status.setText(next ? "\n🟢 HOLAT: AVTO-SAVDO YOQILGAN\n" : "\n🔴 HOLAT: O'CHIRILGAN\n");
            btnToggle.setText(next ? "⏹️ AVTO-ROBOTNI TO'XTATISH" : "▶️ AVTO-ROBOTNI ISHGA TUSHIRISH");
        });
        root.addView(btnToggle);

        Button btnMt5 = new Button(this);
        btnMt5.setText("📲 MetaTrader 5 Ni Ochish");
        btnMt5.setOnClickListener(v -> {
            Intent launch = getPackageManager().getLaunchIntentForPackage("net.metaquotes.metatrader5");
            if (launch != null) startActivity(launch);
        });
        root.addView(btnMt5);

        setContentView(root);
    }
}
