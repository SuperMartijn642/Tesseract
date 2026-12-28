package com.supermartijn642.tesseract.manager;

import com.supermartijn642.tesseract.Tesseract;
import com.supermartijn642.tesseract.TesseractBlockEntity;
import com.supermartijn642.tesseract.packets.PacketAddTesseractReferences;
import com.supermartijn642.tesseract.packets.PacketRemoveTesseractReferences;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ReferenceOpenHashMap;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.dimension.DimensionType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.world.ChunkEvent;

import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Created 12/16/2020 by SuperMartijn642
 */
public class TesseractTracker {

    public static final TesseractTracker SERVER = new TesseractTracker();
    public static final TesseractTracker CLIENT = new TesseractTracker();

    private static long referenceIndexCounter = 0;

    public static TesseractTracker getInstance(World level){
        return level.isClientSide ? CLIENT : SERVER;
    }

    public static void registerListeners(){
        MinecraftForge.EVENT_BUS.addListener(TesseractTracker::onTick);
        MinecraftForge.EVENT_BUS.addListener(TesseractTracker::onChunkLoad);
    }

    private final Int2ObjectMap<Map<BlockPos,TesseractReference>> tesseracts = new Int2ObjectOpenHashMap<>();
    private final Set<TesseractReference> dirtyReferences = new HashSet<>();
    private final Set<TesseractReference> referencesToBeRemoved = new HashSet<>();
    private final Set<TesseractReference> referencesToBeSaved = new HashSet<>();
    private final Set<Long> referencesToBeUnsaved = new HashSet<>();

    public TesseractReference add(TesseractBlockEntity self){
        int dimension = self.getLevel().getDimension().getType().getId();
        BlockPos pos = self.getBlockPos();
        TesseractReference reference = this.getReference(dimension, pos);
        if(reference != null){
            // If the reference is in the removal queue, remove it now
            if(!this.referencesToBeRemoved.remove(reference))
                return reference;
            this.removeReference(reference);
        }
        // Create a new reference
        if(this == SERVER){
            reference = new TesseractReference(referenceIndexCounter++, self);
            this.markDirty(reference);
        }else
            reference = new TesseractReference(0, self);
        this.tesseracts.computeIfAbsent(dimension, o -> new Object2ReferenceOpenHashMap<>()).put(pos, reference);
        return reference;
    }

    public void add(TesseractReference reference){
        if(this == CLIENT){
            int dimension = reference.getDimension();
            BlockPos pos = reference.getPos();
            TesseractReference oldReference = this.tesseracts.computeIfAbsent(dimension, o -> new Object2ReferenceOpenHashMap<>()).put(pos, reference);
            if(oldReference != null && oldReference != reference && oldReference.canBeAccessed())
                oldReference.getTesseract().invalidateReference();
        }
    }

    public TesseractReference getReference(int dimension, BlockPos pos){
        return this.tesseracts.containsKey(dimension) ? this.tesseracts.get(dimension).get(pos) : null;
    }

    public void forEachReference(Consumer<TesseractReference> consumer){
        for(Map<BlockPos,TesseractReference> references : this.tesseracts.values())
            references.values().forEach(consumer);
    }

    public void remove(World level, BlockPos pos){
        int dimension = level.dimension.getType().getId();
        this.remove(dimension, pos);
    }

    public void remove(int dimension, BlockPos pos){
        if(this == SERVER){
            TesseractReference reference = this.getReference(dimension, pos);
            if(reference != null)
                this.referencesToBeRemoved.add(reference);
        }else if(this.tesseracts.containsKey(dimension))
            this.tesseracts.get(dimension).remove(pos);
    }

    private void removeReference(TesseractReference reference){
        reference.delete();
        this.tesseracts.get(reference.getDimension()).remove(reference.getPos());
        this.dirtyReferences.remove(reference);
        this.referencesToBeUnsaved.add(reference.getSaveIndex());
        this.referencesToBeSaved.remove(reference);
    }

    void markDirty(TesseractReference reference){
        this.dirtyReferences.add(reference);
        this.referencesToBeSaved.add(reference);
    }

    public static void onTick(TickEvent.WorldTickEvent e){
        if(e.world.isClientSide || e.phase != TickEvent.Phase.END || e.world.getDimension().getType() != DimensionType.OVERWORLD)
            return;

        // Handle removed references
        if(!SERVER.referencesToBeRemoved.isEmpty()){
            for(TesseractReference reference : SERVER.referencesToBeRemoved)
                SERVER.removeReference(reference);
            Tesseract.CHANNEL.sendToAllPlayers(new PacketRemoveTesseractReferences(new ArrayList<>(SERVER.referencesToBeRemoved)));
            SERVER.referencesToBeRemoved.clear();
        }
        // Handle dirty references
        if(!SERVER.dirtyReferences.isEmpty()){
            Tesseract.CHANNEL.sendToAllPlayers(new PacketAddTesseractReferences(new ArrayList<>(SERVER.dirtyReferences), false));
            SERVER.dirtyReferences.clear();
        }
    }

