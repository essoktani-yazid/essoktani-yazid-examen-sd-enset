package ma.enset.banque.common;

import java.math.BigInteger;

public final class Rib {
    private static final BigInteger MODULUS = BigInteger.valueOf(97);

    private Rib() {}

    public static boolean isValid(String value) {
        if (value == null || !value.matches("[0-9]{24}")) {
            return false;
        }
        int key = Integer.parseInt(value.substring(22));
        return key >= 1 && key <= 97 && new BigInteger(value).mod(MODULUS).signum() == 0;
    }
}
