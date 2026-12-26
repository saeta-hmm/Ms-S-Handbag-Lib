package dev.saeta.handbaglib.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.saeta.handbaglib.HandbagLib;import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.*;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

@EventBusSubscriber(modid = HandbagLib.MOD_ID, value = Dist.CLIENT)
public class UsableItemsManager {

    private static ConcurrentHashMap<Supplier<? extends Item> , Supplier<AbstractUsableItemHandler>> pendingItems = new ConcurrentHashMap<>();
    private static ConcurrentHashMap<Supplier<? extends Block> , Supplier<AbstractUsableItemHandler>> pendingBlocks = new ConcurrentHashMap<>();
    private static ConcurrentHashMap<TagKey<Item> , Supplier<AbstractUsableItemHandler>> pendingItemTagKeys = new ConcurrentHashMap<>();
    private static ConcurrentHashMap<TagKey<Block> , Supplier<AbstractUsableItemHandler>> pendingBlockTagKeys = new ConcurrentHashMap<>();
    private static final CopyOnWriteArrayList<BiConsumer<RecipeManager, Map<Block, Supplier<AbstractUsableItemHandler>>>> recipeBlockRegistrationHandlers = new  CopyOnWriteArrayList<>();

    private static AbstractUsableItemHandler currentItemHandler;

    private static Map<Item, Supplier<AbstractUsableItemHandler>> itemToHandlerMap;
    private static Map<TagKey<Item>, Supplier<AbstractUsableItemHandler>> tagToHandlerMap;

    private static Map<Block, Supplier<AbstractUsableItemHandler>> blockToHandlerMap;
    private static Map<TagKey<Block>, Supplier<AbstractUsableItemHandler>> blockTagToHandlerMap;

    private static Map<Block, Supplier<AbstractUsableItemHandler>> recipeBlockToHandlerMap = new HashMap<>();

    private static void initItems() {

        if (itemToHandlerMap != null) return;

        itemToHandlerMap = new HashMap<>();
        for(var entry : pendingItems.entrySet()) {
            itemToHandlerMap.put(entry.getKey().get(), entry.getValue());
        }
        pendingItems = null;


        tagToHandlerMap = new HashMap<>();
        tagToHandlerMap.putAll(pendingItemTagKeys);
        pendingItemTagKeys = null;

    }

    private static void initBlocks() {

        if (blockToHandlerMap != null) return;


        blockToHandlerMap = new HashMap<>();
        for(var entry : pendingBlocks.entrySet()) {
            blockToHandlerMap.put(entry.getKey().get(), entry.getValue());
        }
        pendingBlocks = null;


        blockTagToHandlerMap = new HashMap<>();
        blockTagToHandlerMap.putAll(pendingBlockTagKeys);
        pendingBlockTagKeys = null;

    }


    public static<T extends Item> void registerItem(FMLClientSetupEvent event, Supplier<T> itemSupplier, Supplier<AbstractUsableItemHandler> useHandler) {
        if(pendingItems == null) return;
        pendingItems.put(itemSupplier, useHandler);
    }

    public static void registerItemTag(FMLClientSetupEvent event, TagKey<Item> tagKey, Supplier<AbstractUsableItemHandler> useHandler) {
        if(pendingItemTagKeys == null) return;
        pendingItemTagKeys.put(tagKey, useHandler);
    }

    public static<T extends Block> void registerBlock(FMLClientSetupEvent event, Supplier<T> blockSupplier, Supplier<AbstractUsableItemHandler> useHandler) {
        if(pendingBlocks == null) return;
        pendingBlocks.put(blockSupplier, useHandler);
    }

    public static void registerRecipeBlockHandler(FMLClientSetupEvent event, BiConsumer<RecipeManager, Map<Block, Supplier<AbstractUsableItemHandler>>> registrationCallback) {
        if(pendingBlocks == null) return;
        recipeBlockRegistrationHandlers.add(registrationCallback);
    }

    public static void registerBlockTag(FMLClientSetupEvent event, TagKey<Block> tagKey, Supplier<AbstractUsableItemHandler> useHandler) {
        if(pendingBlockTagKeys == null) return;
        pendingBlockTagKeys.put(tagKey, useHandler);
    }

