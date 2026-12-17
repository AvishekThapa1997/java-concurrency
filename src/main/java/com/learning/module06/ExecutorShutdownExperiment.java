package com.learning.module06;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class ExecutorShutdownExperiment {

	public static void main(String[] args) {
		ExecutorService executorService = Executors.newFixedThreadPool(2);
		for (int i = 1; i <= 5; i++) {
			int taskId = i;
			executorService.execute(() -> {

				System.out.println("I am task " + taskId);
				System.out.println("Task " + taskId + " is completed.");
				System.out.println("=========");
				try {
					Thread.sleep(1000 * taskId);
				}
				catch (Exception e) {
					// TODO: handle exception
				}
			});
		}
		executorService.shutdown();
		try {
			executorService.awaitTermination(10, TimeUnit.MILLISECONDS);
			System.out
				.println("Executore termination Status after awaiting termination : " + executorService.isTerminated());
			if (!executorService.isTerminated()) {
				var tasks = executorService.shutdownNow();
			}

		}
		catch (Exception e) {
			// TODO: handle exception
		}
		System.out.println("Executor termination status " + executorService.isTerminated());
		System.out.println("Executor Shutdown Status " + executorService.isShutdown());
	}

}
