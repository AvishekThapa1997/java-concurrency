package com.learning.module06;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ExecutorShutdownNowExperiment {

	public static void main(String[] args) throws Exception {
		ExecutorService executorService = Executors.newFixedThreadPool(2);
		for (int i = 1; i <= 5; i++) {
			int taskId = i;
			executorService.execute(() -> {
				System.out.println("I am task :" + taskId);
				try {
					Thread.sleep(1000 * (taskId + 1));
				}
				catch (Exception e) {
					System.out.println(e.getStackTrace());
					// TODO: handle exception
				}
			});
		}
		Thread.sleep(3500);
		executorService.shutdownNow();
		System.out.println("Shutdown Status :" + executorService.isShutdown());
		System.out.println("Termination Status :" + executorService.isTerminated());
	}

}
