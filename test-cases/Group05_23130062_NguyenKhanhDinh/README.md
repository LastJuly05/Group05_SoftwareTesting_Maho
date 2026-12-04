# Test Cases - Nguyễn Khánh Dinh (23130062)

**Thành viên:** Nguyễn Khánh Dinh  
**MSSV:** 23130062  
**Vai trò:** Thành viên  
**Website kiểm thử:** https://demo.mahocommerce.com/admin2941834/

## Chức năng được giao (MahoCommerce)

| STT | Chức năng | Phạm vi Test Case | File Test Case |
|-----|-----------|-------------------|----------------|
| 1 | Quản lý trang nội dung (`CMS → Pages`) | `TC01` – `TC28` (28 TC) | `Group05_23130062_NguyenKhanhDinh.xlsx` |
| 2 | Quản lý từ khóa tìm kiếm (`Catalog → Search Terms`) | `TC01` – `TC30` (30 TC) | `Group05_23130062_NguyenKhanhDinh.xlsx` |
| 3 | Quản lý thẻ quà tặng (`Sales → Gift Cards → Manage Gift Cards`) | `TC01` – `TC30` (30 TC) | `Group05_23130062_NguyenKhanhDinh.xlsx` |

## Automation Scripts

- **Công cụ gốc:** Playwright (TypeScript) cho ASM8; Katalon Groovy cho ASM7
- **Thư mục script gốc:** `../../test-script/Group5_23130062_NguyenKhanhDinh_Script/`
  - `CN1.spec.ts` — CMS Pages (28 TC)
  - `CN2.spec.ts` — Catalog Search Terms (30 TC)
  - `CN3.spec.ts` — Gift Cards (30 TC)
  - `23130062_NguyenKhanhDinh_ASM7.groovy` — Script ASM7 cũ (`thienlong.vn`)
- **Bản tích hợp chạy chung (Katalon Groovy):** `../../CauHinhTongHopChoScript/`
  - Test Cases: `TC_ASM8_CMS_Pages`, `TC_ASM8_SearchTerms` (58 TC)
  - Test Suite riêng: `Test Suites/TS_23130062_NguyenKhanhDinh`
  - Test Suite toàn nhóm: `Test Suites/TS_Group05_All`
