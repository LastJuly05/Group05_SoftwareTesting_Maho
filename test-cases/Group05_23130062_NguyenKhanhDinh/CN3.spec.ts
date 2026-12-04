import { randomUUID } from 'node:crypto';
import { test, expect, Page } from '@playwright/test';
import { loginAsAdmin } from './admin-auth';

async function closeIncomingMessage(page: Page) {
  const popup = page.getByText('Incoming Message', { exact: true });
  if (await popup.isVisible()) {
    const closeButton = page.locator('dialog, [role="dialog"], .message-popup')
      .getByRole('button', { name: /close|×|✕/i }).first();
    if (await closeButton.isVisible()) await closeButton.click();
    else await page.keyboard.press('Escape');
  }
}

async function goToGiftCards(page: Page) {
  const sales = page.getByRole('link', { name: 'Sales', exact: true });
  await sales.hover();
  const parent = page.getByRole('link', { name: /^Gift Cards$/ }).first();
  await parent.waitFor({ state: 'visible' });
  await parent.hover();
  const manage = page.getByRole('link', { name: /Manage Gift Cards/i }).first();
  if (await manage.isVisible()) {
    await manage.click();
  } else {
    await parent.click();
  }
  await expect(page.getByRole('heading', { name: 'Gift Cards', exact: true })).toBeVisible();
}

async function openAddGiftCard(page: Page) {
  await page.getByRole('button', { name: 'Add' }).click();
  await expect(page.getByRole('heading', { name: 'New Gift Card' })).toBeVisible();
}

async function selectFirstWebsite(page: Page) {
  const select = websiteSelect(page);
  await expect(select).toBeVisible();
  const value = await select.locator('option:not([value=""])').first().getAttribute('value');
  if (!value) throw new Error('No selectable website is available for the gift card.');
  await select.selectOption(value);
}

async function expectSaved(page: Page) {
  const ok = page.locator('.success-msg, .messages .success').or(page.getByText(/(has been|was) (saved|created)/i));
  try {
    await expect(ok.first()).toBeVisible({ timeout: 15000 });
  } catch (e) {
    const msgs = await page.locator('.messages, [role="alert"], .error-msg, .notice-msg, [class*="msg"]').allInnerTexts();
    const invalid = await page.locator('.validation-advice, .required-entry, :invalid').allInnerTexts();
    console.log('URL sau khi Save:', page.url());
    console.log('Thông báo trên trang:', msgs);
    console.log('Field không hợp lệ:', invalid);
    throw e;
  }
}

async function applyFilter(page: Page) {
  await page.getByRole('button', { name: 'Search', exact: true }).click();
}

type GiftCardOptions = {
  balance?: string;
  recipientName?: string;
  senderName?: string;
  senderEmail?: string;
  message?: string;
  comment?: string;
  expires?: string;
  continueEditing?: boolean;
};

async function createGiftCard(page: Page, email: string, options: GiftCardOptions = {}) {
  await openAddGiftCard(page);
  await selectFirstWebsite(page);
  await balanceInput(page).fill(options.balance ?? '25');
  await recipientEmailInput(page).fill(email);
  if (options.recipientName) await recipientNameInput(page).fill(options.recipientName);
  if (options.senderName) await field(page, 'sender_name', 'Sender Name').fill(options.senderName);
  if (options.senderEmail) await field(page, 'sender_email', 'Sender Email').fill(options.senderEmail);
  if (options.message) await field(page, 'message', 'Message').fill(options.message);
  if (options.comment) await field(page, 'admin_comment', 'Admin Comment').fill(options.comment);
  if (options.expires) await field(page, 'expires_at', 'Expires At').fill(options.expires);
  const buttonName = options.continueEditing ? 'Save and Continue' : 'Save';
  await page.getByRole('button', { name: buttonName, exact: true }).click();
  await expectSaved(page);
}

async function findByEmail(page: Page, email: string) {
  await gridFilter(page, 8).fill(email);
  await applyFilter(page);
  await expect(gridRows(page).first()).toContainText(email);
}

async function openEditFirstRow(page: Page) {
  await gridRows(page).first().getByRole('link', { name: 'Edit' }).click();
  await expect(page).toHaveURL(/edit/);
  await expect(page.getByRole('button', { name: /Back/ })).toBeVisible();
}

