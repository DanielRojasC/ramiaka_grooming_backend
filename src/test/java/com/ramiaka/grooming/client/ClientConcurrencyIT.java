package com.ramiaka.grooming.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class ClientConcurrencyIT extends ClientEditITSupport {

    @Test
    void twoConcurrentUpdatesWithTheSameVersionYieldOneOkAndOneConflict_CA15_R15() throws Exception {
        var id = insertClient(scope, "Carrera");
        var attempts = 2;
        var start = new CountDownLatch(1);
        var bodies = IntStream.range(0, attempts)
                .mapToObj(i -> {
                    try {
                        var body = editableCopy(id);
                        body.put("address", "Dirección concurrente " + i);
                        return json(body);
                    } catch (Exception e) {
                        throw new IllegalStateException(e);
                    }
                })
                .toList();
        var token = bearerToken();

        List<Integer> statuses;
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var futures = bodies.stream()
                    .map(body -> executor.submit(() -> {
                        start.await();
                        return mockMvc.perform(put(path(id))
                                        .header("Authorization", token)
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(body))
                                .andReturn()
                                .getResponse()
                                .getStatus();
                    }))
                    .toList();
            start.countDown();
            statuses = futures.stream()
                    .map(future -> {
                        try {
                            return future.get(15, TimeUnit.SECONDS);
                        } catch (Exception e) {
                            throw new IllegalStateException(e);
                        }
                    })
                    .toList();
        }

        assertThat(statuses).containsExactlyInAnyOrder(200, 409);
    }
}
