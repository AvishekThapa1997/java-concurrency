package com.learning.module05;

import java.util.concurrent.atomic.AtomicInteger;

// CAS : Compare and Set or Compare and swap
public class CASRetryExperiment {

	private static final AtomicInteger atomicInteger = new AtomicInteger();

	public static void main(String[] args) throws Exception {
		CustomAtomicInteger customAtomicInteger = new CustomAtomicInteger();
		Runnable runnable = () -> {
			for (int i = 0; i < 1_00_00_000; i++) {
				customAtomicInteger.incrementAndGet();
			}
		};

		Thread t1 = new Thread(runnable);
		Thread t2 = new Thread(runnable);

		t1.start();
		t2.start();

		t1.join();
		t2.join();

		System.out.println("Main thread finished " + customAtomicInteger.getValue());
	}

}

class CustomAtomicInteger {

	private volatile int value = 0;

	public int getValue() {
		return value;
	}

	public void setValue(int value) {
		this.value = value;
	}

	public int incrementAndGet() {
		int result = value;
		compareAndSetBy(result, 1);
		return result;
	}

	private void compareAndSetBy(int expected, int increment) {
		int next = expected + increment;
		while (!compareAndSet(expected, next)) {
			expected = value;
			next = expected + increment;
		}
		value = next;

	}

	public boolean compareAndSet(int expected, int newValue) {
		var isSame = expected == value;
		if (isSame) {
			value = newValue;
		}
		return isSame;
	}

	public CustomAtomicInteger(int value) {
		this.value = value;
	}

	public CustomAtomicInteger() {

	}

}