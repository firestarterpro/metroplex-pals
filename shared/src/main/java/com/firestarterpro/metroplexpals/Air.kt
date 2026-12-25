package com.firestarterpro.metroplexpals

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.android.gms.tasks.Task
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.MessageClient
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable

/** Carries messages between your own watch and phone, through Android's watch link. Neither app can use the internet. The rules for what the messages mean are in the core's Link.kt. */
class Air(c: Context) {
    private val data = Wearable.getDataClient(c.applicationContext); private val msg = Wearable.getMessageClient(c.applicationContext); private val nodes = Wearable.getNodeClient(c.applicationContext)
    /** The other device, while it is in reach. */
    @Volatile var peer: String? = null; private set
    /** True when it can be reached without going through another device. */
    @Volatile var near = false; private set
    private var ear: Pair<DataClient.OnDataChangedListener, MessageClient.OnMessageReceivedListener>? = null

    fun find(done: (Boolean) -> Unit = {}) { nodes.connectedNodes.addOnSuccessListener { l -> val n = l.firstOrNull { it.isNearby } ?: l.firstOrNull(); peer = n?.id; near = n?.isNearby == true; done(n != null) }.addOnFailureListener { Log.w("Pals", "No watch link: ${it.message}"); peer = null; done(false) } }
    /** Leaves something for the other device. It arrives now, or whenever the two next meet, and only the newest is kept. */
    fun publish(path: String, text: String): Task<*> = data.putDataItem(PutDataRequest.create(path).apply { setData(text.toByteArray()) }.setUrgent()).addOnFailureListener { Log.w("Pals", "Not published: ${it.message}") }
    /** The newest thing the other device left at `path`, even if it is out of reach now. `end` comes last, whether there was anything or not. */
    fun read(path: String, end: () -> Unit = {}, done: (String) -> Unit) { data.getDataItems(Uri.parse("wear://*$path")).addOnSuccessListener { b -> try { for (i in b) i.data?.let { done(String(it)) } } finally { b.release() } }.addOnFailureListener { Log.w("Pals", "Nothing read: ${it.message}") }.addOnCompleteListener { end() } }
    /** Sends something that only matters now. It may get lost. */
    fun send(path: String, text: String, to: String? = peer) { msg.sendMessage(to ?: return, path, text.toByteArray()).addOnFailureListener { if (to == peer) peer = null } }
    /** Hears both kinds on the main thread while the app is open. */
    fun listen(on: (path: String, text: String) -> Unit) {
        deaf(); val d = DataClient.OnDataChangedListener { b -> for (e in b) if (e.type == DataEvent.TYPE_CHANGED) e.dataItem.data?.let { on(e.dataItem.uri.path ?: "", String(it)) } }
        val m = MessageClient.OnMessageReceivedListener { e -> if (peer == null) peer = e.sourceNodeId; on(e.path, String(e.data)) }; data.addListener(d); msg.addListener(m); ear = d to m
    }
    fun deaf() { ear?.let { data.removeListener(it.first); msg.removeListener(it.second) }; ear = null }
}
