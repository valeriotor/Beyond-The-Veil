package com.valeriotor.beyondtheveil.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.Musics;
import org.joml.Matrix4f;

public class ClientUtil {

    public static void blit(ResourceLocation pAtlasLocation, float pX, float pY, float pWidth, float pHeight, float pUOffset, float pVOffset, float pUWidth, float pVHeight, int pTextureWidth, int pTextureHeight, PoseStack poseStack) {
        blit(pAtlasLocation, pX, pX + pWidth, pY, pY + pHeight, 0, pUWidth, pVHeight, pUOffset, pVOffset, pTextureWidth, pTextureHeight, poseStack);
    }

    public static void blit(ResourceLocation pAtlasLocation, float pX, float pY, float pUOffset, float pVOffset, int pWidth, int pHeight, int pTextureWidth, int pTextureHeight, PoseStack poseStack) {
        blit(pAtlasLocation, pX, pY, pWidth, pHeight, pUOffset, pVOffset, pWidth, pHeight, pTextureWidth, pTextureHeight, poseStack);
    }

    static void blit(ResourceLocation pAtlasLocation, float pX1, float pX2, float pY1, float pY2, int pBlitOffset, float pUWidth, float pVHeight, float pUOffset, float pVOffset, int pTextureWidth, int pTextureHeight, PoseStack poseStack) {
        innerBlit(pAtlasLocation, pX1, pX2, pY1, pY2, pBlitOffset, (pUOffset + 0.0F) / (float) pTextureWidth, (pUOffset + (float) pUWidth) / (float) pTextureWidth, (pVOffset + 0.0F) / (float) pTextureHeight, (pVOffset + (float) pVHeight) / (float) pTextureHeight, poseStack);
    }

    static void innerBlit(ResourceLocation pAtlasLocation, float pX1, float pX2, float pY1, float pY2, int pBlitOffset, float pMinU, float pMaxU, float pMinV, float pMaxV, PoseStack poseStack) {
        RenderSystem.setShaderTexture(0, pAtlasLocation);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        Matrix4f matrix4f = poseStack.last().pose();
        BufferBuilder bufferbuilder = Tesselator.getInstance().getBuilder();
        bufferbuilder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        bufferbuilder.vertex(matrix4f, (float) pX1, (float) pY1, (float) pBlitOffset).uv(pMinU, pMinV).endVertex();
        bufferbuilder.vertex(matrix4f, (float) pX1, (float) pY2, (float) pBlitOffset).uv(pMinU, pMaxV).endVertex();
        bufferbuilder.vertex(matrix4f, (float) pX2, (float) pY2, (float) pBlitOffset).uv(pMaxU, pMaxV).endVertex();
        bufferbuilder.vertex(matrix4f, (float) pX2, (float) pY1, (float) pBlitOffset).uv(pMaxU, pMinV).endVertex();
        BufferUploader.drawWithShader(bufferbuilder.end());
    }

    public static void stopMusic() { // I should just use a transformer here tbh but eh who cares
        if (Minecraft.getInstance().getMusicManager().isPlayingMusic(Musics.MENU) ||
                Minecraft.getInstance().getMusicManager().isPlayingMusic(Musics.CREATIVE) ||
                Minecraft.getInstance().getMusicManager().isPlayingMusic(Musics.CREDITS) ||
                Minecraft.getInstance().getMusicManager().isPlayingMusic(Musics.END_BOSS) ||
                Minecraft.getInstance().getMusicManager().isPlayingMusic(Musics.END) ||
                Minecraft.getInstance().getMusicManager().isPlayingMusic(Musics.UNDER_WATER) ||
                Minecraft.getInstance().getMusicManager().isPlayingMusic(Musics.GAME)) {
            Minecraft.getInstance().getMusicManager().stopPlaying(); // the reason the if is needed is because this method does delay+=100 every time
        }
    }
}
