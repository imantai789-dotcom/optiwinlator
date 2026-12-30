package com.imantai.optiwinlator;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.app.ActivityManager;
import android.content.ActivityNotFoundException;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private static final String PREFS = "optiwinlator";
    private static final String CONTAINERS = "containers";
    private static final String CONTAINERS_BACKUP = "containers_backup";
    private static final String PROFILE = "profile";
    private static final String TAG = "OptiWinlator";
    private static final String[] PROFILES = {"Compatibility", "Balanced", "Performance"};
    private static final String[] RUNTIMES = {"com.winlator", "com.winlator.cmod"};

    private final List<Container> containers = new ArrayList<>();
    private ContainerAdapter adapter;
    private TextView containerCount;
    private TextView emptyView;
    private TextView systemSummary;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        containerCount = findViewById(R.id.containerCount);
        emptyView = findViewById(R.id.emptyView);
        systemSummary = findViewById(R.id.systemSummary);

        RecyclerView list = findViewById(R.id.containerList);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ContainerAdapter(containers, this::launchContainer);
        list.setAdapter(adapter);

        findViewById(R.id.addButton).setOnClickListener(v -> showAddDialog());
        findViewById(R.id.profileButton).setOnClickListener(v -> showProfileDialog());

        showDeviceCompatibility();
        loadContainers();
        applyProfile(prefs.getString(PROFILE, "Balanced"), false);
    }

    private void showAddDialog() {
        EditText input = new EditText(this);
        input.setHint("Container name");
        input.setText("Game " + (containers.size() + 1));

        new AlertDialog.Builder(this)
            .setTitle("New container")
            .setMessage("Create a managed Windows container profile.")
            .setView(input)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Create", (dialog, which) -> {
                String name = input.getText().toString().trim();
                if (name.isEmpty()) {
                    Toast.makeText(this, "Enter a container name", Toast.LENGTH_SHORT).show();
                    return;
                }
                containers.add(new Container(
                    String.valueOf(System.currentTimeMillis()),
                    name,
                    prefs.getString(PROFILE, "Balanced"),
                    4096
                ));
                saveContainers();
            })
            .show();
    }

    private void showProfileDialog() {
        new AlertDialog.Builder(this)
            .setTitle("Launcher profile")
            .setMessage("These are saved launch hints only. Renderer and CPU settings must be configured in the installed runtime.")
            .setItems(PROFILES, (dialog, which) -> applyProfile(PROFILES[which], true))
            .show();
    }

    private void applyProfile(String profile, boolean updateContainers) {
        profile = normalizeProfile(profile);
        if (updateContainers) {
            for (Container container : containers) {
                container.profile = profile;
            }
            saveContainers();
        }
        prefs.edit().putString(PROFILE, profile).apply();
        TextView profileButton = findViewById(R.id.profileButton);
        profileButton.setText(profile);
        switch (profile) {
            case "Compatibility":
                systemSummary.setText("Compatibility-first launch hint");
                break;
            case "Performance":
                systemSummary.setText("Performance-first launch hint");
                break;
            default:
                systemSummary.setText("Balanced launch hint");
        }
    }

    private void showDeviceCompatibility() {
        String manufacturer = Build.MANUFACTURER == null ? "" : Build.MANUFACTURER;
        String soc = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            ? Build.SOC_MANUFACTURER
            : Build.HARDWARE;
        if (soc == null || soc.isEmpty()) {
            soc = Build.HARDWARE;
        }
        String normalizedManufacturer = manufacturer.toLowerCase(Locale.ROOT);
        String normalizedSoc = soc == null ? "" : soc.toLowerCase(Locale.ROOT);
        boolean mediatek = normalizedManufacturer.contains("mediatek")
            || normalizedSoc.contains("mediatek")
            || normalizedSoc.startsWith("mt");
        String abi = Build.SUPPORTED_ABIS.length == 0 ? "unknown" : Build.SUPPORTED_ABIS[0];
        ActivityManager manager = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo memoryInfo = new ActivityManager.MemoryInfo();
        if (manager != null) {
            manager.getMemoryInfo(memoryInfo);
        }
        boolean vulkan = getPackageManager().hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL);
        String chipset = mediatek ? "MediaTek detected" : "Device detected";
        String hardware = String.format(Locale.getDefault(), "%s • %s • %d GB RAM • Vulkan %s",
            chipset, abi, memoryInfo.totalMem / (1024L * 1024L * 1024L), vulkan ? "available" : "not reported");
        ((TextView) findViewById(R.id.deviceDetails)).setText(hardware);
        findViewById(R.id.deviceDetails).setOnClickListener(v ->
            new AlertDialog.Builder(this)
                .setTitle(chipset)
                .setMessage(mediatek
                    ? "This MediaTek device may run compatible games if the installed Wine/Box64 runtime and graphics driver support it. This launcher cannot add GPU drivers or guarantee game compatibility. Start with the Compatibility hint and adjust renderer settings in the runtime."
                    : "Game compatibility depends on the installed Wine/Box64 runtime, graphics driver, and game. This launcher cannot add GPU drivers or guarantee compatibility. Adjust renderer settings in the runtime.")
                .setPositiveButton("OK", null)
                .show());
    }

    private void launchContainer(Container container) {
        for (String packageName : RUNTIMES) {
            Intent launchIntent = getPackageManager().getLaunchIntentForPackage(packageName);
            if (launchIntent == null) {
                continue;
            }
            try {
                startActivity(launchIntent);
                Toast.makeText(this, "Runtime opened; select \"" + container.name + "\" there.",
                    Toast.LENGTH_LONG).show();
                return;
            } catch (ActivityNotFoundException | SecurityException exception) {
                Log.e(TAG, "Could not start runtime " + packageName, exception);
            }
        }
        Toast.makeText(this,
            "Winlator runtime not found or could not start. Install a compatible runtime and configure this container there.",
            Toast.LENGTH_LONG).show();
    }

    private void loadContainers() {
        String json = prefs.getString(CONTAINERS, "[]");
        try {
            JSONArray array = new JSONArray(json);
            List<Container> loaded = new ArrayList<>();
            for (int i = 0; i < array.length(); i++) {
                JSONObject item = array.getJSONObject(i);
                String name = item.optString("name", "Container " + (i + 1)).trim();
                if (name.isEmpty()) {
                    name = "Container " + (i + 1);
                }
                loaded.add(new Container(
                    item.optString("id", String.valueOf(i)),
                    name,
                    normalizeProfile(item.optString("profile", "Balanced")),
                    Math.max(512, Math.min(65536, item.optInt("memoryMb", 4096)))
                ));
            }
            containers.clear();
            containers.addAll(loaded);
        } catch (JSONException | ClassCastException exception) {
            Log.e(TAG, "Saved container data is invalid; original data was preserved", exception);
            prefs.edit().putString(CONTAINERS_BACKUP, json).apply();
            Toast.makeText(this, "Container data was unreadable; a backup was kept.", Toast.LENGTH_LONG).show();
        }
        refreshView();
    }

    private void saveContainers() {
        JSONArray array = new JSONArray();
        try {
            for (Container container : containers) {
                JSONObject item = new JSONObject();
                item.put("id", container.id);
                item.put("name", container.name);
                item.put("profile", container.profile);
                item.put("memoryMb", container.memoryMb);
                array.put(item);
            }
        } catch (JSONException exception) {
            Log.e(TAG, "Could not serialize container data", exception);
            Toast.makeText(this, "Could not save container changes.", Toast.LENGTH_LONG).show();
            return;
        }
        prefs.edit().putString(CONTAINERS, array.toString()).apply();
        refreshView();
    }

    private String normalizeProfile(String profile) {
        if ("Battery Saver".equals(profile)) {
            return "Compatibility";
        }
        for (String validProfile : PROFILES) {
            if (validProfile.equals(profile)) {
                return profile;
            }
        }
        return "Balanced";
    }

    private void refreshView() {
        adapter.notifyDataSetChanged();
        containerCount.setText(String.valueOf(containers.size()));
        emptyView.setVisibility(containers.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
