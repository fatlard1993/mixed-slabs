package justfatlard.mixed_slabs.gametest;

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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A stone half asks a player breaking it for a pickaxe, as a stone slab does, and asks nothing of
 * an explosion, which takes a stone slab with it. A plate on a slab goes down under a pig and
 * comes back up once the pig has gone, and a button stays pressed for its press. No half goes into a pig standing where it would go. Hitting
 * the top half knocks a torch off and leaves the slab.
 */
public final class DropsAndPlates implements FabricClientGameTest {
	private static final String PIG = "mixed_slabs_plate_pig";

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, "mixed-slabs-justfatlard", session -> {
			List<String> wrong = new ArrayList<>();
			BlockPos[] spot = new BlockPos[1];
			session.onServer(server -> spot[0] = session.player().blockPosition().offset(3, 0, 0));
			BlockPos mixed = spot[0];
			BlockPos plate = mixed.offset(0, 0, 3);
			session.onServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = session.player();
				place(level, player, mixed, Blocks.STONE_SLAB, new ItemStack(Items.OAK_SLAB));
				List<ItemStack> byHand = Block.getDrops(level.getBlockState(mixed), level, mixed, null, player, ItemStack.EMPTY);
				List<ItemStack> byNobody = Block.getDrops(level.getBlockState(mixed), level, mixed, null, null, ItemStack.EMPTY);
				if (byHand.stream().anyMatch(drop -> drop.is(Items.STONE_SLAB))) wrong.add("broken by an empty hand, the mixed slab gave its stone half");
				if (byHand.stream().noneMatch(drop -> drop.is(Items.OAK_SLAB))) wrong.add("broken by an empty hand, the mixed slab kept its oak half back");
				if (byNobody.stream().noneMatch(drop -> drop.is(Items.STONE_SLAB))) wrong.add("taken by no player, as by an explosion, the mixed slab kept its stone half back");

				place(level, player, plate, Blocks.STONE_SLAB, new ItemStack(Items.OAK_PRESSURE_PLATE));
				Pig pig = EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND);
				pig.setPos(plate.getX() + 0.5, plate.getY() + 0.5625, plate.getZ() + 0.5);
				pig.addTag(PIG);
				level.addFreshEntity(pig);
			});
			context.waitTicks(5);
			int[] signal = new int[1];
			session.onServer(server -> signal[0] = server.overworld().getBestNeighborSignal(plate.east()));
			if (signal[0] == 0) wrong.add("a pig on a plate on a slab did not press it");
			session.onServer(server -> server.overworld().getEntities(EntityTypes.PIG, pig -> pig.entityTags().contains(PIG)).forEach(Entity::discard));
			context.waitTicks(25);
			session.onServer(server -> signal[0] = server.overworld().getBestNeighborSignal(plate.east()));
			if (signal[0] != 0) wrong.add("a plate on a slab stayed down after the pig was gone");

			// Not into a pig standing in the empty half.
			BlockPos penned = mixed.offset(0, 0, 6);
			session.onServer(server -> {
				ServerLevel level = server.overworld();
				level.setBlockAndUpdate(penned.below(), Blocks.STONE.defaultBlockState());
				level.setBlockAndUpdate(penned, Blocks.STONE_SLAB.defaultBlockState());
				Pig pig = EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND);
				pig.setNoAi(true);
				pig.setPos(penned.getX() + 0.5, penned.getY() + 0.5, penned.getZ() + 0.5);
				level.addFreshEntity(pig);
				place(level, session.player(), penned, Blocks.STONE_SLAB, new ItemStack(Items.OAK_SLAB));
				if (!level.getBlockState(penned).is(Blocks.STONE_SLAB)) wrong.add("an oak slab went into the top half with a pig standing in it");
				pig.discard();
			});

			// A button on a slab, pressed, stays pressed for its press and then lets go, as a button does.
			BlockPos button = mixed.offset(-2, 0, 0);
			String[] clicked = new String[1];
			session.onServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = session.player();
				place(level, player, button, Blocks.STONE_SLAB, new ItemStack(Items.STONE_BUTTON));
				player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				var result = player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
					new BlockHitResult(new Vec3(button.getX() + 0.5, button.getY() + 0.75, button.getZ() + 1.0), Direction.SOUTH, button, false));
				clicked[0] = result + " as " + player.gameMode.getGameModeForPlayer() + ", then " + level.getBlockState(button);
			});
			context.waitTicks(5);
			String[] pressed = new String[1];
			session.onServer(server -> {
				signal[0] = server.overworld().getBestNeighborSignal(button.east());
				pressed[0] = server.overworld().getBlockState(button).toString();
			});
			if (signal[0] == 0) wrong.add("a button on a slab, pressed, had let go five ticks later: " + pressed[0] + "; the click answered " + clicked[0]);
			context.waitTicks(30);
			session.onServer(server -> signal[0] = server.overworld().getBestNeighborSignal(button.east()));
			if (signal[0] != 0) wrong.add("a button on a slab was still pressed thirty-five ticks after it was pressed");

			// Hitting the top half knocks the torch off and leaves the slab.
			BlockPos knocked = mixed.offset(-1, 0, -2);
			session.onServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = session.player();
				place(level, player, knocked, Blocks.STONE_SLAB, new ItemStack(Items.TORCH));
				if (!MixedSlabsApi.isMixedSlab(level.getBlockState(knocked))) {
					wrong.add("a torch did not stand on the stone slab to be knocked off");
					return;
				}
				player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, new Vec3(knocked.getX() + 0.5, knocked.getY() + 0.8, knocked.getZ() + 0.5));
				player.gameMode.destroyBlock(knocked);
				var after = level.getBlockState(knocked);
				if (!after.is(Blocks.STONE_SLAB) || after.getValue(SlabBlock.TYPE) != SlabType.BOTTOM) wrong.add("hitting the torch on a slab left " + after + ", not the stone slab alone");
			});

			if (!wrong.isEmpty()) throw new AssertionError(String.join("; ", wrong));
			System.out.println("[mixed-slabs test] PASSED DropsAndPlates");
		});
	}

	/** A bottom slab on a stone floor, then this in hand clicked onto its upper face. */
	private static void place(ServerLevel level, ServerPlayer player, BlockPos pos, Block bottom, ItemStack top) {
		level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
		level.setBlockAndUpdate(pos, bottom.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
		ItemStack before = player.getItemInHand(InteractionHand.MAIN_HAND);
		player.setItemInHand(InteractionHand.MAIN_HAND, top);
		BlockHitResult hit = new BlockHitResult(new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5), Direction.UP, pos, false);
		MixedSlabPlacement.onUseBlock(player, level, InteractionHand.MAIN_HAND, hit);
		player.setItemInHand(InteractionHand.MAIN_HAND, before);
	}
}
