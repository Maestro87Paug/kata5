package kata5;

import com.google.gson.Gson;
import io.javalin.Javalin;
import io.javalin.http.Context;
import java.io.IOException;

public record Webservice(String id, String host, int port, ConsulRegistry registry) {
    private static final Gson JSON = new Gson();

    public void start() throws IOException, InterruptedException {
        Javalin app = Javalin.create(config -> {
            config.routes.get("/", this::fibonacci);
            config.routes.get("/health", ctx -> ctx.result("OK"));
        }).start(host, port);
        try {
            registry.register(id, port);
        } catch (IOException | InterruptedException | RuntimeException failure) {
            app.stop();
            throw failure;
        }
        Runtime.getRuntime().addShutdownHook(new Thread(() -> stop(app)));
    }

    private void stop(Javalin app) {
        try {
            registry.deregister(id);
        } catch (IOException | InterruptedException | RuntimeException e) {
            System.err.println("No se pudo dar de baja " + id + ": " + e.getMessage());
        }
        app.stop();
    }

    private void fibonacci(Context ctx) {
        ctx.header("X-Node", id);
        try {
            int[] terms = Fibonacci.terms(Integer.parseInt(ctx.queryParam("n")));
            ctx.contentType("application/json").result(JSON.toJson(terms));
        } catch (IllegalArgumentException e) {
            ctx.status(400).result("n debe ser un entero entre 0 y " + Fibonacci.MAX_TERMS);
        }
    }
}
