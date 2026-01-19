package com.example.order.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.ArrayList;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("OrderItem Entity Tests")
class OrderItemTest {

    @Nested
    @DisplayName("Subtotal Calculation")
    class SubtotalCalculationTests {

        @Test
        @DisplayName("Should calculate subtotal correctly")
        void shouldCalculateSubtotal() {
            OrderItem item = OrderItem.builder()
                    .quantity(3)
                    .unitPrice(BigDecimal.valueOf(10.00))
                    .build();

            assertThat(item.getSubtotal()).isEqualByComparingTo("30.00");
        }

        @ParameterizedTest
        @CsvSource({
                "1, 10.00, 10.00",
                "2, 25.50, 51.00",
                "10, 9.99, 99.90",
                "100, 1.00, 100.00",
                "1, 0.01, 0.01"
        })
        @DisplayName("Should calculate subtotal for various quantities and prices")
        void shouldCalculateSubtotalVariousCases(int quantity, String price, String expectedSubtotal) {
            OrderItem item = OrderItem.builder()
                    .quantity(quantity)
                    .unitPrice(new BigDecimal(price))
                    .build();

            assertThat(item.getSubtotal()).isEqualByComparingTo(expectedSubtotal);
        }

        @Test
        @DisplayName("Should handle zero unit price")
        void shouldHandleZeroUnitPrice() {
            OrderItem item = OrderItem.builder()
                    .quantity(5)
                    .unitPrice(BigDecimal.ZERO)
                    .build();

            assertThat(item.getSubtotal()).isEqualByComparingTo("0.00");
        }
    }
}

@DisplayName("Order Entity Tests")
class OrderTest {

    @Nested
    @DisplayName("Total Amount Calculation")
    class TotalAmountCalculationTests {

        @Test
        @DisplayName("Should return zero for empty items")
        void shouldReturnZeroForEmptyItems() {
            Order order = Order.builder()
                    .items(new ArrayList<>())
                    .build();

            assertThat(order.getTotalAmount()).isEqualByComparingTo("0.00");
        }

        @Test
        @DisplayName("Should return zero for null items")
        void shouldReturnZeroForNullItems() {
            Order order = Order.builder()
                    .items(null)
                    .build();

            assertThat(order.getTotalAmount()).isEqualByComparingTo("0.00");
        }

        @Test
        @DisplayName("Should calculate total from single item")
        void shouldCalculateTotalFromSingleItem() {
            Order order = Order.builder()
                    .items(new ArrayList<>())
                    .build();

            OrderItem item = OrderItem.builder()
                    .order(order)
                    .quantity(2)
                    .unitPrice(BigDecimal.valueOf(50.00))
                    .build();
            order.getItems().add(item);

            assertThat(order.getTotalAmount()).isEqualByComparingTo("100.00");
        }

        @Test
        @DisplayName("Should sum totals from multiple items")
        void shouldSumTotalsFromMultipleItems() {
            Order order = Order.builder()
                    .items(new ArrayList<>())
                    .build();

            order.getItems().add(OrderItem.builder()
                    .order(order)
                    .quantity(2)
                    .unitPrice(BigDecimal.valueOf(100.00))
                    .build());

            order.getItems().add(OrderItem.builder()
                    .order(order)
                    .quantity(3)
                    .unitPrice(BigDecimal.valueOf(50.00))
                    .build());

            order.getItems().add(OrderItem.builder()
                    .order(order)
                    .quantity(1)
                    .unitPrice(BigDecimal.valueOf(25.50))
                    .build());

            // Total = (2*100) + (3*50) + (1*25.50) = 200 + 150 + 25.50 = 375.50
            assertThat(order.getTotalAmount()).isEqualByComparingTo("375.50");
        }

        @Test
        @DisplayName("Should handle precision correctly")
        void shouldHandlePrecisionCorrectly() {
            Order order = Order.builder()
                    .items(new ArrayList<>())
                    .build();

            order.getItems().add(OrderItem.builder()
                    .order(order)
                    .quantity(3)
                    .unitPrice(BigDecimal.valueOf(9.99))
                    .build());

            assertThat(order.getTotalAmount()).isEqualByComparingTo("29.97");
        }
    }
}
