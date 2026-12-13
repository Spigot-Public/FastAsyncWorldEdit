package com.boydti.fawe.util;

import com.boydti.fawe.Fawe;
import com.boydti.fawe.config.Settings;
import com.boydti.fawe.object.FaweQueue;
import com.boydti.fawe.wrappers.WorldWrapper;
import com.sk89q.worldedit.world.World;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.TimeUnit;

public class SetQueue {

    /**
     * The implementation specific queue
     */
    public static final SetQueue IMP = new SetQueue();
    private double targetTPS = 18;

    public enum QueueStage {
        INACTIVE, ACTIVE, NONE;
    }

    private final ConcurrentLinkedDeque<FaweQueue> activeQueues;
    private final ConcurrentLinkedDeque<FaweQueue> inactiveQueues;
    private final ConcurrentLinkedDeque<Runnable> tasks;

    /**
     * Used to calculate elapsed time in milliseconds and ensure block placement doesn't lag the server
     */
    private long last;
    private long allocate = 50;
    private long lastSuccess;

    /**
     * A queue of tasks that will run when the queue is empty
     */
    private final ConcurrentLinkedDeque<Runnable> emptyTasks = new ConcurrentLinkedDeque<>();

    private final ForkJoinPool pool = new ForkJoinPool();
    private final ExecutorCompletionService completer = new ExecutorCompletionService(pool);

    /**
     * @return ForkJoinPool
     * @see TaskManager#getPublicForkJoinPool()
     */
    @Deprecated
    public ExecutorCompletionService getCompleterService() {
        return completer;
    }

    @Deprecated
    public ForkJoinPool getForkJoinPool() {
        return pool;
    }

    public void runMiscTasks() {
        while (Fawe.get().getTimer().isAbove(targetTPS)) {
            Runnable task = tasks.poll();
            if (task != null) {
                task.run();
            } else {
                break;
            }
        }
    }

