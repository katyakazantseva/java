import java.io.*;
import java.net.*;
import java.net.http.*;
import java.time.Duration;

public class api {
    public static void main(String[] args) {
        String token = "b810071a-93cf-44f0-bb6a-42590cf610b4";
        String url = "https://api.weather.yandex.ru/v2/forecast?lat=52.37125&lon=4.89388&lang=ru_RU&limit=2";
        
        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .version(HttpClient.Version.HTTP_2)
                    .build();
            
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("X-Yandex-API-Key", token)
                    .header("User-Agent", "Java/HTTPClient")
                    .GET()
                    .build();
            
            System.out.println("Sending request to: " + url);
            
            HttpResponse<String> response = client.send(request, 
                    HttpResponse.BodyHandlers.ofString());
            
            System.out.println("Status Code: " + response.statusCode());
            System.out.println("Response Headers: " + response.headers());
            
            System.out.println("\n=== Weather Data ===");
            System.out.println(response.body());
            
        } catch (IOException e) {
            System.err.println("IO Error: " + e.getMessage());
        } catch (InterruptedException e) {
            System.err.println("Request interrupted: " + e.getMessage());
            Thread.currentThread().interrupt();
        }
    }
}