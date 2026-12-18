package org.acme;

import io.quarkus.test.junit.QuarkusIntegrationTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.is;

@QuarkusIntegrationTest
class GreetingResourceIT extends GreetingResourceTest {
    // Execute the same tests but in packaged mode.

    /**
     * Only true inside the container image: the base image (quarkus.jib.base-jvm-image) is an Alpine image,
     * the build host is not. The test needs the image that the build loads into the local Docker/Podman daemon.
     */
    @Test
    void applicationRunsInContainerBuiltFromBaseImage() {
        given()
          .when().get("/hello/os")
          .then()
             .statusCode(200)
             .body(is("alpine"));
    }
}
