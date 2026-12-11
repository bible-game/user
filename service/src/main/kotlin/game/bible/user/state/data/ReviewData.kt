package game.bible.user.state.data

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import game.bible.user.User
import game.bible.user.state.review.GradingResult
import game.bible.user.state.review.Review

/**
 * Review Request Data
 * @since 17th July 2025
 */
@JsonIgnoreProperties(ignoreUnknown = true)
class ReviewData (
    val passageKey: String,
    val date: String,
    val stars: Int,
    val answers: List<String>,
    /** The chapter's events, in the order the player put them */
    val ordering: List<String>? = null,
    /** The player's summary of the chapter */
    val summary: String? = null,
    /** Which of the study's key points the summary covered, as positions from 0 */
    val pointsCovered: List<Int>? = null,
    /** Legacy: sent only by studies taken before key points */
    val gradingResult: GradingResultData? = null,
    /** Which of the player's attempts at this chapter's study this is, from 1; absent before retakes */
    val attempt: Int? = null,
    /**
     * Which of the chapter's studies (from 1) the attempt was at; absent before 1.2.4, when every attempt was at the
     * chapter's original study, now retired as version 0
     */
    val version: Int? = null
) {
    /** The review to store against a user */
    fun toReview(user: User) = Review(
        passageKey, date, stars, summary ?: "", answers,
        GradingResult(gradingResult?.score ?: 0, gradingResult?.message ?: ""), user, ordering ?: emptyList(),
        pointsCovered ?: emptyList(), attempt ?: 1, studyVersion
    )

    /** The study this attempt was at: the chapter's original where none is given */
    val studyVersion get() = version ?: ORIGINAL

    companion object {
        /** The version of a chapter's original study, from before 1.2.4 */
        const val ORIGINAL = 0
    }
}