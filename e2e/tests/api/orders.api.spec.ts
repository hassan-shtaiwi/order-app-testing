import { test, expect } from '@playwright/test';

// استبدل STUDENT_ID برقمك الجامعي الفعلي قبل التسليم
const STUDENT_ID = '202310635';

test.describe('اختبارات واجهة برمجة التطبيقات (Orders API)', () => {
  test('إرسال طلب صحيح إلى POST /api/orders يرجع 201 مع id و status و total', async ({ request }) => {
    const response = await request.post('/api/orders', {
      data: {
        customerId: STUDENT_ID,
        quantity: 2,
        unitPrice: 30,
      },
    });

    expect(response.status()).toBe(201);
    const body = await response.json();
    expect(body.id).toBeTruthy();
    expect(body.customerId).toBe(STUDENT_ID);
    expect(body.status).toBe('PAID');
    expect(body.total).toBe(60);
  });

  test('التحقق من حد الخصم 10%: لا خصم عند 100 وخصم عند 101', async ({ request }) => {
    // عند 100 بالضبط لا يُطبَّق الخصم
    const boundaryResponse = await request.post('/api/orders', {
      data: {
        customerId: STUDENT_ID,
        quantity: 2,
        unitPrice: 50,
      },
    });
    expect(boundaryResponse.status()).toBe(201);
    const boundaryOrder = await boundaryResponse.json();
    expect(boundaryOrder.status).toBe('PAID');
    expect(boundaryOrder.total).toBe(100);

    // عند 101 يُطبَّق خصم 10% ليصبح المجموع 90.9
    const discountedResponse = await request.post('/api/orders', {
      data: {
        customerId: STUDENT_ID,
        quantity: 1,
        unitPrice: 101,
      },
    });
    expect(discountedResponse.status()).toBe(201);
    const discountedOrder = await discountedResponse.json();
    expect(discountedOrder.status).toBe('PAID');
    expect(discountedOrder.total).toBeCloseTo(90.9, 2);
  });

  test('إرسال طلب بـ customerId فارغ يرجع 400 مع رسالة خطأ', async ({ request }) => {
    const response = await request.post('/api/orders', {
      data: {
        customerId: '',
        quantity: 2,
        unitPrice: 30,
      },
    });

    expect(response.status()).toBe(400);
    const message = await response.text();
    expect(message).toContain('Customer id is required');
  });

  test('إرسال طلب بكمية صفر يرجع 400 مع رسالة خطأ', async ({ request }) => {
    const response = await request.post('/api/orders', {
      data: {
        customerId: STUDENT_ID,
        quantity: 0,
        unitPrice: 30,
      },
    });

    expect(response.status()).toBe(400);
    const message = await response.text();
    expect(message).toContain('Quantity must be positive');
  });

  test('قراءة معرّف طلب غير موجود عبر GET /api/orders/{id} يرجع 404', async ({ request }) => {
    const response = await request.get('/api/orders/non-existent-id-99999');

    expect(response.status()).toBe(404);
  });

  test('قراءة الطلب بعد إنشائه عبر GET /api/orders/{id}', async ({ request }) => {
    // 3 * 40 = 120، وبعد خصم 10% يصبح المجموع 108
    const createResponse = await request.post('/api/orders', {
      data: {
        customerId: STUDENT_ID,
        quantity: 3,
        unitPrice: 40,
      },
    });
    expect(createResponse.status()).toBe(201);
    const created = await createResponse.json();
    expect(created.total).toBeCloseTo(108, 2);

    const getResponse = await request.get(`/api/orders/${created.id}`);
    expect(getResponse.status()).toBe(200);
    const fetched = await getResponse.json();
    expect(fetched.id).toBe(created.id);
    expect(fetched.customerId).toBe(STUDENT_ID);
    expect(fetched.quantity).toBe(3);
    expect(fetched.unitPrice).toBe(40);
    expect(fetched.total).toBeCloseTo(108, 2);
    expect(fetched.status).toBe('PAID');
  });
});
