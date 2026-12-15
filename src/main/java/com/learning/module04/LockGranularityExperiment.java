package com.learning.module04;

public class LockGranularityExperiment {

	static public class BankService {

		private final Object accountALock = new Object();

		private final Object accountBLock = new Object();

		private int accountA = 1000;

		private int accountB = 2000;

		public void updateAccountA() {
			System.out.println("Updating Account A started");
			// synchronized (this) {
			// accountA += 100;
			// try {

			// Thread.sleep(2000);
			// }
			// catch (Exception e) {
			// // TODO: handle exception
			// }
			// }
			synchronized (accountALock) {
				accountA += 100;
				try {

					Thread.sleep(2000);
				}
				catch (Exception e) {
					// TODO: handle exception
				}
			}
		}

		public void updateAccountB() {
			System.out.println("Updating Account B started");
			// synchronized (this) {
			// accountB += 100;
			// try {
			// Thread.sleep(2000);
			// }
			// catch (Exception e) {
			// // TODO: handle exception
			// }
			// }
			synchronized (accountBLock) {
				accountB += 100;
				try {
					Thread.sleep(2000);
				}
				catch (Exception e) {
					// TODO: handle exception
				}
			}
		}

	}

	public static void main(String[] args) throws Exception {
		BankService bankService = new BankService();
		Runnable accountARunner = () -> {
			bankService.updateAccountA();
		};
		Runnable accountBRunner = () -> {
			bankService.updateAccountB();
		};
		Thread accountAThread = new Thread(accountARunner);
		Thread accountBThread = new Thread(accountBRunner);
		long start = System.nanoTime();
		accountAThread.start();
		accountBThread.start();

		accountAThread.join();
		accountBThread.join();
		long end = System.nanoTime();

		System.out.println(String.format("Finished after %d seconds.", (end - start) / 1_000_000_000));
		System.out.println("Main Thread finished");
	}

}
