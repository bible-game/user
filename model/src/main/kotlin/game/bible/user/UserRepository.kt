package game.bible.user

import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.sql.Timestamp
import java.util.Optional

/**
 * User Data Access
 * @since 5th June 2024
 */
@Repository
interface UserRepository : JpaRepository<User, Long> {

    fun findByEmail(email: String): Optional<User>

    @Modifying
    @Query("UPDATE User u SET u.password = :password, u.passwordChangedAt = :changedAt WHERE u.id = :id")
    fun updatePassword(id: Long, password: String, changedAt: Timestamp)

    @Query("SELECT u.passwordChangedAt FROM User u WHERE u.id = :id")
    fun findPasswordChangedAt(id: Long): Timestamp?

    // Study stars add up across a chapter's studies, each counted once: a review r counts unless another attempt b at the same study (chapter and version) beats it, or ties it and came first
    @Query("SELECT u.id, u.firstname, u.lastname, (SELECT COALESCE(sum(g.stars), 0) FROM Game g WHERE g.user.id = u.id), (SELECT COALESCE(SUM(r.stars), 0) FROM Review r WHERE r.user.id = u.id AND NOT EXISTS (SELECT 1 FROM Review b WHERE b.user.id = r.user.id AND b.passageKey = r.passageKey AND b.version = r.version AND (b.stars > r.stars OR (b.stars = r.stars AND b.id < r.id)))) FROM User u ORDER BY ((SELECT COALESCE(sum(g.stars), 0) FROM Game g WHERE g.user.id = u.id) + (SELECT COALESCE(SUM(r.stars), 0) FROM Review r WHERE r.user.id = u.id AND NOT EXISTS (SELECT 1 FROM Review b WHERE b.user.id = r.user.id AND b.passageKey = r.passageKey AND b.version = r.version AND (b.stars > r.stars OR (b.stars = r.stars AND b.id < r.id))))) DESC")
    fun getLeaders(pageable: Pageable): List<List<Any>>

    @Query("SELECT u.id, (SELECT COALESCE(sum(g.stars), 0) FROM Game g WHERE g.user.id = u.id), (SELECT COALESCE(SUM(r.stars), 0) FROM Review r WHERE r.user.id = u.id AND NOT EXISTS (SELECT 1 FROM Review b WHERE b.user.id = r.user.id AND b.passageKey = r.passageKey AND b.version = r.version AND (b.stars > r.stars OR (b.stars = r.stars AND b.id < r.id)))) FROM User u")
    fun getAllPlayers(): List<List<Any>>

}