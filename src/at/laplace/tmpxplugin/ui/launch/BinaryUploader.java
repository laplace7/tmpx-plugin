package at.laplace.tmpxplugin.ui.launch;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Duration;

public class BinaryUploader {

    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)).build();

    public HttpResponse<String> postBinaryFile(URI endpoint, Path binaryFile)
            throws IOException, InterruptedException {

        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/octet-stream")
                .POST(HttpRequest.BodyPublishers.ofFile(binaryFile)).build();

        return CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
