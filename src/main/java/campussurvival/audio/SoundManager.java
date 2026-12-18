package campussurvival.audio;

import javax.sound.sampled.*;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Manages gameplay sound effects loaded from application resources.
 *
 * <p>Audio files are converted to 16-bit PCM before playback to improve
 * compatibility with Java's sound system. Sounds are played on separate
 * daemon threads so audio playback does not block the game.</p>
 */
public class SoundManager {
    private static final System.Logger LOGGER = System.getLogger(SoundManager.class.getName());
    private final AtomicBoolean playbackFailureReported = new AtomicBoolean();

    /**
     * Plays the sound used when the student collects a reward or bonus.
     */
    public void playReward() {
        play("/audio/reward.wav");
    }

    /**
     * Plays the sound used when the student collects a penalty.
     */
    public void playPenalty() {
        play("/audio/penalty.wav");
    }

    /**
     * Plays the sound used when the student answers a course question correctly.
     */
    public void playCoursePass() {
        play("/audio/course-pass.wav");
    }

    /**
     * Plays the sound used when the student answers a course question incorrectly.
     */
    public void playCourseFail() {
        play("/audio/course-fail.wav");
    }

    /**
     * Plays the victory sound when the student successfully graduates.
     */
    public void playWin() {
        play("/audio/win.wav");
    }

    /**
     * Plays the game-over sound when the student loses the game.
     */
    public void playLose() {
        play("/audio/lose.wav");
    }

    /**
     * Loads an audio resource, converts it to 16-bit PCM, and plays it
     * asynchronously.
     *
     * @param resourcePath classpath location of the WAV audio resource
     */
    private void play(String resourcePath) {
        Thread soundThread = new Thread(() -> {
            try (InputStream rawStream = getClass().getResourceAsStream(resourcePath)) {
                if (rawStream == null) {
                    LOGGER.log(System.Logger.Level.WARNING, "Sound file not found: {0}", resourcePath);
                    return;
                }
                try (BufferedInputStream bufferedStream = new BufferedInputStream(rawStream);
                        AudioInputStream originalStream = AudioSystem.getAudioInputStream(bufferedStream)) {
                    AudioFormat format = originalStream.getFormat();
                    AudioFormat pcm = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED,
                            format.getSampleRate(), 16, format.getChannels(),
                            format.getChannels() * 2, format.getSampleRate(), false);
                    try (AudioInputStream decodedStream = AudioSystem.getAudioInputStream(pcm, originalStream)) {
                        Clip clip = AudioSystem.getClip();
                        try {
                            // Clip.open loads the audio data, so streams can close after loading.
                            clip.open(decodedStream);
                            clip.addLineListener(event -> {
                                if (event.getType() == LineEvent.Type.STOP) {
                                    clip.close();
                                }
                            });
                            clip.start();
                        } catch (Exception exception) {
                            clip.close();
                            throw exception;
                        }
                    }
                }
            } catch (Exception exception) {
                if (playbackFailureReported.compareAndSet(false, true)) {
                    LOGGER.log(System.Logger.Level.WARNING, "Could not play {0}: {1}", resourcePath,
                            exception.getMessage());
                }
            }
        });
        soundThread.setDaemon(true);
        soundThread.start();
    }
}
