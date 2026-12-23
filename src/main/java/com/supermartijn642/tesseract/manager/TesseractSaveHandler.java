package com.supermartijn642.tesseract.manager;

import com.supermartijn642.core.CommonUtils;
import com.supermartijn642.tesseract.TesseractConfig;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;

import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.*;

/**
 * Created 14/04/2023 by SuperMartijn642
 */
public class TesseractSaveHandler {

    private static long lastSaveTime = 0;

    public static void registerListeners(){
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> onJoin(handler.getPlayer()));
        ServerTickEvents.END_SERVER_TICK.register(TesseractSaveHandler::tick);
        ServerWorldEvents.LOAD.register(TesseractSaveHandler::load);
        ServerWorldEvents.UNLOAD.register(TesseractSaveHandler::unload);
    }

    private static void onJoin(Player player){
        if(player.getCommandSenderWorld().isClientSide)
            return;

        TesseractTracker.sendReferences(player);
        TesseractChannelManager.sendChannels(player);
    }

    private static void tick(MinecraftServer server){
        if(System.currentTimeMillis() - lastSaveTime >= TesseractConfig.saveInterval.get() * 60000){
            Path saveDirectory = CommonUtils.getServer().getWorldPath(LevelResource.ROOT);
            TesseractTracker.saveReferences(saveDirectory);
            TesseractChannelManager.saveChannels(saveDirectory);
            lastSaveTime = System.currentTimeMillis();
        }
    }

    public static void save(Level level){
        if(level.isClientSide() || level.dimension() != Level.OVERWORLD)
            return;

        Path saveDirectory = CommonUtils.getServer().getWorldPath(LevelResource.ROOT);
        TesseractTracker.saveReferences(saveDirectory);
        TesseractChannelManager.saveChannels(saveDirectory);
        lastSaveTime = System.currentTimeMillis();
    }

    private static void load(MinecraftServer server, Level level){
        if(level.isClientSide() || level.dimension() != Level.OVERWORLD)
            return;

        Path saveDirectory = CommonUtils.getServer().getWorldPath(LevelResource.ROOT);
        TesseractTracker.loadReferences(saveDirectory);
        TesseractChannelManager.loadChannels(saveDirectory);
        lastSaveTime = System.currentTimeMillis();
    }

    private static void unload(MinecraftServer server, Level level){
        if(level.isClientSide() || level.dimension() != Level.OVERWORLD)
            return;

        // Clear all references and channels when the server stops
        TesseractTracker.unloadReferences();
        TesseractChannelManager.SERVER.clear();
    }

    static void writeFile(Path file, CompoundTag tag) throws IOException{
        // Write to a temporary file first, so the old file stays intact if the game crashes whilst writing
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        try(DataOutputStream output = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(temp, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE, StandardOpenOption.SYNC)))){
            NbtIo.write(tag, output);
        }
        try{
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        }catch(AtomicMoveNotSupportedException ignore){
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
