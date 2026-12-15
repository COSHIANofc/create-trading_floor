package com.cak.trading_floor.validation;

import java.util.ArrayList;
import java.util.List;

import com.cak.trading_floor.content.trading_depot.CommonTradingDepotBlock;
import com.cak.trading_floor.fabric.content.depot.TradingDepotBlockEntity;
import com.cak.trading_floor.fabric.content.depot.behavior.TradingDepotBehaviour;
import com.cak.trading_floor.registry.TFRegistry;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllCreativeModeTabs;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlock;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.behavior.WorkAtPoi;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.block.Blocks;

/** Isolated positive smoke checks; never included in the production mod. */
public class TradingFloorSmoke implements ModInitializer {
    private static final BlockPos JOB = new BlockPos(0, 80, 0);
    private static final BlockPos DEPOT = JOB.east();
    private static final BlockPos LINK = DEPOT.east();
    private int ticks;
    private boolean finished;
    private static int checks;
    private static final BlockPos AI_JOB = new BlockPos(8, 80, 0);
    private static final BlockPos AI_DEPOT = AI_JOB.east();
    private boolean waitingForAi;

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            String version = FabricLoader.getInstance().getModContainer("create").orElseThrow()
                .getMetadata().getVersion().getFriendlyString();
            check(version.equals(System.getProperty("smoke.createVersion")), "exact Create runtime " + version);
            System.out.println("TF_SMOKE Create code source=" + com.simibubi.create.Create.class
                .getProtectionDomain().getCodeSource().getLocation());
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (finished) return;
            try {
                if (++ticks == 1) {
                    ServerLevel world = server.overworld();
                    world.setBlock(JOB, Blocks.COMPOSTER.defaultBlockState(), 3);
                    world.setBlock(DEPOT.below(), Blocks.STONE.defaultBlockState(), 3);
                    world.setBlock(DEPOT, TFRegistry.TRADING_DEPOT.getDefaultState()
                        .setValue(CommonTradingDepotBlock.FACING, Direction.EAST), 3);
                    world.setBlock(LINK, AllBlocks.DISPLAY_LINK.getDefaultState()
                        .setValue(DisplayLinkBlock.FACING, Direction.EAST), 3);
                }
                if (ticks == 20) {
                    runChecks(server);
                    prepareAi(server);
                    waitingForAi = true;
                }
                if (waitingForAi) {
                    TradingDepotBlockEntity depot = (TradingDepotBlockEntity) server.overworld().getBlockEntity(AI_DEPOT);
                    if (depot.getCurrentTradeCompletedCount() == 1) {
                        check(((TradingDepotBehaviour) depot.getCommonTradingDepotBehaviour()).getOfferStack().isEmpty(), "autonomous work consumed ordinary cost");
                        check(depot.getTradeOutputSum() == 1, "autonomous villager work output count");
                        System.out.println("TF_SMOKE AUTONOMOUS_AI_PASS tick=" + ticks);
                        System.out.println("TF_SMOKE PASS checks=" + checks);
                        finished = true;
                        server.halt(false);
                    } else if (ticks >= 700) {
                        throw new AssertionError("No autonomous workstation trade observed within bounded ordinary AI test");
                    }
                }
            } catch (Throwable failure) {
                failure.printStackTrace();
                System.out.println("TF_SMOKE FAIL tick=" + ticks);
                finished = true;
                server.halt(false);
            }
        });
    }

    private static void runChecks(MinecraftServer server) {
        ServerLevel world = server.overworld();
        TradingDepotBlockEntity depot = (TradingDepotBlockEntity) world.getBlockEntity(DEPOT);
        check(depot != null, "registered depot block entity");
        check(depot.saveWithFullMetadata().getString("id").equals("trading_floor:trading_depot"), "persistent block entity ID");
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(world, DEPOT, Direction.UP);
        check(storage != null, "sided storage exposed");
        try (Transaction transaction = Transaction.openOuter()) {
            check(storage.insert(ItemVariant.of(Items.WHEAT), 20, transaction) == 20, "ordinary input simulation");
        }
        check(!depot.hasInputStack(), "aborted single insertion unchanged");
        insertWheat(storage);
        check(depot.hasInputStack(), "committed input visible");

        Villager villager = EntityType.VILLAGER.create(world);
        check(villager != null, "ordinary villager created");
        villager.setPos(0.5, 80, 0.5);
        villager.getBrain().setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(world.dimension(), JOB));
        MerchantOffers offers = new MerchantOffers();
        offers.add(new MerchantOffer(new ItemStack(Items.WHEAT, 20), new ItemStack(Items.EMERALD), 16, 2, 0.05f));
        villager.getOffers().clear();
        villager.getOffers().addAll(offers);
        check(villager.getOffers().get(0).getBaseCostA().getCount() == 20, "ordinary merchant offer configured");
        new WorkstationProbe().work(world, villager);
        check(depot.getCurrentTradeCompletedCount() == 1, "actual workstation mixin completed one trade");
        check(depot.getTradeOutputSum() == 1, "output accounting");
        check(((TradingDepotBehaviour) depot.getCommonTradingDepotBehaviour()).getOfferStack().isEmpty(), "ordinary cost consumed");
        check(depot.getCommonTradingDepotBehaviour().getResults().stream()
            .mapToInt(s -> s.is(Items.EMERALD) ? s.getCount() : 0).sum() == 1, "one output emerald");

        DisplayLinkBlockEntity link = (DisplayLinkBlockEntity) world.getBlockEntity(LINK);
        DisplayLinkContext context = new DisplayLinkContext(world, link);
        check(context.getSourceBlockEntity() == depot, "real display link source geometry");
        for (String name : List.of("trade_completed_count", "trade_product_sum")) {
            ResourceLocation legacy = new ResourceLocation("trading_floor", "trading_depot_source_" + name);
            DisplaySource source = DisplaySource.get(legacy);
            check(source != null, "legacy display ID " + legacy);
            check(DisplaySource.getAll(world, DEPOT).contains(source), "source attached to depot");
            String text = source.provideText(context, new DisplayTargetStats(4, 32, null)).get(0).getString();
            check(text.contains("1"), "display supplies actual trade count: " + text);
            link.activeSource = source;
            CompoundTag savedLink = link.saveWithFullMetadata();
            link.load(savedLink);
            check(link.activeSource == source, "display selection survives normal NBT round trip");
        }
        CompoundTag saved = depot.saveWithFullMetadata();
        depot.load(saved);
        check(depot.getCurrentTradeCompletedCount() == 1 && depot.getTradeOutputSum() == 1, "saved trade counters restored");
        try (Transaction transaction = Transaction.openOuter()) {
            check(storage.extract(ItemVariant.of(Items.EMERALD), 1, transaction) == 1, "ordinary output simulation");
        }
        check(depot.getCommonTradingDepotBehaviour().getResults().get(0).getCount() == 1, "aborted single extraction unchanged");
        try (Transaction transaction = Transaction.openOuter()) {
            check(storage.extract(ItemVariant.of(Items.EMERALD), 1, transaction) == 1, "ordinary output extraction");
            transaction.commit();
        }
        depot.tick();
        insertWheat(storage);
        FilteringBehaviour filter = BlockEntityBehaviour.get(world, DEPOT, FilteringBehaviour.TYPE);
        filter.setFilter(new ItemStack(Items.DIAMOND));
        new WorkstationProbe().work(world, villager);
        check(((TradingDepotBehaviour) depot.getCommonTradingDepotBehaviour()).getOfferStack().getCount() == 20, "unmatched filter preserves ordinary input");
        check(depot.getCommonTradingDepotBehaviour().getResults().isEmpty(), "unmatched filter produces no output");

        CreativeModeTabs.tryRebuildTabContents(world.enabledFeatures(), false, world.registryAccess());
        List<ItemStack> tab = new ArrayList<>(AllCreativeModeTabs.BASE_CREATIVE_TAB.tab().getDisplayItems());
        int original = -1, trading = -1, occurrences = 0;
        for (int i = 0; i < tab.size(); i++) {
            if (tab.get(i).is(AllBlocks.DEPOT.asItem())) original = i;
            if (tab.get(i).is(TFRegistry.TRADING_DEPOT.asItem())) { trading = i; occurrences++; }
        }
        check(original >= 0 && trading == original + 1 && occurrences == 1, "creative tab inserts depot exactly once in order");
    }

    private static void prepareAi(MinecraftServer server) {
        ServerLevel world = server.overworld();
        world.setChunkForced(0, 0, true);
        world.setDayTime(6000);
        for (int x = 6; x <= 10; x++) for (int z = -2; z <= 2; z++) {
            world.setBlock(new BlockPos(x, 79, z), Blocks.STONE.defaultBlockState(), 3);
            if (x == 6 || x == 10 || z == -2 || z == 2) {
                world.setBlock(new BlockPos(x, 80, z), Blocks.GLASS.defaultBlockState(), 3);
                world.setBlock(new BlockPos(x, 81, z), Blocks.GLASS.defaultBlockState(), 3);
            }
        }
        world.setBlock(AI_JOB, Blocks.COMPOSTER.defaultBlockState(), 3);
        world.setBlock(AI_DEPOT, TFRegistry.TRADING_DEPOT.getDefaultState()
            .setValue(CommonTradingDepotBlock.FACING, Direction.EAST), 3);
        insertWheat(ItemStorage.SIDED.find(world, AI_DEPOT, Direction.UP));
        Villager villager = EntityType.VILLAGER.create(world);
        villager.setPos(8.5, 80, -0.5);
        villager.setVillagerData(villager.getVillagerData().setProfession(VillagerProfession.FARMER).setLevel(1));
        villager.refreshBrain(world);
        villager.getBrain().setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(world.dimension(), AI_JOB));
        villager.getBrain().setActiveActivityIfPossible(Activity.WORK);
        villager.getOffers().clear();
        villager.getOffers().add(new MerchantOffer(new ItemStack(Items.WHEAT, 20), new ItemStack(Items.EMERALD), 16, 2, 0.05f));
        check(world.addFreshEntity(villager), "normal AI villager added to ticking disposable world");
        System.out.println("TF_SMOKE waiting for autonomous daylight work");
    }

    private static void insertWheat(Storage<ItemVariant> storage) {
        try (Transaction transaction = Transaction.openOuter()) {
            check(storage.insert(ItemVariant.of(Items.WHEAT), 20, transaction) == 20, "ordinary 20-wheat input accepted");
            transaction.commit();
        }
    }

    private static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
        checks++;
        System.out.println("TF_SMOKE OK " + label);
    }

    public static class WorkstationProbe extends WorkAtPoi {
        public void work(ServerLevel world, Villager villager) { useWorkstation(world, villager); }
    }
}
