package com.boydti.fawe.bukkit.v1_8;

import com.boydti.fawe.Fawe;
import com.boydti.fawe.FaweCache;
import com.boydti.fawe.bukkit.v0.BukkitQueue_0;
import com.boydti.fawe.example.CharFaweChunk;
import com.boydti.fawe.object.FaweChunk;
import com.boydti.fawe.object.FaweQueue;
import com.boydti.fawe.object.RunnableVal2;
import com.boydti.fawe.object.change.MutableEntityChange;
import com.boydti.fawe.util.MainUtil;
import com.boydti.fawe.util.MathMan;
import com.sk89q.jnbt.CompoundTag;
import com.sk89q.jnbt.ListTag;
import com.sk89q.jnbt.StringTag;
import com.sk89q.jnbt.Tag;
import com.sk89q.worldedit.internal.Constants;
import java.util.*;
import net.minecraft.server.v1_8_R3.*;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.craftbukkit.v1_8_R3.CraftChunk;
import org.bukkit.event.entity.CreatureSpawnEvent;

public class BukkitChunk_1_8 extends CharFaweChunk<Chunk, BukkitQueue18R3> {
    /**
     * A FaweSections object represents a chunk and the blocks that you wish to change in it.
     *
     * @param parent
     * @param x
     * @param z
     */
    public BukkitChunk_1_8(FaweQueue parent, int x, int z) {
        super(parent, x, z);
    }

    public BukkitChunk_1_8(FaweQueue parent, int x, int z, char[][] ids, short[] count, short[] air, byte[] heightMap) {
        super(parent, x, z, ids, count, air, heightMap);
    }

    @Override
    public CharFaweChunk copy(boolean shallow) {
        BukkitChunk_1_8 copy;
        if (shallow) {
            copy = new BukkitChunk_1_8(getParent(), getX(), getZ(), ids, count, air, heightMap);
            copy.biomes = biomes;
            copy.chunk = chunk;
        } else {
            copy = new BukkitChunk_1_8(getParent(), getX(), getZ(), (char[][]) MainUtil.copyNd(ids), count.clone(), air.clone(), heightMap.clone());
            copy.biomes = biomes != null ? biomes.clone() : null;
            copy.chunk = chunk;
        }
        return copy;
    }

    @Override
    public Chunk getNewChunk() {
        return Bukkit.getWorld(getParent().getWorldName()).getChunkAt(getX(), getZ());
    }

    @Override
    public void start() {
        getChunk().load(true);
    }

