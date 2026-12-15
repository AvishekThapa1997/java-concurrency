package com.learning.common;

public class Counter {

	private int count = 0;

	public void increment() {
		count++;
	}

	public synchronized int getCount() {
		return count;
	}

	public synchronized void synchronizeIncrement() {
		count++;
	}

}
