/*
 * This file is part of Gottsch Books.
 * Copyright (c) 2026 Mark Gottschling (gottsch)
 *
 * Gottsch Books is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Gottsch Books is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Gottsch Books.  If not, see <http://www.gnu.org/licenses/lgpl>.
 */
package mod.gottsch.neo.gottschbooks.client;

import net.minecraft.network.chat.Component;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.item.crafting.display.SmithingRecipeDisplay;
import net.minecraft.world.item.crafting.display.StonecutterRecipeDisplay;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * What a {@code ```recipe} block draws: the input slots in rows of {@code columns}, the station that makes it under
 * them (a furnace, a stonecutter; none for crafting), an arrow and the result. Crafting fills a 3x3 grid as the table
 * does; cooking shows its one input with the cooking time under the arrow; smithing shows template, base and addition.
 * Any other recipe, a mod's included, shows its ingredients in a row, which suits most machines.
 *
 * @param slots each slot's items (cycled through when an ingredient accepts several); null or empty for an empty slot
 * @param note  under the arrow (a cooking time); null for none
 *
 * @author Mark Gottschling on 10/27/2026
 */
record RecipeView(int columns, List<ItemStack[]> slots, ItemStack station, ItemStack result, @Nullable Component note) {

    int rows() {
        return Math.max(1, (slots.size() + columns - 1) / columns);
    }

    /**
     * empty for a recipe with nothing to show: one whose ingredients or result are worked out in code, or a mod's that
     * has no recipe display, which is where the result comes from
     */
    static Optional<RecipeView> of(Recipe<?> recipe, Level level) {
        Optional<RecipeDisplay> found = recipe.display().stream().findFirst();
        ItemStack result = result(recipe, level);
        if (found.isEmpty() || result.isEmpty()) {
            return Optional.empty();
        }
        RecipeDisplay display = found.get();
        ContextMap context = SlotDisplayContext.fromLevel(level);
        ItemStack station = display.craftingStation().resolveForFirstStack(context);
        return switch (display) {
            case ShapedCraftingRecipeDisplay shaped -> grid(shaped.ingredients(), shaped.width(), result, context);
            case ShapelessCraftingRecipeDisplay shapeless -> grid(shapeless.ingredients(), 3, result, context);
            case FurnaceRecipeDisplay cooking -> Optional.of(new RecipeView(1, slots(List.of(cooking.ingredient()), context), station,
                    result, Component.translatable("gottschbooks.recipe.time", seconds(cooking.duration()))));
            case SmithingRecipeDisplay smithing -> Optional.of(new RecipeView(3,
                    slots(List.of(smithing.template(), smithing.base(), smithing.addition()), context), station, result, null));
            case StonecutterRecipeDisplay cutting -> Optional.of(new RecipeView(1, slots(List.of(cutting.input()), context), station, result, null));
            default -> {
                // anything else: its ingredients, three to a row
                List<SlotDisplay> ingredients = recipe.placementInfo().ingredients().stream().map(Ingredient::display).toList();
                // a crafting table would be wrong for a machine's recipe
                yield ingredients.isEmpty() ? Optional.empty() : Optional.of(new RecipeView(Math.min(3, ingredients.size()),
                        slots(ingredients, context), station.is(Items.CRAFTING_TABLE) ? ItemStack.EMPTY : station, result, null));
            }
        };
    }

    /** what {@code recipe} makes; empty when it doesn't say */
    static ItemStack result(Recipe<?> recipe, Level level) {
        return recipe.display().stream().findFirst()
                .map(display -> display.result().resolveForFirstStack(SlotDisplayContext.fromLevel(level))).orElse(ItemStack.EMPTY);
    }

    /** crafting, in a 3x3 grid as the table shows it */
    private static Optional<RecipeView> grid(List<SlotDisplay> ingredients, int width, ItemStack result, ContextMap context) {
        if (ingredients.isEmpty()) {
            return Optional.empty();
        }
        List<ItemStack[]> grid = new ArrayList<>(Arrays.asList(new ItemStack[9][]));
        for (int i = 0; i < ingredients.size() && i < 9; i++) {
            int cell = (i / width) * 3 + i % width;
            if (cell < 9) {
                grid.set(cell, items(ingredients.get(i), context));
            }
        }
        return Optional.of(new RecipeView(3, grid, ItemStack.EMPTY, result, null));
    }

    private static List<ItemStack[]> slots(List<SlotDisplay> ingredients, ContextMap context) {
        return ingredients.stream().map(ingredient -> items(ingredient, context)).toList();
    }

    private static ItemStack[] items(SlotDisplay slot, ContextMap context) {
        return slot.resolveForStacks(context).toArray(ItemStack[]::new);
    }

    /** 200 ticks is "10", 50 is "2.5" */
    private static String seconds(int ticks) {
        return ticks % 20 == 0 ? Integer.toString(ticks / 20) : String.format(Locale.ROOT, "%.1f", ticks / 20.0);
    }
}
