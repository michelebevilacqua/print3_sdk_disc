package com.example.print3_sdk_disc;


import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dantsu.escposprinter.EscPosPrinter;
import com.dantsu.escposprinter.EscPosPrinterCommands;
import com.dantsu.escposprinter.connection.tcp.TcpConnection;
import com.dantsu.escposprinter.exceptions.EscPosBarcodeException;
import com.dantsu.escposprinter.exceptions.EscPosConnectionException;
import com.dantsu.escposprinter.exceptions.EscPosEncodingException;
import com.dantsu.escposprinter.exceptions.EscPosParserException;
import com.dantsu.escposprinter.textparser.PrinterTextParserImg;
import com.example.print3_disc.DiscoveredServer;
import com.example.print3_disc.NetworkDiscovery;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity implements ServerAdapter.OnServerClickListener {

    private RecyclerView recyclerView;
    private ServerAdapter adapter;
    private FloatingActionButton fabScan;
    private List<DiscoveredServer> discoveredServersList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        fabScan = findViewById(R.id.discoverButton);
        recyclerView = findViewById(R.id.recycler_view);

        // Configura la RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ServerAdapter(discoveredServersList, this);
        recyclerView.setAdapter(adapter);

        // Click sul FAB di Scan
        fabScan.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Effetto visivo: disabilitiamo il FAB e cambiamo opacità per mostrare il caricamento
                fabScan.setEnabled(false);
                fabScan.setAlpha(0.5f);

                Toast.makeText(MainActivity.this, "Ricerca stampanti avviata...", Toast.LENGTH_SHORT).show();

                // Avvia il discovery
                NetworkDiscovery.searchServers(MainActivity.this, new NetworkDiscovery.DiscoveryCallback() {
                    @Override
                    public void onDiscoveryComplete(final List<DiscoveredServer> servers) {
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                discoveredServersList = servers;
                                adapter.updateData(discoveredServersList);

                                // Ripristina il FAB
                                fabScan.setEnabled(true);
                                fabScan.setAlpha(1.0f);

                                if(servers.isEmpty()) {
                                    Toast.makeText(MainActivity.this, "Nessuna stampante trovata.", Toast.LENGTH_SHORT).show();
                                } else {
                                    Toast.makeText(MainActivity.this, "Ricerca completata!", Toast.LENGTH_SHORT).show();
                                }
                            }
                        });
                    }

                    @Override
                    public void onError(final Exception e) {
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                // Ripristina il FAB in caso di errore
                                fabScan.setEnabled(true);
                                fabScan.setAlpha(1.0f);
                                Toast.makeText(MainActivity.this, "Errore: " + e.getMessage(), Toast.LENGTH_LONG).show();
                            }
                        });
                    }
                });
            }
        });
    }

    // Azione al click sull'elemento della lista
    @Override
    public void onServerClick(DiscoveredServer server) {
        String primaryIp = "Nessun IP";
        if (!server.getInterfaces().isEmpty()) {
            primaryIp = server.getInterfaces().get(0).getIp();
        }

        String info = "Selezionato: " + server.getName() + "\nIP: " + primaryIp;
        Toast.makeText(this, info, Toast.LENGTH_LONG).show();
        doTestPrint(primaryIp);

    }


    /*
     Avvia una stampadi test all' indirizzo selezionato
     */
    void doTestPrint(String ipAddress)
    {new Thread(new Runnable() {
        public void run() {
            // 1. Create your TCP connection
            TcpConnection connection = new TcpConnection(ipAddress, 9100, 3000);

// 2. Initialize the formatted text printer normally
            EscPosPrinter printer = null;
            try {
                printer = new EscPosPrinter(connection, 203, 80f, 48);


// 3. Print your entire text layout using standard formatting tags (This runs fast and natively!)
            printer.printFormattedText(
                    "[C]<b><font size='big'>ORDER N.045</font></b>\n" +
                            "[C]==========================================\n" +
                            "[L]<b>BEAUTIFUL SHIRT</b>[R]9.99e\n" +
                            "[L]  + Size : S\n" +
                            "[L]<b>AWESOME HAT</b>[R]24.99e\n" +
                            "[L]  + Size : 57/58\n" +
                            "[C]------------------------------------------\n" +
                            "[R]TOTAL PRICE :[R]34.98e\n" +
                            "[R]TAX :[R]4.23e\n" +
                            "[C]==========================================\n" +
                            "[L]\n" +
                            "[L]<font size='tall'>Customer :</font>\n" +
                            "[L]Raymond DUPONT\n" +
                            "[L]5 rue des girafes\n" +
                            "[L]31547 PERPETES\n" +
                            "[L]Tel : +33801201456\n" +
                            "[L]\n"
            );

// 4. Send the hardware QR code directly over the raw stream connection (Instant hardware execution)
            try {
                // Open stream communication channel safely
                if (!connection.isConnected()) {
                    connection.connect();
                }

                String qrData = "https://dantsu.com/";
                int storeLength = qrData.length() + 3;
                byte pL = (byte) (storeLength & 0xFF);
                byte pH = (byte) ((storeLength >> 8) & 0xFF);

                // Write raw ESC/POS alignment & hardware bytes right into the pipe stream
                connection.write(new byte[]{ 0x1B, 0x61, 0x01 }); // Center align the hardware cursor
                connection.write(new byte[]{ 0x1D, 0x28, 0x6B, 0x04, 0x00, 0x31, 0x41, 0x32, 0x00 });
                connection.write(new byte[]{ 0x1D, 0x28, 0x6B, 0x03, 0x00, 0x31, 0x43, 0x06 }); // Size 6
                connection.write(new byte[]{ 0x1D, 0x28, 0x6B, 0x03, 0x00, 0x31, 0x45, 0x30 }); // Error correction L

                // Package payload data
                byte[] prefix = new byte[] { 0x1D, 0x28, 0x6B, pL, pH, 0x31, 0x50, 0x30 };
                byte[] content = qrData.getBytes("UTF-8");
                byte[] merged = new byte[prefix.length + content.length];
                System.arraycopy(prefix, 0, merged, 0, prefix.length);
                System.arraycopy(content, 0, merged, prefix.length, content.length);

                connection.write(merged);
                connection.write(new byte[]{ 0x1D, 0x28, 0x6B, 0x03, 0x00, 0x31, 0x51, 0x30 }); // Fire native print
                connection.write(new byte[]{ 0x1B, 0x61, 0x00 }); // Reset cursor to left-aligned

                // 1. Center align the hardware cursor for the barcode
                connection.write(new byte[]{ 0x1B, 0x61, 0x01 });

                // 2. Barcode configurations

                connection.write(new byte[]{ 0x0A, 0x0A });
                byte barcodeHeight = 70; // Height in dots (Adjust up or down depending on your preference)
                byte barcodeWidth  = 3;  // Bar width scale factor (2 = thin, 3 = medium, 4 = wide)
                byte textPosition  = 2;  // 0 = hidden, 1 = top, 2 = bottom, 3 = top & bottom

                connection.write(new byte[]{ 0x1D, 0x68, barcodeHeight });
                connection.write(new byte[]{ 0x1D, 0x77, barcodeWidth });
                connection.write(new byte[]{ 0x1D, 0x48, textPosition });

                // 3. Define barcode type and the exact string payload data
                byte barcodeType = 2; // Type 2 is standard EAN13
                String barcodeData = "831254784551"; // EAN13 barcodes require exactly 12 or 13 digits

                // Assemble the printing payload command
                byte[] barcodeBytes = barcodeData.getBytes("US-ASCII");
                prefix = new byte[]{ 0x1D, 0x6B, barcodeType };
                byte[] suffix = new byte[]{ 0x00 }; // Null terminator tells the printer to stop reading characters

                // Merge: prefix + data + suffix
                byte[] finalBarcodeCommand = new byte[prefix.length + barcodeBytes.length + suffix.length];
                System.arraycopy(prefix, 0, finalBarcodeCommand, 0, prefix.length);
                System.arraycopy(barcodeBytes, 0, finalBarcodeCommand, prefix.length, barcodeBytes.length);
                System.arraycopy(suffix, 0, finalBarcodeCommand, prefix.length + barcodeBytes.length, suffix.length);

                // 4. Send the command stream over the socket line
                connection.write(finalBarcodeCommand);

                // Add a couple of native newlines after the barcode to prevent spacing overlap
                connection.write(new byte[]{ 0x0A, 0x0A });

                // 5. Reset cursor alignment back to left-aligned for safety
                connection.write(new byte[]{ 0x1B, 0x61, 0x00 });

            } catch (Exception e) {
                e.printStackTrace();
            }

// 5. Back to the library to append footer lines and execute the clean mechanical blade cut
            printer.printFormattedTextAndCut(
                    "[L]\n" +
                            "[C]Thank you for your business!\n",
                    30f
            );

            } catch (EscPosConnectionException e) {
                throw new RuntimeException(e);
            } catch (EscPosEncodingException e) {
                throw new RuntimeException(e);
            } catch (EscPosBarcodeException e) {
                throw new RuntimeException(e);
            } catch (EscPosParserException e) {
                throw new RuntimeException(e);
            }
        }
    }).start();}
}