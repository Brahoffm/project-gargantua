package com.daworld.starwrought.machine;

import com.daworld.starwrought.Reg;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Star Orrery: ore falls into its star, and one dust comes out for every planet that shines.
 * It needs Stardust, which lights the star and three planets. Void Matter lights the two others as well.
 */
public class OrreryBE extends MultiBE {
    static final String[][] SHAPE = {
            {"  FNF  ", " CVCVC ", "FVCLCVF", "CCLFLCC", "FVCLCVF", " CVCVC ", "  FCF  "},
            {"       ", " P...P ", " ..... ", ". .P. .", " ..... ", " P...P ", "       "},
            {"       ", " X...X ", " ..... ", ". .P. .", " ..... ", " X...X ", "       "},
            {"  ...  ", " ..... ", ".......", ".......", ".......", " ..... ", "  ...  "},
            {"  ...  ", " ..... ", ".......", ".......", ".......", " ..... ", "  ...  "}};
    /** the first slots take ore; one each for Stardust and Void Matter comes after */
    public static final int ORES = 6, STAR = 6, VOID = 7;
    /** ores in one cycle, and how many of them one Stardust and one Void Matter last for */
    public static final int BATCH = 16, STAR_LASTS = 16, VOID_LASTS = 64, TIME = 100;
    static final int SAME = 3;
    private int star, dark, shown;

    public OrreryBE(BlockPos p, BlockState s) { super(Reg.ORRERY_BE.get(), p, s, 8, 12, 2_000_000, 40_000); }
    @Override protected String[][] shape() { return SHAPE; }
    /** it makes none: the Cosmic Black Hole takes the relics of the eight others */
    @Override protected MachineRelic relic() { return null; }
    @Override public boolean takesFortune() { return false; }
    @Override protected int time() { return TIME; }
    @Override protected int power() { return 2_000; }
    @Override protected int extra() { return planets(1); }

    @Override protected boolean accepts(int slot, ItemStack s) { return slot == STAR ? s.is(Reg.STARDUST.get()) : slot == VOID ? s.is(Reg.MATTER_ITEM.get()) : Ores.of(s).isPresent() && Fusing.slots(this, slot, s) < SAME; }

    /** how many planets shine for something that counts as this many ores: none without Stardust, three with it, five with Void Matter too */
    public int planets(int weight) { return star + in(STAR).getCount() * STAR_LASTS < weight ? 0 : dark + in(VOID).getCount() * VOID_LASTS < weight ? 3 : 5; }
    private void spend(int planets) {
        if (planets > 0) { if (star == 0) { items.extractItem(STAR, 1, false); star = STAR_LASTS; } star--; }
        if (planets > 3) { if (dark == 0) { items.extractItem(VOID, 1, false); dark = VOID_LASTS; } dark--; }
    }
    /** what the next of these becomes, or nothing when there are too few or no planet shines */
    private ItemStack next(int slot) { return Ores.of(in(slot)).filter(o -> in(slot).getCount() >= o.form().need).map(o -> o.made(planets(o.form().weight))).orElse(ItemStack.EMPTY); }

    @Override protected Status check() {
        boolean any = false, dim = false;
        for (int k = 0; k < ORES; k++) { ItemStack out = next(k); int at = k; dim |= Ores.of(in(k)).filter(o -> in(at).getCount() >= o.form().need && planets(o.form().weight) == 0).isPresent(); if (out.isEmpty()) continue; if (fits(out)) return Status.WORKING; any = true; }
        return any ? Status.FULL : dim ? Status.NO_STAR : Status.IDLE;
    }
    @Override protected void finish() {
        int left = BATCH;
        for (int k = 0; k < ORES; k++) for (ItemStack out = next(k); left > 0 && !out.isEmpty() && fits(out); out = next(k)) {
            Ores.Form f = Ores.of(in(k)).orElseThrow().form(); int planets = planets(f.weight);
            for (int n = 0; n < f.weight; n++) spend(planets);
            items.extractItem(k, f.need, false); put(out, 0, outs); left -= f.weight;
        }
        tell();
    }
    @Override protected void everyTick() { super.everyTick(); if (level.getGameTime() % 10 == 0) tell(); }
    /** everyone near sees which planets shine */
    private void tell() { int now = planets(1); if (now == shown) return; shown = now; setChanged(); level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS); }

    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.putInt("star", star); t.putInt("dark", dark); }
    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); star = t.getInt("star"); dark = t.getInt("dark"); }

    @Override public void clientTick() {
        if (!getBlockState().getValue(MachineBlock.LIT) || level.random.nextInt(3) != 0) return;
        var r = level.random; BlockPos c = worldPosition.relative(front().getOpposite(), 3);
        level.addParticle(ParticleTypes.END_ROD, c.getX() + .5 + r.nextGaussian() * .4, c.getY() + 3.75 + r.nextGaussian() * .4, c.getZ() + .5 + r.nextGaussian() * .4, r.nextGaussian() * .03, r.nextGaussian() * .03, r.nextGaussian() * .03);
    }
}
