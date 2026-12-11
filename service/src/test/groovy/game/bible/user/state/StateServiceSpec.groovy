
package game.bible.user.state

import game.bible.user.UserRepository
import game.bible.user.state.data.GameData
import game.bible.user.state.data.GradingResultData
import game.bible.user.state.data.GuessData
import game.bible.user.User
import game.bible.user.state.data.ReadData
import game.bible.user.state.data.ReviewData
import game.bible.user.state.data.SyncData
import game.bible.user.state.game.Game
import game.bible.user.state.game.GameRepository
import game.bible.user.state.read.Read
import game.bible.user.state.read.ReadRepository
import game.bible.user.state.review.GradingResult
import game.bible.user.state.review.Review
import game.bible.user.state.review.ReviewRepository
import spock.lang.Specification
import spock.lang.Subject

/**
 * Unit tests for {@link StateService}
 * @since 27th June 2025
 */
class StateServiceSpec extends Specification implements StateTrait {

    def gameRepo = Mock(GameRepository)
    def readRepo = Mock(ReadRepository)
    def userRepo = Mock(UserRepository)
    def reviewRepository = Mock(ReviewRepository)

    @Subject
    def service = new StateService(gameRepo, readRepo, userRepo, reviewRepository)

    def "should retrieve game state"() {
        given:
        1 * gameRepo.findAllByUserId(userId) >> [game]

        when:
        def result = service.retrieveGameState(userId)

        then:
        result == [game]
        noExceptionThrown()
    }

    def "should throw exception when no game state"() {
        given:
        1 * gameRepo.findAllByUserId(userId) >> []

        when:
        service.retrieveGameState(userId)

        then:
        noExceptionThrown()
    }

    def "should retrieve read state"() {
        given:
        1 * readRepo.findAllByUserId(userId) >> [read]

        when:
        def result = service.retrieveReadState(userId)

        then:
        result == [read]
        noExceptionThrown()
    }

    def "should throw exception when no read state"() {
        given:
        1 * readRepo.findAllByUserId(userId) >> []

        when:
        service.retrieveReadState(userId)

        then:
        noExceptionThrown()
    }

    def "should create read"() {
        given:
        1 * userRepo.findById(userId) >> Optional.of(user)
        1 * readRepo.save(_ as Read) >> read
        1 * readRepo.findAllByUserId(userId) >> [read]

        when:
        def result = service.createRead(userId, readData)

        then:
        result == [read]
        noExceptionThrown()
    }

    def "should create guess for new game"() {
        given:
        1 * gameRepo.findByPassageIdAndUserId(passageId, userId) >> Optional.empty()
        1 * userRepo.findById(userId) >> Optional.of(user)
        1 * gameRepo.save(_) >> game

        when:
        def result = service.createGuess(userId, passageId, guessData)

        then:
        result == [guess]
        noExceptionThrown()
    }

    def "should create guess for existing game"() {
        given:
        def nextData = new GuessData('book', 'next-chapter', 1, 2, 'passage-book', 'passage-chapter')
        1 * gameRepo.findByPassageIdAndUserId(passageId, userId) >> Optional.of(game)
        1 * gameRepo.save(_) >> game

        when:
        def result = service.createGuess(userId, passageId, nextData)

        then:
        result.size() == 2
        noExceptionThrown()
    }

    def "should create winning guess"() {
        given:
        def winningData = new GuessData(
            'book',
            'winning-chapter',
            0,
            100,
            'passage-book',
            'passage-chapter'
        )

        and:
        1 * gameRepo.findByPassageIdAndUserId(passageId, userId) >> Optional.of(game)
        1 * gameRepo.save(_) >> game

        when:
        def result = service.createGuess(userId, passageId, winningData)

        then:
        result.size() == 2
        noExceptionThrown()
    }

