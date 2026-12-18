package org.acme;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

@Path("/hello")
public class GreetingResource {

    @GET
    @Produces(MediaType.TEXT_PLAIN)
    public String hello() {
        return "Hello from Quarkus REST";
    }

    /**
     * The distribution the application runs on, as /etc/os-release names it ("alpine" in the container image).
     */
    @GET
    @Path("/os")
    @Produces(MediaType.TEXT_PLAIN)
    public String os() throws IOException {
        var osRelease = Paths.get("/etc/os-release");
        if (!Files.exists(osRelease)) {
            return "unknown";
        }
        return Files.readAllLines(osRelease).stream()
                .filter(line -> line.startsWith("ID="))
                .map(line -> line.substring("ID=".length()).replace("\"", ""))
                .findFirst()
                .orElse("unknown");
    }
}
