package application;

import java.math.BigDecimal;
import java.util.concurrent.*;

public class ConcurrencyDemo {
    public static void main(String[] args) throws Exception {
        AtmDao dao = new AtmDao();
        Account account = dao.login("00010002", "5678");
        BigDecimal start = dao.balance(account.id());
        BigDecimal amount = new BigDecimal("70.00");
        if (start.compareTo(new BigDecimal("100.00")) != 0) {
            System.out.println("Expected starting balance 100.00. See README for reset instructions.");
            return;
        }
        System.out.println("Starting balance: " + start + "; two attempts of " + amount);
        CountDownLatch startTogether = new CountDownLatch(1);
        Callable<String> attempt = () -> {
            startTogether.await();
            try {
                return "Accepted: balance " + dao.move(account.id(), Kind.WITHDRAWAL, amount);
            } catch (IllegalArgumentException e) {
                return "Rejected: " + e.getMessage();
            }
        };
        ExecutorService workers = Executors.newFixedThreadPool(2);
        try {
            Future<String> first = workers.submit(attempt);
            Future<String> second = workers.submit(attempt);
            startTogether.countDown();
            System.out.println("ATM 1: " + first.get());
            System.out.println("ATM 2: " + second.get());
            System.out.println("Final balance: " + dao.balance(account.id()));
        } finally {
            workers.shutdownNow();
        }
    }
}
