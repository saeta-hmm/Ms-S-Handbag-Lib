package dev.saeta.handbaglib.registries;

import dev.saeta.handbaglib.HandbagLib;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public class HandbagLibItemTags {


    public static final TagKey<Item> HIDE_CROSSHAIR_ON_USE = handbagLib("hide_crosshair_on_use");

    private static TagKey<Item> handbagLib(String id) {
        return TagKey.create(Registries.ITEM, HandbagLib.locate(id));
    }

    private static TagKey<Item> c(String id) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", id));
    }
}
