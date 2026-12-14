package com.demo.cdmall1.domain.order.service;

import com.demo.cdmall1.domain.order.entity.Cart;
import com.demo.cdmall1.domain.product.entity.ProductFail;
import com.demo.cdmall1.domain.product.entity.ProductRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CartServiceTest {
    private final ProductRepository products = mock(ProductRepository.class);
    private final CartService carts = new CartService(products);

    @BeforeEach
    void openSession() {
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));
        when(products.readStock(1001)).thenReturn(2);
    }

    @AfterEach
    void closeSession() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void increasingUpToStockIsAllowedAndARejectedIncreaseDoesNotMutateTheCart() {
        carts.add(item(1));
        assertEquals(2, carts.increase(Integer.valueOf("1001")).getFirst().getCount());
        assertThrows(ProductFail.OutOfStockException.class, () -> carts.increase(1001));
        assertEquals(2, carts.read().getFirst().getCount());
        assertEquals(2000, carts.read().getFirst().getCartPrice());
    }

    @Test
    void addingTheSameProductReusesOneRowAndChecksStock() {
        when(products.readStock(1001)).thenReturn(3);
        carts.add(item(1));
        carts.add(item(2));
        assertEquals(1, carts.read().size());
        assertEquals(3, carts.read().getFirst().getCount());
        assertEquals(3000, carts.read().getFirst().getCartPrice());
        assertThrows(ProductFail.OutOfStockException.class, () -> carts.add(item(1)));
        assertEquals(2, carts.decrease(Integer.valueOf("1001")).getFirst().getCount());
    }

    @Test
    void rejectsAFirstAddBeyondStockOrForAnUnknownProduct() {
        assertThrows(ProductFail.OutOfStockException.class, () -> carts.add(item(3)));
        assertThrows(ProductFail.OutOfStockException.class,
            () -> carts.add(Cart.builder().pno(1002).count(1).build()));
        assertTrue(carts.read().isEmpty());
    }

    private Cart item(int quantity) {
        return Cart.builder().pno(Integer.valueOf("1001")).count(quantity)
            .price(1000).cartPrice(quantity * 1000).build();
    }
}
