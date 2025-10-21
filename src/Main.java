import java.util.Random;

class Account {
    private int balance;
    private final Object lock = new Object();

    public Account() {
        this.balance = 0;
    }

    public void deposit(int amount) {
        synchronized (lock) {
            if (amount > 0) {
                balance += amount;
                System.out.printf("Пополнение: +%d Баланс: %d%n", amount, balance);
                lock.notifyAll();
            }
        }
    }

    public boolean withdraw(int amount) {
        synchronized (lock) {
            if (amount > 0 && balance >= amount) {
                balance -= amount;
                System.out.printf("Снятие: -%d. Баланс: %d%n", amount, balance);
                return true;
            }
            return false;
        }
    }

    public void waitForAmount(int targetAmount) throws InterruptedException {
        synchronized (lock) {
            while (balance < targetAmount) {
                System.out.printf("Ожидание пополнения... Требуется: %d, текущий баланс: %d%n",
                        targetAmount, balance);
                lock.wait();
            }
            System.out.printf("Целевая сумма достигнута! Требовалось: %d, баланс: %d%n",
                    targetAmount, balance);
        }
    }

    public int getBalance() {
        synchronized (lock) {
            return balance;
        }
    }
}

class DepositThread implements Runnable {
    private final Account account;
    private final Random random;
    private final int targetAmount;
    private volatile boolean shouldStop = false;

    public DepositThread(Account account, int targetAmount) {
        this.account = account;
        this.random = new Random();
        this.targetAmount = targetAmount;
    }

    public void stopDeposits() {
        shouldStop = true;
    }

    @Override
    public void run() {
        try {
            while (!shouldStop && account.getBalance() < targetAmount) {
                int amount = random.nextInt(40, 170);
                account.deposit(amount);

                // Проверяем не нужно ли остановиться после пополнения
                if (account.getBalance() >= targetAmount || shouldStop) {
                    break;
                }

                Thread.sleep(500 + random.nextInt(1000));
            }
            System.out.println("Поток пополнения завершил работу");
        } catch (InterruptedException e) {
            System.out.println("Поток пополнения прерван");
            Thread.currentThread().interrupt();
        }
    }
}

public class Main {
    static int targetAmount = 1500;

    public static void main(String[] args) {
        Account account = new Account();

        System.out.println("=== Банковское приложение ===");
        System.out.printf("Начальный баланс: %d%n", account.getBalance());
        System.out.printf("Целевая сумма для снятия: %d%n", targetAmount);

        DepositThread depositRunnable = new DepositThread(account, targetAmount);
        Thread depositThread = new Thread(depositRunnable);
        System.out.println("Запуск потока пополнения...");
        depositThread.start();

        try {
            System.out.printf("\nОжидаем достижения баланса %d для снятия...%n", targetAmount);
            account.waitForAmount(targetAmount);

            // останавливаем поток пополнения
            depositRunnable.stopDeposits();
            depositThread.interrupt(); // На всякий случай прерываем sleep

            System.out.println("\nПытаемся снять целевую сумму...");
            boolean success = account.withdraw(targetAmount);
            if (success) {
                System.out.println("Снятие выполнено успешно");
            } else {
                System.out.println("Не удалось снять средства");
            }

            System.out.printf("\nИтоговый баланс: %d%n", account.getBalance());

            System.out.println("Ожидаем завершения потока пополнения");
            depositThread.join();

            System.out.println("\n=== Приложение завершено ===");

        } catch (InterruptedException e) {
            System.out.println("Главный поток прерван");
            Thread.currentThread().interrupt();
            depositRunnable.stopDeposits();
            depositThread.interrupt();
        }
    }
}