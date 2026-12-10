package dev.aflaj;

import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.sound.*;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.*;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.*;
import net.minecraft.world.*;

public final class GateBlock extends ChannelBlock {
    public static final BooleanProperty OPEN = Properties.OPEN;
    GateBlock() {
        super("sluice_gate");
        setDefaultState(getDefaultState().with(Properties.HORIZONTAL_AXIS,Direction.Axis.Z)
            .with(OPEN,false).with(Properties.POWERED,false));
    }
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> builder) {
        super.appendProperties(builder);
        builder.add(Properties.HORIZONTAL_AXIS,OPEN,Properties.POWERED);
    }
    @Override BlockState orient(ItemPlacementContext ctx) {
        boolean powered = ctx.getWorld().isReceivingRedstonePower(ctx.getBlockPos());
        return getDefaultState().with(Properties.HORIZONTAL_AXIS,ctx.getHorizontalPlayerFacing().getAxis())
            .with(OPEN,powered).with(Properties.POWERED,powered);
    }
    @Override public BlockState rotate(BlockState state, BlockRotation rotation) {
        var dir = state.get(Properties.HORIZONTAL_AXIS)==Direction.Axis.X ? Direction.EAST : Direction.NORTH;
        return super.rotate(state,rotation).with(Properties.HORIZONTAL_AXIS,rotation.rotate(dir).getAxis());
    }
    private void setGate(World world, BlockPos pos, BlockState state, boolean open) {
        var next = state.with(OPEN,open);
        if (!open) next = next.with(FLOW,0);
        world.setBlockState(pos,next,Block.NOTIFY_ALL);
        world.playSound(null,pos,open ? SoundEvents.BLOCK_FENCE_GATE_OPEN : SoundEvents.BLOCK_FENCE_GATE_CLOSE,
                SoundCategory.BLOCKS,0.7F,0.8F);
    }
    @Override public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player,
            Hand hand, BlockHitResult hit) {
        if (!world.isClient && !state.get(Properties.POWERED)) setGate(world,pos,state,!state.get(OPEN));
        return ActionResult.success(world.isClient);
    }
    @Override public void neighborUpdate(BlockState state, World world, BlockPos pos, Block neighbor, BlockPos from, boolean notify) {
        if (world.isClient) return;
        boolean powered = world.isReceivingRedstonePower(pos);
        if (powered != state.get(Properties.POWERED)) setGate(world,pos,state.with(Properties.POWERED,powered),powered);
    }
    @Override public VoxelShape getOutlineShape(BlockState s, BlockView w, BlockPos p, ShapeContext ctx) {
        boolean z=s.get(Properties.HORIZONTAL_AXIS)==Direction.Axis.Z;
        return VoxelShapes.union(super.getOutlineShape(s,w,p,ctx),z ? createCuboidShape(0,14,6,16,21,10)
                : createCuboidShape(6,14,0,10,21,16));
    }
}
