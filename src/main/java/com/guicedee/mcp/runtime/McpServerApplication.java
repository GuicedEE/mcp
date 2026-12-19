// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.runtime;

import java.util.concurrent.CountDownLatch;

public final class McpServerApplication {
    private McpServerApplication() {
    }

    public static void main(String[] args) throws InterruptedException {
        LifecycleCoordinator coordinator = new LifecycleCoordinator();
        coordinator.start();

        Runtime.getRuntime().addShutdownHook(Thread.ofPlatform().name("mcp-shutdown-hook").unstarted(coordinator::stop));

        new CountDownLatch(1).await();
    }
}
