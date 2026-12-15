package com.dado.prezzicarburante.data.map

import java.io.IOException
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Request
import okhttp3.Response

/** MapLibre 13.8 uses asynchronous calls. A retired factory cannot start more work. */
internal class MapRenderCalls(
    private val resources: Call.Factory,
    private val onVectorTile: () -> Unit,
) : Call.Factory, AutoCloseable {
    private val pending = mutableSetOf<Call>()
    private var closed = false

    override fun newCall(request: Request): Call {
        val delegate = synchronized(pending) {
            if (closed) throw IOException("Map closed")
            resources.newCall(request)
        }
        return object : Call by delegate {
            override fun clone(): Call = newCall(request)
            override fun execute(): Response = throw IOException("Expected an asynchronous map call")

            override fun enqueue(responseCallback: Callback) {
                val tracked = object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        synchronized(pending) { pending.remove(delegate) }
                        responseCallback.onFailure(call, e)
                    }

                    override fun onResponse(call: Call, response: Response) {
                        val retired = synchronized(pending) {
                            pending.remove(delegate)
                            closed
                        }
                        if (retired) {
                            response.close()
                            responseCallback.onFailure(call, IOException("Map closed"))
                        } else {
                            if (response.header("Content-Type") == MapResourceKind.VectorTile.mediaType) {
                                onVectorTile()
                            }
                            responseCallback.onResponse(call, response)
                        }
                    }
                }
                synchronized(pending) {
                    if (closed) throw IOException("Map closed")
                    check(pending.add(delegate))
                    try {
                        delegate.enqueue(tracked)
                    } catch (failure: Exception) {
                        pending.remove(delegate)
                        throw failure
                    }
                }
            }
        }
    }

    override fun close() {
        val calls = synchronized(pending) {
            closed = true
            pending.toList().also { pending.clear() }
        }
        calls.forEach { it.cancel() }
    }
}
