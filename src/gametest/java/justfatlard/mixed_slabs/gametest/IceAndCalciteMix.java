package justfatlard.mixed_slabs.gametest;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import justfatlard.mixed_slabs.MixedSlabPlacement;
import justfatlard.mixed_slabs.MixedSlabsApi;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 26.4's five new slabs - calcite, polished calcite, polished calcite brick, packed ice brick and
 * snow brick - mix with any other, placed the way a player places them: a slab in hand, clicked
 * onto the empty half of another. Fence Posts' post slabs for their walls are in the palette too.
 */
public final class IceAndCalciteMix implements FabricClientGameTest {
	private static final Block[] NEW_SLABS = {Blocks.CALCITE_SLAB, Blocks.POLISHED_CALCITE_SLAB,
		Blocks.POLISHED_CALCITE_BRICK_SLAB, Blocks.PACKED_ICE_BRICK_SLAB, Blocks.SNOW_BRICK_SLAB};
	private static final String[] NEW_POST_SLABS = {"calcite", "polished_calcite", "polished_calcite_brick",
		"packed_ice_brick", "snow_brick"};

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, "mixed-slabs-justfatlard", session -> {
			List<String> wrong = new ArrayList<>();
			session.onServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = session.player();
				BlockPos pos = player.blockPosition().offset(3, 10, 0);
				for (Block slab : NEW_SLABS) {
					// The new slab on top of a stone one, and under an oak one.
					mix(level, player, pos, Blocks.STONE_SLAB, slab, wrong);
					mix(level, player, pos, slab, Blocks.OAK_SLAB, wrong);
				}
				// And with each other.
				mix(level, player, pos, Blocks.SNOW_BRICK_SLAB, Blocks.POLISHED_CALCITE_BRICK_SLAB, wrong);
				level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
			});

			String palette;
			try (InputStream in = IceAndCalciteMix.class.getClassLoader().getResourceAsStream("mixed_slabs/slab_palette.json")) {
				palette = new String(in.readAllBytes(), StandardCharsets.UTF_8);
			} catch (java.io.IOException e) {
				throw new AssertionError(e);
			}
			for (String wall : NEW_POST_SLABS) {
				if (!palette.contains("\"fence-posts:" + wall + "_wall_post_slab\"")) {
					wrong.add("Fence Posts' " + wall + " wall post slab is not in the palette");
				}
			}
			if (!wrong.isEmpty()) throw new AssertionError(String.join("; ", wrong));
			System.out.println("[mixed-slabs test] PASSED IceAndCalciteMix");
		});
	}

	/** A bottom slab of {@code bottom}, then {@code top} in hand clicked onto its upper face. */
	private static void mix(ServerLevel level, ServerPlayer player, BlockPos pos, Block bottom, Block top, List<String> wrong) {
		level.setBlockAndUpdate(pos, bottom.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
		ItemStack before = player.getItemInHand(InteractionHand.MAIN_HAND);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(top.asItem()));
		BlockHitResult hit = new BlockHitResult(new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5), Direction.UP, pos, false);
		MixedSlabPlacement.onUseBlock(player, level, InteractionHand.MAIN_HAND, hit);
		player.setItemInHand(InteractionHand.MAIN_HAND, before);
		var state = level.getBlockState(pos);
		if (!MixedSlabsApi.isMixedSlab(state) || MixedSlabsApi.bottomHalf(state) != bottom || MixedSlabsApi.topHalf(state) != top) {
			wrong.add(top + " placed on " + bottom + " made " + state + ", not the two mixed");
		}
	}
}
