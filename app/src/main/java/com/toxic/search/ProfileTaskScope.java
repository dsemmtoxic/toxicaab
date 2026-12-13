package com.toxic.search;

import java.io.InterruptedIOException;
import java.net.HttpURLConnection;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.Callable;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.FutureTask;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RunnableFuture;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Cancels queued and running work when the user leaves a profile. */
final class ProfileTaskScope extends AbstractExecutorService {
    private static final ThreadLocal<Task<?>> runningTask = new ThreadLocal<>();
    private static final Executor connectionCanceller = Executors.newCachedThreadPool(work -> {
        Thread thread = new Thread(work, "profile-http-cancel");
        thread.setDaemon(true);
        return thread;
    });
    private final ThreadPoolExecutor pool;
    private final Set<Task<?>> tasks = new HashSet<>();

    ProfileTaskScope(int threads) {
        pool = new ThreadPoolExecutor(threads, threads, 30L, TimeUnit.SECONDS,
                new LinkedBlockingQueue<Runnable>());
        pool.allowCoreThreadTimeOut(true);
    }

    @Override protected <V> RunnableFuture<V> newTaskFor(Callable<V> command) {
        return new Task<>(command);
    }

    @Override protected <V> RunnableFuture<V> newTaskFor(Runnable command, V value) {
        return newTaskFor(Executors.callable(command, value));
    }

    @Override public void execute(Runnable command) {
        Task<?> task = command instanceof Task<?> ? (Task<?>) command
                : new Task<>(Executors.callable(command, null));
        synchronized (tasks) {
            tasks.add(task);
            try { pool.execute(task); }
            catch (RuntimeException error) { task.cancel(false); throw error; }
        }
    }

    static boolean isRequestCancelled() {
        Task<?> task = runningTask.get();
        return Thread.currentThread().isInterrupted() || (task != null && task.isCancelled());
    }

    static void trackConnection(HttpURLConnection connection) throws InterruptedIOException {
        Task<?> task = runningTask.get();
        if (task != null) task.track(connection);
    }

    static void releaseConnection(HttpURLConnection connection) {
        Task<?> task = runningTask.get();
        if (task != null) task.release(connection);
    }

    void cancelPending() {
        synchronized (tasks) {
            for (Task<?> task : new ArrayList<>(tasks)) task.cancel(true);
            pool.purge();
        }
    }

    private final class Task<V> extends FutureTask<V> {
        private HttpURLConnection connection;

        Task(Callable<V> command) { super(command); }

        @Override public void run() {
            Task<?> previous = runningTask.get();
            runningTask.set(this);
            try { super.run(); }
            finally {
                if (previous == null) runningTask.remove();
                else runningTask.set(previous);
            }
        }

        synchronized void track(HttpURLConnection current) throws InterruptedIOException {
            if (isRequestCancelled()) throw new InterruptedIOException("Request cancelled");
            connection = current;
        }

        synchronized void release(HttpURLConnection current) {
            if (connection == current) connection = null;
        }

        @Override public boolean cancel(boolean mayInterruptIfRunning) {
            if (!super.cancel(mayInterruptIfRunning)) return false;
            pool.remove(this);
            HttpURLConnection active;
            synchronized (this) { active = connection; }
            if (mayInterruptIfRunning && active != null) connectionCanceller.execute(active::disconnect);
            return true;
        }

        @Override protected void done() {
            synchronized (tasks) { tasks.remove(this); }
        }
    }

    @Override public void shutdown() { pool.shutdown(); }
    @Override public List<Runnable> shutdownNow() { cancelPending(); return pool.shutdownNow(); }
    @Override public boolean isShutdown() { return pool.isShutdown(); }
    @Override public boolean isTerminated() { return pool.isTerminated(); }
    @Override public boolean awaitTermination(long timeout, TimeUnit unit) throws InterruptedException {
        return pool.awaitTermination(timeout, unit);
    }
}
