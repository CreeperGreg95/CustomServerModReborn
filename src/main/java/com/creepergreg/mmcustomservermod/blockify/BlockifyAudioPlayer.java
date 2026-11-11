package com.creepergreg.mmcustomservermod.blockify;

import com.sedmelluq.discord.lavaplayer.format.AudioDataFormat;
import com.sedmelluq.discord.lavaplayer.format.StandardAudioDataFormats;
import com.sedmelluq.discord.lavaplayer.player.AudioLoadResultHandler;
import com.sedmelluq.discord.lavaplayer.player.AudioPlayer;
import com.sedmelluq.discord.lavaplayer.player.AudioPlayerManager;
import com.sedmelluq.discord.lavaplayer.player.DefaultAudioPlayerManager;
import com.sedmelluq.discord.lavaplayer.player.event.AudioEventAdapter;
import com.sedmelluq.discord.lavaplayer.source.AudioSourceManagers;
import com.sedmelluq.discord.lavaplayer.tools.FriendlyException;
import com.sedmelluq.discord.lavaplayer.track.AudioPlaylist;
import com.sedmelluq.discord.lavaplayer.track.AudioTrack;
import com.sedmelluq.discord.lavaplayer.track.AudioTrackEndReason;
import com.sedmelluq.discord.lavaplayer.track.playback.AudioFrame;

