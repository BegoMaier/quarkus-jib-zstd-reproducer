# Reproducer: Quarkus Jib image build fails on a base image with zstd layers

Building a container image with `quarkus-container-image-jib` into the local Docker/Podman daemon fails when the
base image has zstd compressed layers (`application/vnd.oci.image.layer.v1.tar+zstd`), unless the JNI library
`com.github.luben:zstd-jni` is added to the Quarkus Maven plugin by hand.

```
[ERROR] Build step io.quarkus.container.image.jib.deployment.JibProcessor#buildFromJar threw an exception:
        java.lang.RuntimeException: Unable to create container image
Caused by: org.apache.commons.compress.compressors.CompressorException: Zstandard compression is not available.
        In addition to Apache Commons Compress you need the Zstd JNI library - see https://github.com/luben/zstd-jni
```

## GitHub Actions

The workflow `reproduce` runs the same build three times, see the Actions tab:

| Job | Base image layers | Expected |
| --- | --- | --- |
| gzip base image | gzip | passes |
| zstd base image | zstd | **fails** with the error above: the reported problem |
| zstd base image with zstd-jni | zstd | passes: the workaround |

## How the project was made

```shell
mvn io.quarkus.platform:quarkus-maven-plugin:4.0.2:create \
    -DprojectGroupId=org.acme -DprojectArtifactId=quarkus-jib-zstd-reproducer -Dextensions=rest
./mvnw quarkus:add-extension -Dextensions='quarkus-container-image-jib'
```

The second command is from the [container image guide](https://quarkus.io/guides/container-image#jib). The first
commit is this generated project; the second commit adds only:

| File | Change |
| --- | --- |
| `base-image/Dockerfile` | the base image: the official `eclipse-temurin:25-jre-alpine`, unchanged |
| `src/main/resources/application.properties` | base image `localhost:5000/jre:zstd`, an empty Jib base layer cache for every clean build, a random test port |
| `GreetingResource`, `GreetingResourceIT` | endpoint `/hello/os` and an integration test that expects `alpine`: true only inside the container built from the base image |
| `pom.xml` | profile `zstd-jni` with the workaround |
| `.github/workflows/reproduce.yml` | runs the three builds |

## Base image

Public Java base images that can be pulled without an account have gzip layers. Images with zstd layers exist
(for example Docker Hardened Images such as `dhi.io/eclipse-temurin`, which is where this problem was found), but
need a login. So the reproducer pushes the official Temurin image to a local registry, once per compression. The
content is the same, only the layer compression differs.

```shell
docker run -d --name registry -p 5000:5000 registry:2
docker buildx create --name zstd --driver docker-container --driver-opt network=host

for compression in gzip zstd; do
  docker buildx build base-image --builder zstd --provenance=false \
    --output type=image,name=localhost:5000/jre:${compression},push=true,compression=${compression},force-compression=true,oci-mediatypes=true,registry.insecure=true
done
```

## Reproduce locally

Needs Java 25, a running Docker and the two base images from above.

```shell
# works: gzip layers
./mvnw clean verify -DskipITs=false -Dquarkus.container-image.build=true -Dquarkus.jib.base-jvm-image=localhost:5000/jre:gzip

# fails with the error above while the image is built: zstd layers
./mvnw clean verify -DskipITs=false -Dquarkus.container-image.build=true

# works: zstd layers and zstd-jni as a dependency of the quarkus-maven-plugin
./mvnw clean verify -DskipITs=false -Dquarkus.container-image.build=true -Pzstd-jni
```

With `-Dquarkus.container-image.push=true` the problem does not show: the base layers stay in the registry and Jib
does not unpack them. It also does not show once the base layers are in the Jib cache, which is why the project
uses `target/jib-base-image-layers-cache`.

## Observed with

Quarkus 4.0.2.1 (`quarkus-container-image-jib`), Java 25, Docker Desktop on Windows 10.
