package io.github.lucaargolo.kibe.datagen

import io.github.lucaargolo.kibe.block.BlockCompendium
import io.github.lucaargolo.kibe.fluid.FluidCompendium
import io.github.lucaargolo.kibe.item.ItemCompendium
import io.github.lucaargolo.kibe.utils.ModIdentifier
import net.minecraft.data.DataOutput
import net.minecraft.data.server.recipe.RecipeExporter
import net.minecraft.data.server.recipe.RecipeProvider
import net.minecraft.data.server.recipe.ShapedRecipeJsonBuilder
import net.minecraft.item.Item
import net.minecraft.item.ItemConvertible
import net.minecraft.item.Items
import net.minecraft.recipe.Ingredient
import net.minecraft.recipe.book.RecipeCategory
import net.minecraft.registry.Registries
import net.minecraft.registry.RegistryWrapper
import net.minecraft.registry.tag.ItemTags
import net.minecraft.registry.tag.TagKey
import net.neoforged.neoforge.common.Tags
import java.util.concurrent.CompletableFuture

class KibeRecipeProvider(output: DataOutput, registryLookup: CompletableFuture<RegistryWrapper.WrapperLookup>) : RecipeProvider(output, registryLookup) {

    override fun generate(exporter: RecipeExporter) {
        generateRecipes(exporter)
    }