    @Override
    public FaweChunk call() {
        CraftChunk chunk = (CraftChunk) this.getChunk();
        int bx = this.getX() << 4;
        int bz = this.getZ() << 4;
        net.minecraft.server.v1_8_R3.Chunk nmsChunk = chunk.getHandle();
        nmsChunk.f(true); // Modified
        nmsChunk.mustSave = true;
        net.minecraft.server.v1_8_R3.World nmsWorld = nmsChunk.getWorld();
        try {
            final boolean flag = getParent().getWorld().getEnvironment() == World.Environment.NORMAL;
            // Sections
            ChunkSection[] sections = nmsChunk.getSections();
            Map<BlockPosition, TileEntity> tiles = nmsChunk.getTileEntities();
            Collection<Entity>[] entities = nmsChunk.getEntitySlices();
            RunnableVal2<FaweChunk, FaweChunk> changeTask = getParent().getChangeTask();
            Set<CompoundTag> removedEntities = changeTask == null ? null : new HashSet<>();
            removeEntities(nmsWorld, entities, removedEntities);
            HashSet<CompoundTag> spawnedEntities = changeTask == null || getEntities().isEmpty() ? null : new HashSet<>();
            spawnEntities(nmsWorld, spawnedEntities);
            if (changeTask != null) {
                CharFaweChunk previous = getParent().getPrevious(this, sections, tiles, null,
                        Collections.emptySet(), false);
                for (CompoundTag removed : removedEntities) {
                    previous.setEntity(removed);
                }
                this.entities = spawnedEntities;
                changeTask.run(previous, this);
            }
            // Set blocks
            BitSet changedColumns = new BitSet(256);
            for (int j = 0; j < sections.length; j++) {
                int count = this.getCount(j);
                if (count == 0) {
                    continue;
                }
                char[] newArray = this.getIdArray(j);
                if (newArray == null) {
                    continue;
                }
                int countAir = this.getAir(j);
                ChunkSection section = sections[j];
                if (section != null && BukkitQueue18R3.isDirty != null) {
                    BukkitQueue18R3.isDirty.set(section, true);
                }
                if (section == null) {
                    if (count == countAir) {
                        continue;
                    }
                    // The section retains its array. Keep the queued edit independent of world data.
                    sections[j] = new ChunkSection(j << 4, flag, Arrays.copyOf(newArray, newArray.length));
                    for (int k = 0; k < newArray.length; k++) {
                        if (newArray[k] > 1) {
                            changedColumns.set(k & 255);
                        }
                    }
                    continue;
                }
                if (count >= 4096) {
                    changedColumns.set(0, 256);
                    if (count == countAir) {
                        sections[j] = null;
                        continue;
                    }
                    sections[j] = new ChunkSection(j << 4, flag, Arrays.copyOf(newArray, newArray.length));
                    continue;
                }
                int by = j << 4;
                char[] currentArray = section.getIdArray();
                int solid = 0;
                int existingId;
                for (int k = 0; k < newArray.length; k++) {
                    char n = newArray[k];
                    if (n != 0) {
                        changedColumns.set(k & 255);
                    }
                    switch (n) {
                        case 0:
                            continue;
                        case 1:
                            existingId = currentArray[k];
                            if (existingId > 1) {
                            if (FaweCache.hasLight(existingId >> 4)) {
                                    int x = FaweCache.CACHE_X[j][k];
                                    int y = FaweCache.CACHE_Y[j][k];
                                    int z = FaweCache.CACHE_Z[j][k];
                                    getParent().getRelighter().addLightUpdate(bx + x, y, bz + z);
                                }
                                solid--;
                                currentArray[k] = 0;
                            }
                            continue;
                        default:
                            existingId = currentArray[k];
                            if (existingId <= 1) {
                                solid++;
                            } else if (FaweCache.hasLight(existingId >> 4)) {
                                int x = FaweCache.CACHE_X[j][k];
                                int y = FaweCache.CACHE_Y[j][k];
                                int z = FaweCache.CACHE_Z[j][k];
                                getParent().getRelighter().addLightUpdate(bx + x, y, bz + z);
                            }
                            currentArray[k] = n;
                            continue;
                    }
                }
                getParent().setCount(0, getParent().getNonEmptyBlockCount(section) + solid, section);
            }
            getParent().recalculateHeightMap(nmsChunk, changedColumns);

            Map<Short, CompoundTag> tilesToSpawn = this.getTiles();
            // Trim tiles
            Iterator<Map.Entry<BlockPosition, TileEntity>> iterator = tiles.entrySet().iterator();
            HashMap<BlockPosition, TileEntity> toRemove = null;
            while (iterator.hasNext()) {
                Map.Entry<BlockPosition, TileEntity> tile = iterator.next();
                BlockPosition pos = tile.getKey();
                int lx = pos.getX() & 15;
                int ly = pos.getY();
                int lz = pos.getZ() & 15;
                int j = FaweCache.CACHE_I[ly][lz][lx];
                char[] array = this.getIdArray(j);
                if (array == null) {
                    continue;
                }
                int k = FaweCache.CACHE_J[ly][lz][lx];
                if (array[k] != 0) {
                    TileEntity existing = tile.getValue();
                    int combined = array[k];
                    short tileKey = MathMan.tripleBlockCoord(lx, ly, lz);
                    // Reusing a matching tile lets us restore NBT without replacing a ticking tile.
                    if (!existing.x() && tilesToSpawn.containsKey(tileKey)) {
                        Block newBlock = Block.getById(combined >> 4);
                        if (newBlock instanceof IContainer) {
                            TileEntity replacement = ((IContainer) newBlock).a(nmsWorld, combined & 15);
                            if (replacement != null && replacement.getClass() == existing.getClass()) {
                                continue;
                            }
                        }
                    }
                    if (toRemove == null) {
                        toRemove = new HashMap<>();
                    }
                    toRemove.put(pos, existing);
                }
            }
            if (toRemove != null) {
                for (Map.Entry<BlockPosition, TileEntity> entry : toRemove.entrySet()) {
                    BlockPosition bp = entry.getKey();
                    TileEntity tile = entry.getValue();
                    tiles.remove(bp);
                    // Queue cleanup by instance; lookup by position can create and remove the new tile.
                    synchronized (nmsWorld) {
                        nmsWorld.b(tile);
                    }
                    tile.y();
                    tile.E();
                }

            }
            // Set biomes
            if (this.biomes != null) {
                byte[] currentBiomes = nmsChunk.getBiomeIndex();
                for (int i = 0 ; i < this.biomes.length; i++) {
                    byte biome = this.biomes[i];
                    if (biome != 0) {
                        if (biome == -1) biome = 0;
                        currentBiomes[i] = biome;
                    }
                }
            }
            // Set tiles
            for (Map.Entry<Short, CompoundTag> entry : tilesToSpawn.entrySet()) {
                CompoundTag nativeTag = entry.getValue();
                short blockHash = entry.getKey();
                int x = (blockHash >> 12 & 0xF) + bx;
                int y = (blockHash & 0xFF);
                int z = (blockHash >> 8 & 0xF) + bz;
                BlockPosition pos = new BlockPosition(x, y, z); // Set pos
                TileEntity tileEntity = nmsWorld.getTileEntity(pos);
                if (tileEntity != null) {
                    NBTTagCompound tag = (NBTTagCompound) BukkitQueue18R3.fromNative(nativeTag);
                    tag.set("x", new NBTTagInt(x));
                    tag.set("y", new NBTTagInt(y));
                    tag.set("z", new NBTTagInt(z));
                    tileEntity.a(tag); // ReadTagIntoTile
                }
            }
        } catch (Throwable e) {
            MainUtil.handleError(e);
        }
        return this;
    }

