package mx.eamr.cifra

import android.content.Context
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.*
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * Transporte offline de CIFRA v2.0 sobre Nearby Connections (BLE + Bluetooth Classic;
 * puede subir a Wi-Fi Direct local si existe, sin necesitar internet).
 * El endpointName anunciado es la llave pública (64 hex). Todo paquete que sube a JS
 * llega ya cifrado (E2EE) y firmado: JS lo verifica; este módulo es un tubo, no una autoridad.
 */
class BluetoothTransport(ctx: Context, private val emit: (String) -> Unit) {
    private val client = Nearby.getConnectionsClient(ctx)
    private val service = "mx.eamr.cifra.v2"
    private val hexRe = Regex("^[0-9a-f]{64}$")
    @Volatile private var myPub = ""
    @Volatile private var known: Set<String> = emptySet()
    private val connected = ConcurrentHashMap<String, String>()   // pub -> endpointId
    private val epPub = ConcurrentHashMap<String, String>()       // endpointId -> pub
    private val seen = ConcurrentHashMap<String, String>()        // endpointId -> pub
    private val pending = ConcurrentHashMap.newKeySet<String>()   // endpointIds con solicitud en curso

    private fun call(fn: String, pub: String, extra: String = "") =
        emit("window.CifraBT&&CifraBT.$fn(${JSONObject.quote(pub)}$extra)")

    private val payloadCb = object : PayloadCallback() {
        override fun onPayloadReceived(id: String, p: Payload) {
            val bytes = p.asBytes() ?: return
            if (bytes.size > 16384) return
            emit("window.CifraBT&&CifraBT.onFrame(${JSONObject.quote(String(bytes, Charsets.UTF_8))})")
        }
        override fun onPayloadTransferUpdate(id: String, u: PayloadTransferUpdate) {}
    }

    private val lifecycle = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(id: String, info: ConnectionInfo) {
            val pub = info.endpointName
            if (!hexRe.matches(pub) || pub !in known) { client.rejectConnection(id); pending.remove(id); return }
            epPub[id] = pub
            client.acceptConnection(id, payloadCb)
        }
        override fun onConnectionResult(id: String, r: ConnectionResolution) {
            pending.remove(id)
            val pub = epPub[id] ?: return
            if (r.status.isSuccess) { connected[pub] = id; call("onPeer", pub, ",true") } else epPub.remove(id)
        }
        override fun onDisconnected(id: String) {
            val pub = epPub.remove(id) ?: return
            connected.remove(pub); call("onPeer", pub, ",false")
        }
    }

    private val discovery = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(id: String, info: DiscoveredEndpointInfo) {
            val pub = info.endpointName
            if (!hexRe.matches(pub) || pub == myPub) return
            seen[id] = pub; call("onSeen", pub); maybeConnect(id, pub)
        }
        override fun onEndpointLost(id: String) { seen.remove(id)?.let { call("onLost", it) } }
    }

    // Desempate: solo inicia la conexión quien tiene la llave pública menor (evita colisiones).
    private fun maybeConnect(id: String, pub: String) {
        if (pub !in known || myPub >= pub || connected.containsKey(pub) || !pending.add(id)) return
        client.requestConnection(myPub, id, lifecycle).addOnFailureListener { pending.remove(id) }
    }

    fun setContacts(pubs: Set<String>) { known = pubs.filter { hexRe.matches(it) }.toSet(); seen.forEach { (id, p) -> maybeConnect(id, p) } }

    fun start(pub: String) {
        if (!hexRe.matches(pub)) return
        stop(); myPub = pub
        client.startAdvertising(pub, service, lifecycle, AdvertisingOptions.Builder().setStrategy(Strategy.P2P_CLUSTER).build())
        client.startDiscovery(service, discovery, DiscoveryOptions.Builder().setStrategy(Strategy.P2P_CLUSTER).build())
    }

    fun sendTo(pub: String, json: String): Boolean {
        val id = connected[pub] ?: return false
        if (json.length > 16384) return false
        client.sendPayload(id, Payload.fromBytes(json.toByteArray(Charsets.UTF_8)))
        return true
    }

    fun stop() {
        client.stopAdvertising(); client.stopDiscovery(); client.stopAllEndpoints()
        connected.clear(); epPub.clear(); seen.clear(); pending.clear()
    }
}
