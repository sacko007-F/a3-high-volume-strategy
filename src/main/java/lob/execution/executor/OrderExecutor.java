
package lob.execution.executor;

import java.util.List;

import org.springframework.stereotype.Component;

import lob.execution.entities.Order;
import lob.execution.market.CurrencyConverter;
import lob.execution.market.MarketData;

@Component
public class OrderExecutor {

    private static final String TSX = "TSX";

    private final CurrencyConverter currencyConverter;
    private final List<ExecutionStrategy> strategies;

    private ExecutionStrategy strategy;

    public OrderExecutor(List<ExecutionStrategy> strategies,
                         CurrencyConverter currencyConverter) {

        this.strategies = strategies;
        this.currencyConverter = currencyConverter;

        // TWAP is the default execution strategy.
        this.strategy = findStrategy("twap");
    }

    public void setStrategy(ExecutionStrategy strategy) {
        this.strategy = strategy;
    }

    public void switchStrategy(String key) {
        this.strategy = findStrategy(key);
    }

    private ExecutionStrategy findStrategy(String key) {
        for (ExecutionStrategy availableStrategy : strategies) {
            String name = availableStrategy.getClass().getSimpleName();

            if (name.equalsIgnoreCase(key)
                    || name.equalsIgnoreCase(key + "Strategy")) {
                return availableStrategy;
            }
        }

        throw new IllegalArgumentException(
                "No such execution strategy: " + key);
    }

    public List<Order> executeOrder(Order order, List<MarketData> marketData) {

        if (!marketData.isEmpty()
                && TSX.equals(marketData.get(0).getVenue())) {
            order = convertToCad(order);
        }

        return strategy.execute(order, marketData);
    }

    Order convertToCad(Order order) {

        double priceInCad = currencyConverter.convert(
                order.getPrice(),
                CurrencyConverter.Currency.USD,
                CurrencyConverter.Currency.CAD
        );

        return new Order(
                order.getSide(),
                order.getTicker(),
                order.getAmount(),
                priceInCad,
                order.getTime()
        );
    }
}
