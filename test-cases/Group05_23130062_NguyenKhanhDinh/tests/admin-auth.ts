import { expect, Page } from '@playwright/test';

const ADMIN_URL = process.env.MAHO_ADMIN_URL ?? 'https://demo.mahocommerce.com/admin2941834';

export async function loginAsAdmin(page: Page) {
  const user = process.env.MAHO_ADMIN_USERNAME ?? 'demo';
  const pass = process.env.MAHO_ADMIN_PASSWORD ?? 'demo1234demo1234';

  await page.goto(ADMIN_URL);

  const passwordInput = page.locator('input[name="login[password]"]');
  await page.locator('input[name="login[username]"]').fill(user);
  await passwordInput.fill(pass);

  await Promise.all([
    page.waitForURL(/\/dashboard(?:\/|$)/, { timeout: 20_000 }),
    passwordInput.press('Enter'),
  ]);
  await expect(page.getByRole('link', { name: 'CMS', exact: true })).toBeVisible();
}
