package dev.aflaj.test;

import dev.aflaj.Aflaj;
import dev.aflaj.ChannelBlock;
import dev.aflaj.SpringBlock;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.Blocks;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.gen.structure.StructureKeys;

/** Opt-in integrated-server check for a fresh world with naturally generated desert villages. */
public final class VillageGenerationCheck implements ModInitializer {
    private PoolStructurePiece garden;
    private final Set<Long> inspected = new HashSet<>();
    private int probe;
    private int elapsed;
    private int waiting;
    private boolean done;

    @Override
    public void onInitialize() {
        if (!Boolean.getBoolean("aflaj.checkVillages")) return;
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (done || server.getPlayerManager().getPlayerList().isEmpty()) return;
            var world = server.getOverworld();
            var player = server.getPlayerManager().getPlayerList().get(0);
            if (garden == null) {
                findGarden(world);
                if (garden != null) {
                    var box = garden.getBoundingBox();
                    for (int x=box.getMinX()>>4; x<=box.getMaxX()>>4; x++)
                        for (int z=box.getMinZ()>>4; z<=box.getMaxZ()>>4; z++)
                            world.getChunk(x,z);
                    player.changeGameMode(GameMode.CREATIVE);
                    player.getAbilities().flying = true;
                    player.sendAbilitiesUpdate();
                    photograph(world,player);
                }
                return;
            }
            // Teleporting a long distance can load terrain before it enters simulation.
            if (!world.shouldTick(new ChunkPos(at(4,1,6))) || !world.shouldTick(new ChunkPos(at(2,1,1)))
                    || !world.shouldTick(new ChunkPos(at(6,1,1)))) {
                require(++waiting < 1500, "garden never entered simulation");
                return;
            }
            elapsed++;
            if (elapsed == 100) {
                var spring = at(4,1,6);
                require(world.getBlockState(spring.down()).isOf(Blocks.WATER), "missing spring water");
                require(world.getBlockState(spring).get(SpringBlock.ACTIVE), "spring did not start");
                require(wet(world,2) && !wet(world,6), "wrong initial distribution");
                for (int x : new int[]{5,7}) {
                    for (int z=1; z<=3; z++) {
                        var soil=at(x,1,z);
                        if (world.getBlockState(soil).isOf(Blocks.FARMLAND))
                            require(!ChannelBlock.irrigates(world,soil), "closed field supplied by the shared header");
                    }
                }
                require(world.getBlockState(at(1,1,3)).get(FarmlandBlock.MOISTURE)>0, "wheat field dry");
                require(world.getBlockState(at(1,2,3)).isOf(Blocks.WHEAT) &&
                        world.getBlockState(at(7,2,3)).isOf(Blocks.CARROTS), "crops missing");
                toggle(world,player,2);
                toggle(world,player,6);
            } else if (elapsed == 220) {
                require(!wet(world,2) && wet(world,6), "gate diversion failed");
                require(world.getBlockState(at(7,1,3)).get(FarmlandBlock.MOISTURE)>0, "carrot field dry");
                toggle(world,player,6);
                toggle(world,player,2);
                done = true;
                System.out.println("AFLAJ_VILLAGE_PASS spring=" + at(4,1,6) + " rotation=" + garden.getRotation());
            }
        });
    }

    private void findGarden(ServerWorld world) {
        if (probe == 0) {
            var pool = world.getRegistryManager().get(RegistryKeys.TEMPLATE_POOL)
                    .get(new Identifier("minecraft:village/desert/houses"));
            var gardenEntries = pool.getElementIndicesInRandomOrder(Random.create(0)).stream()
                    .filter(p -> p.toString().contains("aflaj:village/desert/falaj_garden")).toList();
            require(gardenEntries.size()==6, "wrong garden weight: "+gardenEntries.size());
            var sockets = gardenEntries.get(0).getStructureBlockInfos(world.getStructureTemplateManager(),
                    BlockPos.ORIGIN, BlockRotation.NONE, Random.create(0));
            require(sockets.size()==1, "missing entrance socket: "+sockets);
        }
        require(probe < 144, "no irrigated garden in sampled villages");
        var from = new BlockPos(Integer.getInteger("aflaj.searchX",0)+(probe%12)*512,
                70,Integer.getInteger("aflaj.searchZ",0)+(probe/12)*512);
        probe++;
        var desert = world.getRegistryManager().get(RegistryKeys.STRUCTURE)
                .getEntry(StructureKeys.VILLAGE_DESERT).orElseThrow();
        var located = world.getChunkManager().getChunkGenerator().locateStructure(world,
                RegistryEntryList.of(desert), from, 48, false);
        if (located == null) return;
        var result = located.getFirst();
        if (!inspected.add(new ChunkPos(result).toLong())) return;
        var chunk = world.getChunk(result.getX()>>4,result.getZ()>>4,ChunkStatus.STRUCTURE_STARTS);
        var village = chunk.getStructureStarts().get(desert.value());
        if (village == null) return;
        garden = village.getChildren().stream().filter(PoolStructurePiece.class::isInstance)
                .map(PoolStructurePiece.class::cast)
                .filter(p -> p.getPoolElement().toString().contains("aflaj:village/desert/falaj_garden"))
                .findFirst().orElse(null);
        System.out.println("AFLAJ_VILLAGE_SAMPLE " + result + " pieces=" + village.getChildren().size()
                + " garden=" + (garden != null));
    }

    private BlockPos at(int x,int y,int z) {
        return new BlockPos(x,y,z).rotate(garden.getRotation()).add(garden.getPos());
    }

    private boolean wet(ServerWorld world, int x) {
        var state = world.getBlockState(at(x,1,1));
        return state.isOf(Aflaj.CHANNEL) && state.get(ChannelBlock.FLOW)>0;
    }

    private void toggle(ServerWorld world, ServerPlayerEntity player, int x) {
        var pos = at(x,1,4);
        var state = world.getBlockState(pos);
        require(state.isOf(Aflaj.GATE),"gate missing");
        state.onUse(world,player,Hand.MAIN_HAND,new BlockHitResult(Vec3d.ofCenter(pos),Direction.UP,pos,false));
    }

    private void photograph(ServerWorld world, ServerPlayerEntity player) {
        var eye = at(-3,10,-7);
        var target = at(4,2,4);
        double dx=target.getX()-eye.getX(), dz=target.getZ()-eye.getZ();
        float yaw=(float)Math.toDegrees(Math.atan2(-dx,dz));
        float pitch=(float)Math.toDegrees(Math.atan2(eye.getY()+1.5-target.getY(),Math.hypot(dx,dz)));
        world.setTimeOfDay(3800);
        player.teleport(world,eye.getX()+0.5,eye.getY(),eye.getZ()+0.5,yaw,pitch);
    }

    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
