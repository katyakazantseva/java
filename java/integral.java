import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class integral {
    public static void calculateWithThreads(double a, double b, int[] pointsPerThread) throws InterruptedException {
        
        List<Integrals> tasks = new ArrayList<>();
        List<Thread> threads = new ArrayList<>();
        
        // Создаем задачи и потоки
        for (int i = 0; i < pointsPerThread.length; i++) {
            Integrals task = new Integrals(a, b, pointsPerThread[i]);
            Thread thread = new Thread(task);
            
            tasks.add(task);
            threads.add(thread);
            
            thread.start();
        }
        
        // завершение всех потоков
        for (Thread thread : threads) {
            thread.join();
        }
        
        System.out.println("\nРезультаты потоков:");
        for (int i = 0; i < tasks.size(); i++) {
            double threadResult = tasks.get(i).getResult();
            int points = pointsPerThread[i];
            
            System.out.printf("Поток %d (%d точек): %.2f\n", i+1, points, threadResult);
        }
    }

    public static void main(String[] args) {
        double a = 1.0;
        double b = 50.0;
        
        System.out.println("ВЫЧИСЛЕНИЕ ИНТЕГРАЛА (x^2) от " + a + " до " + b);
        System.out.println("=".repeat(60));
        
        System.out.println("\n1. ОДНОПОТОЧНЫЙ РАСЧЕТ при 10 000 точках:");
        double singleThreadResult = Integrals.calculateIntegral(a, b, 10000);
        System.out.println("Результат: " + singleThreadResult);
        
        System.out.println("\n\n2. МНОГОПОТОЧНЫЙ РАСЧЕТ:");
        
        int[] pointsPerThread = {10, 100, 1000, 4000};
        
        try {
            ThreadIntegralCombined.calculateWithThreads(a, b, pointsPerThread);
        } catch (InterruptedException e) {
            System.err.println("Ошибка при выполнении многопоточных вычислений");
            e.printStackTrace();
        }
    }
}

// Класс Integrals
class Integrals implements Runnable {
    private final double a;
    private final double b;
    private final int points;
    private double result;

    public Integrals(double a, double b, int points) {
        this.a = a;
        this.b = b;
        this.points = points;
    }
    
    @Override
    public void run() {
        result = calculateIntegral();
    }

    private static double MaxY(double a, double b) {
        double max = Math.max(function(a), function(b));
        double middle = function((a + b) / 2);
        return Math.max(max, middle) * 1.2;
    }
    
    public static double function(double x) {
        return x * x;
    }
    
    public double calculateIntegral() {
        Random random = new Random();
        int p = 0;
        double maxY = MaxY(a, b);
        for (int i = 0; i < points; i++) {
            double x = a + random.nextDouble() * (b - a);
            double y = random.nextDouble() * maxY;
            if (y <= function(x))
                p++;
        }
        double area = (b - a) * maxY;
        return ((double) p / points) * area;
    }

    public static double calculateIntegral(double a, double b, int points) {
        return new Integrals(a, b, points).calculateIntegral();
    }
    
    public double getResult() {
        return result;
    }
}