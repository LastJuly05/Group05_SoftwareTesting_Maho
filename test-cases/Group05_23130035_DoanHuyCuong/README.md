# Test Cases - Đoàn Huy Cương (23130035)

**Thành viên:** Đoàn Huy Cương  
**MSSV:** 23130035  
**Vai trò:** Thành viên  
**Website kiểm thử:** https://demo.mahocommerce.com/admin2941834/

## Chức năng được giao (MahoCommerce)

| STT | Chức năng | Phạm vi Test Case | File Test Case |
|-----|-----------|-------------------|----------------|
| 1 | Quản lý Danh mục (`Catalog → Categories`) | `TC_CAT_01` – `TC_CAT_27` (27 TC) | `Group05_23130035_DoanHuyCuong.xlsx` |
| 2 | Quản lý Đơn hàng (`Sales → Orders`) | `TC_ORD_01` – `TC_ORD_27` (27 TC) | `Group05_23130035_DoanHuyCuong.xlsx` |
| 3 | Quản lý Sản phẩm (`Catalog → Products`) | `TC_PRD_01` – `TC_PRD_28` (28 TC) | `Group05_23130035_DoanHuyCuong.xlsx` |

## Automation Scripts

- **Công cụ gốc:** Playwright (TypeScript, Page Object Model) cho ASM8; Katalon Groovy cho ASM7
- **Thư mục script gốc:** `../../test-script/Group5_23130035_DoanHuyCuong_Script/`
  - `23130035_DoanHuyCuong_ASM8/` — Playwright TypeScript (`tests/categories.spec.ts`, `tests/orders.spec.ts`, `tests/products.spec.ts`, `pages/`, `test-data/`)
  - `23130035_DoanHuyCuong_ASM7.groovy` — Script ASM7 cũ (`thienlong.vn`)
- **Bản tích hợp chạy chung (Katalon Groovy):** `../../CauHinhTongHopChoScript/`
  - Test Cases: `TC_ASM8_Categories`, `TC_ASM8_Orders`, `TC_ASM8_Products` (82 TC)
  - Test Suite riêng: `Test Suites/TS_23130035_DoanHuyCuong`
  - Test Suite toàn nhóm: `Test Suites/TS_Group05_All`
