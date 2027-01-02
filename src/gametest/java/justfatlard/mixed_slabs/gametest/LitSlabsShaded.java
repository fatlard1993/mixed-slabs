package justfatlard.mixed_slabs.gametest;

import justfatlard.mixed_slabs.Main;
import justfatlard.mixed_slabs.SlabPalette;
import justfatlard.pandorical.gametest.Pictures;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.renderer.v1.Renderer;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The slab under a torch is shaded as the slabs beside it are, though the two are one block and it
 * gives off light; the torch on it is not.
 */
public final class LitSlabsShaded implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!Smoke.full()) return;
		System.setProperty("pandorical.test.smoothlighting", "true");
		context.runOnClient(client -> client.options.ambientOcclusion().set(true));
		try {
			torches(context);
		} finally {
			System.clearProperty("pandorical.test.smoothlighting");
		}
	}

	private static void torches(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			TestServerConnection connection = world.getConnection();
			connection.waitForChunksRender();
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamemode spectator @a");
			BlockPos middle = server.computeOnServer(s -> connection.getServerPlayer().blockPosition()).offset(0, 1, -6);
			server.runOnServer(s -> {
				for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-4, -1, -3), middle.offset(4, 0, 3))) {
					boolean rim = Math.abs(pos.getX() - middle.getX()) == 4 || Math.abs(pos.getZ() - middle.getZ()) == 3;
					s.overworld().setBlockAndUpdate(pos, pos.getY() < middle.getY() || rim ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.BIRCH_SLAB.defaultBlockState());
				}
				s.overworld().setBlockAndUpdate(middle.west(2), on(Blocks.TORCH));
				s.overworld().setBlockAndUpdate(middle.east(2), on(Blocks.REDSTONE_TORCH));
			});
			for (BlockPos lit : new BlockPos[] {middle.west(2), middle.east(2)}) {
				context.waitFor(client -> client.level.getBlockState(lit).getLightEmission() > 0);
				context.runOnClient(client -> {
					BlockState state = client.level.getBlockState(lit);
					var drawn = Renderer.get().mutableMesh();
					client.getModelManager().getBlockStateModelSet().get(state).emitQuads(drawn.emitter(), client.level, lit, state, RandomSource.create(1), side -> false);
					int[] faces = new int[2];
					drawn.forEach(quad -> {
						// The torch's foot rests on the slab, so height alone does not tell them apart.
						boolean slab = false;
						for (int i = 0; i < 4; i++) slab |= Math.abs(quad.x(i) - 0.5F) > 0.4F;
						faces[slab ? 0 : 1]++;
						TriState want = slab ? TriState.TRUE : TriState.FALSE;
						check(quad.ambientOcclusion() == want, "a face of the " + (slab ? "slab under" : "torch of") + " " + state + " takes smooth shading: " + quad.ambientOcclusion());
					});
					check(faces[0] >= 6 && faces[1] >= 4, "the scene is wrong: " + faces[0] + " faces of slab and " + faces[1] + " of torch");
				});
			}
			if (!Pictures.wanted()) return;
			for (String time : new String[] {"noon", "midnight"}) {
				server.runCommand("time set " + time);
				Pictures.look(server, Vec3.atCenterOf(middle).add(0, 4, 5), Vec3.atCenterOf(middle));
				context.waitTicks(40);
				Pictures.shoot(context, connection, "lit-slabs-" + time);
			}
		}
	}

	private static BlockState on(Block torch) {
		BlockState mixed = Main.stateFor(SlabPalette.indexOf(Blocks.BIRCH_SLAB), SlabPalette.indexOf(torch));
		check(mixed != null, torch + " does not go on a birch slab");
		return mixed.hasProperty(justfatlard.mixed_slabs.MixedSlabBlock.POWERED) ? mixed.setValue(justfatlard.mixed_slabs.MixedSlabBlock.POWERED, true) : mixed;
	}

	private static void check(boolean ok, String complaint) {
		if (!ok) throw new AssertionError(complaint);
	}
}
