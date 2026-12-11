package game.bible.user.state.review

import com.fasterxml.jackson.annotation.JsonBackReference
import game.bible.common.model.BaseEntity
import game.bible.user.User
import jakarta.persistence.CascadeType.ALL
import jakarta.persistence.CollectionTable
import jakarta.persistence.Column
import jakarta.persistence.ElementCollection
import jakarta.persistence.Entity
import jakarta.persistence.FetchType.EAGER
import jakarta.persistence.FetchType.LAZY
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.OneToOne
import jakarta.persistence.OrderColumn
import jakarta.persistence.Table

/**
 * Review Model
 * @since 17th July 2025
 */
@Entity
@Table(name = "review")
class Review(
    val passageKey: String = "",
    val date: String = "",
    val stars: Int = 0,

    /** The player's summary of the chapter */
    @Column(columnDefinition="TEXT")
    val summary: String = "",

    @ElementCollection(targetClass = String::class, fetch = EAGER)
    @CollectionTable(name = "answer", joinColumns = [JoinColumn(name = "review_id")])
    val answers: List<String> = mutableListOf(),

    /** Legacy: how a summary was scored before key points */
    @OneToOne(cascade = [ALL], orphanRemoval = true, fetch = LAZY)
    @JoinColumn(name = "grade_id", referencedColumnName = "id")
    val gradingResult: GradingResult = GradingResult(0, ""),

    @ManyToOne
    @JoinColumn(name = "user_id", referencedColumnName = "id")
    @JsonBackReference("app_user_review")
    var user: User? = null,

    /** The chapter's events, in the order the player put them */
    @ElementCollection(targetClass = String::class, fetch = EAGER)
    @CollectionTable(name = "review_ordering", joinColumns = [JoinColumn(name = "review_id")])
    @OrderColumn(name = "position")
    @Column(name = "event", columnDefinition = "TEXT")
    val ordering: List<String> = mutableListOf(),

    /** Which of the study's key points the summary covered, as positions from 0 */
    // No targetClass: Int::class is Kotlin's primitive int, which Hibernate can't map; it reads Integer from the list
    @ElementCollection(fetch = EAGER)
    @CollectionTable(name = "review_point", joinColumns = [JoinColumn(name = "review_id")])
    @OrderColumn(name = "position")
    @Column(name = "point")
    val pointsCovered: List<Int> = mutableListOf(),

    /** Which of the player's attempts at this chapter's study this is, from 1 */
    @Column(columnDefinition = "INTEGER NOT NULL DEFAULT 1")
    val attempt: Int = 1,

    /** Which of the chapter's studies (from 1) the attempt was at, or 0 for its original from before 1.2.4 */
    @Column(columnDefinition = "INTEGER NOT NULL DEFAULT 1")
    val version: Int = 1

) : BaseEntity()