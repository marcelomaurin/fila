package br.com.maurinsoft.tablettouch;

import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Impressao em impressora termica Bluetooth pareada (perfil serial SPP). */
public final class BluetoothPrinter {
    private static final UUID SPP_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");

    /** Impressora pareada: nome para exibir e endereco MAC. */
    public static final class Device {
        public final String name;
        public final String address;

        Device(String name, String address) {
            this.name = name;
            this.address = address;
        }

        @Override
        public String toString() {
            return name + " (" + address + ")";
        }
    }

    private BluetoothPrinter() {
    }

    /** Permissao de conexao Bluetooth (exigida a partir do Android 12). */
    public static boolean hasPermission(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true;
        return context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)
                == PackageManager.PERMISSION_GRANTED;
    }

    @SuppressLint("MissingPermission")
    public static List<Device> pairedDevices(Context context) {
        List<Device> list = new ArrayList<>();
        BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
        if (adapter == null || !hasPermission(context)) return list;
        Set<BluetoothDevice> bonded = adapter.getBondedDevices();
        if (bonded == null) return list;
        for (BluetoothDevice d : bonded) {
            String name = d.getName();
            list.add(new Device(name == null ? "?" : name, d.getAddress()));
        }
        return list;
    }

    /** Envia os bytes para a impressora. Chamar fora da thread de interface. */
    @SuppressLint("MissingPermission")
    public static void print(Context context, String address, byte[] data) throws IOException {
        BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
        if (adapter == null) throw new IOException("Bluetooth indisponivel");
        if (!adapter.isEnabled()) throw new IOException("Bluetooth desligado");
        if (!hasPermission(context)) throw new IOException("Sem permissao Bluetooth");
        if (address == null || address.isEmpty()) throw new IOException("Impressora nao selecionada");

        BluetoothDevice device = adapter.getRemoteDevice(address);
        adapter.cancelDiscovery();
        BluetoothSocket socket = device.createRfcommSocketToServiceRecord(SPP_UUID);
        try {
            socket.connect();
            OutputStream out = socket.getOutputStream();
            out.write(data);
            out.flush();
            // Algumas impressoras perdem o fim dos dados se o socket fecha imediatamente.
            try {
                Thread.sleep(400);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        } finally {
            try {
                socket.close();
            } catch (IOException ignored) {
                // nada a fazer
            }
        }
    }
}