    public SetQueue() {
        tasks = new ConcurrentLinkedDeque<>();
        activeQueues = new ConcurrentLinkedDeque();
        inactiveQueues = new ConcurrentLinkedDeque<>();
        if (TaskManager.IMP == null) return;
        TaskManager.IMP.repeat(new Runnable() {
            @Override
            public void run() {
                try {
                    long tickStart = System.nanoTime();
                    long now = System.currentTimeMillis();
                    boolean empty = (inactiveQueues.isEmpty() && activeQueues.isEmpty());
                    boolean emptyTasks = tasks.isEmpty();
                    if (emptyTasks && empty) {
                        last = now;
                        runEmptyTasks();
                        return;
                    }

                    targetTPS = 18 - Math.max(Settings.IMP.QUEUE.EXTRA_TIME_MS * 0.05, 0);

                    long diff = (50 + SetQueue.this.last) - (SetQueue.this.last = now);
                    long absDiff = Math.abs(diff);
                    if (diff == 0) {
                        allocate = Math.min(50, allocate + 1);
                    } else if (diff < 0) {
                        allocate = Math.max(5, allocate + diff);
                    } else if (!Fawe.get().getTimer().isAbove(targetTPS)) {
                        allocate = Math.max(5, allocate - 1);
                    }

                    long currentAllocate = allocate - absDiff;

                    if (!emptyTasks) {
                        long taskAllocate = activeQueues.isEmpty() ? currentAllocate : 1 + (currentAllocate >> 1);
                        long taskBudget = TimeUnit.MILLISECONDS.toNanos(taskAllocate);
                        do {
                            Runnable task = tasks.poll();
                            if (task == null) {
                                break;
                            }
                            task.run();
                        } while (System.nanoTime() - tickStart < taskBudget);
                    }

                    if (empty) {
                        runEmptyTasks();
                        return;
                    }

                    if (!MemUtil.isMemoryFree()) {
                        final int mem = MemUtil.calculateMemory();
                        if (mem != Integer.MAX_VALUE) {
                            allocate = Math.max(5, allocate - 1);
                            if ((mem <= 1) && Settings.IMP.PREVENT_CRASHES) {
                                for (FaweQueue queue : getAllQueues()) {
                                    queue.saveMemory();
                                }
                                return;
                            }
                            if (SetQueue.this.forceChunkSet()) {
                                System.gc();
                            } else {
                                SetQueue.this.runEmptyTasks();
                            }
                            return;
                        }
                    }

                    FaweQueue queue = getNextQueue();
                    if (queue == null) {
                        return;
                    }

                    long elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - tickStart);
                    // Give the queue a chance to start one chunk even when other tick work used its budget.
                    long time = Math.max(1, Settings.IMP.QUEUE.EXTRA_TIME_MS + currentAllocate - elapsed);
                    if (!dispatch(queue, time) && queue.getStage() == QueueStage.ACTIVE) {
                        dequeue(queue);
                    }
                } catch (Throwable e) {
                    e.printStackTrace();
                }
            }
        }, 1);
    }

    private boolean dispatch(FaweQueue queue, long time) {
        try {
            queue.startSet(false);
            return queue.next(1, time);
        } finally {
            queue.endSet(false);
        }
    }

    public QueueStage getStage(FaweQueue queue) {
        return queue.getStage();
    }

    public boolean isStage(FaweQueue queue, QueueStage stage) {
        switch (stage) {
            case ACTIVE:
                return activeQueues.contains(queue);
            case INACTIVE:
                return inactiveQueues.contains(queue);
            case NONE:
                return !activeQueues.contains(queue) && !inactiveQueues.contains(queue);
        }
        return false;
    }

    public boolean enqueue(FaweQueue queue) {
        queue.setStage(QueueStage.ACTIVE);
        inactiveQueues.remove(queue);
        if (queue.size() > 0) {
            if (!activeQueues.contains(queue)) {
                queue.optimize();
                activeQueues.add(queue);
            }
            return true;
        }
        return false;
    }

    public void dequeue(FaweQueue queue) {
        queue.setStage(QueueStage.NONE);
        inactiveQueues.remove(queue);
        activeQueues.remove(queue);
        queue.runTasks();
    }

    public Collection<FaweQueue> getAllQueues() {
        ArrayList<FaweQueue> list = new ArrayList<FaweQueue>(activeQueues.size() + inactiveQueues.size());
        list.addAll(inactiveQueues);
        list.addAll(activeQueues);
        return list;
    }

    public Collection<FaweQueue> getActiveQueues() {
        return Collections.unmodifiableCollection(activeQueues);
    }

    public Collection<FaweQueue> getInactiveQueues() {
        return Collections.unmodifiableCollection(inactiveQueues);
    }

    public FaweQueue getNewQueue(World world, boolean fast, boolean autoqueue) {
        world = WorldWrapper.unwrap(world);
        if (world instanceof FaweQueue) return (FaweQueue) world;
        FaweQueue queue = Fawe.imp().getNewQueue(world, fast);
        if (autoqueue) {
            queue.setStage(QueueStage.INACTIVE);
            inactiveQueues.add(queue);
        }
        return queue;
    }

    public FaweQueue getNewQueue(String world, boolean fast, boolean autoqueue) {
        FaweQueue queue = Fawe.imp().getNewQueue(world, fast);
        if (autoqueue) {
            queue.setStage(QueueStage.INACTIVE);
            inactiveQueues.add(queue);
        }
        return queue;
    }

    public void flush(FaweQueue queue) {
        if (!Fawe.isMainThread()) {
            queue.flush();
            return;
        }
        try {
            dispatch(queue, Long.MAX_VALUE);
        } catch (Throwable e) {
            MainUtil.handleError(e);
        } finally {
            dequeue(queue);
        }
    }

    public FaweQueue getNextQueue() {
        long now = System.currentTimeMillis();
        FaweQueue active;
        while ((active = activeQueues.peek()) != null) {
            if (active.size() > 0) {
                active.setModified(now);
                return active;
            }
            if (activeQueues.remove(active)) {
                active.setStage(QueueStage.NONE);
                active.runTasks();
            }
        }
        int size = inactiveQueues.size();
        if (size > 0) {
            Iterator<FaweQueue> iter = inactiveQueues.iterator();
            try {
                int total = 0;
                FaweQueue firstNonEmpty = null;
                while (iter.hasNext()) {
                    FaweQueue queue = iter.next();
                    long age = now - queue.getModified();
                    total += queue.size();
                    if (queue.size() == 0) {
                        if (age > Settings.IMP.QUEUE.DISCARD_AFTER_MS) {
                            queue.setStage(QueueStage.NONE);
                            queue.runTasks();
                            iter.remove();
                        }
                        continue;
                    }
                    if (firstNonEmpty == null) {
                        firstNonEmpty = queue;
                    }
                    if (total > Settings.IMP.QUEUE.TARGET_SIZE) {
                        firstNonEmpty.setModified(now);
                        return firstNonEmpty;
                    }
                    if (age > Settings.IMP.QUEUE.MAX_WAIT_MS) {
                        queue.setModified(now);
                        return queue;
                    }
                }
            } catch (ConcurrentModificationException e) {
                e.printStackTrace();
            }
        }
        return null;
    }

    public boolean next() {
        while (activeQueues.size() > 0) {
            FaweQueue queue = activeQueues.poll();
            if (queue != null) {
                final boolean set = queue.next();
                if (set) {
                    activeQueues.add(queue);
                    return set;
                } else {
                    queue.setStage(QueueStage.NONE);
                    queue.runTasks();
                }
            }
        }
        if (inactiveQueues.size() > 0) {
            ArrayList<FaweQueue> tmp = new ArrayList<>(inactiveQueues);
            if (Settings.IMP.QUEUE.MAX_WAIT_MS != -1) {
                long now = System.currentTimeMillis();
                if (lastSuccess == 0) {
                    lastSuccess = now;
                }
                long diff = now - lastSuccess;
                if (diff > Settings.IMP.QUEUE.MAX_WAIT_MS) {
                    for (FaweQueue queue : tmp) {
                        boolean result = queue.next();
                        if (result) {
                            return result;
                        }
                    }
                    if (diff > Settings.IMP.QUEUE.DISCARD_AFTER_MS) {
                        // These edits never finished
                        for (FaweQueue queue : tmp) {
                            queue.setStage(QueueStage.NONE);
                            queue.runTasks();
                        }
                        inactiveQueues.clear();
                    }
                    return false;
                }
            }
            if (Settings.IMP.QUEUE.TARGET_SIZE != -1) {
                int total = 0;
                for (FaweQueue queue : tmp) {
                    total += queue.size();
                }
                if (total > Settings.IMP.QUEUE.TARGET_SIZE) {
                    for (FaweQueue queue : tmp) {
                        boolean result = queue.next();
                        if (result) {
                            return result;
                        }
                    }
                }
            }
        }
        return false;
    }

    public boolean forceChunkSet() {
        return next();
    }

    /**
     * Is the this empty
     *
     * @return
     */
    public boolean isEmpty() {
        return activeQueues.size() == 0 && inactiveQueues.size() == 0;
    }

    public void addTask(Runnable whenFree) {
        tasks.add(whenFree);
    }

    /**
     * Add a task to run when it is empty
     *
     * @param whenDone
     * @return
     */
    public boolean addEmptyTask(final Runnable whenDone) {
        if (this.isEmpty()) {
            // Run
            this.runEmptyTasks();
            if (whenDone != null) {
                whenDone.run();
            }
            return true;
        }
        if (whenDone != null) {
            this.emptyTasks.add(whenDone);
        }
        return false;
    }

    private synchronized boolean runEmptyTasks() {
        if (this.emptyTasks.isEmpty()) {
            return false;
        }
        final ConcurrentLinkedDeque<Runnable> tmp = new ConcurrentLinkedDeque<>(this.emptyTasks);
        this.emptyTasks.clear();
        for (final Runnable runnable : tmp) {
            runnable.run();
        }
        return true;
    }
}
