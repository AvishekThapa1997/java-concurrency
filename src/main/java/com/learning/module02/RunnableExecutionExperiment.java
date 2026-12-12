package com.learning.module02;

public class RunnableExecutionExperiment {

	public static void main(String[] args) throws InterruptedException {
		Runnable task = () -> {

			System.out.println("Task started on thread: " + Thread.currentThread().getName());

		};
		Thread t1 = new Thread(task);
		Thread t2 = new Thread(task);
		t1.start();
		t2.start();
		t1.join();
		t2.join();
		System.out.println("Main Finished");
	}

}
