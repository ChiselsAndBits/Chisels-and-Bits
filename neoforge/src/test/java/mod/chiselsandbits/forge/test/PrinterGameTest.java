package mod.chiselsandbits.forge.test;

import java.util.Set;

import mod.chiselsandbits.api.blockinformation.BlockInformation;
import mod.chiselsandbits.api.multistate.StateEntrySize;
import mod.chiselsandbits.api.multistate.snapshot.IMultiStateSnapshot;
import mod.chiselsandbits.block.ChiseledPrinterBlock;
import mod.chiselsandbits.block.entities.BitStorageBlockEntity;
import mod.chiselsandbits.block.entities.ChiseledPrinterBlockEntity;
import mod.chiselsandbits.item.multistate.SingleBlockMultiStateItemStack;
import mod.chiselsandbits.registrars.ModBlocks;
import mod.chiselsandbits.registrars.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/**
 * End-to-end printer logic: pattern + chisel + stone-bit supply produce a realised
 * single-bit chiseled stack in the output slot once the progress bar fills.
 */
public final class PrinterGameTest {
	private static final int PRINTER_TICKS = 105;

	private PrinterGameTest() {
		throw new IllegalStateException("Can not instantiate an instance of: PrinterGameTest.This is a utility class");
	}

	public static void printerProducesChiseledBlock(final GameTestHelper helper) {
		final BlockPos printerPos = new BlockPos(1, 2, 1);
		helper.setBlock(printerPos, ModBlocks.CHISELED_PRINTER.get().defaultBlockState().setValue(ChiseledPrinterBlock.FACING, Direction.NORTH));

		final BlockPos supplyPos = printerPos.relative(Direction.NORTH.getClockWise());
		helper.setBlock(supplyPos, ModBlocks.BIT_STORAGE.get().defaultBlockState());

		final BitStorageBlockEntity storage = helper.getBlockEntity(supplyPos, BitStorageBlockEntity.class);
		storage.setItem(0, new ItemStack(Blocks.STONE));
		helper.assertTrue(storage.getBits() == StateEntrySize.current().getBitsPerBlock(), "the stone supply storage did not accept the block: bits=" + storage.getBits());

		final ChiseledPrinterBlockEntity printer = helper.getBlockEntity(printerPos, ChiseledPrinterBlockEntity.class);
		printer.setPatternStack(BitFixtures.single().toItemStack().toPatternStack());
		printer.getToolHandler().setItem(0, new ItemStack(ModItems.ITEM_CHISEL_STONE.get()));
		helper.assertTrue(printer.canWork(), "the printer reports it can not work with pattern, tool and full stone supply");

		helper.onEachTick(printer::tick);
		helper.runAfterDelay(PRINTER_TICKS, () -> {
			final ItemStack output = printer.getOutputStack();

			if (output.isEmpty()) {
				helper.fail("the printer produced no output after " + PRINTER_TICKS + " ticks");
				return;
			}

			final IMultiStateSnapshot realised = new SingleBlockMultiStateItemStack(output).createSnapshot();
			final Set<String> bits = BitFixtures.occupied(realised);

			if (!bits.contains("0,0,0")) {
				helper.fail("the realised output snapshot has no stone bit at the pattern origin: bits=" + bits);
				return;
			}

			final BlockInformation bitState = realised.getInAreaTarget(BitFixtures.center(0, 0, 0)).get().getBlockInformation();
			helper.assertTrue(bitState.equals(BitFixtures.stone()), "the realised bit at the pattern origin is not stone: " + bitState);
			helper.succeed();
		});
	}
}
