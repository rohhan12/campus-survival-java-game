package campussurvival.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Bonus values, lifetimes and world-to-item integration. */
class BonusRewardTest {
    @Test
    void eachBonusTypeAwardsSixCreditsAndHasADisplaySymbol() {
        for (BonusType type : BonusType.values()) {
            Student student = new Student(new Position(1, 1));
            BonusReward bonus = new BonusReward(new Position(2, 2), type);
            bonus.apply(student);
            assertEquals(6, student.getCredits(), type.name());
            assertEquals(6, bonus.getAmount());
            assertEquals(6, type.getCreditBonus());
            assertEquals(type, bonus.getType());
            assertFalse(type.getDisplayName().isBlank());
            assertFalse(type.getSymbol().isBlank());
            assertDoesNotThrow(() -> bonus.apply(null));
        }
    }

    @Test
    void defaultLifetimeLastsExactlyEightTicks() {
        BonusReward bonus = new BonusReward(new Position(1, 1), BonusType.INTERNSHIP);
        assertEquals(8, bonus.getDuration());
        for (int i = 0; i < 7; i++) {
            assertFalse(bonus.isExpired());
            bonus.tick();
        }
        assertFalse(bonus.isExpired());
        bonus.tick();
        assertTrue(bonus.isExpired());
        assertEquals(0, bonus.getDuration());
        bonus.tick();
        assertEquals(0, bonus.getDuration());
    }

    @Test
    void customAndAlreadyExpiredLifetimesAreHandled() {
        BonusReward bonus = new BonusReward(new Position(1, 1), BonusType.SCHOLARSHIP, 1);
        assertFalse(bonus.isExpired());
        bonus.tick();
        assertTrue(bonus.isExpired());
        BonusReward expired = new BonusReward(new Position(1, 1), BonusType.RESEARCH, 0);
        expired.tick();
        assertTrue(expired.isExpired());
        assertEquals(0, expired.getDuration());
    }

    @Test
    void firstBonusSpawnsOnTickEightOnAnUnoccupiedWalkableCell() {
        Game game = new Game();
        game.start(Difficulty.EASY);
        game.getProfessors().clear();
        Position distantCell = game.getGameMap().getExitPosition().translate(0, -1);
        game.getProfessors().add(new Professor(distantCell, "Prof. Distant"));
        for (int i = 0; i < 7; i++) game.advanceWorld();
        assertTrue(game.getBonusRewards().isEmpty());
        game.advanceWorld();
        assertEquals(1, game.getBonusRewards().size());
        BonusReward bonus = game.getBonusRewards().get(0);
        Position position = bonus.getPosition();
        assertTrue(game.getGameMap().isWalkable(position));
        assertNotEquals(game.getStudent().getPosition(), position);
        assertNull(game.getCourseAt(position));
        assertTrue(game.getRewards().stream().noneMatch(item -> item.getPosition().equals(position)));
        assertTrue(game.getPenalties().stream().noneMatch(item -> item.getPosition().equals(position)));
        assertTrue(game.getProfessors().stream().noneMatch(item -> item.getPosition().equals(position)));
        assertEquals(8, bonus.getDuration());
    }

    @Test
    void spawnedBonusIsRemovedAfterEightFurtherWorldTicks() {
        Game game = new Game();
        game.getProfessors().clear();
        for (int i = 0; i < 8; i++) game.advanceWorld();
        BonusReward bonus = game.getBonusRewards().get(0);
        for (int i = 0; i < 7; i++) game.advanceWorld();
        assertTrue(game.getBonusRewards().contains(bonus));
        assertEquals(1, bonus.getDuration());
        game.advanceWorld();
        assertFalse(game.getBonusRewards().contains(bonus));
        assertTrue(bonus.isExpired());
        assertEquals(0, game.getStudent().getCredits());
    }

    @Test
    void collectingBonusAwardsCreditsAndRemovesItOnce() {
        Game game = new Game();
        game.getProfessors().clear();
        Position firstStep = game.getGameMap().getEntrancePosition().translate(0, 1);
        game.getBonusRewards().add(new BonusReward(firstStep, BonusType.RESEARCH));
        assertTrue(game.moveStudent(Direction.RIGHT));
        assertEquals(6, game.getStudent().getCredits());
        assertTrue(game.getBonusRewards().isEmpty());
        assertEquals(6, game.getRecentEventAmount());
        assertTrue(game.getRecentEvent().contains("Research"));
        game.moveStudent(Direction.LEFT);
        game.moveStudent(Direction.RIGHT);
        assertEquals(6, game.getStudent().getCredits());
    }

    @Test
    void expiredBonusCannotAwardCreditsOnCollection() {
        Game game = new Game();
        Position firstStep = game.getGameMap().getEntrancePosition().translate(0, 1);
        game.getBonusRewards().add(new BonusReward(firstStep, BonusType.INTERNSHIP, 0));
        game.moveStudent(Direction.RIGHT);
        assertTrue(game.getBonusRewards().isEmpty());
        assertEquals(0, game.getStudent().getCredits());
    }
}
