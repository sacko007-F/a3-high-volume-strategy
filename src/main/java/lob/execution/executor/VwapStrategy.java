package lob.execution.executor;

import java.util.ArrayList;
import java.util.List;

import lob.execution.entities.Order;
import lob.execution.market.MarketData;

/**
 * Volume-Weighted Average Price: splits the order across the available
 * market data timestamps in proportion to each timestamp's share of the
 * total historical volume, so slices are larger when the market is
 * typically more liquid.
 */
import org.springframework.stereotype.Component;
@Component
public class VwapStrategy implements ExecutionStrategy {
    /**
     * {@inheritDoc}
     *
     * <p>Splits {@code order.getAmount()} across {@code marketData} in
     * proportion to each entry's share of the total historical volume, so
     * slices are larger where the market has historically been more liquid;
     * rounding drift from {@link Math#round} is absorbed by the last slice.
     *
     * @throws IllegalArgumentException if {@code marketData} is empty, or if
     *         its entries' volumes sum to zero or less
     */
    @Override
    public List<Order> execute(Order order, List<MarketData> marketData) {
        if (marketData.isEmpty()) {
            throw new IllegalArgumentException("No market data to schedule slices against");
        }

        // The historical volume curve is the forecast of where today's liquidity
        // will be: each bucket's share of totalVolume becomes that bucket's share
        // of the order, so slices are bigger when the market is typically busier.
        long totalVolume = 0;
        for (MarketData point : marketData) {
            totalVolume += point.getVolume();
        }
        if (totalVolume <= 0) {
            throw new IllegalArgumentException("Total historical volume must be positive");
        }

        List<Order> slices = new ArrayList<>(marketData.size());
        long allocated = 0;
        for (int i = 0; i < marketData.size(); i++) {
            MarketData point = marketData.get(i);
            long sliceAmount;
            if (i == marketData.size() - 1) {
                // Math.round on every earlier slice can drift the running total away
                // from order.getAmount(); force the last slice to close the gap exactly.
                sliceAmount = order.getAmount() - allocated;
            } else {
                double weight = (double) point.getVolume() / totalVolume;
                sliceAmount = Math.round(order.getAmount() * weight);
                allocated += sliceAmount;
            }
            slices.add(new Order(order.getSide(), order.getTicker(), sliceAmount, point.getPrice(), point.getTime()));
        }
        return slices;
    }
}
