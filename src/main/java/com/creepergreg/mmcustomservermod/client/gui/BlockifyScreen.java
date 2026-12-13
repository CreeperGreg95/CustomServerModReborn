package com.creepergreg.mmcustomservermod.client.gui;

import com.creepergreg.mmcustomservermod.blockify.*;
import com.creepergreg.mmcustomservermod.client.BlockifyConfig;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;

import java.util.List;

public class BlockifyScreen extends Screen {

    private enum ViewTab { TRACKS, ALBUMS, PLAYLISTS, LYRICS }
    private ViewTab currentTab = ViewTab.TRACKS;

    private String activeFilterType = "";
    private int activeFilterId = 0;
    private String activeFilterName = "Catalogue officiel";

    private JsonArray cachedAlbums = new JsonArray();
    private JsonArray cachedPlaylists = new JsonArray();

    private int trackScrollOffset = 0;
    private int lyricsScrollOffset = 0;
    private long lastClickTime = 0;
    private boolean draggingProgress = false;
    private boolean draggingVolume = false;
    private double previewSeconds = 0;

    private int claimBtnX1 = -1, claimBtnX2 = -1;

    private static final int COLOR_BG = 0xFF080B0D;
    private static final int COLOR_PANEL = 0xFF11171A;
    private static final int COLOR_CARD = 0xFF192126;
    private static final int COLOR_CARD_HOVER = 0xFF263138;
    private static final int COLOR_GREEN = 0xFF1ED760;
    private static final int COLOR_MUTED = 0xFFB3B3B3;
    private static final int COLOR_LYRICS_BG = 0xFF173B2C;

    public BlockifyScreen() {
        super(new StringTextComponent("Blockify - Web Player"));
    }

    @Override
    protected void init() {
        super.init();
        loadTracks("", 0, "Catalogue officiel");
        BlockifyApiClient.fetchAlbums().thenAccept(albs -> this.minecraft.execute(() -> this.cachedAlbums = albs));
        String player = getPlayerName();
        BlockifyApiClient.fetchPlaylists(player).thenAccept(pls -> this.minecraft.execute(() -> this.cachedPlaylists = pls));
    }

    private String getPlayerName() {
        return Minecraft.getInstance().player != null
                ? Minecraft.getInstance().player.getGameProfile().getName()
                : "";
    }

    private void loadTracks(String filterType, int filterId, String name) {
        this.activeFilterType = filterType;
        this.activeFilterId = filterId;
        this.activeFilterName = name;
        this.trackScrollOffset = 0;

        BlockifyApiClient.fetchTracks(getPlayerName(), filterType, filterId).thenAccept(tracks ->
                this.minecraft.execute(() -> BlockifyAudioPlayer.INSTANCE.setCachedTracks(tracks))
        );
    }

    @Override
    public void render(MatrixStack matrix, int mouseX, int mouseY, float partialTicks) {
        fill(matrix, 0, 0, this.width, this.height, COLOR_BG);

        int topBarH = 26;
        int bottomPlayerH = bottomPlayerHeight();
        int mainAreaH = this.height - topBarH - bottomPlayerH;

        int leftSidebarW = Math.max(90, (int) (this.width * 0.18));
        int rightSidebarW = rightSidebarWidth();
        int centerW = this.width - leftSidebarW - rightSidebarW - 8;

        renderTopBar(matrix, 0, 0, this.width, topBarH);
        renderLeftSidebar(matrix, 4, topBarH + 2, leftSidebarW, mainAreaH - 4, mouseX, mouseY);

        int centerX = leftSidebarW + 8;
        int centerY = topBarH + 2;

        if (currentTab == ViewTab.LYRICS) {
            renderLyricsView(matrix, centerX, centerY, centerW, mainAreaH - 4);
        } else if (currentTab == ViewTab.ALBUMS) {
            renderAlbumsView(matrix, centerX, centerY, centerW, mainAreaH - 4, mouseX, mouseY);
        } else if (currentTab == ViewTab.PLAYLISTS) {
            renderPlaylistsView(matrix, centerX, centerY, centerW, mainAreaH - 4, mouseX, mouseY);
        } else {
            renderTracksView(matrix, centerX, centerY, centerW, mainAreaH - 4, mouseX, mouseY);
        }

        if (rightSidebarW > 0) renderRightSidebar(matrix, this.width - rightSidebarW - 4, topBarH + 2, rightSidebarW, mainAreaH - 4);
        renderBottomPlayer(matrix, 0, this.height - bottomPlayerH, this.width, bottomPlayerH, mouseX, mouseY);

        super.render(matrix, mouseX, mouseY, partialTicks);
    }

