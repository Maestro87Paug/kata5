package kata5;

public final class Fibonacci {
    public static final int MAX_TERMS = 47;

    private Fibonacci() {
    }

    public static int[] terms(int n) {
        if (n < 0 || n > MAX_TERMS) {
            throw new IllegalArgumentException("n debe ser un entero entre 0 y " + MAX_TERMS);
        }
        int[] result = new int[n];
        int a = 0;
        int b = 1;
        for (int i = 0; i < n; i++) {
            result[i] = a;
            a = b;
            b += result[i];
        }
        return result;
    }
}
