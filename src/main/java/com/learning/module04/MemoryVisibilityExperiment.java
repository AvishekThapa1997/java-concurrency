package com.learning.module04;

import com.learning.common.SharedFlag;

public class MemoryVisibilityExperiment {

	private static boolean running = true;

	public static void main(String[] args) throws InterruptedException {
		SharedFlag sharedFlag = new SharedFlag();
		Thread worker = new Thread(() -> {
			System.out.println("Worker started");

			while (sharedFlag.isRunning()) {
				// Keep checking the shared flag
			}

			System.out.println("Worker stopped");
		});

		Thread stopper = new Thread(() -> {
			try {
				Thread.sleep(1000);
			}
			catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				return;
			}

			System.out.println("Stopper updating running to false");
			sharedFlag.setRunning(false);
		});

		worker.start();
		stopper.start();

		worker.join();
		stopper.join();

		System.out.println("Main finished");
	}

}