    private void renderTopBar(MatrixStack matrix, int x, int y, int w, int h) {
        fill(matrix, x, y, x + w, y + h, COLOR_BG);
        this.font.draw(matrix, "Blockify", x + 10, y + 8, COLOR_GREEN);

        int tabX = x + 65;
        drawTabButton(matrix, "Titres", tabX, y + 5, currentTab == ViewTab.TRACKS);
        drawTabButton(matrix, "Albums", tabX + 42, y + 5, currentTab == ViewTab.ALBUMS);
        drawTabButton(matrix, "Playlists", tabX + 90, y + 5, currentTab == ViewTab.PLAYLISTS);
        drawTabButton(matrix, "Paroles", tabX + 148, y + 5, currentTab == ViewTab.LYRICS);

        String user = getPlayerName();
        if (user.isEmpty()) user = "Joueur";
        int userW = this.font.width(user);
        int userX = w - userW - 10;
        this.font.draw(matrix, TextFormatting.WHITE + user, userX, y + 8, 0xFFFFFF);

        claimBtnX1 = claimBtnX2 = -1;
    }

    private void drawTabButton(MatrixStack matrix, String label, int x, int y, boolean active) {
        int color = active ? COLOR_GREEN : COLOR_MUTED;
        if (active) fill(matrix, x - 2, y + 14, x + font.width(label) + 2, y + 16, COLOR_GREEN);
        this.font.draw(matrix, label, x, y + 3, color);
    }

    private void renderLeftSidebar(MatrixStack matrix, int x, int y, int w, int h, int mouseX, int mouseY) {
        fill(matrix, x, y, x + w, y + h, COLOR_PANEL);
        this.font.draw(matrix, TextFormatting.BOLD + "Bibliothèque", x + 8, y + 8, COLOR_MUTED);

        boolean isAllHovered = mouseX >= x + 4 && mouseX <= x + w - 4 && mouseY >= y + 24 && mouseY <= y + 44;
        fill(matrix, x + 4, y + 24, x + w - 4, y + 44, isAllHovered ? COLOR_CARD_HOVER : COLOR_CARD);
        this.font.draw(matrix, font.plainSubstrByWidth("Tout le catalogue", w-16), x + 8, y + 30, 0xFFFFFF);

        boolean isLikedHovered = mouseX >= x + 4 && mouseX <= x + w - 4 && mouseY >= y + 48 && mouseY <= y + 68;
        fill(matrix, x + 4, y + 48, x + w - 4, y + 68, isLikedHovered ? COLOR_CARD_HOVER : COLOR_CARD);
        this.font.draw(matrix, "Titres favoris", x + 8, y + 54, 0xFFFFFF);

        this.font.draw(matrix, font.plainSubstrByWidth(activeFilterName, w - 16), x + 8, y + 78, COLOR_GREEN);
    }

