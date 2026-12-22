package lob.execution.market;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/**
 * Converts amounts between USD and CAD using a USD-to-CAD rate loaded
 * from a CSV file on the classpath (src/main/resources/exchangerates.csv).
 *
 * File format (header row + comma-separated values):
 *   from,to,rate
 *   USD,CAD,1.40
 */
import org.springframework.stereotype.Component;
@Component
public class CurrencyConverter {

    public enum Currency {
        USD,
        CAD
    }

    private static final String DEFAULT_RESOURCE = "exchangerates.csv";

    private final double usdToCadRate;

    /**
     * Loads the USD-to-CAD rate from the default classpath resource,
     * {@code exchangerates.csv}.
     */
    public CurrencyConverter() {
        this(DEFAULT_RESOURCE);
    }

    /**
     * Loads the USD-to-CAD rate from the given classpath resource.
     *
     * @param classpathResource the CSV resource name to load, in the format
     *                          documented on this class
     * @throws IllegalArgumentException if the resource does not exist on the
     *         classpath, or contains no rate row
     * @throws java.io.UncheckedIOException if the resource cannot be read
     */
    public CurrencyConverter(String classpathResource) {
        this.usdToCadRate = loadUsdToCadRate(classpathResource);
    }

    private double loadUsdToCadRate(String classpathResource) {
        try (InputStream in = CurrencyConverter.class.getClassLoader().getResourceAsStream(classpathResource)) {
            if (in == null) {
                throw new IllegalArgumentException("Resource not found on classpath: " + classpathResource);
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                reader.readLine(); // header
                String line = reader.readLine();
                if (line == null || line.isBlank()) {
                    throw new IllegalArgumentException("No exchange rate found in: " + classpathResource);
                }
                // Only the rate column (from,to,rate) is needed; the other
                // currency is implied since the file only ever holds USD->CAD.
                String[] fields = line.split(",");
                return Double.parseDouble(fields[2].trim());
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read exchange rate from " + classpathResource, e);
        }
    }

    /**
     * Converts an amount from one currency to the other.
     *
     * @param amount the amount, denominated in {@code from}
     * @param from   the currency {@code amount} is denominated in
     * @param to     the currency to convert to
     * @return the equivalent amount denominated in {@code to}; unchanged if
     *         {@code from} equals {@code to}
     * @throws IllegalArgumentException if the from/to pair is not USD/CAD,
     *         CAD/USD, or a currency paired with itself
     */
    public double convert(double amount, Currency from, Currency to) {
        if (from == to) {
            return amount;
        }
        if (from == Currency.USD && to == Currency.CAD) {
            return amount * usdToCadRate;
        }
        if (from == Currency.CAD && to == Currency.USD) {
            return amount / usdToCadRate;
        }
        throw new IllegalArgumentException("Unsupported conversion: " + from + " -> " + to);
    }
}
