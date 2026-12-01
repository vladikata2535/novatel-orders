package com.vdobrev.novatel.provisioning.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Random;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class IccidGeneratorTest {

    private final IccidGenerator generator = new IccidGenerator(new Random());

    @RepeatedTest(20)
    void generatesTwentyDigitIccidsWithAValidCheckDigit() {
        var iccid = generator.next();

        assertThat(iccid).hasSize(20).startsWith("8935901").containsOnlyDigits();
        assertThat(IccidGenerator.luhnCheckDigit(iccid.substring(0, 19)))
                .isEqualTo(Character.getNumericValue(iccid.charAt(19)));
    }

    @ParameterizedTest
    @CsvSource({
            "7992739871, 3",
            "893590100000000000, 9",
            "123456781234567, 0"
    })
    void computesTheLuhnCheckDigit(String digits, int expected) {
        assertThat(IccidGenerator.luhnCheckDigit(digits)).isEqualTo(expected);
    }
}
