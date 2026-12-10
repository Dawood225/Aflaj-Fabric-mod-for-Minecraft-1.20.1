package dev.aflaj;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.WorldView;

public class ChannelBlock extends StoneRun {
    public static final IntProperty FLOW = IntProperty.of("flow",0,2);
    private static final int DRAIN_TICKS = 40;
    ChannelBlock() { this("channel"); }
    protected ChannelBlock(String tip) {
        super(tip);
        setDefaultState(getDefaultState().with(FLOW,0));
    }
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> builder) {
        super.appendProperties(builder);
        builder.add(FLOW);
    }

    @Override public void onBlockAdded(BlockState state, net.minecraft.world.World world, BlockPos pos, BlockState old, boolean notify) {
        if (!world.isClient && !old.isOf(this) && state.get(FLOW)>0) world.scheduleBlockTick(pos,this,DRAIN_TICKS);
    }

    static void supply(ServerWorld world, BlockPos pos, BlockState state) {
        int before = state.get(FLOW);
        if (before < 2) world.setBlockState(pos,state.with(FLOW,2),Block.NOTIFY_LISTENERS);
        world.scheduleBlockTick(pos,state.getBlock(),DRAIN_TICKS);
        if (before != 0) return;
        for (var cell : BlockPos.iterate(pos.add(-2,0,-2),pos.add(2,0,2))) {
            if (pos.getManhattanDistance(cell)>2 || !world.isChunkLoaded(cell)) continue;
            var soil = world.getBlockState(cell);
            if (soil.getBlock() instanceof FarmlandBlock && soil.get(FarmlandBlock.MOISTURE)<7)
                world.setBlockState(cell,soil.with(FarmlandBlock.MOISTURE,7),Block.NOTIFY_LISTENERS);
        }
    }

    public static boolean irrigates(WorldView world, BlockPos soil) {
        for (var cell : BlockPos.iterate(soil.add(-2,0,-2),soil.add(2,0,2))) {
            if (soil.getManhattanDistance(cell)>2 || !world.isChunkLoaded(cell)) continue;
            var state=world.getBlockState(cell);
            if (state.getBlock() instanceof ChannelBlock && state.get(FLOW)>0) return true;
        }
        return false;
    }

    @Override public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        int level = state.get(FLOW);
        if (level == 0) return;
        world.setBlockState(pos,state.with(FLOW,level-1),Block.NOTIFY_LISTENERS);
        if (level > 1) world.scheduleBlockTick(pos,this,DRAIN_TICKS);
    }
}
