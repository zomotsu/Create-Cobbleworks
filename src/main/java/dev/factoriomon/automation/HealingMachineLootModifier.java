package dev.factoriomon.automation;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.factoriomon.config.FmConfig;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Global loot modifier of {@code automation.healingMachineRequiresWrench} (final balance, no mixin): with the flag on, a broken Healing
 * Machine rolls no item of its own, whatever broke it (a pickaxe, a hand, a Create drill, an explosion, Silk Touch). The decision is
 * {@link HealingMachineRules#erasesDrop}; the modifier file ({@code data/factoriomon/loot_modifiers/healing_machine_requires_wrench.json}) also
 * carries a {@code block_state_property} condition on the machine, so the modifier does not even run for other blocks. The flag is read on
 * every roll, so it needs no restart. The wrench takes the machine down in {@link HealingMachineWrench} without a loot roll.
 */
public final class HealingMachineLootModifier extends LootModifier {
    public static final MapCodec<HealingMachineLootModifier> CODEC =
            RecordCodecBuilder.mapCodec(inst -> codecStart(inst).apply(inst, HealingMachineLootModifier::new));

    public HealingMachineLootModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        boolean required = FmConfig.on(FmConfig.COMMON.healingMachineRequiresWrench);
        if (!required) {
            return generatedLoot;
        }
        BlockState state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        String block = state == null ? null : String.valueOf(BuiltInRegistries.BLOCK.getKey(state.getBlock()));
        generatedLoot.removeIf(stack -> HealingMachineRules.erasesDrop(true, block,
                String.valueOf(BuiltInRegistries.ITEM.getKey(stack.getItem()))));
        return generatedLoot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
