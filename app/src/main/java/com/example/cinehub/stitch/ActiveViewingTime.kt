package com.example.cinehub.stitch

/** Tracks elapsed playback time without consulting the media position. */
internal class ActiveViewingTime {
    private var runningSince: Long? = null
    private var pendingMillis = 0L

    fun update(playing: Boolean, now: Long) {
        val start = runningSince
        if (playing && start == null) runningSince = now
        if (!playing && start != null) {
            pendingMillis += (now - start).coerceAtLeast(0)
            runningSince = null
        }
    }

    fun checkpoint(now: Long): Long {
        val start = runningSince
        val elapsed = if (start == null) 0L else (now - start).coerceAtLeast(0)
        if (start != null) runningSince = now
        return (pendingMillis + elapsed).also { pendingMillis = 0 }
    }
}
