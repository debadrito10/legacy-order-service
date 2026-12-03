import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;

/** M19: send N GET requests, C at a time. Run: java stub/LoadGen.java <url> <requests> <concurrency> <tag> */
public class LoadGen {

    public static void main(String[] args) throws Exception {
        String url = args[0];
        int n = Integer.parseInt(args[1]);
        int c = Integer.parseInt(args[2]);
        String tag = args[3];
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        List<Long> times = Collections.synchronizedList(new ArrayList<>());
        Map<Integer, Integer> codes = new ConcurrentHashMap<>();
        Semaphore inFlight = new Semaphore(c);

        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 1; i <= n; i++) {
                String id = tag + "-" + i;
                inFlight.acquire();
                pool.submit(() -> {
                    long start = System.nanoTime();
                    int code;
                    try {
                        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                                .header("X-Correlation-Id", id)
                                .timeout(Duration.ofSeconds(10))
                                .build();
                        code = client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
                    } catch (Exception e) {
                        code = -1;
                    } finally {
                        inFlight.release();
                    }
                    times.add((System.nanoTime() - start) / 1_000_000);
                    codes.merge(code, 1, Integer::sum);
                    return null;
                });
            }
        }

        List<Long> sorted = new ArrayList<>(times);
        Collections.sort(sorted);
        System.out.printf("requests=%d concurrency=%d codes=%s%n", n, c, new TreeMap<>(codes));
        System.out.printf("p50=%d ms  p95=%d ms  p99=%d ms  max=%d ms%n",
                pct(sorted, 0.50), pct(sorted, 0.95), pct(sorted, 0.99), sorted.get(sorted.size() - 1));
    }

    static long pct(List<Long> sorted, double q) {
        return sorted.get((int) Math.max(0, Math.ceil(q * sorted.size()) - 1));
    }
}