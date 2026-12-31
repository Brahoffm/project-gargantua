package com.daworld.nexus.client;

import com.daworld.nexus.Look;
import com.daworld.nexus.Nexus;
import com.daworld.nexus.Towers;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;
import org.joml.Vector3f;

import java.io.DataInputStream;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** A drawn shape: flat faces with a texture each. Made by tools/nexus/export.py. */
final class Mesh {
    /** paint: -1 none, 0 body, 1 trim, 2 lights */
    record Face(TextureAtlasSprite tex, int paint, boolean glow, int cx, int cy, int cz, float[] v, float nx, float ny, float nz) { }
    final List<Face> faces = new ArrayList<>(); private static final Map<String, Mesh> ALL = new ConcurrentHashMap<>(); private static final Map<Integer, Map<Long, List<BakedQuad>>> BAKED = new ConcurrentHashMap<>();
    static void forget() { ALL.clear(); BAKED.clear(); }
    static Mesh of(String name) { return ALL.computeIfAbsent(name, Mesh::new); }
    private Mesh(String name) {
        var atlas = Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS); var paint = atlas.getSprite(Nexus.rl("block/paint"));
        try (DataInputStream in = new DataInputStream(new java.io.BufferedInputStream(Minecraft.getInstance().getResourceManager().open(Nexus.rl("mesh/" + name + ".bin"))))) {
            int t = in.readUnsignedShort(); TextureAtlasSprite[] s = new TextureAtlasSprite[t]; int[] p = new int[t]; for (int i = 0; i < t; i++) { String q = in.readUTF(); p[i] = q.startsWith("#") ? q.charAt(1) - '0' : -1; s[i] = p[i] >= 0 ? paint : atlas.getSprite(ResourceLocation.parse(q)); }
            for (int n = in.readInt(); n > 0; n--) {
                int k = in.readUnsignedByte(); boolean g = in.readBoolean(); int cx = in.readByte(), cy = in.readByte(), cz = in.readByte(); float[] v = new float[20]; for (int i = 0; i < 20; i++) v[i] = in.readShort() / (i % 5 < 3 ? 1000f : 16384f);
                Vector3f a = new Vector3f(v[5] - v[0], v[6] - v[1], v[7] - v[2]), b = new Vector3f(v[15] - v[0], v[16] - v[1], v[17] - v[2]), m = a.cross(b); if (m.lengthSquared() < 1e-12) continue; m.normalize(); faces.add(new Face(s[k], p[k], g, cx, cy, cz, v, m.x, m.y, m.z));
            }
        } catch (IOException e) { Nexus.LOG.error("The drawing {} could not be read", name, e); }
    }
    static float shade(float x, float y, float z) { return Math.min(1, x * x * .6f + y * y * (3 + y) / 4 + z * z * .8f); }

    /** draws it at once: drones, cores and the little towers in the menu */
    void draw(PoseStack p, VertexConsumer b, int light, int body, int trim, int lamps, float bright) {
        var e = p.last(); for (Face f : faces) {
            int c = f.paint < 0 ? 0xFFFFFF : f.paint == 0 ? body : f.paint == 1 ? trim : lamps; float s = f.glow ? 1 : shade(f.nx, f.ny, f.nz) * bright; int col = 0xFF000000 | (int) ((c >> 16 & 255) * s) << 16 | (int) ((c >> 8 & 255) * s) << 8 | (int) ((c & 255) * s), l = f.glow ? LightTexture.FULL_BRIGHT : light; float[] v = f.v;
            for (int i = 0; i < 20; i += 5) b.addVertex(e, v[i], v[i + 1], v[i + 2]).setColor(col).setUv(f.tex.getU(v[i + 3]), f.tex.getV(v[i + 4])).setOverlay(OverlayTexture.NO_OVERLAY).setLight(l).setNormal(e, f.nx, f.ny, f.nz);
        }
    }
    static void drone(PoseStack p, VertexConsumer b, Look l, int job, int light) { of("drone_" + Look.HULLS[l.hull()] + "_" + Look.JOBS[job]).draw(p, b, light, Look.PAINT[l.body()], Look.PAINT[l.trim()], Look.LIGHT[l.lights()], 1); }

    /** the faces of a tower, given to the blocks they lie in, turned the way the tower looks */
    static Map<Long, List<BakedQuad>> tower(int level, int style, Direction f) {
        return BAKED.computeIfAbsent(((level - 1) * 4 + style) * 4 + f.get2DDataValue(), k -> {
            Map<Long, List<BakedQuad>> m = new HashMap<>(); float[] sx = turn(1, 0, f), sz = turn(0, 1, f);
            for (Face q : of("tower_" + level + "_" + style).faces) {
                Vec3i c = Towers.turn(q.cx, q.cy, q.cz, f); float nx = q.nx * sx[0] + q.nz * sz[0], nz = q.nx * sx[1] + q.nz * sz[1]; var b = new QuadBakingVertexConsumer(); b.setSprite(q.tex); b.setDirection(Direction.getNearest(nx, q.ny, nz)); b.setTintIndex(q.paint); b.setShade(!q.glow); b.setHasAmbientOcclusion(false);
                for (int i = 0; i < 20; i += 5) { float x = q.v[i], z = q.v[i + 2]; b.addVertex(x * sx[0] + z * sz[0] - c.getX() + .5f, q.v[i + 1] - c.getY(), x * sx[1] + z * sz[1] - c.getZ() + .5f).setColor(-1).setUv(q.tex.getU(q.v[i + 3]), q.tex.getV(q.v[i + 4])).setLight(q.glow ? LightTexture.FULL_BRIGHT : 0).setNormal(nx, q.ny, nz); }
                m.computeIfAbsent(net.minecraft.core.BlockPos.asLong(c.getX(), c.getY(), c.getZ()), z -> new ArrayList<>()).add(b.bakeQuad());
            } return m;
        });
    }
    static float[] turn(float x, float z, Direction f) { return switch (f) { case NORTH -> new float[]{-x, -z}; case EAST -> new float[]{z, -x}; case WEST -> new float[]{-z, x}; default -> new float[]{x, z}; }; }
}
