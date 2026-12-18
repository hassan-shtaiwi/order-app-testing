import { test, expect } from '@playwright/test';

// استبدل STUDENT_ID برقمك الجامعي الفعلي قبل التسليم
const STUDENT_ID = '202310635';

test.describe('اختبارات واجهة المستخدم (Order Form UI)', () => {
  // الاختبار الأول: إرسال طلب صحيح والتحقق من ظهور تأكيد PAID
  test('تعبئة النموذج بقيم صحيحة وإظهار رسالة التأكيد PAID', async ({ page }) => {
    await page.goto('/');

    // استخدام locators سهلة الوصول فقط (بدون XPath أو CSS طويل)
    await page.getByLabel('Customer ID').fill(STUDENT_ID);
    await page.getByLabel('Quantity').fill('2');
    await page.getByLabel('Unit price').fill('30');
    await page.getByRole('button', { name: 'Place order' }).click();

    // انتظار تحقق الشرط مباشرة دون تأخير زمني ثابت
    const confirmation = page.getByText(/Order PAID/i);
    await expect(confirmation).toBeVisible();
    await expect(confirmation).toContainText('PAID');
    await expect(confirmation).toContainText('60');
  });

  // الاختبار الثاني: إدخال كمية غير صالحة والتحقق من ظهور رسالة الخطأ
  test('إدخال كمية غير صالحة (صفر) وإظهار رسالة الخطأ', async ({ page }) => {
    await page.goto('/');

    await page.getByLabel('Customer ID').fill(STUDENT_ID);
    await page.getByLabel('Quantity').fill('0');
    await page.getByLabel('Unit price').fill('25');
    await page.getByRole('button', { name: 'Place order' }).click();

    const errorMessage = page.getByText(/Request rejected:/i);
    await expect(errorMessage).toBeVisible();
    await expect(errorMessage).toContainText('Quantity must be positive');
  });
});
