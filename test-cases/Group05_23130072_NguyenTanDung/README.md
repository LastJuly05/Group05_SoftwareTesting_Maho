# Test Cases - Nguyễn Tấn Dũng (23130072)

**Thành viên:** Nguyễn Tấn Dũng  
**MSSV:** 23130072  
**Vai trò:** Thành viên  
**Website kiểm thử:** https://demo.mahocommerce.com/admin2941834/

## Chức năng được giao (MahoCommerce)

| STT | Chức năng | Phạm vi Test Case | File Test Case |
|-----|-----------|-------------------|----------------|
| 1 | Quản lý nhóm khách hàng (`Customers → Customer Groups`) | `CGR-1` – `CGR-29` (29 TC) | `Group05_23130072_NguyenTanDung_Maho.xlsx` |
| 2 | Quản lý đánh giá sản phẩm (`Catalog → Reviews and Ratings → Customer Reviews`) | `RVW-1` – `RVW-29` (29 TC) | `Group05_23130072_NguyenTanDung_Maho.xlsx` |
| 3 | Quản lý mẫu bản tin (`Newsletter → Newsletter Templates`) | `NSL-1` – `NSL-29` (29 TC) | `Group05_23130072_NguyenTanDung_Maho.xlsx` |

## Automation Scripts & Reports

- **Công cụ gốc:** Playwright (JavaScript)
- **Thư mục script gốc:** `../../test-script/Group5_23130072_NguyenTanDung_Script/`
  - `23130072_NguyenTanDung_Maho.spec.js` — 87 test cases (`CGR-1..29`, `RVW-1..29`, `NSL-1..29`)
  - `23130072_NguyenTanDung_ASM7.spec.js` — Script ASM7 cũ (`thienlong.vn`)
  - `playwright.config.js`, `package.json`, `report-reporter.js`
  - `report.html`, `report-retest.html` — Báo cáo kết quả chạy Playwright
- **Bản tích hợp chạy chung (Katalon Groovy):** `../../CauHinhTongHopChoScript/`
  - Test Cases: `TC_ASM8_CustomerGroups`, `TC_ASM8_CustomerReviews`, `TC_ASM8_NewsletterTemplates` (87 TC)
  - Test Suite riêng: `Test Suites/TS_23130072_NguyenTanDung`
  - Test Suite toàn nhóm: `Test Suites/TS_Group05_All`
