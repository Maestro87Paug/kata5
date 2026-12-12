package kata5;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ThreadLocalRandom;

public class Main {
    private static final String ADDRESS = "http://localhost:8080";
    private static final String[] VERSIONS = {"v1", "v2"};

    private final Map<String, Map<String, Integer>> nodesByVersion = new TreeMap<>();
    private int mismatches = 0;

    static void main(String[] args) throws InterruptedException, IOException {
        int rounds = args.length > 0 ? Integer.parseInt(args[0]) : Integer.MAX_VALUE;
        new Main().run(rounds);
    }

    private void run(int rounds) throws InterruptedException, IOException {
        try (HttpClient client = client()) {
            for (int round = 0; round < rounds; round++) {
                int terms = ThreadLocalRandom.current().nextInt(1, 48);
                String expected = null;
                for (String version : VERSIONS) {
                    HttpResponse<String> response = client.send(request(version, terms), HttpResponse.BodyHandlers.ofString());
                    System.out.print(version + " | ");
                    showResponse(response);
                    record(version, response);
                    if (expected == null) expected = response.body();
                    else if (!expected.equals(response.body())) mismatches++;
                }
                Thread.sleep(100);
            }
        }
        showSummary();
    }

    private void record(String version, HttpResponse<String> response) {
        String node = response.statusCode() / 100 == 2 ? node(response) : "HTTP " + response.statusCode();
        nodesByVersion.computeIfAbsent(version, _ -> new TreeMap<>()).merge(node, 1, Integer::sum);
    }

    private void showSummary() {
        System.out.println("--- Resumen ---");
        nodesByVersion.forEach((version, nodes) -> System.out.println(version + " -> " + nodes));
        System.out.println("Respuestas distintas entre v1 y v2: " + mismatches);
    }

    private static void showResponse(HttpResponse<String> response) {
        if (response.statusCode() / 100 != 2) System.out.println("NGINX response " + response.statusCode());
        else System.out.println("Node: " + node(response) + " | Body: " + response.body());
    }

    private static String node(HttpResponse<String> response) {
        return response.headers().firstValue("X-Node").orElse("unknown");
    }

    private static HttpRequest request(String version, int terms) {
        return HttpRequest.newBuilder(URI.create(ADDRESS).resolve("/api/" + version + "/fibonacci/?n=" + terms))
                .timeout(Duration.ofSeconds(5))
                .GET()
                .build();
    }

    private static HttpClient client() {
        return HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    }
}
