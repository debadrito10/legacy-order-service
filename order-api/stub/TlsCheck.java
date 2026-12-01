import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/** M18: what does Java's HttpClient say about each certificate? Run: java stub/TlsCheck.java <url>... */
public class TlsCheck {

    public static void main(String[] args) {
        HttpClient client = HttpClient.newHttpClient();
        for (String url : args) {
            try {
                HttpResponse<Void> r = client.send(HttpRequest.newBuilder(URI.create(url)).build(),
                        HttpResponse.BodyHandlers.discarding());
                System.out.println(url + " -> HTTP " + r.statusCode());
            } catch (Exception e) {
                Throwable root = e;
                while (root.getCause() != null) {
                    root = root.getCause();
                }
                System.out.println(url + " -> " + e.getClass().getSimpleName() + ": " + root.getMessage());
            }
        }
    }
}