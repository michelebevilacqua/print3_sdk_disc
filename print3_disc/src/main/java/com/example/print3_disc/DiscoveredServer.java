package com.example.print3_disc;



import java.util.ArrayList;
import java.util.List;

public class DiscoveredServer {
    private String name;
    private String deviceId; // Il MAC address principale/ID Hardware
    private List<NetworkInterface> interfaces;

    public DiscoveredServer(String name, String deviceId) {
        this.name = name;
        this.deviceId = deviceId;
        this.interfaces = new ArrayList<>();
    }

    public String getName() { return name; }
    public String getDeviceId() { return deviceId; }
    public List<NetworkInterface> getInterfaces() { return interfaces; }

    public void addInterface(String name, String ip, String mac) {
        this.interfaces.add(new NetworkInterface(name, ip, mac));
    }

    // Sotto-classe per mappare la singola scheda di rete
    public static class NetworkInterface {
        private String name; // es. "eth0" o "wlan0"
        private String ip;   // es. "192.168.1.50"
        private String mac;  // Il MAC specifico di questa interfaccia

        public NetworkInterface(String name, String ip, String mac) {
            this.name = name;
            this.ip = ip;
            this.mac = mac;
        }

        public String getName() { return name; }
        public String getIp() { return ip; }
        public String getMac() { return mac; }
    }
}