# Test Cases - Nguyễn Tuấn Kha (23130141)

**Thành viên:** Nguyễn Tuấn Kha  
**MSSV:** 23130141  
**Vai trò:** Thành viên  
**Website kiểm thử:** https://demo.mahocommerce.com/admin2941834/

## Chức năng được giao (MahoCommerce)

| STT | Chức năng | Phạm vi Test Case | File Test Case |
|-----|-----------|-------------------|----------------|
| 1 | Quản lý khách hàng (`Customers → Manage Customers`) | `ADM-01`, `CUS-01` – `CUS-14` (15 TC) | `Group05_23130141_NguyenTuanKha.xlsx` |
| 2 | Quy tắc giá danh mục (`Promotions → Catalog Price Rules`) | `CPR` `RULE-01` – `RULE-13` (13 TC) | `Group05_23130141_NguyenTuanKha.xlsx` |
| 3 | Quy tắc giá giỏ hàng (`Promotions → Shopping Cart Price Rules`) | `SCR` `RULE-01` – `RULE-15` (15 TC) | `Group05_23130141_NguyenTuanKha.xlsx` |

## Automation Scripts & Reports

- **Công cụ gốc:** Python (`pytest` + `pytest-playwright` + `pytest-html`)
- **Thư mục script gốc:** `../../test-script/Group5_23130141_NguyenTuanKha_Script/`
  - `23130141_NguyenTuanKha_test.py` — 43 test cases (`ADM-01`, `CUS-01..14`, `CPR`, `SCR`)
  - `conftest.py` — Cấu hình fixture & chụp screenshot khi fail
  - `report.html` — Báo cáo HTML pytest
- **Bản tích hợp chạy chung (Katalon Groovy):** `../../CauHinhTongHopChoScript/`
  - Test Cases: `TC_ASM8_Customers`, `TC_ASM8_PriceRules` (43 TC)
  - Test Suite riêng: `Test Suites/TS_23130141_NguyenTuanKha`
  - Test Suite toàn nhóm: `Test Suites/TS_Group05_All`
