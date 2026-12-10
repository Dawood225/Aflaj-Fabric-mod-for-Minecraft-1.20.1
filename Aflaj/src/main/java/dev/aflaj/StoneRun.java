package dev.aflaj;

import net.minecraft.block.*;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.*;
import java.util.List;
import java.util.Map;

public abstract class StoneRun extends Block {
    static final Map<Direction, BooleanProperty> LINKS = Map.of(Direction.NORTH, Properties.NORTH,
            Direction.SOUTH, Properties.SOUTH, Direction.WEST, Properties.WEST, Direction.EAST, Properties.EAST);
    private static final VoxelShape BASE = createCuboidShape(0,0,0,16,9,16);
    private static final Map<Direction,VoxelShape> WALLS = Map.of(
            Direction.NORTH,createCuboidShape(0,9,0,16,16,2), Direction.SOUTH,createCuboidShape(0,9,14,16,16,16),
            Direction.WEST,createCuboidShape(0,9,0,2,16,16), Direction.EAST,createCuboidShape(14,9,0,16,16,16));
    private final String tip;

    StoneRun(String tip) {
        super(Aflaj.stone());
        this.tip = tip;
        var state = getDefaultState();
        for (var link : LINKS.values()) state = state.with(link,false);
        setDefaultState(state);
    }

    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> builder) {
        LINKS.values().forEach(link -> builder.add(link));
    }

    static boolean accepts(BlockState state, Direction side) {
        return state.getBlock() instanceof StoneRun &&
                (!(state.getBlock() instanceof GateBlock) || state.get(Properties.HORIZONTAL_AXIS) == side.getAxis());
    }

    BlockState orient(ItemPlacementContext ctx) { return getDefaultState(); }

    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        var state = orient(ctx);
        for (var dir : Direction.Type.HORIZONTAL)
            state = connect(state,dir,ctx.getWorld().getBlockState(ctx.getBlockPos().offset(dir)));
        return state;
    }

    private BlockState connect(BlockState state, Direction dir, BlockState next) {
        return state.with(LINKS.get(dir),accepts(state,dir) && accepts(next,dir.getOpposite()));
    }

    @Override public BlockState getStateForNeighborUpdate(BlockState state, Direction dir, BlockState neighbor,
            WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        return dir.getAxis().isHorizontal() ? connect(state,dir,neighbor) : state;
    }

    @Override public BlockState rotate(BlockState state, BlockRotation rotation) {
        var result = state;
        for (var dir : Direction.Type.HORIZONTAL)
            result = result.with(LINKS.get(rotation.rotate(dir)),state.get(LINKS.get(dir)));
        return result;
    }

    @Override public BlockState mirror(BlockState state, BlockMirror mirror) {
        var result = state;
        for (var dir : Direction.Type.HORIZONTAL)
            result = result.with(LINKS.get(mirror.apply(dir)),state.get(LINKS.get(dir)));
        return result;
    }

    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        var shape = BASE;
        for (var dir : Direction.Type.HORIZONTAL)
            if (!state.get(LINKS.get(dir))) shape = VoxelShapes.union(shape,WALLS.get(dir));
        return shape;
    }

    @Override public void appendTooltip(ItemStack stack, BlockView world, List<Text> lines, TooltipContext context) {
        lines.add(Text.translatable("tip.aflaj."+tip).formatted(Formatting.GRAY));
    }
}
