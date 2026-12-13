package com.haddonfield;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

public class HaddonfieldClient implements ClientModInitializer {
    private static final Identifier MOON = Identifier.ofVanilla("textures/environment/moon_phases.png");
    private static final Identifier MYERS_SKIN = Identifier.of("haddonfield_horror", "textures/entity/michael_myers.png");

    @Override public void onInitializeClient() {
        EntityRendererRegistry.register(HaddonfieldMod.MICHAEL_MYERS, ctx ->
            new BipedEntityRenderer<MichaelMyersEntity, BipedEntityModel<MichaelMyersEntity>>(
                ctx, new BipedEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER)), 0.5f) {
                { this.addFeature(new HeldItemFeatureRenderer<>(this, ctx.getHeldItemRenderer())); }
                @Override public Identifier getTexture(MichaelMyersEntity entity) { return MYERS_SKIN; }
            }
        );

        ClientTickEvents.END_CLIENT_TICK.register(c -> {
            if (c.world == null || c.player == null || c.isPaused()) return;
            for (int i = 0; i < 4; i++) {
                double px = c.player.getX() + (c.world.random.nextDouble() - 0.5) * 24.0;
                double py = c.player.getY() + 0.4 + c.world.random.nextDouble() * 5.5;
                double pz = c.player.getZ() + (c.world.random.nextDouble() - 0.5) * 24.0;
                var leaf = (i % 2 == 0) ? Blocks.ACACIA_LEAVES.getDefaultState() : Blocks.OAK_LEAVES.getDefaultState();
                c.world.addParticle(new BlockStateParticleEffect(ParticleTypes.BLOCK, leaf), px, py, pz, 0.35, -0.02, 0.18);
            }
        });

        WorldRenderEvents.AFTER_ENTITIES.register(ctx -> {
            var m = ctx.matrixStack();
            if (MinecraftClient.getInstance().world == null || m == null) return;

            RenderSystem.setShaderFogStart(5.0f);
            RenderSystem.setShaderFogEnd(48.0f);
            RenderSystem.setShaderFogColor(0.05f, 0.04f, 0.09f, 1.0f);

            m.push();
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-90.0f));
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(42.0f));
            Matrix4f mat = m.peek().getPositionMatrix();
            float s = 46.0f, d = 140.0f;

            var buf = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
            buf.vertex(mat, -s, d, -s).texture(0f, 0f).color(255, 225, 170, 255);
            buf.vertex(mat, s, d, -s).texture(0.25f, 0f).color(255, 225, 170, 255);
            buf.vertex(mat, s, d, s).texture(0.25f, 0.5f).color(255, 225, 170, 255);
            buf.vertex(mat, -s, d, s).texture(0f, 0.5f).color(255, 225, 170, 255);

            RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
            RenderSystem.setShaderTexture(0, MOON);
            RenderSystem.enableBlend();
            RenderSystem.enableDepthTest();
            RenderSystem.blendFuncSeparate(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE, GlStateManager.SrcFactor.ONE, GlStateManager.DstFactor.ZERO);
            RenderSystem.depthMask(false);
            BufferRenderer.drawWithGlobalProgram(buf.end());
            RenderSystem.depthMask(true);
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            m.pop();
        });
    }
}
