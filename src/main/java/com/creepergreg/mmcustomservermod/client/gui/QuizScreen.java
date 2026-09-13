package com.creepergreg.mmcustomservermod.client.gui;

import com.creepergreg.mmcustomservermod.network.SubmitQuizAnswerPacket;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;

public class QuizScreen extends Screen {

    private final int questionId;
    private final String question;
    private final String[] options;
    private final int reward;

    private static final float TOTAL_TIME = 10.0f;
    private long startTime;
    private boolean answered = false;

    // Dimensions du panneau central
    private final int cardWidth = 320;
    private final int cardHeight = 220;

    public QuizScreen(ITextComponent title, int questionId, String question, String[] options, int reward) {
        super(title);
        this.questionId = questionId;
        this.question = question;
        this.options = options;
        this.reward = reward;
    }

    @Override
    protected void init() {
        super.init();
        this.startTime = System.currentTimeMillis();

        int left = (this.width - cardWidth) / 2;
        int top = (this.height - cardHeight) / 2;

        // Position des boutons de réponse (4 choix empilés)
        int btnY = top + 90;
        for (int i = 0; i < options.length; i++) {
            final int choiceIndex = i + 1;
            char letter = (char) ('A' + i);
            String label = letter + ". " + options[i];

            this.addButton(new Button(left + 20, btnY + (i * 26), cardWidth - 40, 20, new StringTextComponent(label), (btn) -> {
                sendAnswer(choiceIndex);
            }));
        }
    }

    private void sendAnswer(int choice) {
        if (answered) return;
        answered = true;

        float duration = (System.currentTimeMillis() - startTime) / 1000.0f;

        com.creepergreg.mmcustomservermod.network.ModNetwork.CHANNEL.sendToServer(
                new SubmitQuizAnswerPacket(choice, duration)
        );

        this.onClose();
    }

    @Override
    public void tick() {
        super.tick();
        float elapsed = (System.currentTimeMillis() - startTime) / 1000.0f;
        // Si le temps est dépassé, auto-soumission (choice = 0)
        if (elapsed >= TOTAL_TIME && !answered) {
            sendAnswer(0);
        }
    }

    @Override
    public void render(MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        // 1. Assombrir l'arrière-plan du jeu
        this.renderBackground(matrixStack);

        int left = (this.width - cardWidth) / 2;
        int top = (this.height - cardHeight) / 2;

        // 2. Boîte principale (Thème sombre #121826)
        fill(matrixStack, left, top, left + cardWidth, top + cardHeight, 0xF2121826);
        // Bordure subtile
        fill(matrixStack, left - 1, top - 1, left + cardWidth + 1, top, 0xFF2A344A);
        fill(matrixStack, left - 1, top + cardHeight, left + cardWidth + 1, top + cardHeight + 1, 0xFF2A344A);
        fill(matrixStack, left - 1, top, left, top + cardHeight, 0xFF2A344A);
        fill(matrixStack, left + cardWidth, top, left + cardWidth + 1, top + cardHeight, 0xFF2A344A);

        // 3. En-tête : Titre & Badge Récompense
        drawString(matrixStack, this.font, "§6§lDÉFI DU JOUR", left + 20, top + 16, 0xFFFFFF);

        // Icône d'émeraude + texte de gain
        this.itemRenderer.renderGuiItem(new ItemStack(Items.EMERALD), left + cardWidth - 75, top + 12);
        drawString(matrixStack, this.font, "§a+" + reward, left + cardWidth - 55, top + 17, 0x10B981);

        // 4. Barre du Chronomètre (10 secondes)
        float elapsed = (System.currentTimeMillis() - startTime) / 1000.0f;
        float remaining = Math.max(0.0f, TOTAL_TIME - elapsed);
        float progress = remaining / TOTAL_TIME;

        int barTrackWidth = cardWidth - 40;
        int barFillWidth = (int) (barTrackWidth * progress);

        // Fond de la barre
        fill(matrixStack, left + 20, top + 34, left + 20 + barTrackWidth, top + 37, 0xFF222838);

        // Couleur changeante : Vert -> Jaune -> Rouge (< 3s)
        int barColor = (remaining <= 3.0f) ? 0xFFEF4444 : (remaining <= 5.0f ? 0xFFF59E0B : 0xFF10B981);
        fill(matrixStack, left + 20, top + 34, left + 20 + barFillWidth, top + 37, barColor);

        // Décompte texte
        String timerText = String.format("⏱ %.1fs", remaining);
        drawString(matrixStack, this.font, timerText, left + cardWidth - 50, top + 42, barColor);

        // 5. Intitulé de la Question (retour à la ligne automatique)
        this.font.drawWordWrap(new StringTextComponent("§f" + question), left + 20, top + 52, cardWidth - 40, 0xFFFFFF);

        // 6. Rendu des boutons
        super.render(matrixStack, mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean isPauseScreen() {
        return false; // Le jeu continue en arrière-plan (serveur multijoueur)
    }
}