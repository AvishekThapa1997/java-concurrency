package com.learning.common;

public class SharedFlag {

	private volatile boolean running = true;

	public boolean isRunning() {
		return running;
	}

	public void setRunning(boolean running) {
		this.running = running;
	}

}
