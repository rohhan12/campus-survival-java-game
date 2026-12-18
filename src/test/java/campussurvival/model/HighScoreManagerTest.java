package campussurvival.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** Unit checks and isolated filesystem integration checks for completion times. */
class HighScoreManagerTest {
    @TempDir
    Path directory;

    @Test
    void formatsPixelFontDigitsUnderANonWesternLocale() {
        Locale previous = Locale.getDefault(Locale.Category.FORMAT);
        try {
            Locale.setDefault(Locale.Category.FORMAT, Locale.forLanguageTag("ar-EG"));
            var scores = new HighScoreManager(directory.resolve("scores.txt"));
            assertEquals("01:17", scores.formatTime(77));
        } finally {
            Locale.setDefault(Locale.Category.FORMAT, previous);
        }
    }

    @Test
    void missingFileStartsEmpty() {
        Path file = directory.resolve("scores.txt");
        assertTrue(new HighScoreManager(file).loadScores().isEmpty());
        assertFalse(Files.exists(file));
    }

    @Test
    void savedTimesSurviveANewManager() throws Exception {
        Path file = directory.resolve("scores.txt");
        HighScoreManager first = new HighScoreManager(file);
        first.recordScore(90);
        first.recordScore(12);

        assertEquals(List.of(12, 90), new HighScoreManager(file).loadScores());
        assertEquals(List.of("12", "90"), Files.readAllLines(file));
    }

    @Test
    void concurrentSavesPreserveBothNewScores() throws Exception {
        var workers = Executors.newFixedThreadPool(2);
        try {
            for (int attempt = 0; attempt < 10; attempt++) {
                Path file = directory.resolve("concurrent-" + attempt + ".txt");
                Files.write(file, List.of("50", "60"));
                var start = new CyclicBarrier(2);
                var first = workers.submit(() -> {
                    start.await(5, TimeUnit.SECONDS);
                    new HighScoreManager(file).recordScore(12);
                    return null;
                });
                var second = workers.submit(() -> {
                    start.await(5, TimeUnit.SECONDS);
                    new HighScoreManager(file).recordScore(15);
                    return null;
                });
                first.get(10, TimeUnit.SECONDS);
                second.get(10, TimeUnit.SECONDS);
                assertEquals(List.of(12, 15, 50, 60), new HighScoreManager(file).loadScores());
            }
        } finally {
            workers.shutdownNow();
        }
    }

    @Test
    void recoversReadableScoresAndBacksUpMalformedDataBeforeSaving() throws Exception {
        Path file = directory.resolve("scores.txt");
        byte[] malformedUtf8 = {'4', '0', '\n', (byte) 0xFF, '\n', '6', '0'};
        Files.write(file, malformedUtf8);
        HighScoreManager scores = new HighScoreManager(file);
        assertEquals(List.of(40, 60), scores.loadScores());
        scores.recordScore(12);
        assertEquals(List.of(12, 40, 60), scores.loadScores());
        try (var backups = Files.newDirectoryStream(directory, ".campus-scores-corrupt-*.bak")) {
            var entries = backups.iterator();
            assertTrue(entries.hasNext());
            assertArrayEquals(malformedUtf8, Files.readAllBytes(entries.next()));
            assertFalse(entries.hasNext());
        }
    }

    @Test
    void onlyFiveFastestTimesAreRetained() {
        HighScoreManager scores = new HighScoreManager(directory.resolve("scores.txt"));
        for (int seconds : new int[] {90, 10, 50, 20, 70, 30, 200, 5}) {
            scores.recordScore(seconds);
        }
        assertEquals(List.of(5, 10, 20, 30, 50), scores.loadScores());
    }

    @Test
    void tiesAndZeroSecondsAreValid() {
        HighScoreManager scores = new HighScoreManager(directory.resolve("scores.txt"));
        scores.recordScore(20);
        scores.recordScore(0);
        scores.recordScore(20);
        assertEquals(List.of(0, 20, 20), scores.loadScores());
    }

    @Test
    void negativeNewScoresDoNotChangeTheFile() throws Exception {
        Path file = directory.resolve("scores.txt");
        HighScoreManager scores = new HighScoreManager(file);
        scores.recordScore(42);
        scores.recordScore(-1);
        assertEquals(List.of("42"), Files.readAllLines(file));
    }

    @Test
    void invalidAndNegativeSavedLinesAreIgnored() throws Exception {
        Path file = directory.resolve("scores.txt");
        Files.write(file, List.of("40", "broken", "-5", "", " 12 ", "99999999999999999999", "0"));
        assertEquals(List.of(0, 12, 40), new HighScoreManager(file).loadScores());
    }

    @Test
    void oversizedExistingFileIsSortedAndLimited() throws Exception {
        Path file = directory.resolve("scores.txt");
        Files.write(file, List.of("8", "7", "6", "5", "4", "3", "2", "1"));
        assertEquals(List.of(1, 2, 3, 4, 5), new HighScoreManager(file).loadScores());
    }

    @Test
    void changingLoadedListDoesNotChangeStoredScores() {
        HighScoreManager scores = new HighScoreManager(directory.resolve("scores.txt"));
        scores.recordScore(15);
        scores.loadScores().clear();
        assertEquals(List.of(15), scores.loadScores());
    }

    @Test
    void unreadablePathAndFailedSaveLeaveGameUsable() {
        HighScoreManager scores = new HighScoreManager(directory);
        assertDoesNotThrow(() -> scores.recordScore(10));
        assertTrue(scores.loadScores().isEmpty());
        HighScoreManager missingParent = new HighScoreManager(directory.resolve("missing/scores.txt"));
        assertDoesNotThrow(() -> missingParent.recordScore(10));
        assertTrue(missingParent.loadScores().isEmpty());
    }

    @Test
    void formatsMinuteAndSecondBoundaries() {
        HighScoreManager scores = new HighScoreManager(directory.resolve("scores.txt"));
        assertAll(
                () -> assertEquals("00:00", scores.formatTime(0)),
                () -> assertEquals("00:59", scores.formatTime(59)),
                () -> assertEquals("01:00", scores.formatTime(60)),
                () -> assertEquals("02:05", scores.formatTime(125)),
                () -> assertEquals("60:00", scores.formatTime(3600)));
    }

    @Test
    void filePathIsRequired() {
        assertThrows(NullPointerException.class, () -> new HighScoreManager(null));
    }
}
