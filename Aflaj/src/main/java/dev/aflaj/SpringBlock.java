package dev.aflaj;

import net.minecraft.block.*;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import java.util.ArrayDeque;
import java.util.HashSet;

public final class SpringBlock extends StoneRun {
    public static final BooleanProperty ACTIVE = BooleanProperty.of("active");
    public static final int CAPACITY = 24;
    SpringBlock() {
        super("springhead");
        setDefaultState(getDefaultState().with(ACTIVE,false));
    }
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> builder) {
        super.appendProperties(builder);
        builder.add(ACTIVE);
    }
    @Override public net.minecraft.util.shape.VoxelShape getOutlineShape(BlockState state, net.minecraft.world.BlockView world,
            BlockPos pos, ShapeContext context) {
        return net.minecraft.util.shape.VoxelShapes.union(super.getOutlineShape(state,world,pos,context),
                createCuboidShape(4,9,4,12,21,12));
    }
    @Override public void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState old, boolean notify) {
        if (!world.isClient && !old.isOf(this)) world.scheduleBlockTick(pos,this,1);
    }

    @Override public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        var water = world.getFluidState(pos.down());
        boolean active = water.isIn(FluidTags.WATER) && water.isStill();
        if (active != state.get(ACTIVE)) world.setBlockState(pos,state.with(ACTIVE,active),Block.NOTIFY_LISTENERS);
        if (active) distribute(world,pos);
        world.scheduleBlockTick(pos,this,20);
    }

    private void distribute(ServerWorld world, BlockPos source) {
        var queue = new ArrayDeque<BlockPos>();
        var reached = new HashSet<BlockPos>();
        queue.add(source);
        reached.add(source);
        int remaining = CAPACITY;
        while (!queue.isEmpty() && remaining > 0) {
            BlockPos here = queue.removeFirst();
            var current = world.getBlockState(here);
            for (var dir : Direction.Type.HORIZONTAL) {
                if (!accepts(current,dir)) continue;
                BlockPos next = here.offset(dir);
                if (reached.contains(next) || !world.isChunkLoaded(next)) continue;
                var state = world.getBlockState(next);
                if (!(state.getBlock() instanceof ChannelBlock) || !accepts(state,dir.getOpposite())) continue;
                if (state.isOf(Aflaj.GATE) && !state.get(GateBlock.OPEN)) continue;
                reached.add(next);
                ChannelBlock.supply(world,next,state);
                queue.addLast(next);
                if (--remaining == 0) break;
            }
        }
    }
}
