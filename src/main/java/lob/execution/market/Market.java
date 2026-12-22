package lob.execution.market;


import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Holds the known {@link MarketData} history for each ticker, loaded once
 * from a CSV file on the classpath (src/main/resources/marketdata.csv).
 *
 * File format (header row + comma-separated values):
 *   ticker,venue,timestamp,price,volume
 *   AAPL,NASDAQ,09:30:00,189.50,12000
 */
import org.springframework.stereotype.Component;

/**
 * Holds the known MarketData history...
 */
@Component
public class Market {

    private static final String DEFAULT_RESOURCE = "marketdata.csv";

    private final Map<String, List<MarketData>> dataByTicker = new HashMap<>();

    /**
     * Loads market data from the default classpath resource,
     * {@code marketdata.csv}.
     */
    public Market() {
        this(DEFAULT_RESOURCE);
    }

    /**
     * Loads market data from the given classpath resource.
     *
     * @param classpathResource the CSV resource name to load, in the format
     *                          documented on this class
     * @throws IllegalArgumentException if the resource does not exist on the
     *         classpath
     * @throws java.io.UncheckedIOException if the resource cannot be read
     */
    public Market(String classpathResource) {
        load(classpathResource);
    }

    private void load(String classpathResource) {
        try (InputStream in = Market.class.getClassLoader().getResourceAsStream(classpathResource)) {
            if (in == null) {
                throw new IllegalArgumentException("Resource not found on classpath: " + classpathResource);
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                String line = reader.readLine(); // header
                while ((line = reader.readLine()) != null) {
                    if (line.isBlank()) {
                        continue;
                    }
                    parseLine(line);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read market data from " + classpathResource, e);
        }
    }

    private void parseLine(String line) {
        // Column order must match the header documented on the class: ticker,venue,timestamp,price,volume
        String[] fields = line.split(",");
        String ticker = fields[0].trim();
        String venue = fields[1].trim();
        LocalTime time = LocalTime.parse(fields[2].trim());
        double price = Double.parseDouble(fields[3].trim());
        long volume = Long.parseLong(fields[4].trim());

        MarketData data = new MarketData(ticker, venue, time, price, volume);
        List<MarketData> history = dataByTicker.get(ticker);
        if (history == null) {
            history = new ArrayList<>();
            dataByTicker.put(ticker, history);
        }
        history.add(data);
    }

    /**
     * Returns the market data history for a ticker, ordered by time.
     * Never returns null; unknown tickers yield an empty list.
     */
    public List<MarketData> getMarketData(String ticker) {
        return Collections.unmodifiableList(dataByTicker.getOrDefault(ticker, List.of()));
    }

    /**
     * Returns the tickers known to this market, i.e. those with at least
     * one row in the loaded resource.
     */
    public List<String> getTickers() {
        return List.copyOf(dataByTicker.keySet());
    }
}
