package com.learning.module04;

import com.learning.common.Counter;

public class SharedCounterExperiment {

	public static void main(String[] args) throws Exception {
		Counter counter = new Counter();
		Runnable counterRunner = () -> {
			for (int i = 0; i < 1_000_000; i++) {
				counter.synchronizeIncrement();
			}
			System.out.println(String.format("%s thread fetching counter valyue %d", Thread.currentThread().getName(),
					counter.getCount()));
		};
		Thread t1 = new Thread(counterRunner);
		Thread t2 = new Thread(counterRunner);

		t1.start();
		t2.start();

		t1.join();
		t2.join();

		System.out.println(String.format("%s thread fetching counter valyue %d", Thread.currentThread().getName(),
				counter.getCount()));
	}

}
