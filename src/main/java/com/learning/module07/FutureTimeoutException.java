package com.learning.module07;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

public class FutureTimeoutException {

	public static void main(String[] args) {
		ExecutorService executorService = Executors.newFixedThreadPool(2);
		Callable<Integer> callable = () -> {
			System.out.println("Callable Started");
			try {
				Thread.sleep(10000);
			}
			catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				return 0;
			}
			System.out.println("Callable Finished");
			return 200;
		};
		Future<Integer> future = executorService.submit(callable);
		try {
			Integer result = future.get(2, TimeUnit.SECONDS);
			System.out.println(result);
		}
		catch (Exception e) {
			// TODO: handle exception
			System.out.println(e);
		}
		executorService.shutdown();
	}

}
