/*
 * This file is part of Gottsch Books.
 * Copyright (c) 2026 Mark Gottschling (gottsch)
 *
 * Gottsch Books is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Gottsch Books is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Gottsch Books.  If not, see <http://www.gnu.org/licenses/lgpl>.
 */
package mod.gottsch.neo.gottschbooks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mod.gottsch.neo.gottschbooks.GottschBooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * How far a mob's model reaches above and below its feet, in blocks. A hitbox says nothing about antlers, branches or
 * a tall hat, so the mob is rendered once into a collector that draws nothing and only notes each vertex's height.
 *
 * @param bottom the lowest point, 0 or less
 * @param top the highest point, at least the hitbox's height
 *
 * @author Mark Gottschling on 10/28/2026
 */
record ModelHeight(float bottom, float top) {

    float span() {
        return top - bottom;
    }

    static ModelHeight of(LivingEntity entity) {
        Heights heights = new Heights();
        try {
            measure(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity), entity, heights);
        } catch (RuntimeException e) {
            // a renderer that wants more than this offers: the hitbox will do
            GottschBooks.LOGGER.debug("couldn't measure {}'s model", entity.getType(), e);
        }
        if (heights.min > heights.max) {
            return new ModelHeight(0F, entity.getBbHeight());
        }
        return new ModelHeight(Math.min(0F, heights.min), Math.max(entity.getBbHeight(), heights.max));
    }

    private static <S extends EntityRenderState> void measure(EntityRenderer<? super LivingEntity, S> renderer, LivingEntity entity,
                                                              Heights heights) {
        renderer.submit(renderer.createRenderState(entity, 1F), new PoseStack(), new Collector(heights), new CameraRenderState());
    }

    /** passes each model, part and item submitted to {@code heights}; shadows, names, flames and leashes don't count */
    private record Collector(Heights heights) implements SubmitNodeCollector {
        private static final int LIGHT = LightCoordsUtil.FULL_BRIGHT, OVERLAY = OverlayTexture.NO_OVERLAY;

        private void quads(PoseStack pose, List<BakedQuad> quads) {
            for (BakedQuad quad : quads) {
                for (int i = 0; i < 4; i++) {
                    heights.addVertex(pose.last(), quad.position(i));
                }
            }
        }

        private void parts(PoseStack pose, List<BlockStateModelPart> parts) {
            for (BlockStateModelPart part : parts) {
                quads(pose, part.getQuads(null));
                for (Direction side : Direction.values()) {
                    quads(pose, part.getQuads(side));
                }
            }
        }

        @Override
        public OrderedSubmitNodeCollector order(int order) {
            return this;
        }

        @Override
        public <S> void submitModel(Model<? super S> model, S state, PoseStack pose, RenderType type, int light, int overlay,
                                    int color, @Nullable TextureAtlasSprite sprite, int outline,
                                    ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
            model.setupAnim(state);
            model.renderToBuffer(pose, heights, LIGHT, OVERLAY);
        }

        @Override
        public void submitModelPart(ModelPart part, PoseStack pose, RenderType type, int light, int overlay,
                                    @Nullable TextureAtlasSprite sprite, boolean sheeted, boolean foil, int color,
                                    ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling, int outline) {
            part.render(pose, heights, LIGHT, OVERLAY);
        }

        @Override
        public void submitBlockModel(PoseStack pose, RenderType type, List<BlockStateModelPart> parts, int[] tints, int light,
                                     int overlay, int outline) {
            parts(pose, parts);
        }

        @Override
        public void submitMultiLayerBlockModel(PoseStack pose, List<BlockStateModelPart> parts, boolean translucent, int[] tints,
                                               int light, int overlay, int outline) {
            parts(pose, parts);
        }

        @Override
        public void submitItem(PoseStack pose, ItemDisplayContext context, int light, int overlay, int outline, int[] tints,
                               List<BakedQuad> quads, ItemStackRenderState.FoilType foil) {
            quads(pose, quads);
        }

        @Override
        public void submitCustomGeometry(PoseStack pose, RenderType type, CustomGeometryRenderer renderer) {
            renderer.render(pose.last(), heights);
        }

        @Override
        public void submitShadow(PoseStack pose, float radius, List<EntityRenderState.ShadowPiece> pieces) {}

        @Override
        public void submitNameTag(PoseStack pose, @Nullable Vec3 at, int offset, Component name, boolean seeThrough, int light,
                                  double distance, CameraRenderState camera) {}

        @Override
        public void submitText(PoseStack pose, float x, float y, FormattedCharSequence text, boolean shadow, Font.DisplayMode mode,
                               int light, int color, int background, int outline) {}

        @Override
        public void submitFlame(PoseStack pose, EntityRenderState state, Quaternionf rotation) {}

        @Override
        public void submitLeash(PoseStack pose, EntityRenderState.LeashState leash) {}

        @Override
        public void submitMovingBlock(PoseStack pose, MovingBlockRenderState block) {}

        @Override
        public void submitBreakingBlockModel(PoseStack pose, BlockStateModel model, long seed, int progress) {}

        @Override
        public void submitParticleGroup(ParticleGroupRenderer particles) {}
    }

    /** a buffer that keeps only the lowest and highest vertex */
    private static final class Heights implements VertexConsumer {
        float min = Float.MAX_VALUE, max = -Float.MAX_VALUE;

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            min = Math.min(min, y);
            max = Math.max(max, y);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int color) {
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float normalX, float normalY, float normalZ) {
            return this;
        }
    }
}
