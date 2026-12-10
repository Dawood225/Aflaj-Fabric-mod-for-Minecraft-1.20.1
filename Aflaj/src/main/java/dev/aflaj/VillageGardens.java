package dev.aflaj;

import dev.aflaj.mixin.StructurePoolAccess;
import java.util.Collections;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.structure.pool.StructurePoolElement;
import net.minecraft.structure.processor.StructureProcessorList;
import net.minecraft.util.Identifier;

final class VillageGardens {
    private static final Identifier DESERT_HOUSES = new Identifier("minecraft", "village/desert/houses");
    private static final int WEIGHT = 6;

    static void register() {
        SpringStartProcessor.register();
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            var pool = server.getRegistryManager().get(RegistryKeys.TEMPLATE_POOL).get(DESERT_HOUSES);
            if (pool == null) return;
            var processors = RegistryEntry.of(new StructureProcessorList(List.of(SpringStartProcessor.INSTANCE)));
            var garden = StructurePoolElement.ofProcessedSingle("aflaj:village/desert/falaj_garden", processors)
                    .apply(StructurePool.Projection.RIGID);
            // Each server owns its dynamic registry. Extend the runtime draw list before chunk generation.
            ((StructurePoolAccess) pool).aflaj$getElements().addAll(Collections.nCopies(WEIGHT, garden));
        });
    }
}
