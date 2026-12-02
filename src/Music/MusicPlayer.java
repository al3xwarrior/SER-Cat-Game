package Music;
import javax.sound.sampled.*;
import Engine.ResourceLoader;
import java.net.URL;

public class MusicPlayer {

    private Clip clip;

    // Start background music
    public void play() {
        try {
            // load by url so it works inside the jar too
            URL musicFile = ResourceLoader.find("Resources/MusicLibrary/music.wav");
            if (musicFile == null) {
                System.out.println("Could not find music file");
                return;
            }

            AudioInputStream audioStream =
                AudioSystem.getAudioInputStream(musicFile);

            clip = AudioSystem.getClip();
            clip.open(audioStream);

            audioStream.close();

            // register with the settings so slider changes apply live,
            // and start at the saved volume
            AudioSettings.setMusicPlayer(this);

            // Play music continuously
            clip.loop(Clip.LOOP_CONTINUOUSLY);

        } catch (Exception e) {
            System.out.println("Could not play music: " + e.getMessage());
        }
    }

    // Stop background music
    public void stop() {
        if (clip != null) {
            clip.stop();
            clip.close();
        }
    }

    // Adjust music volume (0.0 to 1.0)
    public void setVolume(float volume) {
        if (clip == null) {
            return;
        }
        volume = Math.max(0f, Math.min(1.0f, volume));

        if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl gain =
                (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);

            if (volume <= 0) {
                gain.setValue(gain.getMinimum());
            } else {
                float dB = (float) (20 * Math.log10(volume));
                gain.setValue(Math.max(
                    gain.getMinimum(),
                    Math.min(gain.getMaximum(), dB)
                ));
            }
        } else if (clip.isControlSupported(FloatControl.Type.VOLUME)) {
            // fallback for devices without MASTER_GAIN
            FloatControl vol =
                (FloatControl) clip.getControl(FloatControl.Type.VOLUME);
            vol.setValue(vol.getMinimum() + (vol.getMaximum() - vol.getMinimum()) * volume);
        } else {
            System.out.println("Volume control not supported for this audio clip.");
        }
    }
}