
package lob.execution.aspects;

import java.util.List;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import lob.execution.entities.Order;
import lob.execution.market.CurrencyConverter;
import lob.execution.market.MarketData;

@Aspect
@Component
public class CurrencyConversionAspect {

    private static final String TSX = "TSX";

    private final CurrencyConverter currencyConverter;

    public CurrencyConversionAspect(CurrencyConverter currencyConverter) {
        this.currencyConverter = currencyConverter;
    }

    @Around("execution(* lob.execution.executor.OrderExecutor.executeOrder(..))")
    public Object convertCurrency(ProceedingJoinPoint joinPoint)
            throws Throwable {

        Object[] args = joinPoint.getArgs();

        Order order = (Order) args[0];

        @SuppressWarnings("unchecked")
        List<MarketData> marketData = (List<MarketData>) args[1];

        if (!marketData.isEmpty()
                && TSX.equals(marketData.get(0).getVenue())) {

            double priceInCad = currencyConverter.convert(
                    order.getPrice(),
                    CurrencyConverter.Currency.USD,
                    CurrencyConverter.Currency.CAD
            );

            Order convertedOrder = new Order(
                    order.getSide(),
                    order.getTicker(),
                    order.getAmount(),
                    priceInCad,
                    order.getTime()
            );

            args[0] = convertedOrder;
        }

        return joinPoint.proceed(args);
    }
}
