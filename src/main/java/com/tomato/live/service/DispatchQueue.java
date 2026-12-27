package com.tomato.live.service;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.DelayQueue;
import java.util.concurrent.Delayed;
import java.util.concurrent.TimeUnit;

import org.springframework.stereotype.Component;

@Component
public class DispatchQueue {

    private final DelayQueue<DelayedOrder> queue = new DelayQueue<>();

    public void addOrder(String orderId) {
        queue.offer(new DelayedOrder(orderId, 0));
    }

    public void addOrderWithDelay(String orderId, long delaySeconds) {
        queue.offer(new DelayedOrder(orderId, delaySeconds));
    }

    public String getNextOrder() throws InterruptedException {
        return queue.take().getOrderId();
    }

    private static class DelayedOrder implements Delayed {

        private final String orderId;
        private final long availableAt;

        public DelayedOrder(String orderId, long delaySeconds) {
            this.orderId = orderId;
            this.availableAt = System.currentTimeMillis()
                    + TimeUnit.SECONDS.toMillis(delaySeconds);
        }

        public String getOrderId() {
            return orderId;
        }

        @Override
        public long getDelay(TimeUnit unit) {
            long remaining = availableAt - System.currentTimeMillis();
            return unit.convert(remaining, TimeUnit.MILLISECONDS);
        }

        @Override
        public int compareTo(Delayed other) {
            return Long.compare(
                    this.availableAt,
                    ((DelayedOrder) other).availableAt
            );
        }
    }
}