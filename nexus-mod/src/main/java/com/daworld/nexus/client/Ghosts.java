package com.daworld.nexus.client;

import com.daworld.nexus.*;
import com.daworld.nexus.build.Plan;
import com.daworld.nexus.build.Site;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;

import java.util.*;

/** What is still to be built, in blue, and the frame of a scan. Each building is one drawing that is made anew only when something changed. */
final class Ghosts {
    record At(UUID nexus, UUID id, String plan, BlockPos at, Rotation turn, boolean down, boolean rests, Look look, int crew, long[] latest) { }
    static List<At> sites = List.of(); private static final Map<String, Plan> PLANS = new HashMap<>(); private static final Map<String, Long> ASKED = new HashMap<>(); private static final Map<String, Shape> SHAPES = new HashMap<>();
    /** a drawing that lies ready on the graphics card */
    static final class Shape { VertexBuffer b; int faces, all; long made; boolean used; void close() { if (b != null) b.close(); b = null; } }

    static void got(Net.World w) {
        switch (w.what()) {
            case "sites" -> { List<At> l = new ArrayList<>(); for (Tag x : w.t().getList("all", 10)) { CompoundTag t = (CompoundTag) x; l.add(new At(t.getUUID("nexus"), t.getUUID("id"), t.getString("plan"), BlockPos.of(t.getLong("at")), Rotation.values()[t.getInt("turn") & 3], t.getBoolean("down"), t.getBoolean("rests"), Look.load(t.getCompound("look"), Look.FIRST[2]), Math.clamp(t.getInt("crew"), 1, 8), t.getLongArray("latest"))); } sites = l; }
            case "plan" -> { Plan p = Plan.load(w.t()); PLANS.put(p.id, p); } case "home" -> Drones.home(BlockPos.of(w.t().getLong("at")), w.t().getInt("job")); default -> { }
        }
    }
    /** the plan, or null until it has come */
    static Plan plan(UUID nexus, String id) { Plan p = PLANS.get(id); if (p != null) return p; long now = net.minecraft.Util.getMillis(); if (now - ASKED.getOrDefault(id, 0L) > 1500 && Minecraft.getInstance().getConnection() != null) { ASKED.put(id, now); PacketDistributor.sendToServer(new Net.Want(nexus, id)); } return null; }
    static void init() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> { if (Minecraft.getInstance().level == null && (!PLANS.isEmpty() || !sites.isEmpty() || !SHAPES.isEmpty())) { PLANS.clear(); ASKED.clear(); sites = List.of(); SHAPES.values().forEach(Shape::close); SHAPES.clear(); } });
        NeoForge.EVENT_BUS.addListener(Ghosts::draw);
    }
    /** only the faces one can see from outside; blue for the world, in their own colours for the menu */
    static Shape make(Plan p, Rotation turn, BlockPos at, boolean blue) {
        Shape s = new Shape(); s.made = net.minecraft.Util.getMillis(); var mc = Minecraft.getInstance(); var shaper = mc.getBlockRenderer().getBlockModelShaper(); RandomSource r = RandomSource.create(); BlockState[] pal = new BlockState[p.palette.size()]; boolean[] solid = new boolean[pal.length]; for (int i = 0; i < pal.length; i++) { pal[i] = p.palette.get(i).rotate(turn); solid[i] = i > 0 && pal[i].canOcclude() && pal[i].isCollisionShapeFullBlock(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO); }
        try (ByteBufferBuilder mem = new ByteBufferBuilder(1 << 18)) {
            BufferBuilder b = new BufferBuilder(mem, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR); int n = 0; BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
            for (int i = 0; i < p.cells.length && n < 90_000; i++) {
                int c = p.cells[i]; if (c == 0) continue; BlockPos cell = p.pos(i), rel = Site.place(p, BlockPos.ZERO, turn, cell); s.all++; if (blue && mc.level.getBlockState(q.setWithOffset(at, rel)).getBlock() == pal[c].getBlock()) continue; var m = shaper.getBlockModel(pal[c]); int had = n;
                for (int f = 0; f < 7; f++) { Direction d = f == 6 ? null : Direction.values()[f]; if (d != null) { Direction o = turn(d, turn); int x = cell.getX() + o.getStepX(), y = cell.getY() + o.getStepY(), z = cell.getZ() + o.getStepZ(); if (x >= 0 && y >= 0 && z >= 0 && x < p.w && y < p.h && z < p.d && solid[p.cells[p.at(x, y, z)]]) continue; }
                    r.setSeed(42); for (BakedQuad g : m.getQuads(pal[c], d, r, ModelData.EMPTY, null)) { put(b, g, rel, blue, g.isTinted() ? mc.getBlockColors().getColor(pal[c], blue ? mc.level : null, blue ? at.offset(rel) : null, g.getTintIndex()) : -1); n++; } }
                if (n == had) { box(b, m.getParticleIcon(ModelData.EMPTY), rel, blue); n += 6; }
            }
            s.faces = n; MeshData d = b.build(); if (d != null) { s.b = new VertexBuffer(VertexBuffer.Usage.STATIC); s.b.bind(); s.b.upload(d); VertexBuffer.unbind(); }
        } return s;
    }
    /** the way it was before the plan was turned */
    private static Direction turn(Direction d, Rotation r) { return switch (r) { case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90.rotate(d); case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90.rotate(d); default -> r.rotate(d); }; }
    private static int tone(boolean blue, float s, int c) { return blue ? 0x8C000000 | (int) (110 * s) << 16 | (int) (190 * s) << 8 | (int) (255 * s) : 0xFF000000 | (int) ((c >> 16 & 255) * s) << 16 | (int) ((c >> 8 & 255) * s) << 8 | (int) ((c & 255) * s); }
    private static void put(BufferBuilder b, BakedQuad g, BlockPos at, boolean blue, int color) { int[] v = g.getVertices(); int w = v.length / 4; var n = g.getDirection().getNormal(); int c = tone(blue, Mesh.shade(n.getX(), n.getY(), n.getZ()), color); for (int i = 0; i < 4; i++) b.addVertex(Float.intBitsToFloat(v[i * w]) + at.getX(), Float.intBitsToFloat(v[i * w + 1]) + at.getY(), Float.intBitsToFloat(v[i * w + 2]) + at.getZ()).setUv(Float.intBitsToFloat(v[i * w + 4]), Float.intBitsToFloat(v[i * w + 5])).setColor(c); }
    private static final float[][] BOX = {{0, 1, 0, 0, 1, 1, 1, 1, 1, 1, 1, 0}, {0, 0, 1, 0, 0, 0, 1, 0, 0, 1, 0, 1}, {1, 1, 0, 1, 0, 0, 0, 0, 0, 0, 1, 0}, {0, 1, 1, 0, 0, 1, 1, 0, 1, 1, 1, 1}, {0, 1, 0, 0, 0, 0, 0, 0, 1, 0, 1, 1}, {1, 1, 1, 1, 0, 1, 1, 0, 0, 1, 1, 0}}; private static final float[] SH = {1, .5f, .8f, .8f, .6f, .6f};
    /** for blocks whose model is drawn in another way, such as chests */
    private static void box(BufferBuilder b, net.minecraft.client.renderer.texture.TextureAtlasSprite t, BlockPos at, boolean blue) { for (int f = 0; f < 6; f++) for (int i = 0; i < 4; i++) b.addVertex(at.getX() + .06f + .88f * BOX[f][i * 3], at.getY() + .88f * BOX[f][i * 3 + 1], at.getZ() + .06f + .88f * BOX[f][i * 3 + 2]).setUv(t.getU(i < 2 ? 0 : 1), t.getV(i == 0 || i == 3 ? 0 : 1)).setColor(tone(blue, SH[f], -1)); }
    static void show(Shape s, Matrix4f view, Matrix4f proj, boolean blend) {
        if (s.b == null) return; RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS); RenderSystem.setShaderColor(1, 1, 1, 1); if (blend) { RenderSystem.enableBlend(); RenderSystem.defaultBlendFunc(); RenderSystem.depthMask(false); } RenderSystem.enableDepthTest(); RenderSystem.disableCull(); s.b.bind(); s.b.drawWithShader(view, proj, GameRenderer.getPositionTexColorShader()); VertexBuffer.unbind(); RenderSystem.enableCull(); RenderSystem.depthMask(true); RenderSystem.disableBlend();
    }
    static ItemStack tool() { var p = Minecraft.getInstance().player; return p == null ? ItemStack.EMPTY : p.getMainHandItem().is(Nexus.SCANNER.get()) ? p.getMainHandItem() : p.getOffhandItem().is(Nexus.SCANNER.get()) ? p.getOffhandItem() : ItemStack.EMPTY; }
    private static Shape shape(String key, Plan p, Rotation r, BlockPos at, long old) { Shape s = SHAPES.get(key); if (s == null || net.minecraft.Util.getMillis() - s.made > old) { if (s != null) s.close(); SHAPES.put(key, s = make(p, r, at, true)); } s.used = true; return s; }
    private static void draw(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return; var mc = Minecraft.getInstance(); ItemStack tool = tool(); if (sites.isEmpty() && tool.isEmpty() && SHAPES.isEmpty()) return; Vec3 eye = e.getCamera().getPosition(); SHAPES.values().forEach(s -> s.used = false); PoseStack ps = e.getPoseStack(); var buf = mc.renderBuffers().bufferSource();
        for (At s : sites) { if (s.down || !s.at.closerThan(BlockPos.containing(eye), 160)) continue; Plan p = plan(s.nexus, s.plan); if (p != null) ghost(e, shape("s" + s.id, p, s.turn, s.at, p.blocks() > 8000 ? 6000 : 1500), s.at, eye); }
        CompoundTag t = tool.isEmpty() ? new CompoundTag() : Tools.data(tool);
        if (t.contains("plan") && t.hasUUID("nexus")) { Plan p = plan(t.getUUID("nexus"), t.getString("plan")); if (p != null && mc.hitResult instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK) { BlockPos at = h.getBlockPos().relative(h.getDirection()); Rotation r = Rotation.values()[t.getInt("turn") & 3]; ghost(e, shape("t" + p.id + r + at.asLong(), p, r, at, 30_000), at, eye); BlockPos far = Site.place(p, at, r, new BlockPos(p.w - 1, p.h - 1, p.d - 1)), near = Site.place(p, at, r, BlockPos.ZERO); frame(ps, buf, near, far, eye, .45f, .8f, 1); } }
        else if (t.contains("a") && t.getString("dim").equals(mc.level.dimension().location().toString())) { BlockPos a = BlockPos.of(t.getLong("a")), b = t.contains("b") ? BlockPos.of(t.getLong("b")) : mc.hitResult instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK ? h.getBlockPos() : a; frame(ps, buf, a, b, eye, 1, .7f, .25f); }
        SHAPES.entrySet().removeIf(x -> { if (x.getValue().used) return false; x.getValue().close(); return true; });
    }
    private static void ghost(RenderLevelStageEvent e, Shape s, BlockPos at, Vec3 eye) { show(s, new Matrix4f(e.getModelViewMatrix()).translate((float) (at.getX() - eye.x), (float) (at.getY() - eye.y), (float) (at.getZ() - eye.z)), e.getProjectionMatrix(), true); }
    private static void frame(PoseStack ps, MultiBufferSource.BufferSource buf, BlockPos a, BlockPos b, Vec3 eye, float r, float g, float l) { AABB x = AABB.encapsulatingFullBlocks(a, b).inflate(.02).move(-eye.x, -eye.y, -eye.z); LevelRenderer.renderLineBox(ps, buf.getBuffer(RenderType.lines()), x, r, g, l, 1); buf.endBatch(RenderType.lines()); }
}