    private void renderTracksView(MatrixStack matrix, int x, int y, int w, int h, int mouseX, int mouseY) {
        fill(matrix, x, y, x + w, y + h, COLOR_PANEL);

        fillGradient(matrix, x, y, x + w, y + 28, 0xFF20563A, COLOR_PANEL);
        this.font.draw(matrix, TextFormatting.BOLD + font.plainSubstrByWidth(activeFilterName, Math.max(20,w-20)), x + 10, y + 6, 0xFFFFFF);
        this.font.draw(matrix, TextFormatting.GRAY + font.plainSubstrByWidth("Votre musique, dans Minecraft", Math.max(20,w-20)), x + 10, y + 17, COLOR_MUTED);

        int tableHeaderY = y + 32;
        fill(matrix, x + 6, tableHeaderY, x + w - 6, tableHeaderY + 12, 0xFF1A1A1A);

        int colNumX = x + 10;
        int colTitleX = x + 26;
        int colArtistX = x + (int) (w * 0.44);
        int colDurX = x + w - 75;
        int colPlaysX = x + w - 38;

        this.font.draw(matrix, "#", colNumX, tableHeaderY + 2, COLOR_MUTED);
        this.font.draw(matrix, "TITRE", colTitleX, tableHeaderY + 2, COLOR_MUTED);
        this.font.draw(matrix, "ARTISTE", colArtistX, tableHeaderY + 2, COLOR_MUTED);
        this.font.draw(matrix, "DUREE", colDurX, tableHeaderY + 2, COLOR_MUTED);
        this.font.draw(matrix, "ECOUTES", colPlaysX, tableHeaderY + 2, COLOR_MUTED);

        List<BlockifyTrack> tracks = BlockifyAudioPlayer.INSTANCE.getCachedTracks();
        if (tracks.isEmpty()) {
            this.font.draw(matrix, "Aucun morceau dans cette categorie.", x + 20, y + 60, COLOR_MUTED);
            return;
        }

        int rowY = tableHeaderY + 14;
        int rowH = 18;

        for (int i = trackScrollOffset; i < tracks.size(); i++) {
            if (rowY + rowH > y + h - 4) break;

            BlockifyTrack t = tracks.get(i);
            boolean isHovered = (mouseX >= x + 6 && mouseX <= x + w - 6 && mouseY >= rowY && mouseY <= rowY + rowH);
            boolean isCurrent = BlockifyAudioPlayer.INSTANCE.getCurrentTrack() != null && BlockifyAudioPlayer.INSTANCE.getCurrentTrack().id == t.id;

            fill(matrix, x + 6, rowY, x + w - 6, rowY + rowH - 2, isCurrent ? 0xFF1C3A27 : (isHovered ? COLOR_CARD_HOVER : COLOR_CARD));

            if (isCurrent && BlockifyAudioPlayer.INSTANCE.isPlaying()) {
                for(int bar=0;bar<3;bar++) {
                    int level=2+(int)((Math.sin(System.currentTimeMillis()/140.0+bar*1.7)+1)*3);
                    fill(matrix,colNumX+bar*3,rowY+12-level,colNumX+bar*3+2,rowY+12,COLOR_GREEN);
                }
            } else this.font.draw(matrix, isHovered ? ">" : String.valueOf(i + 1), colNumX, rowY + 4, isCurrent ? COLOR_GREEN : COLOR_MUTED);

            String title = font.plainSubstrByWidth(t.title != null ? t.title : "Sans titre", (int) (w * 0.32));
            this.font.draw(matrix, title, colTitleX, rowY + 4, isCurrent ? COLOR_GREEN : 0xFFFFFF);

            String artist = font.plainSubstrByWidth(t.composer != null ? t.composer : "", (int) (w * 0.20));
            this.font.draw(matrix, artist, colArtistX, rowY + 4, COLOR_MUTED);

            String badge = "";
            if (t.is_premium) badge += TextFormatting.GREEN + " [V]";
            if (t.is_liked) badge += TextFormatting.RED + " *";
            if (!badge.isEmpty()) {
                this.font.draw(matrix, badge, colArtistX + font.width(artist), rowY + 4, 0xFFFFFF);
            }

            this.font.draw(matrix, formatTime(t.duration_sec), colDurX, rowY + 4, COLOR_MUTED);
            this.font.draw(matrix, String.valueOf(t.plays), colPlaysX, rowY + 4, COLOR_MUTED);

            rowY += rowH;
        }
    }

    private void renderAlbumsView(MatrixStack matrix, int x, int y, int w, int h, int mouseX, int mouseY) {
        fill(matrix, x, y, x + w, y + h, COLOR_PANEL);
        this.font.draw(matrix, TextFormatting.BOLD + "Albums disponibles", x + 10, y + 10, 0xFFFFFF);

        int cardY = y + 28;
        for (int i = 0; i < cachedAlbums.size(); i++) {
            if (cardY + 24 > y + h - 10) break;
            JsonObject alb = cachedAlbums.get(i).getAsJsonObject();

            boolean isHovered = mouseX >= x + 10 && mouseX <= x + w - 10 && mouseY >= cardY && mouseY <= cardY + 22;
            fill(matrix, x + 10, cardY, x + w - 10, cardY + 22, isHovered ? COLOR_CARD_HOVER : COLOR_CARD);

            String title = getString(alb, "title", "Album");
            String user = getString(alb, "user", "Inconnu");
            int count = getInt(alb, "tracks_count", -1);

            this.font.draw(matrix, "[Album] " + title, x + 16, cardY + 4, 0xFFFFFF);
            String sub = count >= 0 ? (user + " • " + count + " titre(s)") : user;
            this.font.draw(matrix, TextFormatting.GRAY + sub, x + 16, cardY + 13, COLOR_MUTED);

            cardY += 26;
        }
    }

