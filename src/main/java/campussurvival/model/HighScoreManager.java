package campussurvival.model;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Stores and retrieves the fastest successful game completion times.
 */
public class HighScoreManager {

    private static final System.Logger LOGGER = System.getLogger(HighScoreManager.class.getName());
    private static final int MAX_SCORES = 5;
    private static final Object SAVE_LOCK = new Object();
    private final Path scoreFile;

    /** Creates a manager using the player's normal local score file. */
    public HighScoreManager() {
        this(Path.of(System.getProperty("user.home"), ".campus-survival-scores.txt"));
    }

    /**
     * Creates a manager for a supplied file, including isolated test files.
     *
     * @param scoreFile file used to load and save completion times
     */
    public HighScoreManager(Path scoreFile) {
        this.scoreFile = Objects.requireNonNull(scoreFile).toAbsolutePath();
    }

    /**
     * Saves a completed run time if it belongs in the top five.
     *
     * @param totalSeconds completion time in seconds
     */
    public void recordScore(int totalSeconds) {
        if (totalSeconds < 0 || scoreFile.getParent() == null) {
            return;
        }

        // Keep the file lock on a separate, stable path while replacing the score file.
        Path lockFile = scoreFile.resolveSibling(scoreFile.getFileName() + ".lock");
        // Within one JVM, overlapping file locks throw instead of waiting.
        synchronized (SAVE_LOCK) {
            try (FileChannel channel = FileChannel.open(lockFile, StandardOpenOption.CREATE,
                    StandardOpenOption.WRITE)) {
                FileLock lock = channel.lock();
                try {
                    List<Integer> scores = readScores(true);
                    scores.add(totalSeconds);
                    saveScores(fastestScores(scores));
                } finally {
                    lock.release();
                }
            } catch (IOException error) {
                LOGGER.log(System.Logger.Level.WARNING,
                        "Could not save the graduation time: {0}", error.getMessage());
            }
        }
    }

    /**
     * Loads saved completion times in ascending order.
     *
     * @return fastest saved times in seconds
     */
    public List<Integer> loadScores() {
        try {
            return fastestScores(readScores(false));
        } catch (IOException ignored) {
            return new ArrayList<>();
        }
    }

    private List<Integer> readScores(boolean backUpDamagedFile) throws IOException {
        byte[] bytes;
        try {
            bytes = Files.readAllBytes(scoreFile);
        } catch (NoSuchFileException ignored) {
            return new ArrayList<>();
        }

        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException malformed) {
            if (backUpDamagedFile) {
                Path backup = Files.createTempFile(scoreFile.getParent(), ".campus-scores-corrupt-", ".bak");
                Files.write(backup, bytes);
            }
            // Keep scores on intact lines and reject lines containing a replacement character.
            text = new String(bytes, StandardCharsets.UTF_8);
        }

        List<Integer> scores = new ArrayList<>();
        for (String line : text.lines().toList()) {
            try {
                int seconds = Integer.parseInt(line.trim());
                if (seconds >= 0) {
                    scores.add(seconds);
                }
            } catch (NumberFormatException ignored) {
                // Ignore invalid saved lines.
            }
        }
        return scores;
    }

    private static List<Integer> fastestScores(List<Integer> scores) {
        scores.sort(Comparator.naturalOrder());

        if (scores.size() > MAX_SCORES) {
            return new ArrayList<>(scores.subList(0, MAX_SCORES));
        }

        return scores;
    }

    /**
     * Formats seconds as MM:SS.
     *
     * @param totalSeconds elapsed time in seconds
     * @return formatted time
     */
    public String formatTime(int totalSeconds) {
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;

        return String.format(Locale.ROOT, "%02d:%02d", minutes, seconds);
    }

    private void saveScores(List<Integer> scores) throws IOException {
        List<String> lines = new ArrayList<>();

        for (Integer score : scores) {
            lines.add(String.valueOf(score));
        }

        Path temporaryFile = Files.createTempFile(scoreFile.getParent(), ".campus-scores-", ".tmp");
        try {
            Files.write(temporaryFile, lines);
            Files.move(temporaryFile, scoreFile, StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }
}
