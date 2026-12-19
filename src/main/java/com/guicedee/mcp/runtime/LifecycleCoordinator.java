// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.runtime;

import com.guicedee.client.services.lifecycle.IGuicePostStartup;
import com.guicedee.client.services.lifecycle.IGuicePreDestroy;
import com.guicedee.client.services.lifecycle.IGuicePreStartup;
import io.vertx.core.Future;
import java.util.Comparator;
import java.util.List;
import java.util.ServiceLoader;
import java.util.concurrent.TimeUnit;

public final class LifecycleCoordinator {
    private static final long HOOK_TIMEOUT_SECONDS = 30;

    private final List<IGuicePreStartup<?>> preStartups;
    private final List<IGuicePostStartup<?>> postStartups;
    private final List<IGuicePreDestroy<?>> preDestroys;

    public LifecycleCoordinator() {
        this.preStartups = loadSortedRaw(IGuicePreStartup.class);
        this.postStartups = loadSortedRaw(IGuicePostStartup.class);
        this.preDestroys = loadSortedRaw(IGuicePreDestroy.class);
    }

    public void start() {
        for (IGuicePreStartup<?> preStartup : preStartups) {
            awaitHooks(preStartup.onStartup(), preStartup.getClass().getName(), "onStartup");
        }
        for (IGuicePostStartup<?> postStartup : postStartups) {
            awaitHooks(postStartup.postLoad(), postStartup.getClass().getName(), "postLoad");
        }
    }

    public void stop() {
        for (IGuicePreDestroy<?> preDestroy : preDestroys) {
            preDestroy.onDestroy();
        }
    }

    @SuppressWarnings("unchecked")
    private <T> List<T> loadSortedRaw(Class<?> serviceType) {
        return ServiceLoader.load((Class<T>) serviceType)
                .stream()
                .map(ServiceLoader.Provider::get)
                .sorted(Comparator.comparing(provider -> provider.getClass().getName()))
                .toList();
    }

    private void awaitHooks(List<Future<Boolean>> hooks, String providerName, String hookName) {
        for (Future<Boolean> hook : hooks) {
            try {
                Boolean result = hook.toCompletionStage().toCompletableFuture().get(HOOK_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                if (Boolean.FALSE.equals(result)) {
                    throw new IllegalStateException("Lifecycle hook returned failure: " + providerName + "#" + hookName);
                }
            } catch (Exception ex) {
                throw new IllegalStateException("Lifecycle hook failed: " + providerName + "#" + hookName, ex);
            }
        }
    }

    private void awaitHooks(java.util.Collection<io.smallrye.mutiny.Uni<Boolean>> hooks, String providerName, String hookName) {
        for (io.smallrye.mutiny.Uni<Boolean> hook : hooks) {
            try {
                Boolean result = hook.await().atMost(java.time.Duration.ofSeconds(HOOK_TIMEOUT_SECONDS));
                if (Boolean.FALSE.equals(result)) {
                    throw new IllegalStateException("Lifecycle hook returned failure: " + providerName + "#" + hookName);
                }
            } catch (Exception ex) {
                throw new IllegalStateException("Lifecycle hook failed: " + providerName + "#" + hookName, ex);
            }
        }
    }
}