import net.minecraft.client.Minecraft;
import net.minecraft.util.text.StringTextComponent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.SourceDataLine;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class BlockifyAudioPlayer {

    public static final BlockifyAudioPlayer INSTANCE = new BlockifyAudioPlayer();
    private static final Logger LOGGER = LogManager.getLogger("Blockify");

    private final AudioPlayerManager playerManager;
    private final AudioPlayer player;
    private SourceDataLine outputLine;

    private BlockifyTrack currentTrack;
    private List<BlockifyLyricLine> currentLyrics = new ArrayList<>();
    private List<BlockifyTrack> cachedTracks = new ArrayList<>();

    public volatile boolean isLoading = false;
    public volatile String statusMessage = "";
    private String activeLyricText = "";

    private final AtomicBoolean running = new AtomicBoolean(true);

    /*
     * Synchronisation audio :
     * Le chronomètre ne démarre plus dans trackLoaded(), car player.playTrack()
     * peut alimenter un buffer avant que le son ne soit réellement envoyé à la sortie.
     *
     * Il démarre maintenant au premier frame audio écrit dans SourceDataLine.
     *
     * Tu peux ajuster LYRIC_OFFSET si nécessaire :
     *   0.0  = pas de correction
     *  -0.1  = paroles 100 ms plus tôt
     *  +0.1  = paroles 100 ms plus tard
     */
    private static final double LYRIC_OFFSET = 0.0;

    private volatile long trackPlayRealTimestamp = 0;
    private volatile boolean firstAudioFrameWritten = false;
    private volatile double seekAnchorSeconds = 0.0;

    private boolean isActuallyPlaying = false;
    private double pausedAtSeconds = 0;

    private BlockifyAudioPlayer() {
        playerManager = new DefaultAudioPlayerManager();
        playerManager.getConfiguration().setOutputFormat(StandardAudioDataFormats.COMMON_PCM_S16_LE);
        AudioSourceManagers.registerRemoteSources(playerManager);

        player = playerManager.createPlayer();
        player.setVolume(100);

        player.addListener(new AudioEventAdapter() {
            @Override
            public void onTrackEnd(AudioPlayer audioPlayer, AudioTrack track, AudioTrackEndReason endReason) {
                if (endReason.mayStartNext) {
                    nextTrack();
                }
            }
        });

        initAudioOutput();
    }

    private void initAudioOutput() {
        try {
            AudioDataFormat format = playerManager.getConfiguration().getOutputFormat();

            AudioFormat audioFormat = new AudioFormat(
                    format.sampleRate,
                    16,
                    format.channelCount,
                    true,
                    false
            );

            DataLine.Info info = new DataLine.Info(SourceDataLine.class, audioFormat);
            outputLine = (SourceDataLine) AudioSystem.getLine(info);
            outputLine.open(audioFormat);
            outputLine.start();

            Thread outputThread = new Thread(this::playbackLoop, "Blockify-Output");
            outputThread.setDaemon(true);
            outputThread.start();

        } catch (Exception e) {
            LOGGER.error("[Blockify] Erreur ouverture ligne audio : {}", e.getMessage(), e);
        }
    }

    private void playbackLoop() {
        while (running.get()) {
            try {
                if (outputLine == null || !outputLine.isOpen()) {
                    Thread.sleep(50);
                    continue;
                }

                AudioFrame frame = player.provide();

                if (frame != null) {
                    byte[] data = frame.getData();

                    /*
                     * IMPORTANT :
                     * On démarre le chrono ici, et non dans trackLoaded().
                     * Ainsi le temps utilisé pour les lyrics correspond au début
                     * de l'envoi réel des données audio vers la sortie.
                     */
                    if (!firstAudioFrameWritten) {
                        trackPlayRealTimestamp = System.currentTimeMillis() - (long) (seekAnchorSeconds * 1000.0);
                        firstAudioFrameWritten = true;
                    }

                    outputLine.write(data, 0, data.length);

                } else {
                    Thread.sleep(10);
                }

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;

            } catch (Exception e) {
                LOGGER.warn("[Blockify] Erreur dans la boucle audio : {}", e.getMessage());
            }
        }
    }

    public void sendChat(String message) {
        Minecraft mc = Minecraft.getInstance();
        mc.tell(() -> {
            if (mc.player != null) {
                mc.player.sendMessage(new StringTextComponent(message), mc.player.getUUID());
            }
        });
        LOGGER.info(message);
    }

    public void play(BlockifyTrack track) {
        if (track == null || track.url == null || track.url.isEmpty()) {
            sendChat("§c[Blockify] Erreur : URL audio vide.");
            return;
        }

        if (currentTrack != null && currentTrack.id == track.id && player.getPlayingTrack() != null) {
            togglePlay();
            return;
        }

        currentTrack = track;
        currentLyrics.clear();
        activeLyricText = "";
        isLoading = true;
        statusMessage = "Chargement...";
        track.plays++;

        // Réinitialisation de la synchronisation audio
        trackPlayRealTimestamp = 0;
        firstAudioFrameWritten = false;
        seekAnchorSeconds = 0.0;
        pausedAtSeconds = 0;
        isActuallyPlaying = false;

        sendChat("§e[Blockify] Chargement de : §f" + track.title);

        // Chargement anticipé des paroles
        BlockifyApiClient.fetchLyrics(track.id).thenAccept(lyrics -> {
            this.currentLyrics = lyrics;
        });

        String finalUrl = track.url.startsWith("http://")
                ? "https://" + track.url.substring(7)
                : track.url;

        playerManager.loadItem(finalUrl, new AudioLoadResultHandler() {
            @Override
            public void trackLoaded(AudioTrack audioTrack) {
                player.playTrack(audioTrack);

                /*
                 * NE PAS démarrer le chrono ici.
                 * Le chrono démarre au premier frame dans playbackLoop().
                 */
                pausedAtSeconds = 0;
                isActuallyPlaying = true;

                isLoading = false;
                statusMessage = "Lecture en cours";
                sendChat("§a[Blockify] ▶ En lecture : §f" + track.title);

                BlockifyApiClient.recordPlay(track.id);
            }

            @Override
            public void playlistLoaded(AudioPlaylist playlist) {
                if (!playlist.getTracks().isEmpty()) {
                    trackLoaded(playlist.getTracks().get(0));
                }
            }

            @Override
            public void noMatches() {
                isLoading = false;
                statusMessage = "Fichier introuvable";
                sendChat("§c[Blockify] Erreur : Fichier introuvable sur le serveur.");
            }

            @Override
            public void loadFailed(FriendlyException exception) {
                isLoading = false;
                statusMessage = "Erreur audio";
                sendChat("§c[Blockify] Erreur : " + exception.getMessage());
                LOGGER.error("[Blockify] Erreur LavaPlayer", exception);
            }
        });
    }

    /** Blockify-only volume; does not change Minecraft's global sound sliders. */
    public void setVolumePercent(int percent) {
        player.setVolume(Math.max(0, Math.min(100, percent)));
    }

    public int getVolumePercent() {
        return player.getVolume();
    }

    /** Seek the active Lavaplayer track, including the lyric/GUI clock. */
    public boolean seekToSeconds(double seconds) {
        AudioTrack active = player.getPlayingTrack();
        if (active == null || !active.isSeekable()) return false;
        double duration = getDurationSeconds();
        if (duration <= 0 || !Double.isFinite(seconds)) return false;
        double target = Math.max(0.0, Math.min(seconds, Math.max(0.0, duration - 0.1)));
        active.setPosition((long) (target * 1000.0));
        // Discard already buffered PCM belonging to the previous position.
        if (outputLine != null && outputLine.isOpen()) outputLine.flush();
        seekAnchorSeconds = target;
        pausedAtSeconds = target;
        trackPlayRealTimestamp = 0;
        firstAudioFrameWritten = false;
        activeLyricText = "";
        tickLyrics();
        return true;
    }

    public void stop() {
        player.stopTrack();
        isActuallyPlaying = false;
        isLoading = false;
        statusMessage = "";
        activeLyricText = "";
        pausedAtSeconds = 0;
        trackPlayRealTimestamp = 0;
        firstAudioFrameWritten = false;
        seekAnchorSeconds = 0.0;
    }

    public void togglePlay() {
        if (player.getPlayingTrack() == null) {
            if (!cachedTracks.isEmpty()) {
                play(cachedTracks.get(0));
            }
            return;
        }

        boolean willPause = !player.isPaused();
        if (willPause) {
            // Capture the time before changing the playback state.
            pausedAtSeconds = getElapsedSeconds();
        }
        player.setPaused(willPause);
        isActuallyPlaying = !willPause;

        if (!willPause) {
            /*
             * On reprend le chrono à partir du temps déjà écoulé.
             * Le timestamp représente maintenant le temps audio/logique,
             * indépendamment du délai du buffer initial.
             */
            trackPlayRealTimestamp =
                    System.currentTimeMillis() - (long) (pausedAtSeconds * 1000.0);

            firstAudioFrameWritten = true;
        }

        sendChat(willPause ? "§e[Blockify] ⏸ Pause." : "§a[Blockify] ▶ Reprise.");
    }

    public void nextTrack() {
        if (cachedTracks.isEmpty() || currentTrack == null) return;

        int next = (cachedTracks.indexOf(currentTrack) + 1) % cachedTracks.size();
        play(cachedTracks.get(next));
    }

    public void prevTrack() {
        if (cachedTracks.isEmpty() || currentTrack == null) return;

        int prev = (cachedTracks.indexOf(currentTrack) - 1 + cachedTracks.size())
                % cachedTracks.size();

        play(cachedTracks.get(prev));
    }

    public void tickLyrics() {
        if (!isPlaying() || currentLyrics.isEmpty()) return;

        double elapsed = getElapsedSeconds() + LYRIC_OFFSET;

        String currentLine = "";

        for (int i = 0; i < currentLyrics.size(); i++) {
            BlockifyLyricLine line = currentLyrics.get(i);

            if (elapsed >= line.time) {
                currentLine = line.text;
            } else {
                break;
            }
        }

        activeLyricText = currentLine;
    }

    /**
     * Temps écoulé utilisé pour la synchronisation des paroles.
     *
     * Le chronomètre démarre au premier frame audio au lieu de démarrer
     * dans trackLoaded(), ce qui évite de compter la latence initiale
     * du pipeline LavaPlayer.
     */
    public double getElapsedSeconds() {
        if (!isActuallyPlaying && player.getPlayingTrack() != null && player.isPaused()) {
            return pausedAtSeconds;
        }

        AudioTrack track = player.getPlayingTrack();

        if (track == null) {
            return 0;
        }

        if (isActuallyPlaying && trackPlayRealTimestamp > 0) {
            double systemElapsed =
                    (System.currentTimeMillis() - trackPlayRealTimestamp) / 1000.0;

            systemElapsed += LYRIC_OFFSET;

            return Math.max(
                    0,
                    Math.min(systemElapsed, getDurationSeconds())
            );
        }

        return track.getPosition() / 1000.0;
    }

    /**
     * Durée totale priorisant la base de données (track.duration_sec)
     * pour garantir l'exactitude avec le site web.
     */
    public double getDurationSeconds() {
        if (currentTrack != null && currentTrack.duration_sec > 0) {
            return currentTrack.duration_sec;
        }

        AudioTrack track = player.getPlayingTrack();

        if (track != null
                && track.getDuration() != Long.MAX_VALUE
                && track.getDuration() > 0) {
            return track.getDuration() / 1000.0;
        }

        return 180.0;
    }

    public boolean isPlaying() {
        return isActuallyPlaying
                && player.getPlayingTrack() != null
                && !player.isPaused();
    }

    public void shutdown() {
        running.set(false);
        player.stopTrack();
        playerManager.shutdown();

        if (outputLine != null) {
            outputLine.drain();
            outputLine.close();
        }
    }

    public BlockifyTrack getCurrentTrack() {
        return currentTrack;
    }

    public String getActiveLyricText() {
        return activeLyricText;
    }

    public List<BlockifyLyricLine> getCurrentLyrics() {
        return currentLyrics;
    }

    public List<BlockifyTrack> getCachedTracks() {
        return cachedTracks;
    }

    public void setCachedTracks(List<BlockifyTrack> tracks) {
        this.cachedTracks = tracks;
    }
}