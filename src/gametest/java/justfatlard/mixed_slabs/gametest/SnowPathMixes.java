package justfatlard.mixed_slabs.gametest;

import java.util.ArrayList;
import java.util.List;
import justfatlard.mixed_slabs.MixedSlabPlacement;
import justfatlard.mixed_slabs.MixedSlabsApi;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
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

/** Snow Path's slab mixes both ways up, and with it on top snow settles no more than on the path itself. */
public final class SnowPathMixes implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!FabricLoader.getInstance().isModLoaded("snow-path-justfatlard")) {
			System.out.println("[mixed-slabs test] SnowPathMixes: Snow Path is not loaded, so its slab was not tried");
			return;
		}
		Smoke.run(context, "mixed-slabs-justfatlard", session -> {
			List<String> wrong = new ArrayList<>();
			session.onServer(server -> {
				ServerLevel level = server.overworld();
				BlockPos pos = session.player().blockPosition().offset(3, 10, 0);
				Block path = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("snow-path-justfatlard", "snow_path_slab"));

				mix(level, session.player(), pos, Blocks.STONE_SLAB, path, wrong);
				if (snowSettles(level, pos)) wrong.add("snow settles on a mixed slab with snow path on top");
				mix(level, session.player(), pos, path, Blocks.STONE_SLAB, wrong);
				if (!snowSettles(level, pos)) wrong.add("snow does not settle on a mixed slab with stone on top");
				level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
			});
			if (!wrong.isEmpty()) throw new AssertionError(String.join("; ", wrong));
			System.out.println("[mixed-slabs test] PASSED SnowPathMixes");
		});
	}

	private static boolean snowSettles(ServerLevel level, BlockPos pos) {
		return Blocks.SNOW.defaultBlockState().canSurvive(level, pos.above());
	}

	private static void mix(ServerLevel level, ServerPlayer player, BlockPos pos, Block bottom, Block top, List<String> wrong) {
		level.setBlockAndUpdate(pos, bottom.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
		ItemStack before = player.getItemInHand(InteractionHand.MAIN_HAND);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(top.asItem()));
		BlockHitResult hit = new BlockHitResult(new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5), Direction.UP, pos, false);
		MixedSlabPlacement.onUseBlock(player, level, InteractionHand.MAIN_HAND, hit);
		player.setItemInHand(InteractionHand.MAIN_HAND, before);
		var state = level.getBlockState(pos);
		if (MixedSlabsApi.bottomHalf(state) != bottom || MixedSlabsApi.topHalf(state) != top) {
			wrong.add(top + " placed on " + bottom + " made " + state + ", not the two mixed");
		}
	}
}
