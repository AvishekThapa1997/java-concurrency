package com.learning.module02;

public class SharedRunnableStateExperiment {

	static class Task implements Runnable {

		private int count;

		@Override
		public void run() {
			++count;
			System.out.println("Task started on thread: " + Thread.currentThread().getName());
			System.out.println("Count :" + count);
		}

	}

	public static void main(String[] args) throws InterruptedException {
		Runnable task = new Task();
		Thread t1 = new Thread(task);
		Thread t2 = new Thread(task);
		t1.start();
		t2.start();
		t1.join();
		t2.join();
		System.out.println("Main finished");
	}

}
