package com.med.sleepmanager.rules

/** What came back after asking Android to allow notifications. */
data class NotificationAnswer(
    val allowed: Boolean,
    /** `shouldShowRequestPermissionRationale`, before and after the request. */
    val refusedOnceBefore: Boolean,
    val refusedOnceAfter: Boolean,
    val answeredInMs: Long
)

object NotificationRequestRules {
    /** Faster than anyone can read and answer the question. */
    private const val NO_QUESTION_MS = 1_000L

    /**
     * After two refusals Android answers by itself, without showing anything.
     * Only its settings can then allow notifications. Someone who has just
     * refused or closed the question is left alone.
     */
    fun needsSettings(answer: NotificationAnswer): Boolean =
        !answer.allowed &&
            !answer.refusedOnceBefore &&
            !answer.refusedOnceAfter &&
            answer.answeredInMs < NO_QUESTION_MS
}
