package com.gmail.picono435.beyondtheendcompass.item;

import com.gmail.picono435.beyondtheendcompass.BeyondTheEndCompass;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class StructureCompassItem extends CompassItem {

    public final ResourceKey<Structure> structure;
    public final List<String> lore;

    public StructureCompassItem(ResourceKey<Structure> structure, List<String> lore) {
        super((new Item.Properties()).tab(CreativeModeTab.TAB_TOOLS));
        this.structure = structure;
        this.lore = lore;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level pLevel, Player pPlayer, InteractionHand pUsedHand) {
        ItemStack itemstack = pPlayer.getItemInHand(pUsedHand);
        if(!pLevel.isClientSide) {
            ServerLevel serverlevel = (ServerLevel) pLevel;
            Registry<Structure> registry = serverlevel.registryAccess().registryOrThrow(Registry.STRUCTURE_REGISTRY);
            Holder<Structure> holder = registry.getHolder(structure).orElse(null);
            if(holder == null) {
                ((ServerPlayer)pPlayer).sendSystemMessage(Component.literal("This structure does not exist."), true);
                return InteractionResultHolder.fail(itemstack);
            }

            Pair<BlockPos, Holder<Structure>> pair = serverlevel.getChunkSource().getGenerator().findNearestMapStructure(serverlevel, HolderSet.direct(holder), pPlayer.getOnPos(), 100, false);
            CompoundTag compoundtag = itemstack.getOrCreateTag();
            ((ServerPlayer)pPlayer).sendSystemMessage(Component.literal("Searching..."), true);
            if (pair != null) {
                Level.RESOURCE_KEY_CODEC.encodeStart(NbtOps.INSTANCE, pPlayer.level.dimension()).resultOrPartial(BeyondTheEndCompass.LOGGER::error).ifPresent((tag) -> {
                    compoundtag.put("StructureDimension", tag);
                });
                compoundtag.put("StructurePos", NbtUtils.writeBlockPos(pair.getFirst()));
                ((ServerPlayer)pPlayer).sendSystemMessage(Component.literal("Structure located."), true);
                return InteractionResultHolder.success(itemstack);
            } else {
                ((ServerPlayer)pPlayer).sendSystemMessage(Component.literal("No structure could be found."), true);
                return InteractionResultHolder.fail(itemstack);
            }
        }
        return InteractionResultHolder.pass(itemstack);
    }

    @Override
    public void appendHoverText(ItemStack pStack, Level pLevel, List<Component> pTooltipComponents, TooltipFlag pIsAdvanced) {
        pTooltipComponents.addAll(lore.stream().map(Component::literal).toList());

        super.appendHoverText(pStack, pLevel, pTooltipComponents, pIsAdvanced);
    }

    @Override
    public void inventoryTick(ItemStack pStack, Level pLevel, Entity pEntity, int pItemSlot, boolean pIsSelected) { }

    @Override
    public InteractionResult useOn(UseOnContext pContext) {
        return InteractionResult.PASS;
    }

    @Nullable
    public static GlobalPos getTargetPosition(CompoundTag compoundtag) {
        boolean flag = compoundtag.contains("StructurePos");
        boolean flag1 = compoundtag.contains("StructureDimension");
        if (flag && flag1) {
            Optional<ResourceKey<Level>> optional = getTargetDimension(compoundtag);
            if (optional.isPresent()) {
                BlockPos blockpos = NbtUtils.readBlockPos(compoundtag.getCompound("StructurePos"));
                return GlobalPos.of(optional.get(), blockpos);
            }
        }

        return null;
    }

    private static Optional<ResourceKey<Level>> getTargetDimension(CompoundTag pCompoundTag) {
        return Level.RESOURCE_KEY_CODEC.parse(NbtOps.INSTANCE, pCompoundTag.get("StructureDimension")).result();
    }
}
