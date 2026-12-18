package campussurvival.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Item unit checks and movement-to-score integration checks. */
class RewardPenaltyTest {
    @Test
    void regularRewardsApplyTheirDefinedCreditValue() {
        Student student = new Student(new Position(1, 1));
        for (int amount : new int[] { 3, 4 }) {
            RegularReward reward = new RegularReward(new Position(2, 2), amount);
            int before = student.getCredits();
            reward.apply(student);
            assertEquals(before + amount, student.getCredits());
            assertEquals(amount, reward.getAmount());
            assertEquals(new Position(2, 2), reward.getPosition());
            assertDoesNotThrow(() -> reward.apply(null));
        }
    }

    @Test
    void spawnedRegularRewardsAreWorthThreeOrFourCredits() {
        Game game = new Game();
        assertEquals(43, game.getRewards().size());
        for (Reward reward : game.getRewards()) {
            assertTrue(reward.getAmount() == 3 || reward.getAmount() == 4);
        }
    }

    @Test
    void collectionAddsCreditsRemovesRewardAndCannotRepeat() {
        Game game = emptyGame();
        Position target = firstStep(game);
        game.getRewards().add(new RegularReward(target, 4));
        assertTrue(game.moveStudent(Direction.RIGHT));
        assertEquals(4, game.getStudent().getCredits());
        assertTrue(game.getRewards().isEmpty());
        assertEquals(4, game.getRecentEventAmount());
        assertTrue(game.isRecentEventGood());
        assertTrue(game.getRecentEvent().contains("+4"));
        assertTrue(game.moveStudent(Direction.LEFT));
        assertTrue(game.moveStudent(Direction.RIGHT));
        assertEquals(4, game.getStudent().getCredits());
    }

    @Test
    void penaltyTypesApplyTheirExpectedDeductions() {
        Student student = new Student(new Position(1, 1));
        student.setCredits(10);
        Penalty exam = new Penalty(new Position(2, 2), PenaltyType.FAILED_EXAM);
        exam.apply(student);
        assertEquals(6, student.getCredits());
        assertEquals(-4, exam.getAmount());
        assertEquals(PenaltyType.FAILED_EXAM, exam.getType());
        assertEquals(new Position(2, 2), exam.getPosition());
        assertFalse(exam.getType().getDescription().isBlank());
        Penalty deadline = new Penalty(new Position(2, 3), PenaltyType.MISSED_DEADLINE);
        deadline.apply(student);
        assertEquals(4, student.getCredits());
        assertEquals(-2, deadline.getAmount());
        assertDoesNotThrow(() -> exam.apply(null));
        assertDoesNotThrow(() -> deadline.apply(null));
    }

    @Test
    void collectingPenaltyRemovesItAndReportsNegativeFeedback() {
        Game game = emptyGame();
        game.getStudent().setCredits(10);
        game.getPenalties().add(new Penalty(firstStep(game), PenaltyType.MISSED_DEADLINE));
        assertTrue(game.moveStudent(Direction.RIGHT));
        assertEquals(8, game.getStudent().getCredits());
        assertTrue(game.getPenalties().isEmpty());
        assertEquals(-2, game.getRecentEventAmount());
        assertFalse(game.isRecentEventGood());
        assertTrue(game.getRecentEvent().contains("-2"));
        game.moveStudent(Direction.LEFT);
        game.moveStudent(Direction.RIGHT);
        assertEquals(8, game.getStudent().getCredits());
    }

    @Test
    void negativeCreditsCauseImmediateLossAndFreezeMovement() {
        Game game = emptyGame();
        game.getPenalties().add(new Penalty(firstStep(game), PenaltyType.FAILED_EXAM));
        assertTrue(game.moveStudent(Direction.RIGHT));
        assertEquals(-4, game.getStudent().getCredits());
        assertEquals(GameStatus.LOSE, game.getStatus());
        assertTrue(game.getLoseReason().contains("below zero"));
        Position end = game.getStudent().getPosition();
        assertFalse(game.moveStudent(Direction.LEFT));
        game.advanceWorld();
        assertEquals(end, game.getStudent().getPosition());
        assertEquals(0, game.getTickCount());
    }

    @Test
    void exactlyZeroCreditsDoNotCauseLoss() {
        Game game = emptyGame();
        game.getStudent().setCredits(4);
        game.getPenalties().add(new Penalty(firstStep(game), PenaltyType.FAILED_EXAM));
        game.moveStudent(Direction.RIGHT);
        assertEquals(0, game.getStudent().getCredits());
        assertFalse(game.checkLoseCondition());
        assertEquals(GameStatus.PLAYING, game.getStatus());
    }

    @Test
    void eventAmountExpiresAfterFourWorldTicks() {
        Game game = emptyGame();
        game.getRewards().add(new RegularReward(firstStep(game), 3));
        game.moveStudent(Direction.RIGHT);
        for (int i = 0; i < 3; i++) game.advanceWorld();
        assertFalse(game.getRecentEvent().isEmpty());
        assertEquals(3, game.getRecentEventAmount());
        game.advanceWorld();
        assertEquals("", game.getRecentEvent());
        assertEquals(0, game.getRecentEventAmount());
    }

    private Game emptyGame() {
        Game game = new Game();
        game.getProfessors().clear();
        game.getRewards().clear();
        game.getPenalties().clear();
        return game;
    }

    private Position firstStep(Game game) {
        return game.getGameMap().getEntrancePosition().translate(0, 1);
    }
}
