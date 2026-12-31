package com.daworld.woodworkershaven;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;

/** The sawhorse and the carpenter's bench: something lies on it, and a few strokes with a tool turn it into the next thing. */
public final class WorkBlock extends PieceBlock {
    /** strokes for one go */
    public static final int STROKES = 4; public static final int ON_HORSE = 16, ON_BENCH = 32, PER_LOG = 8, PER_BLOCK = 2;
    public final boolean bench;
    public WorkBlock(Piece piece, Properties p) { super(piece, p); bench = piece.id.equals("carpenters_bench"); }

    private static WeakReference<RecipeManager> asked = new WeakReference<>(null); private static final Map<net.minecraft.world.item.Item, String> PLANKS = new HashMap<>();
    /** some mods leave their planks out of the tag, so the name counts as well */
    public static boolean planks(ItemStack s) { return s.getItem() instanceof BlockItem && (s.is(ItemTags.PLANKS) || net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().endsWith("_planks")); }
    /** the block of planks a log is made into at a crafting table, or the block itself if it is planks; empty for anything else */
    public static String planksOf(Level l, ItemStack s) {
        if (!(s.getItem() instanceof BlockItem)) return ""; if (planks(s)) return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
        RecipeManager m = l.getRecipeManager(); synchronized (PLANKS) {
            if (asked.get() != m) { PLANKS.clear(); asked = new WeakReference<>(m); }
            return PLANKS.computeIfAbsent(s.getItem(), i -> { ItemStack one = new ItemStack(i); for (RecipeHolder<net.minecraft.world.item.crafting.CraftingRecipe> r : m.getAllRecipesFor(RecipeType.CRAFTING)) { var in = r.value().getIngredients(); ItemStack out = r.value().getResultItem(l.registryAccess());
                if (in.size() == 1 && planks(out) && in.getFirst().test(one)) return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(out.getItem()).toString(); } return ""; });
        }
    }
    /** what the tool makes of what lies there: the part, how many of it come from how many; null if nothing */
    public record Job(String part, int from, int to) { }
    public static Job job(boolean bench, ItemStack tool, ItemStack load, Level l) {
        if (!bench) return tool.is(WoodworkersHaven.SAW.get()) && !load.isEmpty() ? new Job("plank", 1, planks(load) ? PER_BLOCK : PER_LOG) : null;
        if (!(load.getItem() instanceof PartItem p)) return null;
        return p.kind.equals("plank") ? tool.is(WoodworkersHaven.PLANE.get()) ? new Job("board", 1, 1) : tool.is(WoodworkersHaven.CHISEL.get()) ? new Job("leg", 1, 2) : null : p.kind.equals("board") && tool.is(WoodworkersHaven.MALLET.get()) && load.getCount() > 1 ? new Job("front", 2, 1) : null;
    }
    private boolean lies(Level l, ItemStack s) { return bench ? s.getItem() instanceof PartItem p && (p.kind.equals("plank") || p.kind.equals("board")) : !planksOf(l, s).isEmpty(); }

    @Override protected ItemInteractionResult useItemOn(ItemStack s, BlockState st, Level l, BlockPos at, Player p, InteractionHand h, BlockHitResult hit) {
        PieceBE b = main(l, at); if (b == null || h == InteractionHand.OFF_HAND) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; ItemStack on = b.load(); Job j = job(bench, s, on, l);
        if (j != null) { if (!l.isClientSide) stroke(b, j, l, at, p, s, h); return ItemInteractionResult.sidedSuccess(l.isClientSide); }
        if (s.is(WoodworkersHaven.SAW.get()) || s.is(WoodworkersHaven.PLANE.get()) || s.is(WoodworkersHaven.CHISEL.get()) || s.is(WoodworkersHaven.MALLET.get())) { if (!l.isClientSide) p.displayClientMessage(Component.translatable(bench ? "woodworkershaven.bench.how" : "woodworkershaven.horse.how"), true); return ItemInteractionResult.CONSUME; }
        int most = bench ? ON_BENCH : ON_HORSE;
        if (lies(l, s) && (on.isEmpty() || ItemStack.isSameItemSameComponents(on, s) && on.getCount() < most)) {
            if (!l.isClientSide) { int n = Math.min(s.getCount(), most - on.getCount()); ItemStack to = s.copyWithCount(on.getCount() + n); s.consume(n, p); b.load(to); l.playSound(null, at, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, .8f, .9f); } return ItemInteractionResult.sidedSuccess(l.isClientSide); }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    private void stroke(PieceBE b, Job j, Level l, BlockPos at, Player p, ItemStack tool, InteractionHand h) {
        ItemStack on = b.load(); String f = bench ? Finish.of(on) : planksOf(l, on); SoundEvent s = j.part.equals("front") ? SoundEvents.WOOD_PLACE : j.part.equals("plank") ? SoundEvents.AXE_STRIP : SoundEvents.UI_STONECUTTER_TAKE_RESULT;
        l.playSound(null, at, s, SoundSource.BLOCKS, .6f, .8f + l.random.nextFloat() * .3f);
        if (l instanceof ServerLevel w) w.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Finish.wood(f) ? Finish.planks(f).defaultBlockState() : Blocks.OAK_PLANKS.defaultBlockState()), at.getX() + .5, at.getY() + 1.05, at.getZ() + .5, 9, .25, .05, .2, .04);
        if (++b.strokes < STROKES) { b.setChanged(); return; } b.strokes = 0; tool.hurtAndBreak(1, p, LivingEntity.getSlotForHand(h));
        if (!bench) { ItemStack left = on.copyWithCount(on.getCount() - 1); b.load(left.isEmpty() ? ItemStack.EMPTY : left); p.getInventory().placeItemBackInInventory(WoodworkersHaven.part("plank").of(f, j.to)); return; }
        int n = on.getCount() / j.from, odd = on.getCount() % j.from; b.load(WoodworkersHaven.part(j.part).of(f, n * j.to)); if (odd > 0) p.getInventory().placeItemBackInInventory(on.copyWithCount(odd));
    }
    @Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos at, Player p, BlockHitResult hit) {
        PieceBE b = main(l, at); if (b == null) return InteractionResult.PASS; if (l.isClientSide) return InteractionResult.SUCCESS;
        if (b.load().isEmpty()) { p.displayClientMessage(Component.translatable(bench ? "woodworkershaven.bench.how" : "woodworkershaven.horse.how"), true); return InteractionResult.CONSUME; }
        if (!p.getMainHandItem().isEmpty()) return InteractionResult.CONSUME;
        ItemStack i = b.load(); b.load(ItemStack.EMPTY); p.getInventory().placeItemBackInInventory(i); l.playSound(null, at, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, .3f, 1); return InteractionResult.CONSUME;
    }
}
