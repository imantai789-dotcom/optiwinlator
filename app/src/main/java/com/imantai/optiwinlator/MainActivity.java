package com.imantai.optiwinlator;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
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
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private static final String PREFS = "optiwinlator";
    private static final String CONTAINERS = "containers";
    private static final String PROFILE = "profile";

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

        loadContainers();
        applyProfile(prefs.getString(PROFILE, "Balanced"));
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
        String[] profiles = {"Battery Saver", "Balanced", "Performance"};
        new AlertDialog.Builder(this)
            .setTitle("Performance profile")
            .setItems(profiles, (dialog, which) -> applyProfile(profiles[which]))
            .show();
    }

    private void applyProfile(String profile) {
        prefs.edit().putString(PROFILE, profile).apply();
        TextView profileButton = findViewById(R.id.profileButton);
        profileButton.setText(profile);
        switch (profile) {
            case "Battery Saver":
                systemSummary.setText("Low power profile ready");
                break;
            case "Performance":
                systemSummary.setText("Maximum runtime profile ready");
                break;
            default:
                systemSummary.setText("Optimized profile ready");
        }
    }

    private void launchContainer(Container container) {
        Intent launchIntent = getPackageManager().getLaunchIntentForPackage("com.winlator");
        if (launchIntent == null) {
            launchIntent = getPackageManager().getLaunchIntentForPackage("com.winlator.cmod");
        }
        if (launchIntent != null) {
            launchIntent.putExtra("container", container.name);
            launchIntent.putExtra("profile", container.profile);
            launchIntent.putExtra("memory_mb", container.memoryMb);
            startActivity(launchIntent);
        } else {
            Toast.makeText(this,
                "Install Winlator, then configure this container in its runtime",
                Toast.LENGTH_LONG).show();
        }
    }

    private void loadContainers() {
        containers.clear();
        String json = prefs.getString(CONTAINERS, "[]");
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject item = array.getJSONObject(i);
                containers.add(new Container(
                    item.optString("id"),
                    item.optString("name", "Container"),
                    item.optString("profile", "Balanced"),
                    item.optInt("memoryMb", 4096)
                ));
            }
        } catch (Exception ignored) {
            containers.clear();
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
        } catch (Exception ignored) {
            return;
        }
        prefs.edit().putString(CONTAINERS, array.toString()).apply();
        refreshView();
    }

    private void refreshView() {
        adapter.notifyDataSetChanged();
        containerCount.setText(String.valueOf(containers.size()));
        emptyView.setVisibility(containers.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
