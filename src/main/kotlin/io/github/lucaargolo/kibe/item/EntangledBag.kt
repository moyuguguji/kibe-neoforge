package io.github.lucaargolo.kibe.item

import io.github.lucaargolo.kibe.KibeMod
import io.github.lucaargolo.kibe.block.EntangledChest
import io.github.lucaargolo.kibe.blockentity.EntangledChestEntity
import io.github.lucaargolo.kibe.data.component.ComponentTypeCompendium
import io.github.lucaargolo.kibe.menu.EntangledBagScreenHandler
import io.github.lucaargolo.kibe.utils.menu.ItemScreenHandlerFactory
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.item.Item
import net.minecraft.item.ItemStack
import net.minecraft.item.ItemUsageContext
import net.minecraft.item.tooltip.TooltipType
import net.minecraft.nbt.NbtCompound
import net.minecraft.text.Text
import net.minecraft.text.TextColor
import net.minecraft.util.*
import net.minecraft.world.World

class EntangledBag(settings: Settings): Item(settings){

    override fun appendTooltip(stack: ItemStack, context: TooltipContext?, tooltip: MutableList<Text>, type: TooltipType?) {
        super.appendTooltip(stack, context, tooltip, type)
        val ownerText = Text.translatable("tooltip.kibe.owner")
        val key = stack.get(ComponentTypeCompendium.ENTANGLED_KEY) ?: EntangledChest.DEFAULT_KEY
        if(key != EntangledChest.DEFAULT_KEY && stack.contains(ComponentTypeCompendium.OWNER))
            tooltip.add(ownerText.append(Text.literal(stack.get(ComponentTypeCompendium.OWNER)).formatted(Formatting.GRAY)))
        val color = Text.translatable("tooltip.kibe.color")
        (stack.get(ComponentTypeCompendium.RUNE_SET) ?: KibeMod.DEFAULT_RUNE_SET).forEach { dc ->
            val text = Text.literal("■")
            text.style = text.style.withColor(TextColor.fromRgb(dc.mapColor.color))
            color.append(text)
        }
        tooltip.add(color)
    }

    override fun useOnBlock(context: ItemUsageContext): ActionResult {
        val player = context.player
        if (context.world.getBlockState(context.blockPos).block is EntangledChest && player != null && player.isSneaking) {
            val blockEntity = context.world.getBlockEntity(context.blockPos) as? EntangledChestEntity ?: return ActionResult.PASS
            val blockEntityTag = blockEntity.writeClientNbt(NbtCompound(), context.world.registryManager)
            val targetKey = blockEntityTag.getString("key")
            val personalKey = "entangledchest-${player.uuid}"
            if (targetKey != EntangledChest.DEFAULT_KEY && targetKey != personalKey && !player.hasPermissionLevel(2)) {
                return ActionResult.FAIL
            }
            val runeSet = mutableListOf<DyeColor>()
            (1..8).forEach {
                runeSet.add(DyeColor.byName(blockEntityTag.getString("rune$it"), DyeColor.WHITE) ?: DyeColor.WHITE)
            }
            context.stack.set(ComponentTypeCompendium.ENTANGLED_KEY, targetKey)
            context.stack.set(ComponentTypeCompendium.OWNER, blockEntityTag.getString("owner"))
            context.stack.set(ComponentTypeCompendium.RUNE_SET, runeSet)
            if (!context.world.isClient) player.sendMessage(Text.translatable("chat.kibe.entangled_bag.success"), true)
            return ActionResult.SUCCESS
        }
        return ActionResult.PASS
    }

    override fun use(world: World, player: PlayerEntity, hand: Hand): TypedActionResult<ItemStack> {
        ItemScreenHandlerFactory.open(player, this, hand, player.getStackInHand(hand), ::EntangledBagScreenHandler)
        return TypedActionResult.success(player.getStackInHand(hand))
    }

}