    private void renderPlaylistsView(MatrixStack matrix, int x, int y, int w, int h, int mouseX, int mouseY) {
        fill(matrix, x, y, x + w, y + h, COLOR_PANEL);
        this.font.draw(matrix, TextFormatting.BOLD + "Playlists de la communaute", x + 10, y + 10, 0xFFFFFF);

        int cardY = y + 28;
        for (int i = 0; i < cachedPlaylists.size(); i++) {
            if (cardY + 24 > y + h - 10) break;
            JsonObject pl = cachedPlaylists.get(i).getAsJsonObject();

            boolean isHovered = mouseX >= x + 10 && mouseX <= x + w - 10 && mouseY >= cardY && mouseY <= cardY + 22;
            fill(matrix, x + 10, cardY, x + w - 10, cardY + 22, isHovered ? COLOR_CARD_HOVER : COLOR_CARD);

            String name = getString(pl, "name", "Playlist");
            String user = getString(pl, "user", "Inconnu");
            int count = getInt(pl, "tracks_count", -1);

            this.font.draw(matrix, "[Playlist] " + name, x + 16, cardY + 4, 0xFFFFFF);
            String sub = count >= 0 ? (user + " • " + count + " titre(s)") : user;
            this.font.draw(matrix, TextFormatting.GRAY + sub, x + 16, cardY + 13, COLOR_MUTED);

            cardY += 26;
        }
    }

    private void renderLyricsView(MatrixStack matrix, int x, int y, int w, int h) {
        fill(matrix, x, y, x + w, y + h, COLOR_LYRICS_BG);

        BlockifyAudioPlayer player = BlockifyAudioPlayer.INSTANCE;
        BlockifyTrack track = player.getCurrentTrack();

        if (track != null) {
            this.font.draw(matrix, TextFormatting.BOLD + track.title, x + 14, y + 10, 0xFFFFFF);
            this.font.draw(matrix, TextFormatting.GRAY + track.composer, x + 14, y + 22, 0xFFDDDD);
        }

        List<BlockifyLyricLine> lyrics = player.getCurrentLyrics();
        if (lyrics.isEmpty()) {
            String empty = "Aucune parole disponible pour ce titre.";
            this.font.draw(matrix, empty, x + (w - font.width(empty)) / 2.0f, y + h / 2.0f, 0x99FFFFFF);
            return;
        }

        player.tickLyrics();
        double currentSec = player.getElapsedSeconds();

        int lineY = y + 40 - lyricsScrollOffset;
        for (int i = 0; i < lyrics.size(); i++) {
            BlockifyLyricLine line = lyrics.get(i);
            if (lineY > y + h - 14) break;

            double nextTime = (i + 1 < lyrics.size()) ? lyrics.get(i + 1).time : Double.MAX_VALUE;
            boolean isActive = currentSec >= line.time && currentSec < nextTime;
            int color = isActive ? 0xFFFFFFFF : 0x44FFFFFF;

            if (lineY >= y + 34) {
                String txt = (isActive ? TextFormatting.BOLD : "") + line.text;
                this.font.draw(matrix, txt, x + 16, lineY, color);
            }
            lineY += 16;
        }
    }

