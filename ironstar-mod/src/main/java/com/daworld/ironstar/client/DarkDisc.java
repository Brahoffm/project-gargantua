package com.daworld.ironstar.client;

import com.daworld.ironstar.IronStar;
import com.daworld.ironstar.ship.Yard;
import com.daworld.ironstar.world.Belt;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.CompassItemPropertyFunction;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.CompassItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Something round and dark in the sky of the belt, where no stars are. It is bigger each time a player has done what it waits for. */
public final class DarkDisc {
    private static final ResourceLocation RING = IronStar.rl("textures/environment/dark_ring.png"); private static final float[] SIZE = {2.6f, 11, 27}, HIGH = {24, 20, 25}; private static int stage; private static float size = SIZE[0], high = HIGH[0], light;
    public static void told(int s) { stage = Mth.clamp(s, 0, 2); }
    static int stage() { return stage; }
    /** after the stars and before the planet; the pose already looks the right way */
    static void draw(PoseStack p, float t) {
        size += (SIZE[stage] - size) * .004f; high += (HIGH[stage] - high) * .004f; light += ((stage > 0 ? 1 : 0) - light) * .004f; if (Minecraft.getInstance().screen == null && Boolean.getBoolean("ironstar.disc")) { size = SIZE[stage]; high = HIGH[stage]; light = stage > 0 ? 1 : 0; }
        Vec3 d = Yard.DISC; float e = high * Mth.DEG_TO_RAD; Vector3f m = new Vector3f((float) d.x * Mth.cos(e), Mth.sin(e), (float) d.z * Mth.cos(e)).mul(98), r = new Vector3f((float) -d.z, 0, (float) d.x), u = new Vector3f(r).cross(new Vector3f(m).normalize()); Matrix4f at = p.last().pose();
        RenderSystem.enableBlend(); RenderSystem.defaultBlendFunc(); RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorShader); BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR); b.addVertex(at, m.x, m.y, m.z).setColor(0xFF000000);
        for (int k = 0; k <= 48; k++) { float a = k * Mth.TWO_PI / 48, c = Mth.cos(a) * size, s = Mth.sin(a) * size; b.addVertex(at, m.x + r.x * c + u.x * s, m.y + r.y * c + u.y * s, m.z + r.z * c + u.z * s).setColor(0xFF000000); } BufferUploader.drawWithShader(b.buildOrThrow());
        float f = Math.max(.12f, light) * (.88f + .12f * Mth.sin(t * .02f)), w = size * 2; RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionTexColorShader); RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE); RenderSystem.setShaderTexture(0, RING); b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR); int c = (int) (255 * f) << 24 | 0xFFFFFF;
        for (int[] q : new int[][]{{-1, -1}, {1, -1}, {1, 1}, {-1, 1}}) b.addVertex(at, m.x * .99f + (r.x * q[0] + u.x * q[1]) * w, m.y * .99f + (r.y * q[0] + u.y * q[1]) * w, m.z * .99f + (r.z * q[0] + u.z * q[1]) * w).setUv(q[0] * .5f + .5f, .5f - q[1] * .5f).setColor(c); BufferUploader.drawWithShader(b.buildOrThrow()); RenderSystem.defaultBlendFunc();
    }
    /** on the belt, where a compass has nothing to point to, it leans towards the disc */
    static void compass() {
        ItemProperties.register(Items.COMPASS, ResourceLocation.withDefaultNamespace("angle"), new CompassItemPropertyFunction((l, i, e) -> { var t = i.get(DataComponents.LODESTONE_TRACKER); if (t != null) return t.target().orElse(null); return stage > 0 && Belt.here(l) ? GlobalPos.of(l.dimension(), net.minecraft.core.BlockPos.containing(e.position().add(Yard.DISC.scale(10_000)))) : CompassItem.getSpawnPosition(l); }));
    }
    private DarkDisc() { }
}