    @SubscribeEvent
    public static void onRecipesUpdated(RecipesUpdatedEvent event) {
        RecipeManager recipeManager = event.getRecipeManager();

        recipeBlockToHandlerMap = new HashMap<>();

        for(var handler : recipeBlockRegistrationHandlers) {
            handler.accept(recipeManager, recipeBlockToHandlerMap);
        }

    }


    @SubscribeEvent
    public static void handleClick(InputEvent.MouseButton.Pre event) {

        Player player = Minecraft.getInstance().player;

        if (player == null) {
            return;
        }
        if (currentItemHandler == null) {
            if (Minecraft.getInstance().screen == null && event.getButton() == InputConstants.MOUSE_BUTTON_RIGHT && event.getAction() == InputConstants.PRESS) {
                currentItemHandler = getCurrentItemHandler(player);
                if (currentItemHandler != null) {
                    currentItemHandler.onStart();
                }
            }
        } else {
            if (event.getButton() == InputConstants.MOUSE_BUTTON_RIGHT) {

                if (currentItemHandler.onRightClick(event.getAction() == InputConstants.PRESS)) event.setCanceled(true);

            } else if (event.getButton() == InputConstants.MOUSE_BUTTON_LEFT) {

                if (currentItemHandler.onLeftClick(event.getAction() == InputConstants.PRESS)) event.setCanceled(true);

            }
        }


    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Pre event) {
        if (currentItemHandler != null) {
            currentItemHandler.onTick();
        }
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (currentItemHandler != null) {
            currentItemHandler.onRenderHand(event);
        }
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (currentItemHandler != null) {
            currentItemHandler.onRenderLevelStage(event);
        }
    }

    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Post event) {
        if (currentItemHandler != null) {
            currentItemHandler.onRenderFrame(event);
        }
    }

    @SubscribeEvent
    public static void onRenderGuiLayer(RenderGuiLayerEvent.Post event) {
        if (currentItemHandler != null) {
            currentItemHandler.onRenderGuiLayer(event);
        }
    }

    @SubscribeEvent
    public static void handleInteractions(InputEvent.MouseButton.InteractionKeyMappingTriggered event) {
        if (currentItemHandler != null) {
            currentItemHandler.handleInteractions(event);
        }
    }


    public static void explodeCurrentHandler() {
        currentItemHandler = null;
    }

    private static AbstractUsableItemHandler getCurrentItemHandler(Player player) {
        initItems();
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            return getEmptyHandHandler(player);
        }
        if (itemToHandlerMap.get(stack.getItem()) != null) {
            return itemToHandlerMap.get(stack.getItem()).get();
        }

        for (var entry : tagToHandlerMap.entrySet()) {
            if (stack.is(entry.getKey())) {
                return entry.getValue().get();
            }
        }

        return null;
    }

    private static AbstractUsableItemHandler getEmptyHandHandler(Player player) {
        Minecraft minecraft = Minecraft.getInstance();
        HitResult hitResult = minecraft.hitResult;

        if (hitResult instanceof BlockHitResult blockHitResult && blockHitResult.getType() != HitResult.Type.MISS) {
            Level level = minecraft.level;
            BlockPos pos = blockHitResult.getBlockPos();
            BlockState blockState = level.getBlockState(pos);

            return getHandlerFromBlockState(blockState);
        }

        return null;
    }

    private static AbstractUsableItemHandler getHandlerFromBlockState(BlockState blockState) {
        initBlocks();

        if (blockToHandlerMap.containsKey(blockState.getBlock())) {
            return blockToHandlerMap.get(blockState.getBlock()).get();
        }

        if(recipeBlockToHandlerMap.containsKey(blockState.getBlock())) {
            return recipeBlockToHandlerMap.get(blockState.getBlock()).get();
        }

        for (var entry : blockTagToHandlerMap.entrySet()) {
            if (blockState.is(entry.getKey())) {
                return entry.getValue().get();
            }
        }

        return null;
    }

}
