package justfatlard.mixed_slabs;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a mixed slab is made of, and how to change it, for other mods to ask.
 *
 * <p>Deliberately a small static surface over plain vanilla types, because the mods that need it
 * reach it by reflection rather than by compiling against this one - the suite's usual way of
 * making an optional neighbour optional. Nothing here mentions a type another mod would have to
 * have on its classpath.
 *
 * <p>The reason anyone needs it: a mixed slab is its own block, so every "what block is this?"
 * anywhere in the game sees a mixed slab and not the two slabs inside it. A mod that cared about
 * one of those slabs stops caring the moment it goes into one. This is how it finds out.
 *
 * <p>The rule callers should hold to is that <b>a mixed slab is a full-height block whose surface
 * material is its top half</b>. Ask it about material and it will answer; treating it as a half
 * slab - offsetting something onto it, reading a slab type off it - is the mistake to avoid,
 * because geometrically it is a full cube.
 */
public final class MixedSlabsApi {
	private MixedSlabsApi() {}

	/** Whether this state is a mixed slab at all. Safe for any state. */
	public static boolean isMixedSlab(BlockState state) {
		return state.getBlock() instanceof MixedSlabBlock;
	}

	/**
	 * The two slabs in this state, bottom first, or an empty list if it is not a mixed slab.
	 *
	 * <p>Safe to call with any state, so a caller can use it as its own test.
	 */
	public static List<Block> halves(BlockState state) {
		if (!(state.getBlock() instanceof MixedSlabBlock block)) return List.of();

		return List.of(
			SlabPalette.block(state.getValue(block.bottomProperty())),
			SlabPalette.block(state.getValue(block.topProperty())));
	}

	/** The slab filling the upper half - the surface walked on and built against - or null. */
	public static Block topHalf(BlockState state) {
		if (!(state.getBlock() instanceof MixedSlabBlock block)) return null;

		return SlabPalette.block(state.getValue(block.topProperty()));
	}

	/** The slab filling the lower half, or null. */
	public static Block bottomHalf(BlockState state) {
		if (!(state.getBlock() instanceof MixedSlabBlock block)) return null;

		return SlabPalette.block(state.getValue(block.bottomProperty()));
	}

	/**
	 * The same mixed slab with a different surface - grass creeping onto it, a shovel turning it to
	 * a path - or null if the change cannot be made.
	 *
	 * <p>May hand back a state of the <em>other</em> mixed slab block, because which block holds a
	 * combination depends on whether its top half is dirt. Callers should place what comes back and
	 * not assume it is the same block they started with.
	 */
	public static BlockState withTopHalf(BlockState state, Block surface) {
		if (!(state.getBlock() instanceof MixedSlabBlock block)) return null;

		int replacement = SlabPalette.indexOf(surface);
		if (replacement < 0) return null;

		int bottom = state.getValue(block.bottomProperty());
		return Main.stateFor(bottom, replacement);
	}

	// --- A topper carried by another mod's half slab ---
	//
	// A block of another mod's that fills half of its space, as a slab does, can carry what stands
	// on a slab here: a torch, a carpet, a lever, a plate, a candle, or have a floor board under it.
	// It keeps the topper as a block and its one bit, draws it, and asks here what the topper is and
	// what it does, so a lever on it is the same lever as on a mixed slab.

	/**
	 * What this block is beside another mod's half slab: {@code "topper"} for something resting on a
	 * lower half (a torch, a carpet, a floor board), {@code "signal"} for a topper with a bit (a
	 * plate, a lever, a button, a redstone torch, a candle), {@code "floor"} for a floor board, which
	 * may also lie under an upper half; null for anything else, a slab among them.
	 */
	public static String topperKind(Block block) {
		int index = SlabPalette.indexOf(block);
		if (index < 0) return null;
		if (SlabPalette.signalIndices().contains(index)) return "signal";
		if (SlabPalette.isFloor(index)) return "floor";
		if (SlabPalette.topperIndices().contains(index)) return "topper";
		return null;
	}

	/** Whether water destroys this topper, as it does a torch. */
	public static boolean drowns(Block block) {
		int index = SlabPalette.indexOf(block);
		return index >= 0 && SlabPalette.drowns(index);
	}

	/** The topper as it is carried, standing on the slab with its bit: what to draw, and what to ask for its light, shape and signal. */
	public static BlockState carried(Block topper, boolean on) {
		return MixedSignal.carried(topper, on);
	}

	/**
	 * A right-click on a carried topper: a lever flipped, a button pressed, a candle lit with what
	 * lights candles or put out by an empty hand. Whether it did anything. {@code set} writes the
	 * bit back to the carrier, which must change the block there before it returns: the
	 * neighbours are told straight after, and a button's release is scheduled on the block there.
	 */
	public static boolean use(Block topper, boolean on, Level level, BlockPos pos, Player player,
			ItemStack held, InteractionHand hand, Consumer<Boolean> set) {
		return MixedSignal.flip(topper, on, level, pos, player, set)
			|| MixedSignal.light(topper, on, level, pos, player, held, hand, set)
			|| MixedSignal.snuff(topper, on, level, pos, player, set);
	}

	/** A tick scheduled on the carrier, for its topper: a button letting go, a redstone torch deciding whether to burn. */
	public static void tick(Block topper, boolean on, ServerLevel level, BlockPos pos, Consumer<Boolean> set) {
		MixedSignal.tick(topper, on, level, pos, set);
	}

	/** Something in the carrier's space: a carried plate pressed, or let go. */
	public static void pressure(Block topper, boolean on, ServerLevel level, BlockPos pos, Consumer<Boolean> set) {
		MixedSignal.pressureChanged(topper, on, level, pos, set);
	}
}
