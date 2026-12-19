package com.learning.module08;

import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public class CompletableFutureExperiment {

	public static void main(String[] args) throws Exception {
		// CompletableFuture<Integer> future = CompletableFuture.supplyAsync(() -> {
		// System.out.println("Thread is : " + Thread.currentThread().getName());
		// return 10;
		// }).thenApply(val -> {
		// System.out.println("Inside Then Apply : Thread is " +
		// Thread.currentThread().getName());
		// return val * 20;
		// });
		// System.out.println("Main thread continues");
		// Integer result = future.get();
		// System.out.println(result);

		// CompletableFuture<Void> future = CompletableFuture.supplyAsync(() ->
		// 100).thenAccept(val -> {
		// System.out.println(Thread.currentThread().getName());
		// System.out.println(val);
		// });
		// future.get();
		// CompletableFuture<Integer> source = CompletableFuture.supplyAsync(() -> {
		// System.out.println("Supply Async running on thread :" +
		// Thread.currentThread().getName());
		// try {
		// Thread.sleep(5000);

		// }
		// catch (Exception e) {
		// // TODO: handle exception
		// }
		// return 100;
		// });
		// CompletableFuture<Void> future = source.thenAcceptAsync(val -> {
		// System.out.println("Callback thread: " + Thread.currentThread().getName());
		// System.out.println(val);
		// });
		// future.get();
		// Thread.sleep(5000);
		// System.out.println("Main thread finished");

	};

}
