package com.learning.module02;

public class SharedRunnableStateStressExperiment {

	static class Task implements Runnable {

		private int count = 0;

		public int getCount() {
			return count;
		}

		@Override
		public void run() {
			for (int i = 0; i < 10_00_000; i++) {
				++count;
			}
			System.out.println("Count :" + count);
		}

	}

	public static void main(String[] args) throws InterruptedException {
		Task task = new Task();
		Thread t1 = new Thread(task);
		Thread t2 = new Thread(task);
		t1.start();
		t2.start();
		t1.join();
		t2.join();
		System.out.println("Counter Value : " + task.getCount());
		System.out.println("Main Finished");
	}

}
