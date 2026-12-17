package com.learning.module06;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class ExecutorExceptionExperiment {

	public static void main(String[] args) {
		Runnable task1 = () -> {
			System.out.println("I am task 1 Executing");
			try {
				Thread.sleep(2000);
				throw new RuntimeException("From task 1");
			}
			catch (RuntimeException runtimeException) {
				throw runtimeException;
			}
			catch (Exception e) {

				// TODO: handle exception
			}
		};
		Runnable task2 = () -> {
			System.out.println("I am task 2 Executing");
			try {
				Thread.sleep(5000);
				throw new RuntimeException();
			}
			catch (RuntimeException runtimeException) {
				throw runtimeException;
			}
			catch (Exception e) {
				// TODO: handle exception
			}
		};
		ExecutorService executorService = Executors.newFixedThreadPool(2);
		Future<?> f = executorService.submit(task1);
		try {

			executorService.execute(task2);
		}
		catch (Exception e) {
			System.out.println(e);
			// TODO: handle exception
		}
		try {

			f.get();

		}
		catch (ExecutionException | InterruptedException e) {
			System.out.println(e);
			// TODO: handle exception
		}
		executorService.shutdown();

	}

}
