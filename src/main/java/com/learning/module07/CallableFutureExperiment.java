package com.learning.module07;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class CallableFutureExperiment {

	public static void main(String[] args) throws Exception {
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
		System.out.println("Main thread continues");
		if (future.isDone()) {
			Integer result = future.get();
			System.err.println("Main Finished");
			System.out.println("Result is :" + result);
		}
		else {
			System.out.println("Main continues as Future is not done.");
		}
		executorService.shutdown();
	}

}