const uniqueEmail = (prefix = 'qa') => `${prefix}.${Date.now()}-${randomUUID()}@example.com`;

const field = (p: Page, key: string, label: string) =>
  p.locator(`input[name*="${key}"], textarea[name*="${key}"]`).or(p.getByLabel(label, { exact: false })).first();
const websiteSelect = (p: Page) => p.locator('select[name*="website"]').first();
const balanceInput = (p: Page) =>
  p.locator('input[name*="balance"]').or(p.getByLabel(/Initial Balance|Balance|Amount/i)).first();
const recipientNameInput = (p: Page) => field(p, 'recipient_name', 'Recipient Name');
const recipientEmailInput = (p: Page) => field(p, 'recipient_email', 'Recipient Email');

const gridTable = (p: Page) => p.locator('table[id$="_table"], table.data').first();
const gridRows = (p: Page) => gridTable(p).locator('tbody tr');
const gridFilter = (p: Page, column: number) => gridTable(p).locator(`thead tr:nth-child(2) > *:nth-child(${column}) input`).first();
const gridPager = (p: Page) => p.locator('td.pager').first();
const columnTexts = async (p: Page, index: number) =>
  (await gridRows(p).locator(`td:nth-child(${index})`).allInnerTexts()).map(s => s.trim());

test.describe('Maho Admin - Sales > Gift Cards > Manage Gift Cards', () => {
  test.beforeEach(async ({ page }) => {
    await loginAsAdmin(page);
    await closeIncomingMessage(page);
    await goToGiftCards(page);
  });

  test.describe('Grid - Gift Cards', () => {
    test('TC01 - Hiển thị đúng tiêu đề và nút Add', async ({ page }) => {
      await expect(page.getByRole('heading', { name: 'Gift Cards', exact: true })).toBeVisible();
      await expect(page.getByRole('button', { name: 'Add' })).toBeVisible();
    });

    test('TC02 - Grid hiển thị đủ các cột', async ({ page }) => {
      const head = gridTable(page).locator('thead');
      for (const col of ['ID', 'Code', 'Status', 'Websites', 'Balance', 'Initial Balance', 'Recipient Email', 'Order #', 'Expires', 'Created', 'Action']) {
        await expect(head.getByText(new RegExp(`^\\s*${col}\\s*$`, 'i')).first()).toBeVisible();
      }
    });

    test('TC03 - Thanh phân trang hiển thị tổng số items', async ({ page }) => {
      await expect(gridPager(page).getByText(/\d+ items?/)).toBeVisible();
    });

    test('TC04 - Mặc định 20 dòng mỗi trang', async ({ page }) => {
      await expect(page.locator('select[name="limit"]')).toHaveValue('20');
      await expect.poll(() => gridRows(page).count()).toBeLessThanOrEqual(20);
    });

    test('TC05 - Đổi số dòng mỗi trang sang 50', async ({ page }) => {
      await page.locator('select[name="limit"]').selectOption('50');
      await expect(page.locator('select[name="limit"]')).toHaveValue('50');
      await expect.poll(() => gridRows(page).count()).toBeLessThanOrEqual(50);
    });

    test('TC06 - Lọc theo Recipient Email không có kết quả', async ({ page }) => {
      await gridFilter(page, 8).fill('zzz_khong_ton_tai_123@example.com');
      await applyFilter(page);
      await expect(gridTable(page).locator('td.empty-text')).toHaveText(/No records found/i);
      await expect(gridPager(page).getByText(/\b0 items/)).toBeVisible();
    });

    test('TC07 - Reset Filter xoá bộ lọc', async ({ page }) => {
      await gridFilter(page, 8).fill('abc_filter');
      await applyFilter(page);
      await page.getByRole('button', { name: 'Reset Filter' }).click();
      await expect(gridFilter(page, 8)).toHaveValue('');
    });

    test('TC08 - Mass action có Select All, Visible, None và bộ đếm selected', async ({ page }) => {
      for (const label of ['All', 'Visible', 'None']) {
        await expect(page.getByText(label, { exact: true }).first()).toBeVisible();
      }
      await page.getByText('None', { exact: true }).first().click();
      await expect(page.getByText(/\b0 selected/)).toBeVisible();
    });

    test('TC09 - Có dropdown Actions và nút Submit', async ({ page }) => {
      await expect(page.getByText('Actions', { exact: true }).first()).toBeVisible();
      await expect(page.getByRole('button', { name: 'Submit' })).toBeVisible();
    });

    test('TC10 - Bộ lọc Status có các lựa chọn', async ({ page }) => {
      const status = gridTable(page).locator('thead tr:nth-child(2) > *:nth-child(4) select').first();
      await expect(status).toBeVisible();
      expect(await status.locator('option').count()).toBeGreaterThan(1);
    });

    test('TC11 - Bộ lọc ngày Expires và Created có đủ 4 ô', async ({ page }) => {
      await expect(gridTable(page).locator('thead input[type="date"]')).toHaveCount(4);
    });

    test('TC12 - Sắp xếp cột ID đảo chiều', async ({ page }) => {
      await createGiftCard(page, uniqueEmail('qa.sort1'));
      await createGiftCard(page, uniqueEmail('qa.sort2'));
      await expect.poll(() => gridRows(page).count()).toBeGreaterThan(1);
      const header = gridTable(page).locator('thead').getByText(/^\s*ID\s*$/i).first();
      await header.click();
      await page.waitForLoadState('networkidle');
      const first = (await columnTexts(page, 2)).map(Number);
      await header.click();
      await page.waitForLoadState('networkidle');
      await expect.poll(async () => {
        const ids = (await columnTexts(page, 2)).map(Number);
        return ids[0] !== first[0];
      }).toBe(true);
    });
  });

  test.describe('Add New Gift Card - UI', () => {
    test.beforeEach(async ({ page }) => {
      await openAddGiftCard(page);
    });

    test('TC13 - Click Add mở form New Gift Card với đủ nút', async ({ page }) => {
      await expect(page.getByRole('button', { name: /Back/ })).toBeVisible();
      for (const name of ['Reset', 'Save', 'Save and Continue']) {
        await expect(page.getByRole('button', { name, exact: true })).toBeVisible();
      }
    });

    test('TC14 - Sidebar có Gift Card Information và tab General', async ({ page }) => {
      await expect(page.getByRole('heading', { name: 'Gift Card Information', exact: true, level: 3 })).toBeVisible();
      await expect(page.getByRole('link', { name: 'General', exact: true })).toBeVisible();
    });

    test('TC15 - Form hiển thị đủ các field người nhận, người gửi, nội dung', async ({ page }) => {
      for (const label of ['Expires At', 'Recipient Name', 'Recipient Email', 'Sender Name', 'Sender Email', 'Message', 'Admin Comment']) {
        await expect(page.getByLabel(label, { exact: true })).toBeVisible();
      }
    });

    test('TC16 - Expires At có gợi ý để trống nếu không hết hạn', async ({ page }) => {
      await expect(page.getByText('Leave empty for no expiration')).toBeVisible();
    });

    test('TC17 - Admin Comment có ghi chú dùng cho admin', async ({ page }) => {
      await expect(page.getByText(/For admin records/)).toBeVisible();
    });

    test('TC18 - Initial Balance hiển thị đơn vị tiền tệ USD', async ({ page }) => {
      await expect(page.getByText('[USD]').first()).toBeAttached();
    });

    test('TC19 - Nút Back quay lại grid Gift Cards', async ({ page }) => {
      await page.getByRole('button', { name: /Back/ }).click();
      await expect(page.getByRole('heading', { name: 'Gift Cards', exact: true })).toBeVisible();
    });

    test('TC20 - Nút Reset xoá dữ liệu đã nhập', async ({ page }) => {
      await recipientNameInput(page).fill('Du lieu tam');
      await page.getByRole('button', { name: 'Reset' }).click();
      await expect(recipientNameInput(page)).toHaveValue('');
    });
  });

  test.describe('Add New Gift Card - Validation & Create', () => {
    test('TC21 - Save khi để trống Initial Balance -> báo required', async ({ page }) => {
      await openAddGiftCard(page);
      await page.getByRole('button', { name: 'Save', exact: true }).click();
      await expect(page.getByRole('heading', { name: 'New Gift Card' })).toBeVisible();
      await expect(page.getByRole('row', { name: /Amount/ }).getByText(/required/i)).toBeVisible();
    });

    test('TC22 - Recipient Email sai định dạng -> báo lỗi', async ({ page }) => {
      await openAddGiftCard(page);
      await selectFirstWebsite(page);
      await balanceInput(page).fill('10');
      await recipientEmailInput(page).fill('khong-phai-email');
      await page.getByRole('button', { name: 'Save', exact: true }).click();
      await expect(page.getByRole('heading', { name: 'New Gift Card' })).toBeVisible();
      await expect(page.getByRole('row', { name: /Recipient Email/ }).getByText(/valid email/i)).toBeVisible();
    });

    test('TC23 - Initial Balance không phải số -> báo lỗi', async ({ page }) => {
      await openAddGiftCard(page);
      await selectFirstWebsite(page);
      await balanceInput(page).fill('abc');
      await page.getByRole('button', { name: 'Save', exact: true }).click();
      await expect(page.getByRole('heading', { name: 'New Gift Card' })).toBeVisible();
      await expect(
        page.getByRole('row', { name: /Amount/ }).getByText('Please enter a valid number in this field.', { exact: true }),
      ).toBeVisible();
    });

    test('TC24 - Tạo gift card thành công và hiển thị trong grid', async ({ page }) => {
      const email = uniqueEmail();
      await createGiftCard(page, email, { balance: '50' });
      await findByEmail(page, email);
      await expect(gridRows(page).first()).toContainText('50');
    });

    test('TC25 - Save and Continue ở lại trang edit', async ({ page }) => {
      await createGiftCard(page, uniqueEmail('qa.continue'), { continueEditing: true });
      await expect(page).toHaveURL(/edit/);
      await expect(page.getByRole('button', { name: /Back/ })).toBeVisible();
    });

    test('TC26 - Tạo gift card với đủ thông tin và ngày hết hạn', async ({ page }) => {
      const email = uniqueEmail('qa.full');
      await createGiftCard(page, email, {
        balance: '100',
        recipientName: 'QA Recipient',
        senderName: 'QA Sender',
        senderEmail: uniqueEmail('qa.sender'),
        message: 'Chuc mung',
        comment: 'Tao tu dong',
        expires: '2030-12-31',
      });
      await findByEmail(page, email);
      await expect(gridRows(page).first()).toContainText('2030');
    });
  });

  test.describe('Edit Gift Card', () => {
    test('TC27 - Click Edit mở trang chỉnh sửa gift card', async ({ page }) => {
      const email = uniqueEmail('qa.open');
      await createGiftCard(page, email);
      await findByEmail(page, email);
      await openEditFirstRow(page);
    });

    test('TC28 - Form Edit hiển thị đúng dữ liệu đã tạo', async ({ page }) => {
      const email = uniqueEmail('qa.prefill');
      await createGiftCard(page, email, { recipientName: 'QA Prefill' });
      await findByEmail(page, email);
      await openEditFirstRow(page);
      await expect(recipientEmailInput(page)).toHaveValue(email);
      await expect(recipientNameInput(page)).toHaveValue('QA Prefill');
    });

    test('TC29 - Form Edit có đủ nút Back, Reset, Save', async ({ page }) => {
      const email = uniqueEmail('qa.buttons');
      await createGiftCard(page, email);
      await findByEmail(page, email);
      await openEditFirstRow(page);
      for (const name of ['Back', 'Reset', 'Save']) {
        await expect(page.getByRole('button', { name: new RegExp(name) }).first()).toBeVisible();
      }
    });

    test('TC30 - Sửa Recipient Name và lưu thành công', async ({ page }) => {
      const email = uniqueEmail('qa.edit');
      await createGiftCard(page, email, { recipientName: 'Ten cu' });
      await findByEmail(page, email);
      await openEditFirstRow(page);
      await recipientNameInput(page).fill('Ten moi');
      await page.getByRole('button', { name: 'Save', exact: true }).click();
      await expectSaved(page);
      await findByEmail(page, email);
      await openEditFirstRow(page);
      await expect(recipientNameInput(page)).toHaveValue('Ten moi');
    });
  });
});