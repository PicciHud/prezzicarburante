package com.dado.prezzicarburante.data.nearby

import android.os.SystemClock
import android.util.Log

internal fun locationDiagnostics(): ((String) -> Unit)? {
    val start = SystemClock.elapsedRealtime()
    return { event ->
        Log.d("PcLocation", "+${SystemClock.elapsedRealtime() - start}ms $event")
    }
}