    private void renderRightSidebar(MatrixStack matrix, int x, int y, int w, int h) {
        fill(matrix, x, y, x + w, y + h, COLOR_PANEL);

        BlockifyAudioPlayer player = BlockifyAudioPlayer.INSTANCE;
        BlockifyTrack track = player.getCurrentTrack();

        this.font.draw(matrix, TextFormatting.BOLD + "En cours", x + 8, y + 8, 0xFFFFFF);

        int cardY = y + 22;
        fill(matrix, x + 4, cardY, x + w - 4, cardY + 74, COLOR_CARD);
        this.font.draw(matrix, TextFormatting.DARK_GRAY + "À propos de l’artiste", x + 8, cardY + 4, 0xFFFFFF);

        if (track != null) {
            this.font.draw(matrix, TextFormatting.BOLD + font.plainSubstrByWidth(track.composer, w - 24), x + 8, cardY + 16, 0xFFFFFF);

            String badgeText = track.is_premium
                    ? (TextFormatting.GREEN + "[V] Premium")
                    : (TextFormatting.GRAY + "Compte Standard");
            this.font.draw(matrix, badgeText, x + 8, cardY + 28, 0xFFFFFF);
            this.font.draw(matrix, track.plays + " ecoutes totales", x + 8, cardY + 42, COLOR_MUTED);

            int credY = cardY + 82;
            fill(matrix, x + 4, credY, x + w - 4, credY + 54, COLOR_CARD);
            this.font.draw(matrix, TextFormatting.BOLD + "Credits", x + 8, credY + 4, 0xFFFFFF);
            this.font.draw(matrix, font.plainSubstrByWidth(track.composer, w - 24), x + 8, credY + 16, 0xFFFFFF);
            this.font.draw(matrix, TextFormatting.GRAY + "Compositeur", x + 8, credY + 26, COLOR_MUTED);
            this.font.draw(matrix, TextFormatting.GRAY + "Uploader : " + track.uploader, x + 8, credY + 38, COLOR_MUTED);
        } else {
            this.font.draw(matrix, "Aucune musique", x + 8, cardY + 24, COLOR_MUTED);
        }
    }

    private int rightSidebarWidth() { return this.width < 560 ? 0 : Math.max(115, (int)(this.width * 0.24)); }

    private int bottomPlayerHeight() {
        return this.height >= 400 ? 70 : (this.height >= 280 ? 62 : 52);
    }
    private int playerTop() { return this.height - bottomPlayerHeight(); }
    private int progressWidth() { return Math.max(80, Math.min(260, (int) (this.width * 0.28))); }
    private int progressX() { return this.width / 2 - progressWidth() / 2; }
    private int progressY() { return playerTop() + bottomPlayerHeight() - 19; }
    private int volumeWidth() { return Math.max(36, Math.min(90, this.width / 8)); }
    private int volumeX() { return this.width - 78 - volumeWidth(); }
    private int volumeY() { return playerTop() + bottomPlayerHeight() - 20; }

    private double seekFromMouse(double mouseX) {
        BlockifyAudioPlayer player = BlockifyAudioPlayer.INSTANCE;
        double ratio = Math.max(0, Math.min(1, (mouseX - progressX()) / progressWidth()));
        return ratio * player.getDurationSeconds();
    }

    private void volumeFromMouse(double mouseX) {
        double ratio = Math.max(0, Math.min(1, (mouseX - volumeX()) / volumeWidth()));
        BlockifyAudioPlayer.INSTANCE.setVolumePercent((int) Math.round(100 * ratio));
    }

