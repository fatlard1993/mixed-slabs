package justfatlard.mixed_slabs.gametest;

import java.util.ArrayList;
import java.util.List;
import justfatlard.mixed_slabs.MixedSlabPlacement;
import justfatlard.mixed_slabs.MixedSlabsApi;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A torch, a candle or a redstone torch on a slab keeps no water: a full bucket used on it, an empty
 * one, and water running up against it all leave it standing as it was. A carpet leaves room for
 * water and takes it, so the buckets are used as a player's are.
 */
public final class BucketsOnTorches implements FabricClientGameTest {
	private static final List<Item> DRY = List.of(Items.TORCH, Items.CANDLE, Items.REDSTONE_TORCH);

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, "mixed-slabs-justfatlard", session -> {
			List<String> wrong = new ArrayList<>();
			BlockPos[] spots = new BlockPos[DRY.size()];
			session.onServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = session.player();
				BlockPos carpet = player.blockPosition().offset(-2, 0, 0);
				stand(level, player, carpet, Blocks.CARPET.white().asItem());
				List<String> taken = new ArrayList<>();
				use(level, player, carpet, Items.WATER_BUCKET, taken);
				if (taken.isEmpty()) wrong.add("a carpet on a slab took no water, so the rest proves nothing");
				for (int i = 0; i < spots.length; i++) {
					spots[i] = player.blockPosition().offset(2, 0, 3 * i - 3);
					stand(level, player, spots[i], DRY.get(i));
					use(level, player, spots[i], Items.BUCKET, wrong);
					use(level, player, spots[i], Items.WATER_BUCKET, wrong);
					level.setBlockAndUpdate(spots[i].east(), Blocks.WATER.defaultBlockState());
				}
			});
			context.waitTicks(30);
			session.onServer(server -> {
				for (int i = 0; i < spots.length; i++) {
					var state = server.overworld().getBlockState(spots[i]);
					if (!MixedSlabsApi.isMixedSlab(state) || !state.getFluidState().isEmpty()) wrong.add("water beside a slab with " + DRY.get(i) + " on it left " + state);
				}
			});
			if (!wrong.isEmpty()) throw new AssertionError(String.join("; ", wrong));
			System.out.println("[mixed-slabs test] PASSED BucketsOnTorches");
		});
	}

	private static void stand(ServerLevel level, ServerPlayer player, BlockPos pos, Item topper) {
		level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(pos, Blocks.STONE_SLAB.defaultBlockState());
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(topper));
		MixedSlabPlacement.onUseBlock(player, level, InteractionHand.MAIN_HAND,
			new BlockHitResult(new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5), Direction.UP, pos, false));
		if (!MixedSlabsApi.isMixedSlab(level.getBlockState(pos))) throw new AssertionError(topper + " did not go on the slab: the scene is wrong");
	}

	private static void use(ServerLevel level, ServerPlayer player, BlockPos pos, Item bucket, List<String> wrong) {
		var before = level.getBlockState(pos);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(bucket));
		player.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5));
		try {
			player.gameMode.useItem(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND);
		} catch (RuntimeException e) {
			wrong.add(bucket + " on " + before + " threw " + e);
		}
		if (level.getBlockState(pos) != before) wrong.add(bucket + " changed it to " + level.getBlockState(pos));
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
	}
}
