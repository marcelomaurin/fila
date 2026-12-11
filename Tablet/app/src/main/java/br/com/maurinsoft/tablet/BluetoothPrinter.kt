package br.com.maurinsoft.tablet

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.io.IOException
import java.util.UUID

/** Impressao em impressora termica Bluetooth pareada (perfil serial SPP). */
object BluetoothPrinter {
    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    data class Device(val name: String, val address: String) {
        override fun toString() = "$name ($address)"
    }

    /** Permissao de conexao Bluetooth (exigida a partir do Android 12). */
    fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED

    @Suppress("DEPRECATION")
    private fun adapter(): BluetoothAdapter? = BluetoothAdapter.getDefaultAdapter()

    @SuppressLint("MissingPermission")
    fun pairedDevices(context: Context): List<Device> {
        val adapter = adapter() ?: return emptyList()
        if (!hasPermission(context)) return emptyList()
        return adapter.bondedDevices.orEmpty().map { Device(it.name ?: "?", it.address) }
    }

    /** Envia os bytes para a impressora. Chamar fora da thread de interface. */
    @SuppressLint("MissingPermission")
    @Throws(IOException::class)
    fun print(context: Context, address: String, data: ByteArray) {
        val adapter = adapter() ?: throw IOException("Bluetooth indisponivel")
        if (!adapter.isEnabled) throw IOException("Bluetooth desligado")
        if (!hasPermission(context)) throw IOException("Sem permissao Bluetooth")
        if (address.isEmpty()) throw IOException("Impressora nao selecionada")

        val device = adapter.getRemoteDevice(address)
        adapter.cancelDiscovery()
        device.createRfcommSocketToServiceRecord(SPP_UUID).use { socket ->
            socket.connect()
            socket.outputStream.apply {
                write(data)
                flush()
            }
            // Algumas impressoras perdem o fim dos dados se o socket fecha imediatamente.
            Thread.sleep(400)
        }
    }
}
