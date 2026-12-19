package com.learning.module07;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class FutureCancellationExperiment {

	public static void main(String[] args) {
		ExecutorService executorService = Executors.newFixedThreadPool(2);
		Callable<Integer> callable = () -> {
			System.out.println("Callable Started");
			try {
				Thread.sleep(10000);
			}
			catch (InterruptedException e) {
				System.out.println("Thread interruppted");
				Thread.currentThread().interrupt();
				return 0;
			}
			System.out.println("Callable Finished");
			return 200;
		};
		Future<Integer> future = executorService.submit(callable);
		try {

			Thread.sleep(3000);
		}
		catch (Exception e) {
			// TODO: handle exception
		}
		boolean isCancelled = future.cancel(false);
		System.out.println("Future cancelled " + isCancelled);
		try {
			System.out.println(future.get());
		}
		catch (Exception e) {
			System.out.println(e);
			// TODO: handle exception
		}
		executorService.shutdown();
	}

}
