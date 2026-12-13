package com.boydti.fawe.example;

import com.boydti.fawe.Fawe;
import com.boydti.fawe.object.FaweChunk;
import com.boydti.fawe.object.FaweQueue;
import com.boydti.fawe.object.RunnableVal;
import com.boydti.fawe.util.MathMan;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.lang.ref.Reference;
import java.lang.ref.SoftReference;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class WeakFaweQueueMap implements IFaweQueueMap {

    private final MappedFaweQueue parent;

    public WeakFaweQueueMap(MappedFaweQueue parent) {
        this.parent = parent;
    }

    public final Long2ObjectOpenHashMap<Reference<FaweChunk>> blocks = new Long2ObjectOpenHashMap<Reference<FaweChunk>>() {
        @Override
        public Reference<FaweChunk> put(Long key, Reference<FaweChunk> value) {
            return put((long) key, value);
        }

        @Override
        public Reference<FaweChunk> put(long key, Reference<FaweChunk> value) {
            if (parent.getProgressTask() != null) {
                try {
                    parent.getProgressTask().run(FaweQueue.ProgressType.QUEUE, size());
                } catch (Throwable e) {
                    e.printStackTrace();
                }
            }
            synchronized (this) {
                return super.put(key, value);
            }
        }
    };

    @Override
    public Collection<FaweChunk> getFaweCunks() {
        HashSet<FaweChunk> set = new HashSet<>();
        synchronized (blocks) {
            Iterator<Map.Entry<Long, Reference<FaweChunk>>> iter = blocks.entrySet().iterator();
            while (iter.hasNext()) {
                Map.Entry<Long, Reference<FaweChunk>> entry = iter.next();
                FaweChunk value = entry.getValue().get();
                if (value != null) {
                    set.add(value);
                } else {
                    Fawe.debug("Skipped modifying chunk due to low memory (1)");
                    iter.remove();
                }
            }
            return set;
        }
    }

    @Override
    public void forEachChunk(RunnableVal<FaweChunk> onEach) {
        synchronized (blocks) {
            Iterator<Map.Entry<Long, Reference<FaweChunk>>> iter = blocks.entrySet().iterator();
            while (iter.hasNext()) {
                Map.Entry<Long, Reference<FaweChunk>> entry = iter.next();
                FaweChunk value = entry.getValue().get();
                if (value != null) {
                    onEach.run(value);
                } else {
                    Fawe.debug("Skipped modifying chunk due to low memory (2)");
                    iter.remove();
                }
            }
        }
    }

    @Override
    public FaweChunk getFaweChunk(int cx, int cz) {
        synchronized (blocks) {
            long pair = MathMan.pairInt(cx, cz);
            Reference<FaweChunk> reference = blocks.get(pair);
            FaweChunk chunk = reference == null ? null : reference.get();
            if (chunk == null) {
                chunk = parent.getFaweChunk(cx, cz);
                blocks.put(pair, new SoftReference<>(chunk));
            }
            return chunk;
        }
    }

    @Override
    public FaweChunk getCachedFaweChunk(int cx, int cz) {
        synchronized (blocks) {
            Reference<FaweChunk> reference = blocks.get(MathMan.pairInt(cx, cz));
            return reference == null ? null : reference.get();
        }
    }

    @Override
    public void add(FaweChunk chunk) {
        synchronized (blocks) {
            long pair = MathMan.pairInt(chunk.getX(), chunk.getZ());
            Reference<FaweChunk> previous = blocks.get(pair);
            if (previous == null || previous.get() == null) {
                blocks.put(pair, new SoftReference<>(chunk));
            }
        }
    }
    @Override
    public void clear() {
        synchronized (blocks) {
            blocks.clear();
        }
    }

    @Override
    public int size() {
        synchronized (blocks) {
            return blocks.size();
        }
    }

    @Override
    public boolean next(int amount, long time) {
        long started = System.nanoTime();
        long budget = TimeUnit.MILLISECONDS.toNanos(time);
        synchronized (blocks) {
            Iterator<Map.Entry<Long, Reference<FaweChunk>>> iter = blocks.entrySet().iterator();
            while (System.nanoTime() - started < budget && iter.hasNext()) {
                FaweChunk chunk = iter.next().getValue().get();
                iter.remove();
                if (chunk == null) {
                    Fawe.debug("Skipped modifying chunk due to low memory (3)");
                    continue;
                }
                try {
                    parent.start(chunk);
                    chunk.call();
                    parent.end(chunk);
                } catch (Throwable e) {
                    e.printStackTrace();
                }
            }
            return !blocks.isEmpty();
        }
    }
}
