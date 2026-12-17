package com.learning.module06;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ExecutorServiceExperiment {

	public static void main(String[] args) {
		ExecutorService executorService = Executors.newFixedThreadPool(2);
		for (int i = 1; i <= 5; i++) {
			final var _i = i;
			Runnable taskRunnable = () -> {
				Thread currentThread = Thread.currentThread();
				System.out.println(String.format("I am task no. : %d executed by %s.", _i, currentThread.getName()));
				try {
					Thread.sleep(2000);
				}
				catch (Exception e) {
					// TODO: handle exception
				}
			};
			executorService.execute(taskRunnable);
		}
		executorService.shutdown();

	}

}
