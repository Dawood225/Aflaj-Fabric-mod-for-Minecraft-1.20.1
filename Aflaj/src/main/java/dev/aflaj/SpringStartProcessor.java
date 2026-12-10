package dev.aflaj;

import com.mojang.serialization.Codec;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate.StructureBlockInfo;
import net.minecraft.structure.processor.StructureProcessor;
import net.minecraft.structure.processor.StructureProcessorType;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.WorldView;

final class SpringStartProcessor extends StructureProcessor {
    static final SpringStartProcessor INSTANCE = new SpringStartProcessor();
    private static final StructureProcessorType<SpringStartProcessor> TYPE = () -> Codec.unit(INSTANCE);

    static void register() {
        Registry.register(Registries.STRUCTURE_PROCESSOR, new Identifier("aflaj", "start_spring"), TYPE);
    }

    @Override
    public StructureBlockInfo process(WorldView world, BlockPos origin, BlockPos pivot,
            StructureBlockInfo original, StructureBlockInfo placed, StructurePlacementData data) {
        // Worldgen writes protochunks without calling the placed block's onBlockAdded.
        var bounds = data.getBoundingBox();
        if (placed.state().isOf(Aflaj.SPRING) && (bounds == null || bounds.contains(placed.pos()))
                && world instanceof ServerWorldAccess access) {
            access.scheduleBlockTick(placed.pos(), Aflaj.SPRING, 1);
        }
        return placed;
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return TYPE;
    }
}
