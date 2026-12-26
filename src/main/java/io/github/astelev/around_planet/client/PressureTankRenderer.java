package io.github.astelev.around_planet.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.astelev.around_planet.gas.PressureTankBlock;
import io.github.astelev.around_planet.gas.PressureTankBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

public final class PressureTankRenderer extends com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer<PressureTankBlockEntity> {
    private static final ResourceLocation ATLAS = TextureAtlas.LOCATION_BLOCKS;
    private static final RenderType TRANSLUCENT = RenderType.entityTranslucent(ATLAS);

    public PressureTankRenderer(BlockEntityRendererProvider.Context context) { super(context); }

    @Override
    protected void renderSafe(PressureTankBlockEntity be, float partial, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
        if (be.getBlockState().getValue(PressureTankBlock.TOP)) {
            pose.pushPose();
            pose.translate(0, .751, 0);
            pose.scale(1, .25f, 1);
            renderRotatingKineticBlock(be, shaft(Direction.Axis.Y), pose, buffers.getBuffer(RenderType.solid()), light);
            pose.popPose();
        }
        if (!be.isController()) return;

        double width = be.getWidth(), height = be.getHeight();
        double piston = .125 + (height - .375) * be.renderFraction(partial);
        var metal = sprite("minecraft:block/netherite_block");
        var iron = sprite("minecraft:block/iron_block");
        var solid = buffers.getBuffer(RenderType.entitySolid(ATLAS));
        box(solid, pose, metal, light, overlay, -1, 0, 0, 0, width, .125, width);
        box(solid, pose, metal, light, overlay, -1, 0, height - .125, 0, width, height, width);
        for (double x : new double[]{0, width - .125}) {
            for (double z : new double[]{0, width - .125}) {
                box(solid, pose, metal, light, overlay, -1, x, .125, z, x + .125, height - .125, z + .125);
            }
        }
        box(solid, pose, iron, light, overlay, -1, .0625, piston, .0625, width - .0625, piston + .125, width - .0625);
        box(solid, pose, iron, light, overlay, -1, width / 2 - .0625, piston + .125,
                width / 2 - .0625, width / 2 + .0625, height, width / 2 + .0625);

        // Glass and contents must share one sorted buffer. Separate translucent types let
        // the nearer liquid write depth before the far wall, hiding that wall completely.
        // entityTranslucent also renders the inward-facing side of the glass shell.
        var translucent = buffers.getBuffer(TRANSLUCENT);
        box(translucent, pose, sprite("minecraft:block/glass"), light, overlay, -1,
                .0625, .125, .0625, width - .0625, height - .125, width - .0625);
        if (!be.tank.isEmpty()) {
            var fluid = be.tank.getFluid();
            var extension = net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions.of(fluid.getFluidType());
            var texture = extension.getStillTexture(fluid);
            if (texture != null) {
                int color = 0x50000000 | (extension.getTintColor(fluid) & 0xffffff);
                box(translucent, pose, Minecraft.getInstance().getTextureAtlas(ATLAS).apply(texture), light, overlay,
                        color, .125, .125, .125, width - .125, piston, width - .125);
            }
        }
    }

    private static TextureAtlasSprite sprite(String id) {
        return Minecraft.getInstance().getTextureAtlas(ATLAS).apply(ResourceLocation.parse(id));
    }

    /** Tile at world-block intervals, clipping the last tile instead of stretching its UVs. */
    private static void box(VertexConsumer out, PoseStack pose, TextureAtlasSprite sprite, int light,
            int overlay, int color, double x0, double y0, double z0, double x1, double y1, double z1) {
        if (x1 <= x0 || y1 <= y0 || z1 <= z0) return;
        for (Direction side : Direction.values()) {
            double u0 = side.getAxis() == Direction.Axis.X ? z0 : x0;
            double u1 = side.getAxis() == Direction.Axis.X ? z1 : x1;
            double v0 = side.getAxis() == Direction.Axis.Y ? z0 : y0;
            double v1 = side.getAxis() == Direction.Axis.Y ? z1 : y1;
            for (int tileU = (int)Math.floor(u0); tileU < Math.ceil(u1); tileU++) {
                for (int tileV = (int)Math.floor(v0); tileV < Math.ceil(v1); tileV++) {
                    double a = Math.max(u0, tileU), b = Math.min(u1, tileU + 1);
                    double c = Math.max(v0, tileV), d = Math.min(v1, tileV + 1);
                    double[][] vertices = switch (side) {
                        case NORTH -> new double[][]{{b,c,z0},{a,c,z0},{a,d,z0},{b,d,z0}};
                        case SOUTH -> new double[][]{{a,c,z1},{b,c,z1},{b,d,z1},{a,d,z1}};
                        case WEST -> new double[][]{{x0,c,a},{x0,c,b},{x0,d,b},{x0,d,a}};
                        case EAST -> new double[][]{{x1,c,b},{x1,c,a},{x1,d,a},{x1,d,b}};
                        case DOWN -> new double[][]{{a,y0,c},{b,y0,c},{b,y0,d},{a,y0,d}};
                        case UP -> new double[][]{{a,y1,d},{b,y1,d},{b,y1,c},{a,y1,c}};
                    };
                    for (var vertex : vertices) {
                        double u = (side.getAxis() == Direction.Axis.X ? vertex[2] : vertex[0]) - tileU;
                        double v = (side.getAxis() == Direction.Axis.Y ? vertex[2] : vertex[1]) - tileV;
                        float textureU = (float)(sprite.getU0() + (sprite.getU1() - sprite.getU0()) * u);
                        float textureV = (float)(sprite.getV0() + (sprite.getV1() - sprite.getV0()) * (1 - v));
                        out.addVertex(pose.last().pose(), (float)vertex[0], (float)vertex[1], (float)vertex[2])
                                .setColor(color).setUv(textureU, textureV).setOverlay(overlay).setLight(light)
                                .setNormal(pose.last(), side.getStepX(), side.getStepY(), side.getStepZ());
                    }
                }
            }
        }
    }
}
