package com.mypomodoro.reminder

internal class UsageXpPenalty {
    private var startedAt: Long? = null
    private var accountedXp = 0

    fun due(now: Long): Int {
        val start = startedAt ?: now.also { startedAt = it }
        val milestone = ((now - start) / INTERVAL_MS).coerceIn(0, TOTALS.lastIndex.toLong()).toInt()
        return TOTALS[milestone] - accountedXp
    }

    fun account(amount: Int) {
        accountedXp += amount
    }

    fun reset() {
        startedAt = null
        accountedXp = 0
    }

    private companion object {
        const val INTERVAL_MS = 30 * 60_000L
        val TOTALS = listOf(0, 2, 6, 12, 20)
    }
}
