package Music;

import javax.sound.sampled.*;
import Engine.ResourceLoader;

public class SoundEffectPlayer {

    public static void play(String path) {
        try {
            AudioInputStream audioStream = AudioSystem.getAudioInputStream(ResourceLoader.find(path));
            Clip clip = AudioSystem.getClip();
            clip.open(audioStream);
            audioStream.close();

            applyVolume(clip, AudioSettings.getSfxVolume());

            // free the clip's resources once it finishes
            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    clip.close();
                }
            });
            clip.start();
        } catch (Exception e) {
            System.out.println("Could not play sound effect: " + e.getMessage());
        }
    }

    private static void applyVolume(Clip clip, float volume) {
        if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            if (volume <= 0) {
                gain.setValue(gain.getMinimum());
            } else {
                float dB = (float) (20 * Math.log10(volume));
                gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), dB)));
            }
        }
    }
}
