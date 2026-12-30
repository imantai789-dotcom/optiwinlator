package com.imantai.optiwinlator;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ContainerAdapter extends RecyclerView.Adapter<ContainerAdapter.ViewHolder> {
    interface LaunchListener {
        void onLaunch(Container container);
    }

    private final List<Container> containers;
    private final LaunchListener listener;

    ContainerAdapter(List<Container> containers, LaunchListener listener) {
        this.containers = containers;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_container, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Container container = containers.get(position);
        holder.name.setText(container.name);
        holder.details.setText(container.profile + "  •  " + container.memoryMb / 1024 + " GB");
        holder.launch.setOnClickListener(v -> listener.onLaunch(container));
    }

    @Override
    public int getItemCount() {
        return containers.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView details;
        final View launch;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.name);
            details = itemView.findViewById(R.id.details);
            launch = itemView.findViewById(R.id.launchButton);
        }
    }
}
