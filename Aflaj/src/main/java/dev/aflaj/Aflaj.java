package dev.aflaj;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class Aflaj implements ModInitializer {
    public static final Block SPRING = new SpringBlock();
    public static final Block CHANNEL = new ChannelBlock();
    public static final Block GATE = new GateBlock();

    static AbstractBlock.Settings stone() {
        return AbstractBlock.Settings.copy(Blocks.SANDSTONE).nonOpaque();
    }

    @Override
    public void onInitialize() {
        register("springhead", SPRING);
        register("channel", CHANNEL);
        register("sluice_gate", GATE);
        VillageGardens.register();
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FUNCTIONAL).register(entries -> {
            entries.add(SPRING);
            entries.add(CHANNEL);
            entries.add(GATE);
        });
    }

    private static void register(String path, Block block) {
        var id = new Identifier("aflaj", path);
        Registry.register(Registries.BLOCK, id, block);
        Registry.register(Registries.ITEM, id, new BlockItem(block, new Item.Settings()));
    }
}
