package com.example.print3_sdk_disc;





import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.print3_disc.DiscoveredServer;

import java.util.List;

public class ServerAdapter extends RecyclerView.Adapter<ServerAdapter.ServerViewHolder> {

    private List<DiscoveredServer> serverList;
    private OnServerClickListener listener;

    public interface OnServerClickListener {
        void onServerClick(DiscoveredServer server);
    }

    public ServerAdapter(List<DiscoveredServer> serverList, OnServerClickListener listener) {
        this.serverList = serverList;
        this.listener = listener;
    }

    public void updateData(List<DiscoveredServer> newList) {
        this.serverList = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ServerViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_server, parent, false);
        return new ServerViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ServerViewHolder holder, int position) {
        DiscoveredServer server = serverList.get(position);
        holder.bind(server, listener);
    }

    @Override
    public int getItemCount() {
        return serverList.size();
    }

    static class ServerViewHolder extends RecyclerView.ViewHolder {
        TextView textName;
        TextView textIp; // Aggiunto qui
        TextView textId;

        public ServerViewHolder(@NonNull View itemView) {
            super(itemView);
            textName = itemView.findViewById(R.id.text_server_name);
            textIp = itemView.findViewById(R.id.text_server_ip); // Aggiunto qui
            textId = itemView.findViewById(R.id.text_device_id);
        }

        public void bind(final DiscoveredServer server, final OnServerClickListener listener) {
            textName.setText(server.getName());
            textId.setText("ID: " + server.getDeviceId());

            // Estraiamo in sicurezza il primo IP disponibile dell'interfaccia attiva (eth0 o wlan0)
            String ipAddress = "IP: Sconosciuto";
            if (server.getInterfaces() != null && !server.getInterfaces().isEmpty()) {
                ipAddress = "IP: " + server.getInterfaces().get(0).getIp();
            }
            textIp.setText(ipAddress);

            // Gestione del click sulla riga
            itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) {
                        listener.onServerClick(server);
                    }
                }
            });
        }
    }
}