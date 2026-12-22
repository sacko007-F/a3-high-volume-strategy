package lob.execution.executor;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import lob.execution.entities.Order;
import lob.execution.market.MarketData;

/**
 * Time-Weighted Average Price: splits the order into equal-sized slices,
 * one at each available market data timestamp, regardless of volume.
 */
import org.springframework.stereotype.Component;

@Component
public class TwapStrategy implements ExecutionStrategy {

    /**
     * {@inheritDoc}
     *
     * <p>Splits {@code order.getAmount()} into equal-sized slices, one per
     * entry in {@code marketData}; any remainder from integer division is
     * added to the last slice.
     *
     * @throws IllegalArgumentException if {@code marketData} is empty
     */
    @Override
    public List<Order> execute(Order order, List<MarketData> marketData) {
        if (marketData.isEmpty()) {
            throw new IllegalArgumentException("No market data to schedule slices against");
        }

        // One slice per available timestamp: the time axis alone decides how many
        // slices there are and how big each one is. Volume plays no part here.
        int numSlices = marketData.size();
        long baseSliceAmount = order.getAmount() / numSlices;
        long remainder = order.getAmount() % numSlices;

        List<Order> slices = new ArrayList<>(numSlices);
        for (int i = 0; i < numSlices; i++) {
            MarketData point = marketData.get(i);
            // Integer division usually leaves a remainder (e.g. 100 / 3 = 33 r1);
            // dump it into the last slice so the total always equals the parent amount.
            long sliceAmount = baseSliceAmount + (i == numSlices - 1 ? remainder : 0);
            slices.add(new Order(order.getSide(), order.getTicker(), sliceAmount, point.getPrice(), point.getTime()));
        }
        return slices;
    }
}
