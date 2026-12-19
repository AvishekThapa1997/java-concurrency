package com.learning.module08;

import java.util.concurrent.CompletableFuture;

public class ThenCombineExperiment {

	public static void main(String[] args) throws Exception {
		CompletableFuture<Integer> f1 = CompletableFuture.supplyAsync(() -> {
			System.out.println("F1 calling on : " + Thread.currentThread().getName());
			try {
				Thread.sleep(3000);
			}
			catch (Exception e) {
				// TODO: handle exception
			}
			return 100;
		});
		CompletableFuture<Integer> f2 = CompletableFuture.supplyAsync(() -> {
			System.out.println("F2 calling on : " + Thread.currentThread().getName());
			try {
				Thread.sleep(10000);
				throw new RuntimeException();
			}
			catch (InterruptedException e) {

			}
			catch (Exception e) {
				throw e;
				// TODO: handle exception
			}
			return 200;
		});

		CompletableFuture<Integer> resultFuture = f1.thenCombine(f2, (f1Result, f2Result) -> {
			return f1Result + f2Result;
		});

		CompletableFuture<Integer> finalResult = CompletableFuture.allOf(f1, f2).thenApply((a) -> {
			Integer f1Result = f1.join();
			Integer f2Result = f2.join();
			return f1Result + f2Result;

		}).whenComplete((res, exception) -> {
			System.out.println("When complete");
			System.out.println(exception);
		});
		Integer result = finalResult.get();
		System.out.println("Main finished");
		System.out.println(result);

	}

}
