package kata5;

import com.google.gson.Gson;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

record ConsulRegistry(String url, String service, String address) {
    void register(String id, int port) throws IOException, InterruptedException {
        String health = "http://" + address + ":" + port + "/health";
        String json = new Gson().toJson(Map.of(
                "ID", id, "Name", service, "Address", address, "Port", port,
                "Check", Map.of("HTTP", health, "Interval", "2s", "Timeout", "1s",
                        "DeregisterCriticalServiceAfter", "1m")));
        var request = HttpRequest.newBuilder(URI.create(url).resolve("/v1/agent/service/register"))
                .timeout(Duration.ofSeconds(5)).header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(json)).build();
        try (var client = HttpClient.newHttpClient()) {
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                throw new IOException("Consul HTTP " + response.statusCode() + ": " + response.body());
            }
        }
    }
}
