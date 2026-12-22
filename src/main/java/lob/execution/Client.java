
package lob.execution;

import java.util.List;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import lob.execution.configuration.AppConfig;
import lob.execution.entities.Order;
import lob.execution.executor.OrderExecutor;
import lob.execution.market.Market;
import lob.execution.market.MarketData;

public class Client implements AutoCloseable {

    private final AnnotationConfigApplicationContext context;
    private final Market market;
    private final OrderExecutor orderExecutor;

    public Client() {
        context = new AnnotationConfigApplicationContext(AppConfig.class);

        market = context.getBean(Market.class);
        orderExecutor = context.getBean(OrderExecutor.class);
    }

    public List<Order> executeOrder(
            Order.Side side, String ticker, long amount, double price) {

        List<MarketData> marketData = market.getMarketData(ticker);

        if (marketData.isEmpty()) {
            throw new IllegalArgumentException(
                    "No market data for ticker: " + ticker);
        }

        Order order = new Order(side, ticker, amount, price);

        return orderExecutor.executeOrder(order, marketData);
    }

    public void switchStrategy(String key) {
        orderExecutor.switchStrategy(key);
    }

    @Override
    public void close() {
        context.close();
    }
}
