package dev.aflaj.test;

import dev.aflaj.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.*;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.*;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.recipe.RecipeType;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.screen.CraftingScreenHandler;
import net.minecraft.state.property.Properties;
import net.minecraft.test.*;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.*;

public class FlowTests implements FabricGameTest {
    private static final BlockPos ORIGIN = new BlockPos(1,3,1);
    private static void spring(TestContext ctx) {
        ctx.setBlockState(ORIGIN.down(),Blocks.WATER);
        ctx.setBlockState(ORIGIN,Aflaj.SPRING);
    }
    private static boolean wet(TestContext ctx, BlockPos p) {
        return ctx.getBlockState(p).get(ChannelBlock.FLOW)>0;
    }
    @GameTest(templateName=EMPTY_STRUCTURE)
    public void playerPlacementAndRemoval(TestContext ctx) {
        var player = ctx.createMockSurvivalPlayer();
        var center = new BlockPos(3,3,3);
        for (var p : java.util.List.of(center,center.east(),center.west())) ctx.setBlockState(p.down(),Blocks.SANDSTONE);
        player.setYaw(90); // X-axis gate
        for (var block : java.util.List.of(Aflaj.SPRING,Aflaj.GATE,Aflaj.CHANNEL)) {
            var p = block == Aflaj.SPRING ? center.west() : block == Aflaj.GATE ? center : center.east();
            player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND,new ItemStack(block));
            ctx.useStackOnBlock(player,player.getMainHandStack(),p.down(),Direction.UP);
            ctx.assertTrue(ctx.getBlockState(p).isOf(block),"Player placement failed");
        }
        var gate = ctx.getBlockState(center);
        ctx.assertTrue(gate.get(Properties.WEST) && gate.get(Properties.EAST)
                && ctx.getBlockState(center.west()).get(Properties.EAST)
                && ctx.getBlockState(center.east()).get(Properties.WEST),"Missing visual link after placing");
        ctx.useBlock(center,player);
        ctx.assertTrue(ctx.getBlockState(center).get(GateBlock.OPEN),"Gate did not open");
        ctx.useBlock(center,player);
        ctx.assertFalse(ctx.getBlockState(center).get(GateBlock.OPEN),"Gate did not close");
        ctx.setBlockState(center.east(),Blocks.AIR);
        ctx.assertFalse(ctx.getBlockState(center).get(Properties.EAST),"Removed channel still visually connected");
        ctx.complete();
    }
    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=140)
    public void sourceAndDrain(TestContext ctx) {
        ctx.setBlockState(ORIGIN,Aflaj.SPRING);
        var line=ORIGIN.east();
        ctx.setBlockState(line,Aflaj.CHANNEL);
        ctx.runAtTick(4,()->{
            ctx.assertFalse(wet(ctx,line),"Dry spring fed the channel");
            ctx.setBlockState(ORIGIN.down(),Blocks.WATER);
        });
        ctx.runAtTick(25,()->{
            ctx.assertTrue(wet(ctx,line) && ctx.getBlockState(ORIGIN).get(SpringBlock.ACTIVE),"Still water not detected");
            ctx.setBlockState(ORIGIN.down(),Blocks.STONE);
        });
        ctx.runAtTick(125,()->{
            ctx.assertFalse(wet(ctx,line) || ctx.getBlockState(ORIGIN).get(SpringBlock.ACTIVE),"Disconnected source kept supplying water");
            ctx.complete();
        });
    }
    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=160)
    public void sharedBudget(TestContext ctx) {
        spring(ctx);
        // A 16-section orchard coils south. The eastern beds occupy a separate 15-section loop.
        for(int x=0;x<3;x++) for(int z=2;z<=6;z++) ctx.setBlockState(ORIGIN.add(x,0,z),Aflaj.CHANNEL);
        var gate=ORIGIN.south();
        ctx.setBlockState(gate,Aflaj.GATE.getDefaultState().with(GateBlock.OPEN,true));
        for(int x=4;x<=6;x++) for(int z=0;z<4;z++) ctx.setBlockState(ORIGIN.add(x,0,z),Aflaj.CHANNEL);
        for(int x=1;x<=3;x++) ctx.setBlockState(ORIGIN.east(x),Aflaj.CHANNEL);
        ctx.runAtTick(5,()->{
            int charged=0;
            for(int x=0;x<=6;x++) for(int z=0;z<=6;z++) {
                var s=ctx.getBlockState(ORIGIN.add(x,0,z));
                if(s.getBlock() instanceof ChannelBlock && s.get(ChannelBlock.FLOW)>0) charged++;
            }
            ctx.assertTrue(charged==24,"Expected 24 supplied sections, got "+charged);
            ctx.assertFalse(wet(ctx,ORIGIN.add(6,0,3)),"Far end already reached before diversion");
            ctx.useBlock(gate,ctx.createMockSurvivalPlayer());
        });
        ctx.runAtTick(115,()->{
            for(int x=4;x<=6;x++) for(int z=0;z<4;z++) ctx.assertTrue(wet(ctx,ORIGIN.add(x,0,z)),"Eastern bed not supplied");
            ctx.assertFalse(wet(ctx,ORIGIN.south(2)),"Closed branch stayed wet");
            ctx.complete();
        });
    }
    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=130)
    public void leverAndSoil(TestContext ctx) {
        spring(ctx);
        BlockPos gate=ORIGIN.east(), out=gate.east(), field=out.east(2);
        ctx.setBlockState(gate,Aflaj.GATE.getDefaultState().with(Properties.HORIZONTAL_AXIS,Direction.Axis.X));
        ctx.setBlockState(out,Aflaj.CHANNEL);
        ctx.setBlockState(field,Blocks.FARMLAND);
        ctx.setBlockState(field.up(),Blocks.WHEAT);
        ctx.setBlockState(gate.south(),Aflaj.CHANNEL);
        ctx.setBlockState(gate.north().down(),Blocks.STONE);
        ctx.setBlockState(gate.north(),Blocks.LEVER.getDefaultState().with(Properties.WALL_MOUNT_LOCATION,net.minecraft.block.enums.WallMountLocation.FLOOR));
        ctx.runAtTick(3,()->{
            ctx.assertFalse(wet(ctx,out),"Closed gate leaked");
            ctx.useBlock(gate.north(),ctx.createMockSurvivalPlayer());
        });
        ctx.runAtTick(25,()->{
            ctx.assertTrue(wet(ctx,out) && ctx.getBlockState(gate).get(GateBlock.OPEN),"Lever did not open gate");
            ctx.assertFalse(wet(ctx,gate.south()),"Gate passed water sideways");
            ctx.setBlockState(field,Blocks.FARMLAND.getDefaultState().with(FarmlandBlock.MOISTURE,1));
            ctx.forceRandomTick(field);
            ctx.assertTrue(ctx.getBlockState(field).get(FarmlandBlock.MOISTURE)==7,"Vanilla soil did not hydrate");
            ctx.assertFalse(ChannelBlock.irrigates(ctx.getWorld(),ctx.getAbsolutePos(field.east())),"Irrigated beyond radius");
            ctx.useBlock(gate.north(),ctx.createMockSurvivalPlayer());
        });
        ctx.runAtTick(120,()->{
            ctx.assertFalse(wet(ctx,out),"Lever did not drain outlet");
            int previous=ctx.getBlockState(field).get(FarmlandBlock.MOISTURE);
            ctx.forceRandomTick(field);
            ctx.assertTrue(ctx.getBlockState(field).get(FarmlandBlock.MOISTURE)<previous,"Soil failed to dry");
            ctx.complete();
        });
    }

    @GameTest(templateName=EMPTY_STRUCTURE)
    public void craftingAndSave(TestContext ctx) {
        var world=ctx.getWorld();
        for(var id : new String[]{"channel","springhead","sluice_gate"}) {
            ctx.assertTrue(world.getRecipeManager().get(new Identifier("aflaj",id)).isPresent(),"Missing recipe "+id);
            ctx.assertTrue(world.getServer().getAdvancementLoader().get(new Identifier("aflaj","recipes/"+id))!=null,"Missing unlock "+id);
        }
        var grid=new CraftingInventory(new CraftingScreenHandler(1,ctx.createMockSurvivalPlayer().getInventory()),3,3);
        for(int i:new int[]{3,5,6,7,8}) grid.setStack(i,new ItemStack(Items.SANDSTONE));
        grid.setStack(1,new ItemStack(Items.COPPER_INGOT));
        grid.setStack(4,new ItemStack(Items.WATER_BUCKET));
        var recipe=world.getRecipeManager().getFirstMatch(RecipeType.CRAFTING,grid,world).orElseThrow();
        ctx.assertTrue(recipe.craft(grid,world.getRegistryManager()).isOf(Aflaj.SPRING.asItem()) && recipe.getRemainder(grid).get(4).isOf(Items.BUCKET),"Spring craft/bucket");
        var state=Aflaj.GATE.getDefaultState().with(GateBlock.OPEN,true).with(ChannelBlock.FLOW,2).with(Properties.HORIZONTAL_AXIS,Direction.Axis.X);
        ctx.assertTrue(NbtHelper.toBlockState(world.getRegistryManager().get(RegistryKeys.BLOCK).getReadOnlyWrapper(),NbtHelper.fromBlockState(state))==state,"Gate save roundtrip");
        ctx.complete();
    }
}
