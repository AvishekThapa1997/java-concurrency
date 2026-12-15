package com.learning.module03;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class BlockingHttpExperiment {

	public static void main(String[] args) throws Exception {
		HttpClient httpClient = HttpClient.newHttpClient();
		HttpRequest httpRequest = HttpRequest.newBuilder().uri(URI.create("https://httpbin.org/delay/2")).build();
		Runnable requestRunner = () -> {
			try {
				long start = System.nanoTime();
				httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
				long end = System.nanoTime();
				System.out.println(String.format("%s thread took %d seconds.", Thread.currentThread().getName(),
						(end - start) / 1_000_000_000));
				System.out.println("===============================");
			}
			catch (IOException | InterruptedException e) {
				throw new RuntimeException(e);
			}
		};
		Thread t1 = new Thread(requestRunner, "Thread-1");
		Thread t2 = new Thread(requestRunner, "Thread-2");
		long totalStart = System.nanoTime();

		t1.start();
		t2.start();

		t1.join();
		t2.join();

		long totalEnd = System.nanoTime();

		System.out.printf("Total execution time: %.2f seconds%n", (totalEnd - totalStart) / 1_000_000_000.0);

	}

}
