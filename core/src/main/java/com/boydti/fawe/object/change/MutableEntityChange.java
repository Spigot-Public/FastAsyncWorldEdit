package com.boydti.fawe.object.change;

import com.boydti.fawe.Fawe;
import com.boydti.fawe.object.FaweQueue;
import com.boydti.fawe.object.HasFaweQueue;
import com.boydti.fawe.util.ExtentTraverser;
import com.boydti.fawe.util.MathMan;
import com.sk89q.jnbt.CompoundTag;
import com.sk89q.jnbt.ByteTag;
import com.sk89q.jnbt.ListTag;
import com.sk89q.jnbt.LongTag;
import com.sk89q.jnbt.Tag;
import com.sk89q.worldedit.WorldEditException;
import com.sk89q.worldedit.extent.Extent;
import com.sk89q.worldedit.history.UndoContext;
import com.sk89q.worldedit.history.change.Change;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class MutableEntityChange implements Change {
    private static final String RESTORE_KEY = "FAWERestoreEntityUUID";
    private static final ByteTag RESTORE_MARKER = new ByteTag((byte) 1);

    public CompoundTag tag;
    public boolean create;

    public MutableEntityChange(CompoundTag tag, boolean create) {
        this.tag = tag;
        this.create = create;
    }

    @Override
    public void undo(UndoContext context) throws WorldEditException {
        if (!create) {
            create(context);
        } else {
            delete(context);
        }
    }

    @Override
    public void redo(UndoContext context) throws WorldEditException {
        if (create) {
            create(context);
        } else {
            delete(context);
        }
    }

    public void delete(UndoContext context) {
        Extent extent = context.getExtent();
        HasFaweQueue extentQueue = new ExtentTraverser<>(extent).findAndGet(HasFaweQueue.class);
        if (extentQueue == null) {
            Fawe.debug("FAWE doesn't support: " + context + " for " + getClass() + " (bug Empire92)");
            return;
        }
        ListTag position = position(tag);
        UUID uuid = entityUuid(tag);
        if (position == null || uuid == null) {
            return;
        }
        FaweQueue queue = extentQueue.getQueue();
        queue.removeEntity(MathMan.roundInt(position.asDouble(0)), MathMan.roundInt(position.asDouble(1)),
                MathMan.roundInt(position.asDouble(2)), uuid);
    }

    public void create(UndoContext context) {
        Extent extent = context.getExtent();
        HasFaweQueue extentQueue = new ExtentTraverser<>(extent).findAndGet(HasFaweQueue.class);
        if (extentQueue != null) {
            perform(extentQueue.getQueue());
        } else {
            Fawe.debug("FAWE does not support: " + extent + " for " + getClass() + " (bug Empire92)");
        }
    }

    public void perform(FaweQueue queue) {
        ListTag position = position(tag);
        if (position == null) {
            return;
        }
        UUID uuid = entityUuid(tag);
        CompoundTag queued = uuid == null ? tag : restoreTag(tag, uuid);
        queue.setEntity(MathMan.roundInt(position.asDouble(0)), MathMan.roundInt(position.asDouble(1)),
                MathMan.roundInt(position.asDouble(2)), queued);
    }

    private static ListTag position(CompoundTag tag) {
        Tag position = tag.getValue().get("Pos");
        if (!(position instanceof ListTag) || ((ListTag) position).getValue().size() < 3) {
            return null;
        }
        return (ListTag) position;
    }

    public static UUID entityUuid(CompoundTag tag) {
        Map<String, Tag> map = tag.getValue();
        Tag most = map.get("UUIDMost");
        Tag least = map.get("UUIDLeast");
        if (!(most instanceof LongTag) || !(least instanceof LongTag)) {
            most = map.get("PersistentIDMSB");
            least = map.get("PersistentIDLSB");
        }
        if (most instanceof LongTag && least instanceof LongTag) {
            return new UUID(((LongTag) most).getValue(), ((LongTag) least).getValue());
        }
        return null;
    }

    public static CompoundTag restoreTag(CompoundTag tag, UUID uuid) {
        Map<String, Tag> map = new HashMap<>(tag.getValue());
        map.put("UUIDMost", new LongTag(uuid.getMostSignificantBits()));
        map.put("UUIDLeast", new LongTag(uuid.getLeastSignificantBits()));
        // The object identity keeps schematic NBT from requesting a retained UUID.
        map.put(RESTORE_KEY, RESTORE_MARKER);
        return new CompoundTag(map);
    }

    public static boolean keepsUuid(CompoundTag tag) {
        return tag.getValue().get(RESTORE_KEY) == RESTORE_MARKER;
    }

    public static CompoundTag withoutRestoreMarker(CompoundTag tag) {
        if (!tag.containsKey(RESTORE_KEY)) {
            return tag;
        }
        Map<String, Tag> map = new HashMap<>(tag.getValue());
        map.remove(RESTORE_KEY);
        return new CompoundTag(map);
    }
}
