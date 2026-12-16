package com.learning.module05;

import java.util.concurrent.atomic.AtomicInteger;

public class AtomicIntegerExperiment {

	private static AtomicInteger atomicInteger = new AtomicInteger();

	public static void main(String[] args) throws Exception {
		Runnable runner = () -> {
			for (int i = 0; i < 1_00_00_000; i++) {
				atomicInteger.incrementAndGet();

			}
		};
		Thread t1 = new Thread(runner);
		Thread t2 = new Thread(runner);

		t1.start();
		t2.start();

		t1.join();
		t2.join();

		System.out.println("Main Thread finished : " + atomicInteger.get());
	}

}