    private void removeEntities(net.minecraft.server.v1_8_R3.World world, Collection<Entity>[] slices,
                                Set<CompoundTag> removed) {
        Set<UUID> explicit = getEntityRemoves();
        boolean keep = getParent().getSettings().EXPERIMENTAL.KEEP_ENTITIES_IN_BLOCKS;
        for (int layer = 0; layer < slices.length; layer++) {
            int count = keep ? 0 : getCount(layer);
            if (count == 0 && explicit.isEmpty()) {
                continue;
            }
            Collection<Entity> slice = slices[layer];
            char[] blocks = count > 0 ? getIdArray(layer) : null;
            synchronized (BukkitQueue_0.class) {
                for (Entity entity : slice.toArray(new Entity[0])) {
                    if (entity instanceof EntityPlayer) {
                        continue;
                    }
                    if (!explicit.contains(entity.getUniqueID()) && count < 4096 && !isOverwritten(entity, blocks)) {
                        continue;
                    }
                    if (removed != null) {
                        CompoundTag state = snapshotEntity(entity);
                        if (state != null) {
                            removed.add(state);
                        }
                    }
                    world.removeEntity(entity);
                }
            }
        }
    }

    private boolean isOverwritten(Entity entity, char[] blocks) {
        if (blocks == null) {
            return false;
        }
        int y = MathMan.roundInt(entity.locY);
        return y >= 0 && y <= 255 && blocks[FaweCache.CACHE_J[y]
                [MathMan.roundInt(entity.locZ) & 15][MathMan.roundInt(entity.locX) & 15]] != 0;
    }

    private void spawnEntities(net.minecraft.server.v1_8_R3.World world, Set<CompoundTag> spawned) {
        Set<CompoundTag> pending = getEntities();
        if (pending.isEmpty()) {
            return;
        }
        synchronized (BukkitQueue_0.class) {
            for (CompoundTag nativeTag : pending) {
                Map<String, Tag> data = nativeTag.getValue();
                Tag id = data.get("Id");
                Tag pos = data.get("Pos");
                Tag rot = data.get("Rotation");
                if (!(id instanceof StringTag) || !(pos instanceof ListTag) || !(rot instanceof ListTag)) {
                    Fawe.debug("Unknown entity tag: " + nativeTag);
                    continue;
                }
                Entity entity = EntityTypes.createEntityByName(((StringTag) id).getValue(), world);
                if (entity == null) {
                    continue;
                }
                UUID uuid = MutableEntityChange.keepsUuid(nativeTag) ? MutableEntityChange.entityUuid(nativeTag) : null;
                if (uuid != null && world instanceof WorldServer && ((WorldServer) world).getEntity(uuid) != null) {
                    continue;
                }
                NBTTagCompound tag = (NBTTagCompound) BukkitQueue18R3.fromNative(
                        MutableEntityChange.withoutRestoreMarker(nativeTag));
                for (String key : Constants.NO_COPY_ENTITY_NBT_FIELDS) {
                    tag.remove(key);
                }
                if (uuid != null) {
                    tag.setLong("UUIDMost", uuid.getMostSignificantBits());
                    tag.setLong("UUIDLeast", uuid.getLeastSignificantBits());
                }
                entity.f(tag);
                ListTag location = (ListTag) pos;
                ListTag rotation = (ListTag) rot;
                entity.setLocation(location.asDouble(0), location.asDouble(1), location.asDouble(2),
                        rotation.getFloat(0), rotation.getFloat(1));
                if (world.addEntity(entity, CreatureSpawnEvent.SpawnReason.CUSTOM) && spawned != null) {
                    CompoundTag state = snapshotEntity(entity);
                    if (state != null) {
                        spawned.add(state);
                    }
                }
            }
        }
    }

    private CompoundTag snapshotEntity(Entity entity) {
        String id = EntityTypes.b(entity);
        if (id == null) {
            return null;
        }
        NBTTagCompound tag = new NBTTagCompound();
        entity.e(tag);
        tag.setString("Id", id);
        return (CompoundTag) BukkitQueue18R3.toNative(tag);
    }
}
