package com.learning.module01.process;

public class ProcessInfo {

    public static void main(String[] args) throws InterruptedException {

        ProcessHandle process = ProcessHandle.current();

        System.out.println("Application started");
        System.out.println("Process ID: " + process.pid());
        System.out.println("Process Info: " + process.info());

        Thread.sleep(60_000);
    }
}