    private fun generateRecipes(exporter: RecipeExporter) = exporter.apply {

        shaped(RecipeCategory.TOOLS, ItemCompendium.ANGEL_RING) {
            pattern("#E#", "IPI", "#E#")
            inputs('#' to Tags.Items.NETHER_STARS, 'E' to Items.END_CRYSTAL, 'I' to Items.ELYTRA, 'P' to ItemCompendium.DIAMOND_RING)
            criterion(Items.ELYTRA)
        }

        generator(BlockCompendium.BASALT_GENERATOR_MK1, BlockCompendium.BASALT_GENERATOR_MK2, BlockCompendium.BASALT_GENERATOR_MK3, BlockCompendium.BASALT_GENERATOR_MK4, BlockCompendium.BASALT_GENERATOR_MK5) {
            pattern("###", "WIL", "#C#")
            inputs('#' to Items.SOUL_SOIL, 'W' to Items.BLUE_ICE, 'I' to Tags.Items.STORAGE_BLOCKS_IRON, 'L' to Tags.Items.BUCKETS_LAVA, 'C' to Tags.Items.CHESTS)
            criterion(Items.SOUL_SOIL)
        }

        shaped(RecipeCategory.DECORATIONS, BlockCompendium.BIG_TORCH) {
            pattern("#", "O", "O")
            inputs('#' to Tags.Items.STORAGE_BLOCKS_COAL, 'O' to ItemTags.LOGS)
            criterion(Tags.Items.STORAGE_BLOCKS_COAL)
        }

        BlockCompendium.ELEVATORS.associations.forEach { (color, elevator) ->
            shaped(RecipeCategory.DECORATIONS, elevator.value()) {
                pattern("#E#", "iPi", "#i#")
                inputs('#' to wool(color), 'E' to Tags.Items.ENDER_PEARLS, 'i' to Tags.Items.INGOTS_IRON, 'P' to Items.PISTON)
                criterion(Tags.Items.ENDER_PEARLS)
            }
            shapeless(RecipeCategory.DECORATIONS, elevator.value(), name = ModIdentifier.of("${color.getName()}_elevator_from_elevator")) {
                inputs(ItemCompendium.ELEVATORS.key, dyes(color))
                criterion(ItemCompendium.ELEVATORS.key)
            }
        }

        ItemCompendium.GLIDERS.associations.forEach { (color, glider) ->
            shaped(RecipeCategory.TOOLS, glider.value()) {
                pattern(" # ", "LiD")
                inputs('#' to dyes(color), 'L' to ItemCompendium.GLIDER_LEFT_WING, 'i' to Tags.Items.INGOTS_IRON, 'D' to ItemCompendium.GLIDER_RIGHT_WING)
                criterion(ItemTags.WOOL)
            }
            shapeless(RecipeCategory.TOOLS, glider.value(), name = ModIdentifier.of("${color.getName()}_glider_from_glider")) {
                inputs(ItemCompendium.GLIDERS.key, dyes(color))
                criterion(ItemCompendium.GLIDERS.key)
            }
        }

        ItemCompendium.SLEEPING_BAGS.associations.forEach { (color, sleepingBag) ->
            shaped(RecipeCategory.TOOLS, sleepingBag.value()) {
                pattern("###", "SSS")
                inputs('#' to wool(color), 'S' to Tags.Items.STRINGS)
                criterion(ItemTags.WOOL)
            }
            shapeless(RecipeCategory.TOOLS, sleepingBag.value(), name = ModIdentifier.of("${color.getName()}_sleeping_bag_from_sleeping_bag")) {
                inputs(ItemCompendium.SLEEPING_BAGS.key, dyes(color))
                criterion(ItemCompendium.SLEEPING_BAGS.key)
            }
        }

        shaped(RecipeCategory.DECORATIONS, BlockCompendium.BREAKER) {
            pattern("#D#", "RZR", "CBC")
            inputs('#' to Items.SMOOTH_STONE, 'D' to Items.DIAMOND_PICKAXE, 'R' to Tags.Items.DUSTS_REDSTONE, 'Z' to Items.DISPENSER, 'C' to Tags.Items.COBBLESTONES_NORMAL, 'B' to Tags.Items.CHESTS)
            criterion(Items.DISPENSER)
        }

        shaped(RecipeCategory.DECORATIONS, BlockCompendium.CHUNK_LOADER) {
            pattern("###", "GOG", "OEO")
            inputs('#' to Items.ENDER_EYE, 'G' to Tags.Items.STORAGE_BLOCKS_GOLD, 'O' to Tags.Items.OBSIDIANS, 'E' to Items.ENCHANTING_TABLE)
            criterion(Items.DIAMOND_PICKAXE)
        }

        generator(BlockCompendium.COBBLESTONE_GENERATOR_MK1, BlockCompendium.COBBLESTONE_GENERATOR_MK2, BlockCompendium.COBBLESTONE_GENERATOR_MK3, BlockCompendium.COBBLESTONE_GENERATOR_MK4, BlockCompendium.COBBLESTONE_GENERATOR_MK5) {
            pattern("###", "WIL", "#C#")
            inputs('#' to Items.COBBLESTONE, 'W' to Tags.Items.BUCKETS_WATER, 'I' to Tags.Items.STORAGE_BLOCKS_IRON, 'L' to Tags.Items.BUCKETS_LAVA, 'C' to Tags.Items.CHESTS)
            criterion(Tags.Items.BUCKETS_LAVA)
        }

        shaped(RecipeCategory.DECORATIONS, BlockCompendium.COOLER) {
            pattern("#W#", "SCS", "#S#")
            inputs('#' to Items.BLUE_ICE, 'W' to Items.WHITE_STAINED_GLASS, 'S' to Items.SNOW_BLOCK, 'C' to Tags.Items.CHESTS)
            criterion(Items.BLUE_ICE)
        }

        shaped(RecipeCategory.FOOD, ItemCompendium.CURSED_KIBE, 8) {
            pattern(" C ", "C#C", " C ")
            inputs('#' to ItemCompendium.CURSED_DROPLETS, 'C' to ItemCompendium.KIBE)
            criterion(ItemCompendium.CURSED_DROPLETS)
        }

        shaped(RecipeCategory.TOOLS, ItemCompendium.CURSED_LASSO) {
            pattern("###", "#L#", "###")
            inputs('#' to ItemCompendium.CURSED_DROPLETS, 'L' to ItemCompendium.GOLDEN_LASSO)
            criterion(ItemCompendium.CURSED_DROPLETS)
        }

        shaped(RecipeCategory.MISC, ItemCompendium.CURSED_SEEDS) {
            pattern(" # ", "#W#", " # ")
            inputs('#' to ItemCompendium.CURSED_DROPLETS, 'W' to Tags.Items.SEEDS)
            criterion(ItemCompendium.CURSED_DROPLETS)
        }

        shaped(RecipeCategory.DECORATIONS, BlockCompendium.DEHUMIDIFIER) {
            pattern("#S#", "LFL", "#N#")
            inputs('#' to Tags.Items.COBBLESTONES_NORMAL, 'S' to Items.SPONGE, 'L' to Tags.Items.GEMS_LAPIS, 'F' to Items.FURNACE, 'N' to Tags.Items.SANDS)
            criterion(Items.SPONGE)
        }

        shaped(RecipeCategory.FOOD, ItemCompendium.DIAMOND_KIBE, 8) {
            pattern("#C#", "C#C", "#C#")
            inputs('#' to Tags.Items.GEMS_DIAMOND, 'C' to ItemCompendium.GOLDEN_KIBE)
            criterion(ItemCompendium.GOLDEN_KIBE)
        }

        shaped(RecipeCategory.TOOLS, ItemCompendium.DIAMOND_LASSO) {
            pattern(" # ", "DLD", " S ")
            inputs('#' to ItemCompendium.GOLDEN_LASSO, 'D' to Tags.Items.GEMS_DIAMOND, 'L' to Items.LEAD, 'S' to ItemCompendium.CURSED_LASSO)
            criterion(ItemCompendium.GOLDEN_LASSO)
        }

        shaped(RecipeCategory.MISC, ItemCompendium.DIAMOND_RING) {
            pattern("#D#", "g g", " g ")
            inputs('#' to Items.GOLD_NUGGET, 'D' to Tags.Items.GEMS_DIAMOND, 'g' to Tags.Items.INGOTS_GOLD)
            criterion(Tags.Items.GEMS_DIAMOND)
        }

        shaped(RecipeCategory.DECORATIONS, BlockCompendium.DIAMOND_SPIKES, 4) {
            pattern(" # ", "#_#")
            inputs('#' to Items.DIAMOND_SWORD, '_' to Ingredient.ofItems(BlockCompendium.IRON_SPIKES, BlockCompendium.GOLD_SPIKES))
            criterion(BlockCompendium.STONE_SPIKES)
        }

        shaped(RecipeCategory.DECORATIONS, BlockCompendium.DRAWBRIDGE) {
            pattern("gGg", "PDP", "PRP")
            inputs('g' to Tags.Items.INGOTS_GOLD, 'G' to Items.GOLDEN_PICKAXE, 'P' to Items.POLISHED_BASALT, 'D' to Items.DISPENSER, 'R' to Tags.Items.DUSTS_REDSTONE)
            criterion(Items.DISPENSER)
        }

        shaped(RecipeCategory.TOOLS, ItemCompendium.ENTANGLED_BAG) {
            pattern(" # ", "#E#", "###")
            inputs('#' to Tags.Items.LEATHERS, 'E' to ItemCompendium.ENTANGLED_CHEST)
            criterion(ItemCompendium.ENTANGLED_CHEST)
        }

        shaped(RecipeCategory.TOOLS, ItemCompendium.ENTANGLED_BUCKET) {
            pattern("g", "S")
            inputs('g' to ItemCompendium.ENTANGLED_TANK, 'S' to ItemCompendium.VOID_BUCKET)
            criterion(ItemCompendium.ENTANGLED_TANK)
        }

        shaped(RecipeCategory.DECORATIONS, ItemCompendium.ENTANGLED_CHEST) {
            pattern("/S/", "ENE", "/G/")
            inputs('/' to Tags.Items.RODS_BLAZE, 'S' to Items.STONE_BRICKS, 'E' to Items.ENDER_EYE, 'N' to Items.ENDER_CHEST, 'G' to Tags.Items.STORAGE_BLOCKS_GOLD)
            criterion(Items.ENDER_EYE)
        }

        shaped(RecipeCategory.DECORATIONS, ItemCompendium.ENTANGLED_TANK) {
            pattern("/S/", "ECE", "/G/")
            inputs('/' to Tags.Items.RODS_BLAZE, 'S' to Items.STONE_BRICKS, 'E' to Items.ENDER_EYE, 'C' to Items.CAULDRON, 'G' to Tags.Items.STORAGE_BLOCKS_GOLD)
            criterion(Items.ENDER_EYE)
        }

        shaped(RecipeCategory.TOOLS, ItemCompendium.ESCAPE_ROPE) {
            pattern("## ", "## ", "##i")
            inputs('#' to Tags.Items.STRINGS, 'i' to Tags.Items.INGOTS_IRON)
            criterion(Tags.Items.STRINGS)
        }

        vacuum(Ingredient.ofItems(Items.GLASS_BOTTLE), 333, Items.EXPERIENCE_BOTTLE, 20)

        shaped(RecipeCategory.DECORATIONS, BlockCompendium.EXPRESS_CONVEYOR_BELT, 8) {
            pattern("###", "SLS", "iii")
            inputs('#' to Tags.Items.DYES_BLUE, 'S' to BlockCompendium.FAST_CONVEYOR_BELT, 'L' to Items.SUGAR, 'i' to Tags.Items.INGOTS_IRON)
            criterion(BlockCompendium.FAST_CONVEYOR_BELT)
        }

        shaped(RecipeCategory.DECORATIONS, BlockCompendium.FAST_CONVEYOR_BELT, 8) {
            pattern("###", "SLS", "iii")
            inputs('#' to Tags.Items.DYES_RED, 'S' to BlockCompendium.REGULAR_CONVEYOR_BELT, 'L' to Items.SUGAR, 'i' to Tags.Items.INGOTS_IRON)
            criterion(BlockCompendium.REGULAR_CONVEYOR_BELT)
        }

        shaped(RecipeCategory.DECORATIONS, BlockCompendium.FLUID_HOPPER) {
            pattern("i i", "iCi", " i ")
            inputs('i' to Tags.Items.INGOTS_IRON, 'C' to Items.CAULDRON)
            criterion(Items.CAULDRON)
        }

        shaped(RecipeCategory.MISC, ItemCompendium.GLIDER_LEFT_WING) {
            pattern(" #L", "#LL", "LLW")
            inputs('#' to Tags.Items.STRINGS, 'L' to Tags.Items.LEATHERS, 'W' to Items.WHITE_WOOL)
            criterion(Tags.Items.LEATHERS)
        }

        shapeless(RecipeCategory.MISC, ItemCompendium.GLIDER_LEFT_WING, name = ModIdentifier.of("glider_left_wing_from_right")) {
            inputs(ItemCompendium.GLIDER_RIGHT_WING)
            criterion(ItemCompendium.GLIDER_RIGHT_WING)
        }

        shaped(RecipeCategory.MISC, ItemCompendium.GLIDER_RIGHT_WING) {
            pattern("#S ", "##S", "W##")
            inputs('#' to Tags.Items.LEATHERS, 'S' to Tags.Items.STRINGS, 'W' to Items.WHITE_WOOL)
            criterion(Tags.Items.LEATHERS)
        }

        shapeless(RecipeCategory.MISC, ItemCompendium.GLIDER_RIGHT_WING, name = ModIdentifier.of("glider_right_wing_from_left")) {
            inputs(ItemCompendium.GLIDER_LEFT_WING)
            criterion(ItemCompendium.GLIDER_LEFT_WING)
        }

        shaped(RecipeCategory.FOOD, ItemCompendium.GOLDEN_KIBE) {
            pattern("###", "#C#", "###")
            inputs('#' to Tags.Items.NUGGETS_GOLD, 'C' to ItemCompendium.KIBE)
            criterion(ItemCompendium.KIBE)
        }

        shaped(RecipeCategory.TOOLS, ItemCompendium.GOLDEN_LASSO) {
            pattern("#E#", "gLg", "#E#")
            inputs('#' to Items.GOLD_NUGGET, 'E' to Items.ENDER_EYE, 'g' to Tags.Items.INGOTS_GOLD, 'L' to Items.LEAD)
            criterion(Items.ENDER_EYE)
        }

        shaped(RecipeCategory.DECORATIONS, BlockCompendium.GOLD_SPIKES, 4) {
            pattern(" # ", "#_#")
            inputs('#' to Items.GOLDEN_SWORD, '_' to BlockCompendium.STONE_SPIKES)
            criterion(BlockCompendium.STONE_SPIKES)
        }

        shaped(RecipeCategory.DECORATIONS, BlockCompendium.HEATER) {
            pattern("#B#", "BRB", "#B#")
            inputs('#' to Tags.Items.COBBLESTONES_NORMAL, 'B' to Items.BLAZE_POWDER, 'R' to Items.REDSTONE_LAMP)
            criterion(Items.BLAZE_POWDER)
        }

        shaped(RecipeCategory.DECORATIONS, BlockCompendium.IGNITER) {
            pattern("#", "D", "N")
            inputs('#' to Items.FLINT_AND_STEEL, 'D' to Items.DISPENSER, 'N' to Items.NETHERRACK)
            criterion(Items.DISPENSER)
        }

        shaped(RecipeCategory.DECORATIONS, BlockCompendium.IRON_SPIKES, 4) {
            pattern(" # ", "#_#")
            inputs('#' to Items.IRON_SWORD, '_' to BlockCompendium.STONE_SPIKES)
            criterion(BlockCompendium.STONE_SPIKES)
        }

        shaped(RecipeCategory.FOOD, ItemCompendium.KIBE, 4) {
            pattern(" # ", "CWC", " # ")
            inputs('#' to Items.BONE_MEAL, 'C' to Items.COOKED_MUTTON, 'W' to Items.WHEAT)
            criterion(Items.COOKED_MUTTON)
        }

        shaped(RecipeCategory.TOOLS, ItemCompendium.LIGHT_RING) {
            pattern("#G#", "GOG", "#G#")
            inputs('#' to Items.SOUL_TORCH, 'G' to Tags.Items.DUSTS_GLOWSTONE, 'O' to ItemCompendium.DIAMOND_RING)
            criterion(ItemCompendium.DIAMOND_RING)
        }

        vacuum(Ingredient.ofItems(Items.BUCKET), 1000, ItemCompendium.FLUID_BUCKETS[FluidCompendium.LIQUID_XP]!!)

        shaped(RecipeCategory.TOOLS, ItemCompendium.MAGMA_RING) {
            pattern(" # ", "MGM", "NON")
            inputs('#' to Items.NETHER_STAR, 'M' to Items.MAGMA_CREAM, 'G' to ItemCompendium.DIAMOND_RING, 'N' to Items.NETHER_WART, 'O' to Tags.Items.OBSIDIANS)
            criterion(ItemCompendium.DIAMOND_RING)
        }

        shaped(RecipeCategory.TOOLS, ItemCompendium.MAGNET) {
            pattern("#ii", "iE ", "#ii")
            inputs('#' to Tags.Items.DYES_RED, 'i' to Tags.Items.INGOTS_IRON, 'E' to Items.ENDER_EYE)
            criterion(Items.ENDER_EYE)
        }

        shaped(RecipeCategory.TOOLS, ItemCompendium.MEASURING_TAPE) {
            pattern(" l ", "lil", " ly")
            inputs('y' to Tags.Items.DYES_YELLOW, 'i' to Tags.Items.INGOTS_IRON, 'l' to Tags.Items.GEMS_LAPIS)
            criterion(Tags.Items.GEMS_LAPIS)
        }

        shaped(RecipeCategory.BUILDING_BLOCKS, BlockCompendium.OBSIDIAN_SAND, 2) {
            pattern("#O", "O#")
            inputs('#' to Tags.Items.SANDS, 'O' to Tags.Items.OBSIDIANS)
            criterion(Tags.Items.OBSIDIANS)
        }

        shaped(RecipeCategory.DECORATIONS, BlockCompendium.PLACER) {
            pattern("#D#", "RPR", "CLC")
            inputs('#' to Items.SMOOTH_STONE, 'D' to Items.DROPPER, 'R' to Tags.Items.DUSTS_REDSTONE, 'P' to Items.DISPENSER, 'C' to Tags.Items.COBBLESTONES_NORMAL, 'L' to Tags.Items.CHESTS)
            criterion(Items.DISPENSER)
        }

        shapeless(RecipeCategory.TOOLS, ItemCompendium.POCKET_CRAFTING_TABLE) {
            inputs(ItemTags.SIGNS, Items.CRAFTING_TABLE)
            criterion(Items.CRAFTING_TABLE)
        }

        shapeless(RecipeCategory.TOOLS, ItemCompendium.POCKET_TRASH_CAN) {
            inputs(ItemTags.SIGNS, BlockCompendium.TRASH_CAN)
            criterion(BlockCompendium.TRASH_CAN)
        }

        shaped(RecipeCategory.DECORATIONS, BlockCompendium.REDSTONE_TIMER) {
            pattern("#RS", "SQR", "HRS")
            inputs('#' to Items.REDSTONE_TORCH, 'R' to Items.REPEATER, 'S' to Items.STONE, 'Q' to Items.QUARTZ_BLOCK, 'H' to Tags.Items.DUSTS_REDSTONE)
            criterion(Items.REPEATER)
        }

        shaped(RecipeCategory.DECORATIONS, BlockCompendium.REGULAR_CONVEYOR_BELT, 8) {
            pattern("###", "SLS", "iii")
            inputs('#' to Tags.Items.DYES_YELLOW, 'S' to Tags.Items.LEATHERS, 'L' to Items.SUGAR, 'i' to Tags.Items.INGOTS_IRON)
            criterion(Items.SUGAR)
        }

        shaped(RecipeCategory.COMBAT, ItemCompendium.SLIME_BOOTS) {
            pattern("# #", "S S")
            inputs('#' to Items.SLIME_BALL, 'S' to Items.SLIME_BLOCK)
            criterion(Items.SLIME_BALL)
        }

        shaped(RecipeCategory.TOOLS, ItemCompendium.SLIME_SLING) {
            pattern("#S#", "W W", " W ")
            inputs('#' to Tags.Items.STRINGS, 'S' to Items.SLIME_BLOCK, 'W' to Items.SLIME_BALL)
            criterion(Items.SLIME_BALL)
        }

        shaped(RecipeCategory.DECORATIONS, BlockCompendium.STONE_SPIKES, 4) {
            pattern(" # ", "#_#")
            inputs('#' to Items.STONE_SWORD, '_' to Items.COBBLESTONE_SLAB)
            criterion(Tags.Items.COBBLESTONES_NORMAL)
        }

        shaped(RecipeCategory.DECORATIONS, ItemCompendium.TANK) {
            pattern("#G#", "G G", "#G#")
            inputs('#' to Tags.Items.OBSIDIANS, 'G' to Tags.Items.GLASS_BLOCKS)
            criterion(Tags.Items.OBSIDIANS)
        }

        shaped(RecipeCategory.TOOLS, ItemCompendium.TORCH_SLING) {
            pattern("#C#", "/ /", " / ")
            inputs('#' to Tags.Items.STRINGS, 'C' to Items.COAL, '/' to Items.STICK)
            criterion(Items.TORCH)
        }

        shaped(RecipeCategory.DECORATIONS, BlockCompendium.TRASH_CAN) {
            pattern("###", "SCS", "SFS")
            inputs('#' to Items.STONE, 'S' to Items.STONE_BRICKS, 'C' to Tags.Items.CHESTS, 'F' to Items.CACTUS)
            criterion(Items.CACTUS)
        }

        shaped(RecipeCategory.DECORATIONS, BlockCompendium.VACUUM_HOPPER) {
            pattern("#I#", "CEB", "#I#")
            inputs('#' to Tags.Items.OBSIDIANS_NORMAL, 'I' to Items.IRON_BARS, 'C' to Tags.Items.CHESTS, 'E' to Items.ENDER_EYE, 'B' to Items.BUCKET)
            criterion(Items.ENDER_EYE)
        }

        shaped(RecipeCategory.TOOLS, ItemCompendium.VOID_BUCKET) {
            pattern(" # ", "OBO", " O ")
            inputs('#' to Items.ENDER_EYE, 'O' to Tags.Items.OBSIDIANS_NORMAL, 'B' to Items.BUCKET)
            criterion(Items.ENDER_EYE)
        }

        shaped(RecipeCategory.TOOLS, ItemCompendium.WATER_RING) {
            pattern(" # ", "PGP", "NTN")
            inputs('#' to Items.NETHER_STAR, 'P' to Items.PUFFERFISH, 'G' to ItemCompendium.DIAMOND_RING, 'N' to Items.NETHER_WART, 'T' to Items.LILY_PAD)
            criterion(ItemCompendium.DIAMOND_RING)
        }

        shaped(RecipeCategory.DECORATIONS, BlockCompendium.WITHER_BUILDER) {
            pattern("###", "ODO", "ONO")
            inputs('#' to Ingredient.ofItems(Items.SOUL_SAND, Items.SOUL_SOIL), 'O' to BlockCompendium.WITHER_PROOF_BLOCK, 'D' to Items.DISPENSER, 'N' to Tags.Items.NETHER_STARS)
            criterion(Items.DISPENSER)
        }

        shaped(RecipeCategory.BUILDING_BLOCKS, BlockCompendium.WITHER_PROOF_BLOCK, 4) {
            pattern("#O#", "OnO", "#O#")
            inputs('#' to Items.CHAIN, 'O' to Tags.Items.OBSIDIANS_NORMAL, 'n' to Tags.Items.INGOTS_NETHERITE)
            criterion(Tags.Items.INGOTS_NETHERITE)
        }

        smelting(Ingredient.ofItems(BlockCompendium.WITHER_PROOF_SAND), RecipeCategory.BUILDING_BLOCKS, BlockCompendium.WITHER_PROOF_GLASS) {
            criterion(Tags.Items.INGOTS_NETHERITE)
        }

        shaped(RecipeCategory.BUILDING_BLOCKS, BlockCompendium.WITHER_PROOF_SAND, 4) {
            pattern("#O#", "OnO", "#O#")
            inputs('#' to Items.CHAIN, 'O' to BlockCompendium.OBSIDIAN_SAND, 'n' to Tags.Items.INGOTS_NETHERITE)
            criterion(Tags.Items.INGOTS_NETHERITE)
        }

        shaped(RecipeCategory.TOOLS, ItemCompendium.WOODEN_BUCKET) {
            pattern("# #", " # ")
            inputs('#' to ItemTags.LOGS)
            criterion(ItemTags.LOGS)
        }

        shaped(RecipeCategory.DECORATIONS, BlockCompendium.XP_DRAIN) {
            pattern("iIi", " B ")
            inputs('i' to Tags.Items.INGOTS_IRON, 'I' to Items.IRON_BARS, 'B' to Items.BUCKET)
            criterion(Items.IRON_BARS)
        }

        shaped(RecipeCategory.DECORATIONS, BlockCompendium.XP_SHOWER) {
            pattern("iB", " I")
            inputs('i' to Tags.Items.INGOTS_IRON, 'B' to Items.BUCKET, 'I' to Items.IRON_BARS)
            criterion(Items.IRON_BARS)
        }

    }

    private fun RecipeExporter.generator(mk1: ItemConvertible, mk2: ItemConvertible, mk3: ItemConvertible, mk4: ItemConvertible, mk5: ItemConvertible, build: ShapedRecipeJsonBuilder.() -> Unit) {
        shaped(RecipeCategory.DECORATIONS, mk1, 1, Registries.ITEM.getId(mk1.asItem()), build)
        fun upgrade(input: ItemConvertible, material: TagKey<Item>, output: ItemConvertible) {
            shaped(RecipeCategory.DECORATIONS, output) {
                pattern(" # ", "#G#", " # ")
                inputs('#' to input, 'G' to material)
                criterion(input)
            }
        }
        upgrade(mk1, Tags.Items.STORAGE_BLOCKS_GOLD, mk2)
        upgrade(mk2, Tags.Items.STORAGE_BLOCKS_DIAMOND, mk3)
        upgrade(mk3, Tags.Items.STORAGE_BLOCKS_EMERALD, mk4)
        upgrade(mk4, Tags.Items.STORAGE_BLOCKS_NETHERITE, mk5)
    }

}