    def "should create losing guess"() {
        given:
        def losingGame = new Game(
            1L,
            'passage-book',
            'passage-chapter',
            false,
            0,
            [guess, guess, guess, guess, guess],
            user
        )

        and:
        def lastData = new GuessData('book', 'last-chapter', 1, 2, 'passage-book', 'passage-chapter')
        1 * gameRepo.findByPassageIdAndUserId(passageId, userId) >> Optional.of(game)
        1 * gameRepo.save(_) >> losingGame

        when:
        def result = service.createGuess(userId, passageId, lastData)

        then:
        result.size() == 5
        noExceptionThrown()
    }

    def "should ignore a guess for a chapter already guessed"() {
        given:
        1 * gameRepo.findByPassageIdAndUserId(passageId, userId) >> Optional.of(game)
        0 * gameRepo.save(_)

        when:
        def result = service.createGuess(userId, passageId, guessData)

        then:
        result == [guess]
        game.guesses.size() == 1
        game.playing
    }

    def "should throw exception for inactive game"() {
        given:
        game.playing = false
        1 * gameRepo.findByPassageIdAndUserId(passageId, userId) >> Optional.of(game)

        when:
        service.createGuess(userId, passageId, guessData)

        then:
        noExceptionThrown()
    }

    def "should sync a local game the user doesn't have, scoring it here"() {
        given:
        def winning = new GuessData('book', 'chapter', 0, 100, 'passage-book', 'passage-chapter')
        def local = new GameData(2L, 5, [guessData, winning, guessData], false)

        and:
        1 * userRepo.findById(userId) >> Optional.of(user)
        1 * gameRepo.findAllByUserId(userId) >> [game]
        1 * readRepo.findAllByUserId(userId) >> []
        1 * reviewRepository.findAllByUserId(userId) >> []

        when:
        def result = service.sync(userId, new SyncData([local], [], []))

        then:
        1 * gameRepo.save({ Game g -> g.passageId == 2L && g.guesses.size() == 2 && !g.playing && g.stars == 4 })
        result.games == 1
    }

    def "should keep a finished server game over a local one"() {
        given:
        game.playing = false
        def local = new GameData(passageId, 0, [guessData, guessData, guessData], true)

        and:
        1 * userRepo.findById(userId) >> Optional.of(user)
        1 * gameRepo.findAllByUserId(userId) >> [game]
        1 * readRepo.findAllByUserId(userId) >> []
        1 * reviewRepository.findAllByUserId(userId) >> []

        when:
        def result = service.sync(userId, new SyncData([local], [], []))

        then:
        0 * gameRepo.save(_)
        result.games == 0
    }

    def "should take a local game with more guesses than the server's unfinished one"() {
        given:
        def local = new GameData(passageId, 0, [guessData] * 5, false)

        and:
        1 * userRepo.findById(userId) >> Optional.of(user)
        1 * gameRepo.findAllByUserId(userId) >> [game]
        1 * readRepo.findAllByUserId(userId) >> []
        1 * reviewRepository.findAllByUserId(userId) >> []

        when:
        def result = service.sync(userId, new SyncData([local], [], []))

        then:
        1 * gameRepo.save({ Game g -> g.is(game) && g.guesses.size() == 5 && !g.playing && g.stars == 0 })
        result.games == 1
    }

    def "should only sync reads and reviews for passages the user doesn't have"() {
        given:
        def newRead = new ReadData('other-key', 'book', 'chapter', 'verse-start', 'verse-end')
        def review = new ReviewData('passage-key', 'date', 3, ['answer'], ['b', 'a'], null, null, null, null, null)

        and:
        1 * userRepo.findById(userId) >> Optional.of(user)
        1 * gameRepo.findAllByUserId(userId) >> []
        1 * readRepo.findAllByUserId(userId) >> [read]
        1 * reviewRepository.findAllByUserId(userId) >> [new Review('passage-key', 'date', 3, 'summary', ['answer'], new GradingResult(3, 'message'), user, [], [], 1, 0)]

        when:
        def result = service.sync(userId, new SyncData([], [readData, newRead, newRead], [review]))

        then:
        1 * readRepo.saveAll({ List<Read> r -> r*.passageKey == ['other-key'] })
        1 * reviewRepository.saveAll([])
        result.reads == 1
        result.reviews == 0
    }

