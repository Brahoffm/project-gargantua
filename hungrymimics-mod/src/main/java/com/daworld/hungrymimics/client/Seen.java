package com.daworld.hungrymimics.client;

import com.daworld.hungrymimics.*;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.IItemDecorator;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

/** What the player's own game does for the special mixtures and living gear: glowing ores, the second jump, little fangs, the color in the flask. */
final class Seen {
    private record Ore(BlockPos at, int color) { }
    private static final int MOST = 250; private static List<Ore> ores = List.of(); private static final Map<Block, Integer> COLORS = new HashMap<>(); private static boolean held, used;
    static void init(IEventBus bus) {
        bus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(() -> ItemProperties.register(HungryMimics.FLASK.get(), HungryMimics.rl("filled"), (s, l, w, n) -> BigFlask.left(s) > 0 ? 1 : 0)));
        bus.addListener((RegisterColorHandlersEvent.Item e) -> e.register((s, layer) -> layer == 0 && BigFlask.left(s) > 0 ? 0xFF000000 | Brews.inside(BigFlask.inside(s)).getColor() : -1, HungryMimics.FLASK.get()));
        IItemDecorator fangs = (g, f, s, x, y) -> { if (!Pages.living(s)) return false; g.pose().pushPose(); g.pose().translate(0, 0, 190); for (int i = 0; i < 4; i++) { int a = x + i * 4; g.fill(a, y, a + 4, y + 2, 0xFF2a1014); g.fill(a + 1, y + 2, a + 3, y + 4, 0xFF2a1014); g.fill(a, y, a + 3, y + 1, 0xFFFFF6E0); g.fill(a + 1, y + 1, a + 2, y + 3, 0xFFEAD9B4); } g.pose().popPose(); return false; };
        bus.addListener((RegisterItemDecorationsEvent e) -> BuiltInRegistries.ITEM.forEach(i -> e.register(i, fangs)));
        var game = NeoForge.EVENT_BUS;
        game.addListener((ItemTooltipEvent e) -> { if (Pages.living(e.getItemStack())) e.getToolTip().add(Component.translatable("gui.hungrymimics.living").withStyle(ChatFormatting.LIGHT_PURPLE)); });
        game.addListener((ClientTickEvent.Post e) -> { LocalPlayer p = Minecraft.getInstance().player; if (p == null || Minecraft.getInstance().level == null) { ores = List.of(); return; } look(p); jump(p); });
        game.addListener((RenderLevelStageEvent e) -> { if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES && !ores.isEmpty()) draw(e); });
    }

    private static void look(LocalPlayer p) {
        if (!p.hasEffect(Mixtures.SIGHT)) { ores = List.of(); return; } if (p.tickCount % 20 != 0) return; List<Ore> l = new ArrayList<>(); BlockPos c = p.blockPosition(); int r = Mixtures.REACH;
        for (BlockPos b : BlockPos.betweenClosed(c.offset(-r, -r, -r), c.offset(r, r, r))) { BlockState s = p.level().getBlockState(b); if (!s.isAir() && s.is(Tags.Blocks.ORES)) l.add(new Ore(b.immutable(), COLORS.computeIfAbsent(s.getBlock(), k -> color(s)))); }
        l.sort(Comparator.comparingDouble(o -> o.at.distSqr(c))); ores = l.size() > MOST ? List.copyOf(l.subList(0, MOST)) : l;
    }
    /** the strongest color in the picture of the block: that is the ore, not the stone */
    private static int color(BlockState s) {
        var t = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getParticleIcon(s).contents(); long r = 0, g = 0, b = 0, n = 0;
        for (int y = 0; y < t.height(); y++) for (int x = 0; x < t.width(); x++) { int c = t.getOriginalImage().getPixelRGBA(x, y), cr = c & 255, cg = c >> 8 & 255, cb = c >> 16 & 255, w = Math.max(cr, Math.max(cg, cb)) - Math.min(cr, Math.min(cg, cb)); w = w * w / 16; r += (long) cr * w; g += (long) cg * w; b += (long) cb * w; n += w; }
        if (n < 200) return 0xE8E8F0; int cr = (int) (r / n), cg = (int) (g / n), cb = (int) (b / n), m = Math.max(1, Math.max(cr, Math.max(cg, cb))); return cr * 255 / m << 16 | cg * 255 / m << 8 | cb * 255 / m;
    }
    private static void draw(RenderLevelStageEvent e) {
        // drawn at once and by itself: graphics mods hold back what goes through the shared buffers, and walls would hide it again
        var v = com.mojang.blaze3d.vertex.Tesselator.getInstance().begin(VertexFormat.Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL); var cam = e.getCamera().getPosition(); PoseStack pose = new PoseStack();
        for (Ore o : ores) { double x = o.at.getX() - cam.x, y = o.at.getY() - cam.y, z = o.at.getZ() - cam.z; float a = (float) Math.clamp(1.25 - Math.sqrt(x * x + y * y + z * z) / 20, .35, 1); LevelRenderer.renderLineBox(pose, v, x + .06, y + .06, z + .06, x + .94, y + .94, z + .94, (o.color >> 16 & 255) / 255f, (o.color >> 8 & 255) / 255f, (o.color & 255) / 255f, a); }
        com.mojang.blaze3d.systems.RenderSystem.disableDepthTest(); Through.LINES.draw(v.buildOrThrow()); com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
    }
    /** lines that walls do not hide */
    private static final class Through extends RenderType {
        static final RenderType LINES = create("hungrymimics_through", DefaultVertexFormat.POSITION_COLOR_NORMAL, VertexFormat.Mode.LINES, 1536, false, false, CompositeState.builder().setShaderState(RENDERTYPE_LINES_SHADER).setLineState(new LineStateShard(OptionalDouble.of(2.5))).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setWriteMaskState(COLOR_WRITE).setCullState(NO_CULL).setDepthTestState(NO_DEPTH_TEST).createCompositeState(false));
        private Through() { super("", DefaultVertexFormat.POSITION, VertexFormat.Mode.LINES, 0, false, false, () -> { }, () -> { }); }
    }

    private static void jump(LocalPlayer p) {
        boolean now = p.input.jumping, pressed = now && !held; held = now; if (p.onGround() || p.isInWater() || p.onClimbable()) { used = false; return; }
        if (!pressed || used || !p.hasEffect(Mixtures.FEATHER) || p.getAbilities().mayfly || p.isPassenger() || p.isFallFlying() || p.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof ElytraItem) return;
        used = true; var m = p.getDeltaMovement(); p.setDeltaMovement(m.x, .52 + p.getJumpBoostPower(), m.z); p.resetFallDistance(); p.level().playLocalSound(p.blockPosition(), net.minecraft.sounds.SoundEvents.PHANTOM_FLAP, net.minecraft.sounds.SoundSource.PLAYERS, .4f, 1.6f, false); PacketDistributor.sendToServer(new Mixtures.Jump());
    }
    private Seen() { }
}
