package mod.chiselsandbits.item;

import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

import com.mojang.serialization.MapCodec;
import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.DispenseBehavior.DispenseResult;
import net.minecraft.core.dispenser.DropItemDispenseBehavior;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.phys.AABB;

public class MonocleItem extends Item {
	public static final DispenseBehavior DISPENSE_ITEM_BEHAVIOR = new DispenseBehavior() {
		@Override
		public DispenseResult execute(BlockSource source, ItemStack stack) {
			return dispenseArmor(source, stack)
					? new DispenseResult.Success(stack)
					: DropItemDispenseBehavior.INSTANCE.execute(source, stack);
		}

		@Override
		public MapCodec<? extends DispenseBehavior> codec() {
			return MapCodec.unit(this);
		}
	};

	private static boolean dispenseArmor(BlockSource source, ItemStack stack) {
		BlockPos blockpos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
		List<LivingEntity> list = source.level().getEntitiesOfClass(LivingEntity.class, new AABB(blockpos), EntitySelector.NO_SPECTATORS.and(new MobCanWearArmorEntitySelector(stack)));

		if (list.isEmpty()) {
			return false;
		} else {
			LivingEntity targetEntity = list.getFirst();
			EquipmentSlot slot = targetEntity.getEquipmentSlotForItem(stack);
			ItemStack stackToDispense = stack.split(1);
			targetEntity.setItemSlot(slot, stackToDispense);

			if (targetEntity instanceof Mob) {
				((Mob) targetEntity).setDropChance(slot, 2.0F);
				((Mob) targetEntity).setPersistenceRequired();
			}

			return true;
		}
	}

	public MonocleItem(final Properties itemProperties) {
		super(itemProperties.component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD).setEquipSound(ArmorMaterials.GOLD.equipSound()).build())
				.component(DataComponents.DISPENSE_BEHAVIOR, Holder.direct(List.of(DISPENSE_ITEM_BEHAVIOR))));
	}

	public static class MobCanWearArmorEntitySelector implements Predicate<Entity> {
		private final ItemStack itemStack;

		public MobCanWearArmorEntitySelector(ItemStack itemstack) {
			this.itemStack = itemstack;
		}

		public boolean test(@Nullable Entity entity) {
			if (!(entity instanceof LivingEntity livingEntity)) {
				return false;
			}

			if (!itemStack.has(DataComponents.EQUIPPABLE)) {
				return false;
			}

			Equippable equippable = itemStack.get(DataComponents.EQUIPPABLE);

			if (!Objects.requireNonNull(equippable).canBeEquippedBy(entity.typeHolder())) {
				return false;
			}

			return livingEntity.isEquippableInSlot(itemStack, equippable.slot()) && !livingEntity.hasItemInSlot(equippable.slot()) && entity.isAlive();
		}
	}
}
