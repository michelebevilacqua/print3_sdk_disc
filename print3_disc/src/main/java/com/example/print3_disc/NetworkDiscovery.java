package com.example.print3_disc;




import android.content.Context;
import android.net.wifi.WifiManager;
import android.util.Log;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;

public class NetworkDiscovery {
    private static final String TAG = "NetworkDiscovery";
    private static final int PORT = 3000;
    private static final int TIMEOUT_MS = 3000;

    public interface DiscoveryCallback {
        void onDiscoveryComplete(List<DiscoveredServer> servers);
        void onError(Exception e);
    }

    public static void searchServers(final Context context, final DiscoveryCallback callback) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                List<DiscoveredServer> foundServers = new ArrayList<>();
                DatagramSocket socket = null;
                WifiManager.MulticastLock lock = null;

                try {
                    // 1. Acquire Multicast Lock to allow Android to receive UDP Broadcasts
                    WifiManager wifi = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
                    if (wifi != null) {
                        lock = wifi.createMulticastLock("discovery_lock");
                        lock.setReferenceCounted(false);
                        lock.acquire();
                    }

                    socket = new DatagramSocket();
                    socket.setSoTimeout(TIMEOUT_MS);

                    // 2. Broadcast the "DISC" message
                    String message = "DISC";
                    byte[] sendData = message.getBytes();
                    InetAddress broadcastAddress = InetAddress.getByName("255.255.255.255");

                    DatagramPacket sendPacket = new DatagramPacket(sendData, sendData.length, broadcastAddress, PORT);
                    socket.send(sendPacket);
                    Log.d(TAG, "Broadcast 'DISC' sent to port " + PORT);

                    // 3. Prepare the incoming packet buffer (2KB)
                    byte[] receiveBuffer = new byte[2048];
                    DatagramPacket receivePacket = new DatagramPacket(receiveBuffer, receiveBuffer.length);

                    while (true) {
                        try {
                            socket.receive(receivePacket);
                            String jsonResponse = new String(receivePacket.getData(), 0, receivePacket.getLength());

                            // Log the raw incoming JSON string from the Node.js server
                            Log.d(TAG, "Response received from " + receivePacket.getAddress().getHostAddress() + ": " + jsonResponse);

                            // 4. Parse the core JSON object
                            JSONObject jsonObject = new JSONObject(jsonResponse);
                            String serverName = jsonObject.getString("name");
                            String deviceId = jsonObject.getString("device_id");

                            // Check for existing devices using the unique device_id (Hardware MAC representation)
                            DiscoveredServer currentServer = null;
                            for (DiscoveredServer s : foundServers) {
                                if (s.getDeviceId().equalsIgnoreCase(deviceId)) {
                                    currentServer = s;
                                    break;
                                }
                            }

                            // If it's a freshly found device, instantiate and track it
                            if (currentServer == null) {
                                currentServer = new DiscoveredServer(serverName, deviceId);
                                foundServers.add(currentServer);
                            }

                            // 5. Parse the inner 'interfaces' array (eth0, wlan0, etc.)
                            JSONArray interfacesArray = jsonObject.getJSONArray("interfaces");
                            for (int i = 0; i < interfacesArray.length(); i++) {
                                JSONObject ifaceObj = interfacesArray.getJSONObject(i);
                                String ifaceName = ifaceObj.getString("name");
                                String ip = ifaceObj.getString("ip");
                                String mac = ifaceObj.getString("mac"); // Interface-specific MAC

                                // Prevent adding identical interface info if the device replies multiple times
                                boolean ifaceExists = false;
                                for (DiscoveredServer.NetworkInterface ni : currentServer.getInterfaces()) {
                                    if (ni.getName().equals(ifaceName) && ni.getIp().equals(ip)) {
                                        ifaceExists = true;
                                        break;
                                    }
                                }

                                if (!ifaceExists) {
                                    currentServer.addInterface(ifaceName, ip, mac);
                                }
                            }

                        } catch (IOException e) {
                            // SocketTimeoutException naturally drops here when 3 seconds pass with no data
                            Log.d(TAG, "Discovery window closed. No more incoming responses.");
                            break;
                        }
                    }

                    // Return the completely parsed and filtered device list
                    callback.onDiscoveryComplete(foundServers);

                } catch (Exception e) {
                    Log.e(TAG, "Fatal error during network discovery execution", e);
                    callback.onError(e);
                } finally {
                    // --- CLEANUP ---
                    if (socket != null && !socket.isClosed()) {
                        socket.close();
                    }
                    // Release the lock immediately to keep the system power-efficient
                    if (lock != null && lock.isHeld()) {
                        lock.release();
                    }
                }
            }
        }).start();
    }
}