    def "should sync a later attempt at a chapter the user already has, once"() {
        given:
        def retake = new ReviewData('passage-key', 'date', 5, ['answer'], ['a', 'b'], 'summary', [0], null, 2, 2)

        and:
        1 * userRepo.findById(userId) >> Optional.of(user)
        1 * gameRepo.findAllByUserId(userId) >> []
        1 * readRepo.findAllByUserId(userId) >> []
        1 * reviewRepository.findAllByUserId(userId) >> [new Review('passage-key', 'date', 3, 'summary', ['answer'], new GradingResult(0, ''), user, [], [], 1, 1)]

        when:
        def result = service.sync(userId, new SyncData([], [], [retake, retake]))

        then:
        1 * reviewRepository.saveAll({ List<Review> r -> r.size() == 1 && r[0].attempt == 2 && r[0].version == 2 && r[0].stars == 5 })
        result.reviews == 1
    }

    def "should take a review with no study version, from before 1.2.4, as one of the chapter's retired original"() {
        given:
        def old = new ReviewData('passage-key', 'date', 4, ['answer'], [], 'summary', [], null, null, null)

        and:
        1 * userRepo.findById(userId) >> Optional.of(user)
        1 * gameRepo.findAllByUserId(userId) >> []
        1 * readRepo.findAllByUserId(userId) >> []
        1 * reviewRepository.findAllByUserId(userId) >> [new Review('passage-key', 'date', 3, 'summary', ['answer'], new GradingResult(0, ''), user, [], [], 1, 1)]

        when:
        def result = service.sync(userId, new SyncData([], [], [old]))

        then:
        1 * reviewRepository.saveAll({ List<Review> r -> r.size() == 1 && r[0].version == 0 && r[0].stars == 4 })
        result.reviews == 1
    }

    def "should keep one review per study when two devices did the same one, the better, and none already held"() {
        given:
        def phone = new ReviewData('passage-key', 'date', 2, ['answer'], [], 'summary', [], null, 2, 2)
        def laptop = new ReviewData('passage-key', 'date', 4, ['answer'], [], 'summary', [], null, 3, 2)
        def held = new ReviewData('passage-key', 'date', 5, ['answer'], [], 'summary', [], null, 1, 1)

        and:
        1 * userRepo.findById(userId) >> Optional.of(user)
        1 * gameRepo.findAllByUserId(userId) >> []
        1 * readRepo.findAllByUserId(userId) >> []
        1 * reviewRepository.findAllByUserId(userId) >> [new Review('passage-key', 'date', 3, 'summary', ['answer'], new GradingResult(0, ''), user, [], [], 1, 1)]

        when:
        def result = service.sync(userId, new SyncData([], [], [phone, laptop, held]))

        then:
        1 * reviewRepository.saveAll({ List<Review> r -> r.size() == 1 && r[0].version == 2 && r[0].stars == 4 })
        result.reviews == 1
    }

    def "should store the order a player put the events in, and the key points their summary covered"() {
        given:
        def user = new User()
        def data = new ReviewData('Genesis1', 'date', 5, ['a', 'b'], ['Light is made', 'The sky is made'], 'God makes everything in six days', [0, 2], null, null, null)

        when:
        def review = data.toReview(user)

        then:
        review.ordering == ['Light is made', 'The sky is made']
        review.summary == 'God makes everything in six days'
        review.pointsCovered == [0, 2]
        review.gradingResult.score == 0
        review.user == user
    }

    def "should still store a review scored the old way, before key points"() {
        when:
        def review = new ReviewData('Genesis1', 'date', 4, ['a'], null, 'A summary', null, new GradingResultData(72, 'Good'), null, null).toReview(new User())

        then:
        review.ordering == []
        review.pointsCovered == []
        review.summary == 'A summary'
        review.gradingResult.score == 72
        review.gradingResult.message == 'Good'
    }

}
