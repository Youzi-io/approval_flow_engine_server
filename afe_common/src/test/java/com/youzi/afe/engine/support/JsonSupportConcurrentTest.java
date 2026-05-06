package com.youzi.afe.engine.support;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class JsonSupportConcurrentTest {
    private final JsonSupport jsonSupport = new JsonSupport();

    @Test
    void serializesAndParsesConcurrently() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(8);
        try {
            Callable<Map<String, Object>> task = () -> jsonSupport.toMap(jsonSupport.toJson(Map.of(
                    "amount", 1500,
                    "initiator", "user_001"
            )));
            var futures = IntStream.range(0, 32)
                    .mapToObj(index -> executor.submit(task))
                    .toList();
            for (Future<Map<String, Object>> future : futures) {
                assertThat(future.get()).containsEntry("initiator", "user_001");
            }
        } finally {
            executor.shutdownNow();
        }
    }
}
