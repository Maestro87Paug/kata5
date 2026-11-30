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
    }

    private void fibonacci(Context ctx) {
        ctx.header("X-Node", id);
        int n;
        try {
            n = Integer.parseInt(ctx.queryParam("n"));
        } catch (NumberFormatException e) {
            n = -1;
        }
        if (n < 0 || n > 47) {
            ctx.status(400).result("n debe ser un entero entre 0 y 47");
            return;
        }
        int[] terms = new int[n];
        if (n > 1) terms[1] = 1;
        for (int i = 2; i < n; i++) terms[i] = terms[i - 1] + terms[i - 2];
        ctx.contentType("application/json").result(JSON.toJson(terms));
    }
}
