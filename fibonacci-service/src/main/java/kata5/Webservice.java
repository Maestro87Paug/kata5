package kata5;

import com.google.gson.Gson;
import io.javalin.Javalin;
import io.javalin.config.JavalinConfig;
import io.javalin.http.Context;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

public final class Webservice {
	private String id;
	private String host;
	private int port;
	private String consul;

	private Webservice() {
	}

	public static Webservice create() {
		return new Webservice();
	}

	public Webservice ip(String host) {
		this.host = host;
		return this;
	}

	public Webservice port(int port) {
		this.port = port;
		return this;
	}

	public Webservice consul(String consul) {
		this.consul = consul;
		return this;
	}

	public Webservice id(String instanceId) {
		this.id = instanceId;
		return this;
	}

	public void start() throws IOException, InterruptedException {
		Javalin app = Javalin.create(this::init).start(host, port);
		try {
			register();
			System.out.println("Registered : " + id + " as " + advertisedHost() + ":" + port);
		} catch (IOException | InterruptedException | RuntimeException failure) {
			app.stop();
			throw failure;
		}
	}

	private void init(JavalinConfig config) {
		config.routes.get("/api/v1/fibonacci", this::fibonacci);
		config.routes.get("/health", this::health);
	}

	private void health(Context context) {
		context.result("OK");
	}

	private void fibonacci(Context context) {
		context.header("X-Node", id);
		context.result(fibonacci(context.queryParam("n")));
	}

	private String fibonacci(String n) {
		return new Gson().toJson(fibonacci(Integer.parseInt(n)));
	}

	private int[] fibonacci(int n) {
		int[] result = new int[n];
		int a = 0;
		int b = 1;
		for (int i = 0; i < n; i++) {
			result[i] = a;
			a = b;
			b += result[i];
		}
		return result;
	}

	private void register() throws IOException, InterruptedException {
		try (HttpClient client = client()) {
			HttpResponse<String> response = client.send(requestWith(json()), HttpResponse.BodyHandlers.ofString());
			if (response.statusCode() / 100 != 2) {
				throw new IOException("Consul rechazó el registro (HTTP " + response.statusCode() + "): " + response.body());
			}
		}
	}

	private static HttpClient client() {
		return HttpClient.newBuilder()
				.connectTimeout(Duration.ofSeconds(3))
				.build();
	}

	private HttpRequest requestWith(String json) {
		return HttpRequest
				.newBuilder(URI.create(consul).resolve("/v1/agent/service/register"))
				.timeout(Duration.ofSeconds(5))
				.header("Content-Type", "application/json")
				.PUT(HttpRequest.BodyPublishers.ofString(json))
				.build();
	}

	private String advertisedHost() {
		return isLocalHost() ? "host.docker.internal" : host;
	}

	private boolean isLocalHost() {
		return "localhost".equals(host) ||
			   "127.0.0.1".equals(host) ||
			   "0.0.0.0".equals(host);
	}

	private String healthUrl() {
		return "http://" + advertisedHost() + ":" + port + "/health";
	}

	private String json() {
		return new Gson().toJson(Map.of(
				"ID", id,
				"Name", "fibonacci-service",
				"Address", advertisedHost(),
				"Port", port,
				"Check", Map.of(
						"HTTP", healthUrl(),
						"Interval", "5s",
						"Timeout", "2s",
						"DeregisterCriticalServiceAfter", "10m"
				)
		));
	}
}
