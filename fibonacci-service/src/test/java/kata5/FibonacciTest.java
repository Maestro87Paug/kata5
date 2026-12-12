package kata5;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FibonacciTest {

    @Test
    void zeroTermsIsEmpty() {
        assertArrayEquals(new int[0], Fibonacci.terms(0));
    }

    @Test
    void oneTermIsZero() {
        assertArrayEquals(new int[]{0}, Fibonacci.terms(1));
    }

    @Test
    void sevenTerms() {
        assertArrayEquals(new int[]{0, 1, 1, 2, 3, 5, 8}, Fibonacci.terms(7));
    }

    @Test
    void lastTermFitsInInt() {
        int[] terms = Fibonacci.terms(Fibonacci.MAX_TERMS);
        assertEquals(47, terms.length);
        assertEquals(1_836_311_903, terms[46]);
    }

    @Test
    void negativeIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> Fibonacci.terms(-1));
    }

    @Test
    void moreThanMaxIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> Fibonacci.terms(Fibonacci.MAX_TERMS + 1));
    }
}
