package io.papermc.paper.scissors;

import java.util.List;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.ItemContainerContents;
import org.bukkit.support.environment.AllFeatures;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@AllFeatures
class OversizedStackSanitizationTest {

    @Test
    void creativeSanitationClampsBenignOversizedStackAndPreservesItem() {
        final ItemStack oversizedSwords = new ItemStack(Items.DIAMOND_SWORD, 64);
        oversizedSwords.set(DataComponents.CUSTOM_NAME, Component.literal("Excalibur"));

        final ItemStack sanitized = ItemStack.sanitizeCreativeItem(oversizedSwords);

        assertEquals(Items.DIAMOND_SWORD, sanitized.getItem());
        assertEquals(1, sanitized.getCount());
        assertEquals(Component.literal("Excalibur"), sanitized.get(DataComponents.CUSTOM_NAME));
        assertTrue(ItemStack.validateStrict(sanitized).isSuccess());
    }

    @Test
    void creativeSanitationStillDeletesInvalidComponentItems() {
        final ItemStack invalidHoe = new ItemStack(Items.NETHERITE_HOE, 64);
        invalidHoe.set(DataComponents.MAX_STACK_SIZE, 69);

        final ItemStack sanitized = ItemStack.sanitizeCreativeItem(invalidHoe);

        assertTrue(sanitized.isEmpty());
    }

    @Test
    void creativeSanitationClampsOversizedStackAfterStrippingInvalidNestedItem() {
        final ItemStackTemplate invalidHoe = new ItemStackTemplate(
            Items.NETHERITE_HOE,
            DataComponentPatch.builder().set(DataComponents.MAX_STACK_SIZE, 69).build()
        );
        final ItemStackTemplate validDiamond = new ItemStackTemplate(Items.DIAMOND, 3);
        final ItemStack oversizedBundles = new ItemStack(Items.BUNDLE, 64);
        oversizedBundles.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(List.of(invalidHoe, validDiamond)));

        final ItemStack sanitized = ItemStack.sanitizeCreativeItem(oversizedBundles);

        assertEquals(Items.BUNDLE, sanitized.getItem());
        assertEquals(1, sanitized.getCount());
        assertEquals(List.of(validDiamond), sanitized.get(DataComponents.BUNDLE_CONTENTS).items());
        assertTrue(ItemStack.validateStrict(sanitized).isSuccess());
    }

    @Test
    void nestedSanitationClampsOversizedValidItemsInContainerBundleAndCrossbow() {
        final ItemStackTemplate oversizedSwords = new ItemStackTemplate(Items.DIAMOND_SWORD, 64);
        final ItemStackTemplate clampedSword = new ItemStackTemplate(Items.DIAMOND_SWORD, 1);

        final ItemStack shulker = new ItemStack(Items.SHULKER_BOX);
        shulker.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND_SWORD, 64))));
        final ItemStack sanitizedShulker = ItemStack.sanitizeNestedItems(shulker);
        final List<ItemStack> shulkerItems = sanitizedShulker.get(DataComponents.CONTAINER).nonEmptyItemCopyStream().toList();
        assertEquals(1, shulkerItems.size());
        assertEquals(Items.DIAMOND_SWORD, shulkerItems.get(0).getItem());
        assertEquals(1, shulkerItems.get(0).getCount());
        assertTrue(ItemStack.validateStrict(sanitizedShulker).isSuccess());

        final ItemStack bundle = new ItemStack(Items.BUNDLE);
        bundle.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(List.of(oversizedSwords)));
        final ItemStack sanitizedBundle = ItemStack.sanitizeNestedItems(bundle);
        assertEquals(List.of(clampedSword), sanitizedBundle.get(DataComponents.BUNDLE_CONTENTS).items());
        assertTrue(ItemStack.validateStrict(sanitizedBundle).isSuccess());

        final ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        crossbow.set(DataComponents.CHARGED_PROJECTILES, new ChargedProjectiles(List.of(oversizedSwords)));
        final ItemStack sanitizedCrossbow = ItemStack.sanitizeNestedItems(crossbow);
        assertEquals(List.of(clampedSword), sanitizedCrossbow.get(DataComponents.CHARGED_PROJECTILES).items());
        assertTrue(ItemStack.validateStrict(sanitizedCrossbow).isSuccess());
    }
}
