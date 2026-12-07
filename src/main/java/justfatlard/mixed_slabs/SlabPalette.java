package justfatlard.mixed_slabs;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The slabs that can be mixed, in a fixed order.
 *
 * <p>Read from the jar rather than from the {@code #minecraft:slabs} tag, because the block and its
 * ten thousand states have to exist at mod initialisation and tags do not load until a world does.
 * {@code generate_assets.py} writes this list and the blockstate that draws it in the same run, so
 * the two cannot drift.
 *
 * <p>A slab is addressed by its path - {@code oak_slab} - because that is what a blockstate property
 * value can spell. Entries come from several namespaces, so two that share a path stop the game
 * here rather than draw as each other.
 */
public final class SlabPalette {
	private SlabPalette() {}

	private static final String RESOURCE = "/mixed_slabs/slab_palette.json";

	private static final List<String> NAMES;
	private static final List<Identifier> IDS;

	/** Palette indices by what the slab is: dirt surface, thin floor board, or neither. */
	private static final List<Integer> TERRAIN;
	private static final List<Integer> ORDINARY;
	private static final List<Integer> TOPPERS;
	private static final java.util.Set<Integer> DROWNS;
	private static final List<Integer> SIGNALS;
	private static final java.util.Set<Integer> PLAYER_ONLY;
	private static final java.util.Set<Integer> FLOORS;
	private static final List<Integer> BOTTOMS;
	private static final List<Integer> UNDER_SLAB;
	private static final List<Integer> ALL;

	static {
		List<String> names = new ArrayList<>();
		java.util.Set<String> terrainIds = new java.util.HashSet<>();
		java.util.Set<String> topperIds = new java.util.HashSet<>();
		java.util.Set<String> floorIds = new java.util.HashSet<>();
		java.util.Set<String> drownIds = new java.util.HashSet<>();
		java.util.Set<String> signalIds = new java.util.HashSet<>();
		java.util.Set<String> playerOnlyIds = new java.util.HashSet<>();
		try (InputStream in = SlabPalette.class.getResourceAsStream(RESOURCE)) {
			if (in == null) throw new IllegalStateException(RESOURCE + " is missing from the jar");

			JsonObject json = new Gson().fromJson(
				new InputStreamReader(in, StandardCharsets.UTF_8), JsonObject.class);
			for (var element : json.getAsJsonArray("slabs")) {
				names.add(element.getAsString());
			}
			if (json.has("terrain")) {
				for (var element : json.getAsJsonArray("terrain")) {
					terrainIds.add(element.getAsString());
				}
			}
			if (json.has("toppers")) {
				for (var element : json.getAsJsonArray("toppers")) {
					topperIds.add(element.getAsString());
				}
			}
			if (json.has("floors")) {
				for (var element : json.getAsJsonArray("floors")) {
					floorIds.add(element.getAsString());
				}
			}
			if (json.has("signals")) {
				for (var element : json.getAsJsonArray("signals")) {
					signalIds.add(element.getAsString());
				}
			}
			if (json.has("player_only")) {
				for (var element : json.getAsJsonArray("player_only")) {
					playerOnlyIds.add(element.getAsString());
				}
			}
			if (json.has("drowns")) {
				for (var element : json.getAsJsonArray("drowns")) {
					drownIds.add(element.getAsString());
				}
			}
		} catch (Exception e) {
			throw new IllegalStateException("Could not read the slab palette", e);
		}

		List<Identifier> ids = new ArrayList<>(names.size());
		List<String> paths = new ArrayList<>(names.size());
		for (String name : names) {
			Identifier id = Identifier.parse(name);
			ids.add(id);
			if (paths.contains(id.getPath())) throw new IllegalStateException("Two slabs in the palette are both " + id.getPath());
			paths.add(id.getPath());
		}

		NAMES = List.copyOf(paths);
		IDS = List.copyOf(ids);

		List<Integer> terrain = new ArrayList<>();
		List<Integer> ordinary = new ArrayList<>();
		List<Integer> toppers = new ArrayList<>();
		java.util.Set<Integer> drowns = new java.util.HashSet<>();
		List<Integer> signals = new ArrayList<>();
		java.util.Set<Integer> playerOnly = new java.util.HashSet<>();
		List<Integer> bottoms = new ArrayList<>();
		List<Integer> floors = new ArrayList<>();
		List<Integer> all = new ArrayList<>();
		for (int i = 0; i < names.size(); i++) {
			all.add(i);
			String id = names.get(i);
			if (signalIds.contains(id)) {
				signals.add(i);
				if (playerOnlyIds.contains(id)) playerOnly.add(i);
				continue;
			}
			if (topperIds.contains(id)) {
				toppers.add(i);
				if (floorIds.contains(id)) floors.add(i);
				if (drownIds.contains(id)) drowns.add(i);
				continue;
			}
			bottoms.add(i);
			if (terrainIds.contains(id)) terrain.add(i);
			else ordinary.add(i);
		}

		TERRAIN = List.copyOf(terrain);
		ORDINARY = List.copyOf(ordinary);
		TOPPERS = List.copyOf(toppers);
		DROWNS = java.util.Set.copyOf(drowns);
		SIGNALS = List.copyOf(signals);
		PLAYER_ONLY = java.util.Set.copyOf(playerOnly);
		BOTTOMS = List.copyOf(bottoms);
		List<Integer> underSlab = new ArrayList<>(bottoms);
		underSlab.addAll(floors);
		UNDER_SLAB = List.copyOf(underSlab);
		FLOORS = java.util.Set.copyOf(floors);
		ALL = List.copyOf(all);
	}

	/** Indices that may fill a lower half under anything: the slabs. */
	public static List<Integer> bottomIndices() { return BOTTOMS; }

	/** Indices that may fill a lower half under a slab: the slabs, and the floor boards. */
	public static List<Integer> underSlabIndices() { return UNDER_SLAB; }

	/** Whether this topper is a floor board, which may also lie under a slab. */
	public static boolean isFloor(int index) { return FLOORS.contains(index); }

	/** Indices that rest on the lower half rather than filling the upper one. */
	public static List<Integer> topperIndices() { return TOPPERS; }

	/** Indices carrying a redstone component: a plate, a switch, a torch. */
	public static List<Integer> signalIndices() { return SIGNALS; }

	/** Whether this signal component notices only players, the way a player detector does. */
	public static boolean noticesPlayersOnly(int index) { return PLAYER_ONLY.contains(index); }

	/** Whether water destroys this topper, so a mixed slab holding one is never waterlogged. */
	public static boolean drowns(int index) { return DROWNS.contains(index); }

	/** Every palette index; what either block's bottom half may hold. */
	public static List<Integer> allIndices() { return ALL; }

	/** Indices whose slab makes a dirt surface - the top halves of the dirt variant. */
	public static List<Integer> terrainIndices() { return TERRAIN; }

	/** Everything else - the top halves of the ordinary variant. */
	public static List<Integer> ordinaryIndices() { return ORDINARY; }

	public static boolean isTerrain(int index) { return TERRAIN.contains(index); }

	/** Property value names, in palette order. */
	public static List<String> names() { return NAMES; }

	public static int size() { return NAMES.size(); }

	/**
	 * The palette's blocks once every mod has registered; null until then. The palette names other
	 * mods' slabs, and mods start in no promised order, so a lookup made while they are still
	 * registering can find air where a slab is about to be - and must not be kept.
	 */
	private static volatile List<Block> settledBlocks;
	private static volatile Map<Block, Integer> settledIndex;

	/** Looks every block up for good. Called once all mods have registered: see {@link Main}. */
	static void settle() {
		List<Block> blocks = new ArrayList<>(IDS.size());
		Map<Block, Integer> index = new HashMap<>();
		for (int i = 0; i < IDS.size(); i++) {
			Block block = BuiltInRegistries.BLOCK.getValue(IDS.get(i));
			blocks.add(block);
			// A slab whose mod isn't installed: air, which is never a slab to mix.
			if (block != Blocks.AIR) index.put(block, i);
		}
		settledBlocks = List.copyOf(blocks);
		settledIndex = Map.copyOf(index);
	}

	public static Block block(int index) {
		List<Block> blocks = settledBlocks;
		return blocks != null ? blocks.get(index) : BuiltInRegistries.BLOCK.getValue(IDS.get(index));
	}

	/** The palette index for a block, or -1 if it is not a slab we mix. */
	public static int indexOf(Block block) {
		Map<Block, Integer> index = settledIndex;
		if (index != null) return index.getOrDefault(block, -1);
		if (block == Blocks.AIR) return -1;
		for (int i = 0; i < IDS.size(); i++) {
			if (block(i) == block) return i;
		}
		return -1;
	}

	public static boolean contains(Block block) { return indexOf(block) >= 0; }
}
