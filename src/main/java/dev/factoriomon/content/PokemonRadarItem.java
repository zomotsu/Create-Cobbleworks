package dev.factoriomon.content;

import dev.factoriomon.compat.NotifierCompat;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayer;
import dev.factoriomon.automation.RadarEnergyStorage;
import dev.factoriomon.config.FmConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public final class PokemonRadarItem extends Item {
    public PokemonRadarItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer server && !(player instanceof FakePlayer)) {
            dev.factoriomon.radar.RadarServer.open(server, hand);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("factoriomon.radar.energy", new RadarEnergyStorage(stack).getEnergyStored(),
                RadarEnergyStorage.CAPACITY));
        lines.add(Component.translatable(ModList.get().isLoaded("create_new_age") ? "factoriomon.radar.charge_new_age" : "factoriomon.radar.charge").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("factoriomon.radar.own_hint").withStyle(ChatFormatting.GRAY));
        if (!NotifierCompat.configurable()) {
            lines.add(Component.translatable("factoriomon.radar.choose").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /** A quick charge by hand. On a Depot PokeGeneratorBlockEntity charges it, under an Energiser Create: New Age does. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        var source = level.getCapability(Capabilities.EnergyStorage.BLOCK, context.getClickedPos(), context.getClickedFace());
        var radar = new RadarEnergyStorage(context.getItemInHand());
        if (source == null || !source.canExtract() || radar.getEnergyStored() == RadarEnergyStorage.CAPACITY) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            boolean charged = radar.chargeFrom(source) > 0;
            if (charged) {
                level.playSound(null, context.getClickedPos(), SoundEvents.COPPER_BULB_TURN_ON, SoundSource.PLAYERS, 0.4f, 1.6f);
            }
            if (context.getPlayer() instanceof ServerPlayer player) {
                player.displayClientMessage(charged ? Component.translatable("factoriomon.radar.energy",
                        radar.getEnergyStored(), RadarEnergyStorage.CAPACITY)
                        : Component.translatable("factoriomon.radar.source_empty"), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** The charge changes all the time. Only another item or slot moves the hand. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean slotChanged) {
        return slotChanged || !after.is(before.getItem());
    }

    public boolean isBarVisible(ItemStack stack) { return true; }
    public int getBarColor(ItemStack stack) { return 0x46E0BC; }
    public int getBarWidth(ItemStack stack) {
        return 13 * new RadarEnergyStorage(stack).getEnergyStored() / RadarEnergyStorage.CAPACITY;
    }
}
