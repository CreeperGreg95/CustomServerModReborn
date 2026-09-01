package com.creepergreg.mmcustomservermod.client.model;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.model.Model;
import net.minecraft.client.renderer.model.ModelRenderer;

public class PanneauDirectionModel extends Model {
    private final ModelRenderer lame1;
    private final ModelRenderer lame2;
    private final ModelRenderer lame3;
    private final ModelRenderer cartouche;

    public PanneauDirectionModel() {
        super(RenderType::entityCutout);
        this.texWidth = 64;
        this.texHeight = 64;

        // --- Lame 1 Ligne (Hauteur 8) ---
        this.lame1 = new ModelRenderer(this);
        this.lame1.setPos(0.0F, 0.0F, 0.0F);
        // Corps
        this.lame1.texOffs(0, 0).addBox(-9.0F, 4.0F, -1.0F, 16.0F, 8.0F, 1.0F, 0.0F, false);
        // Pointe flèche
        ModelRenderer pointe1 = new ModelRenderer(this);
        pointe1.setPos(7.0F, 8.0F, -0.5F);
        pointe1.zRot = 0.7853982F; // 45° en radians
        pointe1.texOffs(34, 0).addBox(-2.825F, -2.825F, -0.5F, 5.65F, 5.65F, 1.0F, 0.0F, false);
        this.lame1.addChild(pointe1);
        // Rail dos
        this.lame1.texOffs(0, 32).addBox(-9.0F, 7.0F, 0.0F, 18.0F, 2.0F, 0.5F, 0.0F, false);

        // --- Lame 2 Lignes (Hauteur 12) ---
        this.lame2 = new ModelRenderer(this);
        this.lame2.setPos(0.0F, 0.0F, 0.0F);
        this.lame2.texOffs(0, 9).addBox(-9.0F, 2.0F, -1.0F, 16.0F, 12.0F, 1.0F, 0.0F, false);
        ModelRenderer pointe2 = new ModelRenderer(this);
        pointe2.setPos(7.0F, 8.0F, -0.5F);
        pointe2.zRot = 0.7853982F;
        pointe2.texOffs(34, 12).addBox(-4.24F, -4.24F, -0.5F, 8.48F, 8.48F, 1.0F, 0.0F, false);
        this.lame2.addChild(pointe2);
        this.lame2.texOffs(0, 32).addBox(-9.0F, 4.0F, 0.0F, 18.0F, 2.0F, 0.5F, 0.0F, false);
        this.lame2.texOffs(0, 32).addBox(-9.0F, 10.0F, 0.0F, 18.0F, 2.0F, 0.5F, 0.0F, false);

        // --- Lame 3 Lignes (Hauteur 16) ---
        this.lame3 = new ModelRenderer(this);
        this.lame3.setPos(0.0F, 0.0F, 0.0F);
        this.lame3.texOffs(0, 22).addBox(-9.0F, 0.0F, -1.0F, 16.0F, 16.0F, 1.0F, 0.0F, false);
        ModelRenderer pointe3 = new ModelRenderer(this);
        pointe3.setPos(7.0F, 8.0F, -0.5F);
        pointe3.zRot = 0.7853982F;
        pointe3.texOffs(34, 29).addBox(-5.65F, -5.65F, -0.5F, 11.3F, 11.3F, 1.0F, 0.0F, false);
        this.lame3.addChild(pointe3);
        this.lame3.texOffs(0, 32).addBox(-9.0F, 3.0F, 0.0F, 18.0F, 2.0F, 0.5F, 0.0F, false);
        this.lame3.texOffs(0, 32).addBox(-9.0F, 11.0F, 0.0F, 18.0F, 2.0F, 0.5F, 0.0F, false);

        // --- Cartouche indépendant ---
        this.cartouche = new ModelRenderer(this);
        this.cartouche.setPos(0.0F, 0.0F, 0.0F);
        this.cartouche.texOffs(0, 40).addBox(-5.0F, -4.0F, -1.0F, 10.0F, 4.0F, 1.0F, 0.0F, false);
    }

    @Override
    public void renderToBuffer(MatrixStack matrixStack, IVertexBuilder buffer, int packedLight, int packedOverlay, float r, float g, float b, float a) {
        // Rendu par défaut (1 ligne)
        this.lame1.render(matrixStack, buffer, packedLight, packedOverlay, r, g, b, a);
    }

    public void renderLame(int lineCount, MatrixStack matrixStack, IVertexBuilder buffer, int packedLight, int packedOverlay) {
        if (lineCount == 1) {
            this.lame1.render(matrixStack, buffer, packedLight, packedOverlay, 1.0F, 1.0F, 1.0F, 1.0F);
        } else if (lineCount == 2) {
            this.lame2.render(matrixStack, buffer, packedLight, packedOverlay, 1.0F, 1.0F, 1.0F, 1.0F);
        } else {
            this.lame3.render(matrixStack, buffer, packedLight, packedOverlay, 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    public void renderCartouche(MatrixStack matrixStack, IVertexBuilder buffer, int packedLight, int packedOverlay) {
        this.cartouche.render(matrixStack, buffer, packedLight, packedOverlay, 1.0F, 1.0F, 1.0F, 1.0F);
    }
}