    private void renderBottomPlayer(MatrixStack matrix, int x, int y, int w, int h, int mouseX, int mouseY) {
        fill(matrix, x, y, x + w, y + h, COLOR_BG);
        fill(matrix, x, y, x + w, y + 1, 0xFF222222);

        BlockifyAudioPlayer player = BlockifyAudioPlayer.INSTANCE;
        BlockifyTrack track = player.getCurrentTrack();

        if (player.isLoading) {
            this.font.draw(matrix, TextFormatting.YELLOW + "[" + player.statusMessage + "]", x + 12, y + 15, 0xFFFF00);
            if (track != null) {
                this.font.draw(matrix, font.plainSubstrByWidth(track.title, 140), x + 12, y + 33, COLOR_MUTED);
            }
        } else if (track != null) {
            String title = font.plainSubstrByWidth(track.title, (int) (w * 0.25));
            this.font.draw(matrix, TextFormatting.BOLD + title, x + 12, y + 15, 0xFFFFFF);
            this.font.draw(matrix, font.plainSubstrByWidth(track.composer, (int) (w * 0.25)), x + 12, y + 33, COLOR_MUTED);
        } else {
            this.font.draw(matrix, "Aucun titre selectionne", x + 12, y + 25, COLOR_MUTED);
        }

        int centerX = x + w / 2;
        this.font.draw(matrix, "<<", centerX - 28, y + 14, COLOR_MUTED);
        fill(matrix, centerX - 10, y + 8, centerX + 10, y + 30, COLOR_GREEN);
        String playIcon = player.isPlaying() ? "||" : ">";
        this.font.draw(matrix, TextFormatting.BOLD + playIcon, centerX - 2, y + 14, 0xFF08130D);
        this.font.draw(matrix, ">>", centerX + 18, y + 14, COLOR_MUTED);

        int barW = progressWidth();
        int barX = progressX();
        int barY = progressY();
        fill(matrix, barX, barY, barX + barW, barY + 3, 0xFF333333);

        double elapsed = draggingProgress ? previewSeconds : player.getElapsedSeconds();
        double total = player.getDurationSeconds();
        int progressFillW = (int) Math.max(0, Math.min(barW, (elapsed / Math.max(1, total)) * barW));
        fill(matrix, barX, barY, barX + progressFillW, barY + 3, COLOR_GREEN);
        fill(matrix, barX + progressFillW - 2, barY - 2, barX + progressFillW + 2, barY + 5, 0xFFFFFFFF);

        this.font.draw(matrix, formatTime((int) elapsed), barX - 26, barY - 2, COLOR_MUTED);
        this.font.draw(matrix, "-" + formatTime((int) Math.max(0, total - elapsed)), barX + barW + 6, barY - 2, COLOR_MUTED);

        int volX = volumeX(), volY = volumeY(), volW = volumeWidth();
        int pct = player.getVolumePercent();
        this.font.draw(matrix, "Vol " + pct + "%", volX, y + 15, COLOR_MUTED);
        fill(matrix, volX, volY, volX + volW, volY + 3, 0xFF333333);
        int volFill = (int) Math.round(volW * (pct / 100.0));
        fill(matrix, volX, volY, volX + volFill, volY + 3, COLOR_GREEN);
        fill(matrix, volX + volFill - 2, volY - 2, volX + volFill + 2, volY + 5, 0xFFFFFFFF);

        this.font.draw(matrix, "[Paroles]", w - 55, y + 16,
                (currentTab == ViewTab.LYRICS) ? COLOR_GREEN : COLOR_MUTED);

        this.font.draw(matrix, BlockifyConfig.SHOW_SUBTITLES ? "§a[ST: ON]" : "§7[ST: OFF]",
                w - 55, y + 33, 0xFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            if (mouseY >= volumeY() - 5 && mouseY <= volumeY() + 9
                    && mouseX >= volumeX() - 4 && mouseX <= volumeX() + volumeWidth() + 4) {
                draggingVolume = true;
                volumeFromMouse(mouseX);
                return true;
            }
            if (mouseY >= progressY() - 6 && mouseY <= progressY() + 10
                    && mouseX >= progressX() - 4 && mouseX <= progressX() + progressWidth() + 4
                    && BlockifyAudioPlayer.INSTANCE.getCurrentTrack() != null) {
                draggingProgress = true;
                previewSeconds = seekFromMouse(mouseX);
                BlockifyAudioPlayer.INSTANCE.seekToSeconds(previewSeconds);
                return true;
            }
            long now = System.currentTimeMillis();
            if (now - lastClickTime < 220) return true;
            lastClickTime = now;

            int topBarH = 26;
            int bottomPlayerH = bottomPlayerHeight();
            int leftSidebarW = Math.max(90, (int) (this.width * 0.18));
            int rightSidebarW = rightSidebarWidth();
            int centerW = this.width - leftSidebarW - rightSidebarW - 8;
            int centerX = leftSidebarW + 8;
            int centerY = topBarH + 2;

            if (mouseY <= topBarH) {
                int tabX = 65;
                if (mouseX >= tabX && mouseX <= tabX + 38) { currentTab = ViewTab.TRACKS; return true; }
                if (mouseX >= tabX + 42 && mouseX <= tabX + 86) { currentTab = ViewTab.ALBUMS; return true; }
                if (mouseX >= tabX + 90 && mouseX <= tabX + 144) { currentTab = ViewTab.PLAYLISTS; return true; }
                if (mouseX >= tabX + 148 && mouseX <= tabX + 200) { currentTab = ViewTab.LYRICS; return true; }
            }

            if (mouseX >= 4 && mouseX <= leftSidebarW && mouseY >= topBarH + 24 && mouseY <= topBarH + 44) {
                currentTab = ViewTab.TRACKS;
                loadTracks("", 0, "Catalogue officiel");
                return true;
            }
            if (mouseX >= 4 && mouseX <= leftSidebarW && mouseY >= topBarH + 48 && mouseY <= topBarH + 68) {
                currentTab = ViewTab.TRACKS;
                loadTracks("liked", 0, "Titres favoris");
                return true;
            }

            int cX = this.width / 2;
            int playY = playerTop();
            if (mouseY >= playY + 8 && mouseY <= playY + 30) {
                if (mouseX >= cX - 35 && mouseX <= cX - 15) {
                    BlockifyAudioPlayer.INSTANCE.prevTrack();
                    return true;
                } else if (mouseX >= cX - 10 && mouseX <= cX + 10) {
                    BlockifyAudioPlayer.INSTANCE.togglePlay();
                    return true;
                } else if (mouseX >= cX + 15 && mouseX <= cX + 35) {
                    BlockifyAudioPlayer.INSTANCE.nextTrack();
                    return true;
                }
            }

            if (mouseX >= this.width - 65 && mouseX <= this.width - 5
                    && mouseY >= playerTop() + 12 && mouseY < playerTop() + 28) {
                currentTab = (currentTab == ViewTab.LYRICS) ? ViewTab.TRACKS : ViewTab.LYRICS;
                return true;
            }

            if (mouseX >= this.width - 65 && mouseX <= this.width - 5
                    && mouseY >= playerTop() + 29 && mouseY <= playerTop() + 47) {
                BlockifyConfig.SHOW_SUBTITLES = !BlockifyConfig.SHOW_SUBTITLES;
                return true;
            }

            if (currentTab == ViewTab.TRACKS && mouseX >= centerX + 6 && mouseX <= centerX + centerW - 6) {
                int rowStartY = centerY + 46;
                int rowH = 18;
                List<BlockifyTrack> tracks = BlockifyAudioPlayer.INSTANCE.getCachedTracks();

                for (int i = trackScrollOffset; i < tracks.size(); i++) {
                    int rY = rowStartY + ((i - trackScrollOffset) * rowH);
                    if (rY > this.height - bottomPlayerH - 8) break;

                    if (mouseY >= rY && mouseY <= rY + rowH) {
                        BlockifyAudioPlayer.INSTANCE.play(tracks.get(i));
                        return true;
                    }
                }
            }

            if (currentTab == ViewTab.ALBUMS && mouseX >= centerX + 10 && mouseX <= centerX + centerW - 10) {
                int cardY = centerY + 28;
                for (int i = 0; i < cachedAlbums.size(); i++) {
                    if (mouseY >= cardY && mouseY <= cardY + 22) {
                        JsonObject alb = cachedAlbums.get(i).getAsJsonObject();
                        loadTracks("album", getInt(alb, "id", 0), "Album: " + getString(alb, "title", "Album"));
                        currentTab = ViewTab.TRACKS;
                        return true;
                    }
                    cardY += 26;
                }
            }

            if (currentTab == ViewTab.PLAYLISTS && mouseX >= centerX + 10 && mouseX <= centerX + centerW - 10) {
                int cardY = centerY + 28;
                for (int i = 0; i < cachedPlaylists.size(); i++) {
                    if (mouseY >= cardY && mouseY <= cardY + 22) {
                        JsonObject pl = cachedPlaylists.get(i).getAsJsonObject();
                        loadTracks("playlist", getInt(pl, "id", 0), "Playlist: " + getString(pl, "name", "Playlist"));
                        currentTab = ViewTab.TRACKS;
                        return true;
                    }
                    cardY += 26;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 && draggingVolume) {
            volumeFromMouse(mouseX);
            return true;
        }
        if (button == 0 && draggingProgress) {
            previewSeconds = seekFromMouse(mouseX);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && (draggingProgress || draggingVolume)) {
            if (draggingProgress) {
                previewSeconds = seekFromMouse(mouseX);
                BlockifyAudioPlayer.INSTANCE.seekToSeconds(previewSeconds);
            } else {
                volumeFromMouse(mouseX);
            }
            draggingProgress = false;
            draggingVolume = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (currentTab == ViewTab.LYRICS) {
            lyricsScrollOffset = Math.max(0, lyricsScrollOffset - (int) (delta * 16));
        } else {
            trackScrollOffset = Math.max(0, trackScrollOffset - (int) delta);
        }
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private String formatTime(int sec) {
        int m = sec / 60;
        int s = sec % 60;
        return String.format("%d:%02d", m, s);
    }

    private static String getString(JsonObject obj, String key, String fallback) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) return fallback;
        return obj.get(key).getAsString();
    }

    private static int getInt(JsonObject obj, String key, int fallback) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) return fallback;
        return obj.get(key).getAsInt();
    }
}