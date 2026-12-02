package Music;

public class AudioSettings {
    private static float musicVolume = 0.7f;
    private static float sfxVolume = 0.7f;

    // the MusicPlayer currently playing, so volume changes apply live
    private static MusicPlayer musicPlayer;

    public static void setMusicPlayer(MusicPlayer player) {
        musicPlayer = player;
        if (musicPlayer != null) {
            musicPlayer.setVolume(musicVolume);
        }
    }

    public static float getMusicVolume() {
        return musicVolume;
    }

    public static void setMusicVolume(float volume) {
        musicVolume = clamp(volume);
        if (musicPlayer != null) {
            musicPlayer.setVolume(musicVolume);
        }
    }

    public static float getSfxVolume() {
        return sfxVolume;
    }

    public static void setSfxVolume(float volume) {
        sfxVolume = clamp(volume);
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}