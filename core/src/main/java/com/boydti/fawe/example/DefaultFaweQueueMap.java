package com.boydti.fawe.example;

import com.boydti.fawe.object.FaweChunk;
import com.boydti.fawe.object.FaweQueue;
import com.boydti.fawe.object.RunnableVal;
import com.boydti.fawe.util.MathMan;
import com.boydti.fawe.util.SetQueue;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class DefaultFaweQueueMap implements IFaweQueueMap {

    private final MappedFaweQueue parent;

    public DefaultFaweQueueMap(MappedFaweQueue parent) {
        this.parent = parent;
    }

    public final Long2ObjectOpenHashMap<FaweChunk> blocks = new Long2ObjectOpenHashMap<FaweChunk>() {
        @Override
        public FaweChunk put(Long key, FaweChunk value) {
            return put((long) key, value);
        }

        @Override
        public FaweChunk put(long key, FaweChunk value) {
            if (parent.getProgressTask() != null) {
                try {
                    parent.getProgressTask().run(FaweQueue.ProgressType.QUEUE, size() + 1);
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
        synchronized (blocks) {
            return new HashSet<>(blocks.values());
        }
    }

    @Override
    public void forEachChunk(RunnableVal<FaweChunk> onEach) {
        synchronized (blocks) {
            for (Map.Entry<Long, FaweChunk> entry : blocks.entrySet()) {
                onEach.run(entry.getValue());
            }
        }
    }

    @Override
    public FaweChunk getFaweChunk(int cx, int cz) {
        synchronized (blocks) {
            long pair = MathMan.pairInt(cx, cz);
            FaweChunk chunk = blocks.get(pair);
            if (chunk == null) {
                chunk = parent.getFaweChunk(cx, cz);
                blocks.put(pair, chunk);
            }
            return chunk;
        }
    }

    @Override
    public FaweChunk getCachedFaweChunk(int cx, int cz) {
        synchronized (blocks) {
            lastWrappedChunk = blocks.get(MathMan.pairInt(cx, cz));
            return lastWrappedChunk;
        }
    }

    @Override
    public void add(FaweChunk chunk) {
        synchronized (blocks) {
            long pair = MathMan.pairInt(chunk.getX(), chunk.getZ());
            if (!blocks.containsKey(pair)) {
                blocks.put(pair, chunk);
            }
        }
    }
    @Override
    public void clear() {
        synchronized (blocks) {
            blocks.clear();
            lastWrappedChunk = null;
        }
    }

    @Override
    public int size() {
        synchronized (blocks) {
            return blocks.size();
        }
    }

    private FaweChunk lastWrappedChunk;

    @Override
    public boolean next(int amount, long time) {
        long started = System.nanoTime();
        long budget = TimeUnit.MILLISECONDS.toNanos(time);
        synchronized (blocks) {
            boolean skip = time != Long.MAX_VALUE && parent.getStage() == SetQueue.QueueStage.INACTIVE;
            Iterator<Map.Entry<Long, FaweChunk>> iter = blocks.entrySet().iterator();
            while (System.nanoTime() - started < budget && iter.hasNext()) {
                FaweChunk chunk = iter.next().getValue();
                if (chunk == lastWrappedChunk) {
                    if (skip) {
                        continue;
                    }
                    lastWrappedChunk = null;
                }
                iter.remove();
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
