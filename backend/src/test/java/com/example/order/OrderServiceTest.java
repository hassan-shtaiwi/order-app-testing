package com.example.order;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("اختبارات الوحدات لخدمة الطلبات OrderService")
class OrderServiceTest {

    // استبدل STUDENT_ID برقمك الجامعي الفعلي قبل التسليم
    private static final String STUDENT_ID = "202310635";

    // محاكاة بوابة الدفع حتى لا يتم تنفيذ أي عملية دفع حقيقية
    @Mock
    PaymentGateway gateway;

    @InjectMocks
    OrderService service;

    @Test
    @DisplayName("إرجاع الحالة PAID والمجموع الصحيح عند نجاح الدفع")
    void checkoutShouldReturnPaidAndCorrectTotalWhenPaymentSucceeds() {
        when(gateway.charge("202310635", 60.0)).thenReturn(true);

        Order order = service.checkout("202310635", 2, 30.0);

        assertNotNull(order.getId());
        assertEquals("PAID", order.getStatus());
        assertEquals(60.0, order.getTotal(), 0.0001);
        assertEquals("202310635", order.getCustomerId());
        assertTrue(service.findById(order.getId()).isPresent());
        // التأكد من استدعاء بوابة الدفع بالمبلغ المتوقع تماماً
        verify(gateway).charge("202310635", 60.0);
    }

    @Test
    @DisplayName("إرجاع الحالة FAILED عند رفض الدفع")
    void checkoutShouldReturnFailedWhenPaymentDeclined() {
        when(gateway.charge("202310635", 60.0)).thenReturn(false);

        Order order = service.checkout("202310635", 2, 30.0);

        assertEquals("FAILED", order.getStatus());
        assertEquals(60.0, order.getTotal(), 0.0001);
        verify(gateway).charge("202310635", 60.0);
    }

    @Test
    @DisplayName("رفض الطلب عندما يكون رقم العميل null وعدم استدعاء بوابة الدفع")
    void checkoutShouldRejectNullCustomerId() {
        assertThrows(IllegalArgumentException.class,
                () -> service.checkout(null, 2, 30.0));

        verifyNoInteractions(gateway);
    }

    @Test
    @DisplayName("رفض الطلب عندما يكون رقم العميل نصاً فارغاً وعدم استدعاء بوابة الدفع")
    void checkoutShouldRejectEmptyCustomerId() {
        assertThrows(IllegalArgumentException.class,
                () -> service.checkout("", 2, 30.0));

        verifyNoInteractions(gateway);
    }

    @Test
    @DisplayName("رفض الطلب عندما يحتوي رقم العميل على مسافات فقط وعدم استدعاء بوابة الدفع")
    void checkoutShouldRejectBlankCustomerId() {
        assertThrows(IllegalArgumentException.class,
                () -> service.checkout("   ", 2, 30.0));

        verifyNoInteractions(gateway);
    }

    @Test
    @DisplayName("رفض الطلب عندما تكون الكمية صفراً وعدم استدعاء بوابة الدفع")
    void checkoutShouldRejectZeroQuantity() {
        assertThrows(IllegalArgumentException.class,
                () -> service.checkout("202310635", 0, 30.0));

        verifyNoInteractions(gateway);
    }

    @Test
    @DisplayName("رفض الطلب عندما تكون الكمية سالبة وعدم استدعاء بوابة الدفع")
    void checkoutShouldRejectNegativeQuantity() {
        assertThrows(IllegalArgumentException.class,
                () -> service.checkout("202310635", -3, 30.0));

        verifyNoInteractions(gateway);
    }

    @Test
    @DisplayName("رفض الطلب عندما يكون سعر الوحدة صفراً وعدم استدعاء بوابة الدفع")
    void checkoutShouldRejectZeroUnitPrice() {
        assertThrows(IllegalArgumentException.class,
                () -> service.checkout("202310635", 2, 0.0));

        verifyNoInteractions(gateway);
    }

    @Test
    @DisplayName("رفض الطلب عندما يكون سعر الوحدة سالباً وعدم استدعاء بوابة الدفع")
    void checkoutShouldRejectNegativeUnitPrice() {
        assertThrows(IllegalArgumentException.class,
                () -> service.checkout("202310635", 2, -15.0));

        verifyNoInteractions(gateway);
    }

    @Test
    @DisplayName("حد الخصم: عدم تطبيق خصم عندما يكون المجموع الفرعي 100 بالضبط")
    void checkoutShouldNotApplyDiscountWhenSubtotalIsExactly100() {
        // 2 * 50 = 100، وبحسب القاعدة الخصم يبدأ فقط فوق 100
        when(gateway.charge("202310635", 100.0)).thenReturn(true);

        Order order = service.checkout("202310635", 2, 50.0);

        assertEquals("PAID", order.getStatus());
        assertEquals(100.0, order.getTotal(), 0.0001);
        verify(gateway).charge("202310635", 100.0);
    }

    @Test
    @DisplayName("حد الخصم: تطبيق خصم 10% عندما يتجاوز المجموع الفرعي 100 بقليل")
    void checkoutShouldApplyTenPercentDiscountWhenSubtotalIsJustAbove100() {
        // 1 * 101 = 101، وبعد خصم 10% يصبح المجموع 90.9
        when(gateway.charge("202310635", 90.9)).thenReturn(true);

        Order order = service.checkout("202310635", 1, 101.0);

        assertEquals("PAID", order.getStatus());
        assertEquals(90.9, order.getTotal(), 0.0001);
        verify(gateway).charge("202310635", 90.9);
    }
}
