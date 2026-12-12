package kata5;

public final class Fibonacci {
    public static final int MAX_TERMS = 47;

    private Fibonacci() {
    }

    public static int[] terms(int n) {
        if (n < 0 || n > MAX_TERMS) {
            throw new IllegalArgumentException("n debe ser un entero entre 0 y " + MAX_TERMS);
        }
        int[] terms = new int[n];
        if (n > 1) terms[1] = 1;
        for (int i = 2; i < n; i++) terms[i] = terms[i - 1] + terms[i - 2];
        return terms;
    }
}
