package com.vdobrev.novatel.provisioning.domain;

import java.util.random.RandomGenerator;
import org.springframework.stereotype.Component;

@Component
public class IccidGenerator {

    private static final String TELECOM_BULGARIA_ISSUER = "8935901";
    private static final int ACCOUNT_DIGITS = 12;

    private final RandomGenerator random;

    public IccidGenerator(RandomGenerator random) {
        this.random = random;
    }

    public String next() {
        var digits = new StringBuilder(TELECOM_BULGARIA_ISSUER);
        for (var i = 0; i < ACCOUNT_DIGITS; i++) {
            digits.append(random.nextInt(10));
        }
        return digits.append(luhnCheckDigit(digits)).toString();
    }

    static int luhnCheckDigit(CharSequence digits) {
        var sum = 0;
        var doubleIt = true;
        for (var i = digits.length() - 1; i >= 0; i--) {
            var digit = digits.charAt(i) - '0';
            if (doubleIt) {
                digit *= 2;
                if (digit > 9) {
                    digit -= 9;
                }
            }
            sum += digit;
            doubleIt = !doubleIt;
        }
        return (10 - sum % 10) % 10;
    }
}