    public static void onChunkLoad(ChunkEvent.Load e){
        // The event is also fired for partially generated chunks, those don't have a level
        if(e.getChunk().getPos().x != 0 || e.getChunk().getPos().z != 0 || !(e.getChunk() instanceof Chunk) || e.getWorld().isClientSide())
            return;

        // Versions 1.0.39 to 1.0.41 registered all newly placed tesseracts at (0,0,0), so remove that reference if there's no tesseract
        if(e.getChunk().getBlockState(BlockPos.ZERO).getBlock() != Tesseract.tesseract)
            SERVER.remove(e.getWorld().getDimension().getType().getId(), BlockPos.ZERO);
    }

    public void clear(){
        if(this == SERVER)
            throw new IllegalStateException("Server references cannot be cleared!");
        this.tesseracts.clear();
    }

    public static void saveReferences(Path saveDirectory){
        Path directory = saveDirectory.resolve("tesseract/tracking");
        try{
            Files.createDirectories(directory);
        }catch(IOException e){
            Tesseract.LOGGER.error("Failed to create tesseract reference save directory!", e);
            return;
        }

        // Keep references which failed to save, so they are tried again next time
        SERVER.referencesToBeSaved.removeIf(reference -> {
            Path file = directory.resolve("tesseract" + reference.getSaveIndex() + ".nbt");
            try{
                TesseractSaveHandler.writeFile(file, reference.write());
                return true;
            }catch(Exception e){
                Tesseract.LOGGER.error("Failed to save tesseract reference file '" + file + "'!", e);
                return false;
            }
        });
        for(Long index : SERVER.referencesToBeUnsaved){
            Path file = directory.resolve("tesseract" + index + ".nbt");
            try{
                Files.deleteIfExists(file);
            }catch(IOException e){
                Tesseract.LOGGER.error("Failed to remove tesseract reference file '" + file + "'!", e);
            }
        }
        SERVER.referencesToBeUnsaved.clear();
    }

    public static void loadReferences(Path saveDirectory){
        SERVER.tesseracts.clear();
        SERVER.dirtyReferences.clear();
        SERVER.referencesToBeRemoved.clear();
        SERVER.referencesToBeSaved.clear();
        SERVER.referencesToBeUnsaved.clear();
        referenceIndexCounter = 0;

        Path directory = saveDirectory.resolve("tesseract/tracking");
        if(Files.exists(directory)){
            try(Stream<Path> files = Files.list(directory)){
                files.forEach(file -> {
                    if(Files.isRegularFile(file)){
                        String fileName = file.getFileName().toString();
                        if(fileName.startsWith("tesseract") && fileName.endsWith(".nbt")){
                            try{
                                long index = Long.parseLong(file.getFileName().toString().substring("tesseract".length(), file.getFileName().toString().length() - ".nbt".length()));
                                if(index >= referenceIndexCounter)
                                    referenceIndexCounter = index + 1;
                                CompoundNBT tag;
                                try(DataInputStream input = new DataInputStream(Files.newInputStream(file))){
                                    tag = CompressedStreamTools.read(input);
                                }
                                TesseractReference reference = new TesseractReference(index, tag, false);
                                SERVER.tesseracts.computeIfAbsent(reference.getDimension(), o -> new Object2ReferenceOpenHashMap<>()).put(reference.getPos(), reference);
                            }catch(Exception exception){
                                Tesseract.LOGGER.error("Failed to read tesseract data from file '~/tesseract/tracking/" + file.getFileName() + "':", exception);
                            }
                        }
                    }
                });
            }catch(IOException e){
                Tesseract.LOGGER.error("Failed to load tesseract references!", e);
            }
        }
        System.out.println("Loaded " + SERVER.tesseracts.values().stream().map(Map::values).mapToLong(Collection::size).sum() + " tesseract references!");
    }

    public static void unloadReferences(){
        SERVER.tesseracts.clear();
        SERVER.dirtyReferences.clear();
        SERVER.referencesToBeRemoved.clear();
        SERVER.referencesToBeSaved.clear();
        SERVER.referencesToBeUnsaved.clear();
    }

    public static void sendReferences(PlayerEntity player){
        Collection<TesseractReference> references = SERVER.tesseracts.values().stream().map(Map::values).flatMap(Collection::stream).collect(Collectors.toList());
        Tesseract.CHANNEL.sendToPlayer(player, new PacketAddTesseractReferences(references, true));
    }
}
